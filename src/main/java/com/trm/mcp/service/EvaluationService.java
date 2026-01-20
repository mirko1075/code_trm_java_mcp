package com.trm.mcp.service;

import com.trm.mcp.model.*;
import com.trm.mcp.util.CommandExecutor;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service for orchestrating the complete evaluation pipeline.
 *
 * <p>Executes build, test, lint, and performance commands, calculates weighted scores, updates EMA,
 * and determines halting conditions.
 */
@Service
public class EvaluationService {

  private static final Logger log = LoggerFactory.getLogger(EvaluationService.class);

  // Placeholder patterns for parsing (Phase 4 will implement proper parsers)
  private static final Pattern JUNIT_SUREFIRE_PATTERN =
      Pattern.compile("Tests run: (\\d+),.*?Failures: (\\d+),.*?Errors: (\\d+)");

  private final CommandExecutor commandExecutor;
  private final ScoringService scoringService;

  public EvaluationService(CommandExecutor commandExecutor, ScoringService scoringService) {
    this.commandExecutor = commandExecutor;
    this.scoringService = scoringService;
  }

  /**
   * Runs complete evaluation pipeline asynchronously.
   *
   * @param session Current session state
   * @return CompletableFuture containing EvalResult
   */
  public CompletableFuture<EvalResult> runEvaluationAsync(SessionState session) {
    if (session == null) {
      return CompletableFuture.failedFuture(new IllegalArgumentException("session cannot be null"));
    }

    Path repoPath = Paths.get(session.config().repoPath());
    int timeout = session.config().timeoutSec();

    return CompletableFuture.supplyAsync(
        () -> {
          try {
            return runEvaluation(session, repoPath, timeout);
          } catch (Exception e) {
            log.error("Evaluation failed for session {}", session.sessionId(), e);
            throw new RuntimeException("Evaluation failed: " + e.getMessage(), e);
          }
        });
  }

  /**
   * Runs evaluation synchronously (internal implementation).
   *
   * @param session Current session state
   * @param repoPath Path to repository
   * @param timeout Command timeout in seconds
   * @return EvalResult
   */
  private EvalResult runEvaluation(SessionState session, Path repoPath, int timeout)
      throws Exception {

    List<String> feedback = new ArrayList<>();
    int nextStep = session.step() + 1;

    log.info("Running evaluation step {} for session {}", nextStep, session.sessionId());

    // 1. Run build command
    boolean buildOk = executeBuildCommand(session.config().buildCmd(), repoPath, timeout, feedback);

    if (!buildOk) {
      // Build failed - short circuit with low score
      return createEvalResult(
          session, nextStep, 0.0, feedback, new TestResults(0, 0, 0), false, null, null);
    }

    // 2. Run test command
    TestResults testResults =
        executeTestCommand(session.config().testCmd(), repoPath, timeout, feedback);

    // 3. Run lint command (optional)
    Boolean lintOk = null;
    if (session.config().hasLintCmd()) {
      lintOk = executeLintCommand(session.config().lintCmd(), repoPath, timeout, feedback);
    }

    // 4. Run performance command (optional)
    PerfResults perfResults = null;
    if (session.config().hasPerfCmd()) {
      perfResults = executePerfCommand(session.config().perfCmd(), repoPath, timeout, feedback);
    }

    // 5. Calculate best performance value
    Double bestPerfValue = null;
    if (perfResults != null && session.hasHistory()) {
      // Find best perf value from history
      bestPerfValue =
          session.history().stream()
              .map(EvalResult::perfResults)
              .filter(pr -> pr != null)
              .map(PerfResults::value)
              .min(Double::compare)
              .orElse(null);
    }
    bestPerfValue = scoringService.calculateBestPerfValue(perfResults, bestPerfValue);

    // 6. Calculate weighted score
    double score =
        scoringService.calculateWeightedScore(
            buildOk, testResults, lintOk, perfResults, bestPerfValue, session.config().weights());

    return createEvalResult(
        session, nextStep, score, feedback, testResults, buildOk, lintOk, perfResults);
  }

  /** Creates EvalResult with EMA and halting logic. */
  private EvalResult createEvalResult(
      SessionState session,
      int step,
      double score,
      List<String> feedback,
      TestResults testResults,
      boolean buildOk,
      Boolean lintOk,
      PerfResults perfResults) {

    // Calculate EMA
    double emaScore =
        scoringService.updateEmaScore(score, session.emaScore(), session.config().emaAlpha());

    // Check halting
    HaltDecision haltDecision = scoringService.shouldHaltIteration(session, score, testResults);

    return new EvalResult(
        step,
        score,
        emaScore,
        feedback,
        testResults,
        buildOk,
        lintOk,
        perfResults,
        haltDecision.shouldHalt(),
        haltDecision.reasons());
  }

