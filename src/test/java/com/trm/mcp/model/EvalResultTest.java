package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EvalResultTest {

  @Test
  void constructor_shouldAcceptValidResult() {
    TestResults tests = new TestResults(8, 2, 10);
    PerfResults perf = new PerfResults(123.45, "ms/op");
    List<String> feedback = List.of("Build passed", "Tests mostly passed");
    List<String> reasons = List.of();

    EvalResult result =
        new EvalResult(5, 0.85, 0.87, feedback, tests, true, true, perf, false, reasons);

    assertThat(result.step()).isEqualTo(5);
    assertThat(result.score()).isEqualTo(0.85);
    assertThat(result.emaScore()).isEqualTo(0.87);
    assertThat(result.feedback()).containsExactly("Build passed", "Tests mostly passed");
    assertThat(result.testResults()).isEqualTo(tests);
    assertThat(result.buildOk()).isTrue();
    assertThat(result.lintOk()).isTrue();
    assertThat(result.perfResults()).isEqualTo(perf);
    assertThat(result.shouldHalt()).isFalse();
    assertThat(result.haltReasons()).isEmpty();
  }

  @Test
  void constructor_shouldAcceptNullLintOk() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());

    assertThat(result.lintOk()).isNull();
  }

  @Test
  void constructor_shouldAcceptNullPerfResults() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, true, null, false, List.of());

    assertThat(result.perfResults()).isNull();
  }

  @Test
  void constructor_shouldMakeDefensiveCopyOfFeedback() {
    TestResults tests = new TestResults(10, 0, 10);
    List<String> mutableFeedback = new ArrayList<>();
    mutableFeedback.add("Initial feedback");

    EvalResult result =
        new EvalResult(1, 0.95, 0.95, mutableFeedback, tests, true, null, null, false, List.of());

    mutableFeedback.add("Modified after construction");

    assertThat(result.feedback()).containsExactly("Initial feedback");
  }

  @Test
  void constructor_shouldMakeDefensiveCopyOfHaltReasons() {
    TestResults tests = new TestResults(10, 0, 10);
    List<String> mutableReasons = new ArrayList<>();
    mutableReasons.add("Max steps reached");

    EvalResult result =
        new EvalResult(
            12, 0.90, 0.92, List.of("Done"), tests, true, null, null, true, mutableReasons);

    mutableReasons.add("Modified after construction");

    assertThat(result.haltReasons()).containsExactly("Max steps reached");
  }

  @Test
  void constructor_shouldRejectNegativeStep() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () ->
                new EvalResult(
                    -1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("step cannot be negative");
  }

  @Test
  void constructor_shouldRejectScoreBelowZero() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () ->
                new EvalResult(
                    1, -0.1, 0.95, List.of("Success"), tests, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("score must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectScoreAboveOne() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () ->
                new EvalResult(
                    1, 1.1, 0.95, List.of("Success"), tests, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("score must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectEmaScoreBelowZero() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () ->
                new EvalResult(
                    1, 0.95, -0.1, List.of("Success"), tests, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("emaScore must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectEmaScoreAboveOne() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () ->
                new EvalResult(
                    1, 0.95, 1.1, List.of("Success"), tests, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("emaScore must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectNullFeedback() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () -> new EvalResult(1, 0.95, 0.95, null, tests, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("feedback cannot be null");
  }

  @Test
  void constructor_shouldRejectNullTestResults() {
    assertThatThrownBy(
            () ->
                new EvalResult(
                    1, 0.95, 0.95, List.of("Success"), null, true, null, null, false, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("testResults cannot be null");
  }

  @Test
  void constructor_shouldRejectNullHaltReasons() {
    TestResults tests = new TestResults(10, 0, 10);
    assertThatThrownBy(
            () ->
                new EvalResult(
                    1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("haltReasons cannot be null");
  }

  @Test
  void hasLintResult_shouldReturnTrueWhenLintOkPresent() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, true, null, false, List.of());

    assertThat(result.hasLintResult()).isTrue();
  }

  @Test
  void hasLintResult_shouldReturnFalseWhenLintOkNull() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());

    assertThat(result.hasLintResult()).isFalse();
  }

  @Test
  void hasPerfResult_shouldReturnTrueWhenPerfResultsPresent() {
    TestResults tests = new TestResults(10, 0, 10);
    PerfResults perf = new PerfResults(100.0, "ms/op");
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, perf, false, List.of());

    assertThat(result.hasPerfResult()).isTrue();
  }

  @Test
  void hasPerfResult_shouldReturnFalseWhenPerfResultsNull() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());

    assertThat(result.hasPerfResult()).isFalse();
  }

  @Test
  void isSuccess_shouldReturnTrueWhenHaltingWithPassingTests() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            5,
            0.98,
            0.97,
            List.of("All tests passed"),
            tests,
            true,
            null,
            null,
            true,
            List.of("Threshold met"));

    assertThat(result.isSuccess()).isTrue();
  }

  @Test
  void isSuccess_shouldReturnFalseWhenHaltingWithFailingTests() {
    TestResults tests = new TestResults(8, 2, 10);
    EvalResult result =
        new EvalResult(
            12,
            0.85,
            0.87,
            List.of("Some tests failed"),
            tests,
            true,
            null,
            null,
            true,
            List.of("Max steps"));

    assertThat(result.isSuccess()).isFalse();
  }

  @Test
  void isSuccess_shouldReturnFalseWhenNotHalting() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            3, 0.92, 0.91, List.of("Tests passed"), tests, true, null, null, false, List.of());

    assertThat(result.isSuccess()).isFalse();
  }

  @Test
  void formattedFeedback_shouldJoinMultipleFeedbackMessages() {
    TestResults tests = new TestResults(10, 0, 10);
    List<String> feedback = List.of("Build passed", "All tests passed", "Lint clean");
    EvalResult result =
        new EvalResult(1, 0.95, 0.95, feedback, tests, true, true, null, false, List.of());

    assertThat(result.formattedFeedback()).isEqualTo("Build passed\nAll tests passed\nLint clean");
  }

  @Test
  void formattedFeedback_shouldReturnSingleMessage() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());

    assertThat(result.formattedFeedback()).isEqualTo("Success");
  }

  @Test
  void formattedFeedback_shouldReturnEmptyForNoFeedback() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(1, 0.95, 0.95, List.of(), tests, true, null, null, false, List.of());

    assertThat(result.formattedFeedback()).isEmpty();
  }

  @Test
  void formattedHaltReasons_shouldJoinMultipleReasons() {
    TestResults tests = new TestResults(10, 0, 10);
    List<String> reasons = List.of("Threshold met", "Tests passing", "Min steps reached");
    EvalResult result =
        new EvalResult(5, 0.98, 0.97, List.of("Done"), tests, true, null, null, true, reasons);

    assertThat(result.formattedHaltReasons())
        .isEqualTo("Threshold met; Tests passing; Min steps reached");
  }

  @Test
  void formattedHaltReasons_shouldReturnSingleReason() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            12, 0.90, 0.92, List.of("Done"), tests, true, null, null, true, List.of("Max steps"));

    assertThat(result.formattedHaltReasons()).isEqualTo("Max steps");
  }

  @Test
  void formattedHaltReasons_shouldReturnEmptyForNoReasons() {
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult result =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());

    assertThat(result.formattedHaltReasons()).isEmpty();
  }
}
