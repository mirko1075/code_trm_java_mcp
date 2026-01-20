package com.trm.mcp.util;

import static org.assertj.core.api.Assertions.*;

import com.trm.mcp.model.PerfResults;
import com.trm.mcp.model.TestResults;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutputParserTest {

  private OutputParser parser;

  @BeforeEach
  void setUp() {
    parser = new OutputParser();
  }

  @Test
  void parseTestOutput_shouldParseJUnitSurefireFormat() {
    String output = "Tests run: 25, Failures: 2, Errors: 1, Skipped: 0, Time elapsed: 1.5 s";

    TestResults results = parser.parseTestOutput(output);

    assertThat(results.total()).isEqualTo(25);
    assertThat(results.failed()).isEqualTo(3);
    assertThat(results.passed()).isEqualTo(22);
    assertThat(results.passRate()).isCloseTo(0.88, within(0.01));
  }

  @Test
  void parseTestOutput_shouldHandleAllPassing() {
    String output = "Tests run: 10, Failures: 0, Errors: 0, Skipped: 0";

    TestResults results = parser.parseTestOutput(output);

    assertThat(results.total()).isEqualTo(10);
    assertThat(results.failed()).isZero();
    assertThat(results.passed()).isEqualTo(10);
    assertThat(results.allPassed()).isTrue();
  }

  @Test
  void parseTestOutput_shouldHandleAllFailing() {
    String output = "Tests run: 5, Failures: 3, Errors: 2, Skipped: 0";

    TestResults results = parser.parseTestOutput(output);

    assertThat(results.total()).isEqualTo(5);
    assertThat(results.failed()).isEqualTo(5);
    assertThat(results.passed()).isZero();
    assertThat(results.allPassed()).isFalse();
  }

  @Test
  void parseTestOutput_shouldHandleMultiLineOutput() {
    String output =
        "Running tests...\nTests run: 15, Failures: 1, Errors: 0, Skipped: 2\nBuild complete";

    TestResults results = parser.parseTestOutput(output);

    assertThat(results.total()).isEqualTo(15);
    assertThat(results.failed()).isEqualTo(1);
    assertThat(results.passed()).isEqualTo(14);
  }

  @Test
  void parseTestOutput_shouldReturnZeroForInvalidFormat() {
    String output = "Some random output without test results";

    TestResults results = parser.parseTestOutput(output);

    assertThat(results.total()).isZero();
    assertThat(results.failed()).isZero();
    assertThat(results.passed()).isZero();
  }

  @Test
  void parseTestOutput_shouldReturnZeroForEmptyOutput() {
    TestResults results = parser.parseTestOutput("");

    assertThat(results.total()).isZero();
  }

  @Test
  void parseTestOutput_shouldReturnZeroForNullOutput() {
    TestResults results = parser.parseTestOutput(null);

    assertThat(results.total()).isZero();
  }

  @Test
  void parsePerformanceMetric_shouldParseJMHScoreFormat() {
    String output =
        "Benchmark complete\nScore: 123.45 ms/op\nSamples: 1000\nAverage time: 123.45 ms";

    PerfResults results = parser.parsePerformanceMetric(output);

    assertThat(results).isNotNull();
    assertThat(results.value()).isEqualTo(123.45);
    assertThat(results.unit()).isEqualTo("ms/op");
  }

  @Test
  void parsePerformanceMetric_shouldParseTimeFormat() {
    String output = "Execution complete. Time: 2.5 seconds";

    PerfResults results = parser.parsePerformanceMetric(output);

    assertThat(results).isNotNull();
    assertThat(results.value()).isEqualTo(2.5);
    assertThat(results.unit()).isEqualTo("seconds");
  }

  @Test
  void parsePerformanceMetric_shouldParseDurationFormat() {
    String output = "Test completed. Duration: 150.25 ms";

    PerfResults results = parser.parsePerformanceMetric(output);

    assertThat(results).isNotNull();
    assertThat(results.value()).isEqualTo(150.25);
    assertThat(results.unit()).isEqualTo("ms");
  }

  @Test
  void parsePerformanceMetric_shouldParseElapsedFormat() {
    String output = "Process finished. Elapsed: 0.75 s";

    PerfResults results = parser.parsePerformanceMetric(output);

    assertThat(results).isNotNull();
    assertThat(results.value()).isEqualTo(0.75);
    assertThat(results.unit()).isEqualTo("s");
  }

  @Test
  void parsePerformanceMetric_shouldReturnNullForInvalidFormat() {
    String output = "Some output without performance metrics";

    PerfResults results = parser.parsePerformanceMetric(output);

    assertThat(results).isNull();
  }

  @Test
  void parsePerformanceMetric_shouldReturnNullForEmptyOutput() {
    PerfResults results = parser.parsePerformanceMetric("");

    assertThat(results).isNull();
  }

  @Test
  void parsePerformanceMetric_shouldReturnNullForNullOutput() {
    PerfResults results = parser.parsePerformanceMetric(null);

    assertThat(results).isNull();
  }

  @Test
  void parsePerformanceMetric_shouldHandleIntegerValues() {
    String output = "Score: 100 ops/s";

    PerfResults results = parser.parsePerformanceMetric(output);

    assertThat(results).isNotNull();
    assertThat(results.value()).isEqualTo(100.0);
    assertThat(results.unit()).isEqualTo("ops/s");
  }

  @Test
  void extractFirstLine_shouldExtractFromMultiLineText() {
    String text = "First line\nSecond line\nThird line";

    String firstLine = parser.extractFirstLine(text);

    assertThat(firstLine).isEqualTo("First line");
  }

  @Test
  void extractFirstLine_shouldReturnSingleLineAsIs() {
    String text = "Single line";

    String firstLine = parser.extractFirstLine(text);

    assertThat(firstLine).isEqualTo("Single line");
  }

  @Test
  void extractFirstLine_shouldTrimWhitespace() {
    String text = "  Line with spaces  \nSecond line";

    String firstLine = parser.extractFirstLine(text);

    assertThat(firstLine).isEqualTo("Line with spaces");
  }

  @Test
  void extractFirstLine_shouldReturnEmptyForNull() {
    String firstLine = parser.extractFirstLine(null);

    assertThat(firstLine).isEmpty();
  }

  @Test
  void extractFirstLine_shouldReturnEmptyForBlank() {
    String firstLine = parser.extractFirstLine("   ");

    assertThat(firstLine).isEmpty();
  }

  @Test
  void hasSuccessIndicator_shouldDetectBUILDSUCCESS() {
    String output = "[INFO] BUILD SUCCESS";

    assertThat(parser.hasSuccessIndicator(output)).isTrue();
  }

  @Test
  void hasSuccessIndicator_shouldDetectOK() {
    String output = "Checkstyle: OK";

    assertThat(parser.hasSuccessIndicator(output)).isTrue();
  }

  @Test
  void hasSuccessIndicator_shouldDetectPASSED() {
    String output = "All tests PASSED";

    assertThat(parser.hasSuccessIndicator(output)).isTrue();
  }

  @Test
  void hasSuccessIndicator_shouldBeCaseInsensitive() {
    String output = "build success";

    assertThat(parser.hasSuccessIndicator(output)).isTrue();
  }

  @Test
  void hasSuccessIndicator_shouldReturnFalseForNoIndicator() {
    String output = "Some normal output";

    assertThat(parser.hasSuccessIndicator(output)).isFalse();
  }

  @Test
  void hasSuccessIndicator_shouldReturnFalseForNull() {
    assertThat(parser.hasSuccessIndicator(null)).isFalse();
  }

  @Test
  void hasFailureIndicator_shouldDetectFAILURE() {
    String output = "[INFO] BUILD FAILURE";

    assertThat(parser.hasFailureIndicator(output)).isTrue();
  }

  @Test
  void hasFailureIndicator_shouldDetectERROR() {
    String output = "Compilation ERROR occurred";

    assertThat(parser.hasFailureIndicator(output)).isTrue();
  }

  @Test
  void hasFailureIndicator_shouldDetectFAILED() {
    String output = "Tests FAILED";

    assertThat(parser.hasFailureIndicator(output)).isTrue();
  }

  @Test
  void hasFailureIndicator_shouldBeCaseInsensitive() {
    String output = "build failed";

    assertThat(parser.hasFailureIndicator(output)).isTrue();
  }

  @Test
  void hasFailureIndicator_shouldReturnFalseForNoIndicator() {
    String output = "Some normal output";

    assertThat(parser.hasFailureIndicator(output)).isFalse();
  }

  @Test
  void hasFailureIndicator_shouldReturnFalseForNull() {
    assertThat(parser.hasFailureIndicator(null)).isFalse();
  }
}
