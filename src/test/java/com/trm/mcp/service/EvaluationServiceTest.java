package com.trm.mcp.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.trm.mcp.model.*;
import com.trm.mcp.util.CommandExecutor;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EvaluationServiceTest {

  @Mock private CommandExecutor commandExecutor;

  private ScoringService scoringService;
  private EvaluationService evaluationService;

  @BeforeEach
  void setUp() {
    scoringService = new ScoringService();
    evaluationService = new EvaluationService(commandExecutor, scoringService);
  }

  @Test
  void runEvaluationAsync_shouldCompleteSuccessfulEvaluation() throws Exception {
    SessionConfig config = createDefaultConfig();
    SessionState session = SessionState.create(config);

    // Mock successful build
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    // Mock successful tests
    String testOutput = "Tests run: 10, Failures: 0, Errors: 0, Skipped: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, testOutput, "", 0)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.step()).isEqualTo(1);
    assertThat(result.buildOk()).isTrue();
    assertThat(result.testResults().passed()).isEqualTo(10);
    assertThat(result.testResults().failed()).isZero();
    assertThat(result.score()).isGreaterThan(0.0);
    assertThat(result.feedback()).anyMatch(f -> f.contains("Build passed"));
    assertThat(result.feedback()).anyMatch(f -> f.contains("All tests passed"));
  }

  @Test
  void runEvaluationAsync_shouldHandleBuildFailure() throws Exception {
    SessionConfig config = createDefaultConfig();
    SessionState session = SessionState.create(config);

    // Mock failed build
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(
                new CommandResult(false, "", "Compilation error", 1)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.buildOk()).isFalse();
    assertThat(result.score()).isZero();
    assertThat(result.feedback()).anyMatch(f -> f.contains("Build failed"));
    verify(commandExecutor, times(1)).executeAsync(anyString(), any(Path.class), anyInt());
  }

  @Test
  void runEvaluationAsync_shouldHandleTestFailures() throws Exception {
    SessionConfig config = createDefaultConfig();
    SessionState session = SessionState.create(config);

    // Mock successful build
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    // Mock tests with failures
    String testOutput = "Tests run: 10, Failures: 2, Errors: 1, Skipped: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(false, testOutput, "", 1)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.buildOk()).isTrue();
    assertThat(result.testResults().passed()).isEqualTo(7);
    assertThat(result.testResults().failed()).isEqualTo(3);
    assertThat(result.testResults().total()).isEqualTo(10);
    assertThat(result.feedback()).anyMatch(f -> f.contains("7 passed, 3 failed"));
  }

  @Test
  void runEvaluationAsync_shouldHandleLintCommand() throws Exception {
    HaltConfig halt = HaltConfig.defaults();
    WeightsConfig weights = WeightsConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/repo",
            "mvn compile",
            "mvn test",
            "mvn checkstyle:check",
            null,
            weights,
            halt,
            120,
            0.9);
    SessionState session = SessionState.create(config);

    // Mock successful build and tests
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    String testOutput = "Tests run: 10, Failures: 0, Errors: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, testOutput, "", 0)));

    // Mock successful lint
    when(commandExecutor.executeAsync(eq("mvn checkstyle:check"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "Checkstyle OK", "", 0)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.lintOk()).isTrue();
    assertThat(result.hasLintResult()).isTrue();
    assertThat(result.feedback()).anyMatch(f -> f.contains("Lint passed"));
  }

  @Test
  void runEvaluationAsync_shouldHandleLintFailure() throws Exception {
    HaltConfig halt = HaltConfig.defaults();
    WeightsConfig weights = WeightsConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/repo",
            "mvn compile",
            "mvn test",
            "mvn checkstyle:check",
            null,
            weights,
            halt,
            120,
            0.9);
    SessionState session = SessionState.create(config);

    // Mock successful build and tests
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    String testOutput = "Tests run: 10, Failures: 0, Errors: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, testOutput, "", 0)));

    // Mock failed lint
    when(commandExecutor.executeAsync(eq("mvn checkstyle:check"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(
                new CommandResult(false, "", "Checkstyle violations", 1)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.lintOk()).isFalse();
    assertThat(result.feedback()).anyMatch(f -> f.contains("Lint issues found"));
  }

  @Test
  void runEvaluationAsync_shouldHandlePerfCommand() throws Exception {
    HaltConfig halt = HaltConfig.defaults();
    WeightsConfig weights = WeightsConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/repo", "mvn compile", "mvn test", null, "mvn jmh:run", weights, halt, 120, 0.9);
    SessionState session = SessionState.create(config);

    // Mock successful build and tests
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    String testOutput = "Tests run: 10, Failures: 0, Errors: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, testOutput, "", 0)));

    // Mock performance output
    String perfOutput = "Benchmark result: Score: 123.45 ms/op";
    when(commandExecutor.executeAsync(eq("mvn jmh:run"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, perfOutput, "", 0)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.perfResults()).isNotNull();
    assertThat(result.perfResults().value()).isEqualTo(123.45);
    assertThat(result.perfResults().unit()).isEqualTo("ms/op");
    assertThat(result.hasPerfResult()).isTrue();
    assertThat(result.feedback()).anyMatch(f -> f.contains("Performance: 123.45 ms/op"));
  }

  @Test
  void runEvaluationAsync_shouldCalculateEmaScore() throws Exception {
    SessionConfig config = createDefaultConfig();
    SessionState session = SessionState.create(config);

    // Add previous evaluation
    TestResults prevTests = new TestResults(10, 0, 10);
    EvalResult prevEval =
        new EvalResult(
            1,
            0.80,
            0.80,
            java.util.List.of("Previous"),
            prevTests,
            true,
            null,
            null,
            false,
            java.util.List.of());
    session = session.withEvaluation(prevEval);

    // Mock successful build and tests for current evaluation
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    String testOutput = "Tests run: 10, Failures: 0, Errors: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, testOutput, "", 0)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    // EMA = alpha * current + (1-alpha) * prev = 0.9 * current + 0.1 * 0.80
    assertThat(result.emaScore()).isGreaterThan(result.score() * 0.8);
    assertThat(result.emaScore()).isLessThanOrEqualTo(result.score());
  }

  @Test
  void runEvaluationAsync_shouldRejectNullSession() {
    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(null);

    assertThatThrownBy(future::get)
        .hasCauseInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("session cannot be null");
  }

  @Test
  void runEvaluationAsync_shouldHandleCommandExecutionException() {
    SessionConfig config = createDefaultConfig();
    SessionState session = SessionState.create(config);

    // Mock command failure
    when(commandExecutor.executeAsync(anyString(), any(Path.class), anyInt()))
        .thenReturn(
            CompletableFuture.failedFuture(new RuntimeException("Command execution failed")));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);

    assertThatThrownBy(future::get)
        .hasCauseInstanceOf(RuntimeException.class)
        .hasMessageContaining("Evaluation failed");
  }

  @Test
  void runEvaluationAsync_shouldParseAlternativeTimeFormat() throws Exception {
    HaltConfig halt = HaltConfig.defaults();
    WeightsConfig weights = WeightsConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/repo", "mvn compile", "mvn test", null, "time mvn package", weights, halt, 120, 0.9);
    SessionState session = SessionState.create(config);

    // Mock successful build and tests
    when(commandExecutor.executeAsync(eq("mvn compile"), any(Path.class), eq(120)))
        .thenReturn(
            CompletableFuture.completedFuture(new CommandResult(true, "BUILD SUCCESS", "", 0)));

    String testOutput = "Tests run: 10, Failures: 0, Errors: 0";
    when(commandExecutor.executeAsync(eq("mvn test"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, testOutput, "", 0)));

    // Mock time format output
    String perfOutput = "Build complete. Time: 2.5 seconds";
    when(commandExecutor.executeAsync(eq("time mvn package"), any(Path.class), eq(120)))
        .thenReturn(CompletableFuture.completedFuture(new CommandResult(true, perfOutput, "", 0)));

    CompletableFuture<EvalResult> future = evaluationService.runEvaluationAsync(session);
    EvalResult result = future.get();

    assertThat(result.perfResults()).isNotNull();
    assertThat(result.perfResults().value()).isEqualTo(2.5);
    assertThat(result.perfResults().unit()).isEqualTo("seconds");
  }

  private SessionConfig createDefaultConfig() {
    return SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
  }
}