  /** Executes build command and returns success status. */
  private boolean executeBuildCommand(
      String buildCmd, Path repoPath, int timeout, List<String> feedback) throws Exception {

    log.debug("Executing build command: {}", buildCmd);

    CommandResult result = commandExecutor.executeAsync(buildCmd, repoPath, timeout).get();

    if (result.success()) {
      feedback.add("✅ Build passed");
      return true;
    } else {
      feedback.add("❌ Build failed: " + extractFirstLine(result.stderr()));
      return false;
    }
  }

  /** Executes test command and parses results. */
  private TestResults executeTestCommand(
      String testCmd, Path repoPath, int timeout, List<String> feedback) throws Exception {

    log.debug("Executing test command: {}", testCmd);

    CommandResult result = commandExecutor.executeAsync(testCmd, repoPath, timeout).get();

    TestResults testResults = parseTestOutput(result.combinedOutput());

    if (testResults.allPassed()) {
      feedback.add(
          String.format("✅ All tests passed (%d/%d)", testResults.passed(), testResults.total()));
    } else {
      feedback.add(
          String.format(
              "⚠️  Tests: %d passed, %d failed (%d total)",
              testResults.passed(), testResults.failed(), testResults.total()));
    }

    return testResults;
  }

  /** Executes lint command and returns success status. */
  private Boolean executeLintCommand(
      String lintCmd, Path repoPath, int timeout, List<String> feedback) throws Exception {

    log.debug("Executing lint command: {}", lintCmd);

    CommandResult result = commandExecutor.executeAsync(lintCmd, repoPath, timeout).get();

    if (result.success()) {
      feedback.add("✅ Lint passed");
      return true;
    } else {
      feedback.add("⚠️  Lint issues found");
      return false;
    }
  }

  /** Executes performance command and parses results. */
  private PerfResults executePerfCommand(
      String perfCmd, Path repoPath, int timeout, List<String> feedback) throws Exception {

    log.debug("Executing performance command: {}", perfCmd);

    CommandResult result = commandExecutor.executeAsync(perfCmd, repoPath, timeout).get();

    PerfResults perfResults = parsePerformanceOutput(result.combinedOutput());

    if (perfResults != null) {
      feedback.add(
          String.format("📊 Performance: %.2f %s", perfResults.value(), perfResults.unit()));
    } else {
      feedback.add("⚠️  Performance metrics not found");
    }

    return perfResults;
  }

  /**
   * Placeholder parser for test output (Phase 4 will implement proper parser).
   *
   * <p>Parses JUnit Surefire format: "Tests run: X, Failures: Y, Errors: Z"
   */
  private TestResults parseTestOutput(String output) {
    if (output == null || output.isBlank()) {
      return new TestResults(0, 0, 0);
    }

    Matcher matcher = JUNIT_SUREFIRE_PATTERN.matcher(output);
    if (matcher.find()) {
      int total = Integer.parseInt(matcher.group(1));
      int failures = Integer.parseInt(matcher.group(2));
      int errors = Integer.parseInt(matcher.group(3));
      int failed = failures + errors;
      int passed = total - failed;
      return new TestResults(passed, failed, total);
    }

    // Fallback: assume no tests found
    log.warn("Could not parse test output, assuming no tests");
    return new TestResults(0, 0, 0);
  }

  /**
   * Placeholder parser for performance output (Phase 4 will implement proper parser).
   *
   * <p>Looks for patterns like "Score: 123.45 ms/op" or "Time: 1.23 seconds"
   */
  private PerfResults parsePerformanceOutput(String output) {
    if (output == null || output.isBlank()) {
      return null;
    }

    // Try JMH pattern: "Score: 123.45 ms/op"
    Pattern jmhPattern = Pattern.compile("Score:\\s*([\\d.]+)\\s*(\\S+)");
    Matcher jmhMatcher = jmhPattern.matcher(output);
    if (jmhMatcher.find()) {
      double value = Double.parseDouble(jmhMatcher.group(1));
      String unit = jmhMatcher.group(2);
      return new PerfResults(value, unit);
    }

    // Try simple time pattern: "Time: 1.23 seconds"
    Pattern timePattern = Pattern.compile("Time:\\s*([\\d.]+)\\s*(\\w+)");
    Matcher timeMatcher = timePattern.matcher(output);
    if (timeMatcher.find()) {
      double value = Double.parseDouble(timeMatcher.group(1));
      String unit = timeMatcher.group(2);
      return new PerfResults(value, unit);
    }

    log.warn("Could not parse performance output");
    return null;
  }

  /** Extracts first line from multi-line string for error messages. */
  private String extractFirstLine(String text) {
    if (text == null || text.isBlank()) {
      return "";
    }
    int newlineIndex = text.indexOf('\n');
    if (newlineIndex > 0) {
      return text.substring(0, newlineIndex);
    }
    return text;
  }
}
