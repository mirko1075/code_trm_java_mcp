package com.trm.mcp.util;

import com.trm.mcp.model.PerfResults;
import com.trm.mcp.model.TestResults;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Utility for parsing test and performance command outputs.
 *
 * <p>Supports multiple output formats: - JUnit Surefire text format for tests - JMH JSON and text
 * formats for performance - Generic time patterns
 */
@Component
public class OutputParser {

  private static final Logger log = LoggerFactory.getLogger(OutputParser.class);

  // Test output patterns
  private static final Pattern JUNIT_SUREFIRE_PATTERN =
      Pattern.compile("Tests run: (\\d+),.*?Failures: (\\d+),.*?Errors: (\\d+)");

  // Performance output patterns
  private static final Pattern JMH_SCORE_PATTERN = Pattern.compile("Score:\\s*([\\d.]+)\\s*(\\S+)");
  private static final Pattern TIME_PATTERN = Pattern.compile("Time:\\s*([\\d.]+)\\s*(\\w+)");
  private static final Pattern DURATION_PATTERN =
      Pattern.compile("Duration:\\s*([\\d.]+)\\s*(\\w+)");
  private static final Pattern ELAPSED_PATTERN = Pattern.compile("Elapsed:\\s*([\\d.]+)\\s*(\\w+)");

  /**
   * Parses test output from command execution.
   *
   * <p>Supports: - JUnit Surefire format: "Tests run: X, Failures: Y, Errors: Z"
   *
   * @param output Command output (stdout + stderr)
   * @return TestResults or (0,0,0) if parsing fails
   */
  public TestResults parseTestOutput(String output) {
    if (output == null || output.isBlank()) {
      log.warn("Empty test output");
      return new TestResults(0, 0, 0);
    }

    // Try JUnit Surefire pattern
    Matcher matcher = JUNIT_SUREFIRE_PATTERN.matcher(output);
    if (matcher.find()) {
      int total = Integer.parseInt(matcher.group(1));
      int failures = Integer.parseInt(matcher.group(2));
      int errors = Integer.parseInt(matcher.group(3));
      int failed = failures + errors;
      int passed = total - failed;

      log.debug("Parsed test results: {}/{} passed", passed, total);
      return new TestResults(passed, failed, total);
    }

    log.warn("Could not parse test output, assuming no tests found");
    return new TestResults(0, 0, 0);
  }

  /**
   * Parses performance metric from command output.
   *
   * <p>Supports patterns: - JMH: "Score: 123.45 ms/op" - Time: "Time: 1.23 seconds" - Duration:
   * "Duration: 2.5 ms" - Elapsed: "Elapsed: 0.5 s"
   *
   * @param output Command output (stdout + stderr)
   * @return PerfResults or null if parsing fails
   */
  public PerfResults parsePerformanceMetric(String output) {
    if (output == null || output.isBlank()) {
      log.warn("Empty performance output");
      return null;
    }

    // Try JMH Score pattern
    Matcher jmhMatcher = JMH_SCORE_PATTERN.matcher(output);
    if (jmhMatcher.find()) {
      double value = Double.parseDouble(jmhMatcher.group(1));
      String unit = jmhMatcher.group(2);
      log.debug("Parsed JMH performance: {} {}", value, unit);
      return new PerfResults(value, unit);
    }

    // Try Time pattern
    Matcher timeMatcher = TIME_PATTERN.matcher(output);
    if (timeMatcher.find()) {
      double value = Double.parseDouble(timeMatcher.group(1));
      String unit = timeMatcher.group(2);
      log.debug("Parsed time performance: {} {}", value, unit);
      return new PerfResults(value, unit);
    }

    // Try Duration pattern
    Matcher durationMatcher = DURATION_PATTERN.matcher(output);
    if (durationMatcher.find()) {
      double value = Double.parseDouble(durationMatcher.group(1));
      String unit = durationMatcher.group(2);
      log.debug("Parsed duration performance: {} {}", value, unit);
      return new PerfResults(value, unit);
    }

    // Try Elapsed pattern
    Matcher elapsedMatcher = ELAPSED_PATTERN.matcher(output);
    if (elapsedMatcher.find()) {
      double value = Double.parseDouble(elapsedMatcher.group(1));
      String unit = elapsedMatcher.group(2);
      log.debug("Parsed elapsed performance: {} {}", value, unit);
      return new PerfResults(value, unit);
    }

    log.warn("Could not parse performance output");
    return null;
  }

  /**
   * Extracts first line from multi-line text.
   *
   * @param text Multi-line text
   * @return First line or empty string
   */
  public String extractFirstLine(String text) {
    if (text == null || text.isBlank()) {
      return "";
    }
    int newlineIndex = text.indexOf('\n');
    if (newlineIndex > 0) {
      return text.substring(0, newlineIndex).trim();
    }
    return text.trim();
  }

  /**
   * Checks if output indicates successful execution.
   *
   * <p>Looks for success indicators like "BUILD SUCCESS", "OK", "PASSED"
   *
   * @param output Command output
   * @return true if success indicators found
   */
  public boolean hasSuccessIndicator(String output) {
    if (output == null || output.isBlank()) {
      return false;
    }

    String upperOutput = output.toUpperCase();
    return upperOutput.contains("SUCCESS")
        || upperOutput.contains(" OK")
        || upperOutput.contains("PASSED");
  }

  /**
   * Checks if output indicates failure.
   *
   * <p>Looks for failure indicators like "FAILURE", "ERROR", "FAILED"
   *
   * @param output Command output
   * @return true if failure indicators found
   */
  public boolean hasFailureIndicator(String output) {
    if (output == null || output.isBlank()) {
      return false;
    }

    String upperOutput = output.toUpperCase();
    return upperOutput.contains("FAILURE")
        || upperOutput.contains("ERROR")
        || upperOutput.contains("FAILED");
  }
}
