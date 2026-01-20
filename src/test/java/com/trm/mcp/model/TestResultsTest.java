package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TestResultsTest {

  @Test
  void constructor_shouldAcceptValidResults() {
    TestResults results = new TestResults(8, 2, 10);

    assertThat(results.passed()).isEqualTo(8);
    assertThat(results.failed()).isEqualTo(2);
    assertThat(results.total()).isEqualTo(10);
  }

  @Test
  void constructor_shouldAcceptAllPassing() {
    TestResults results = new TestResults(10, 0, 10);

    assertThat(results.passed()).isEqualTo(10);
    assertThat(results.failed()).isZero();
    assertThat(results.total()).isEqualTo(10);
  }

  @Test
  void constructor_shouldAcceptAllFailing() {
    TestResults results = new TestResults(0, 10, 10);

    assertThat(results.passed()).isZero();
    assertThat(results.failed()).isEqualTo(10);
    assertThat(results.total()).isEqualTo(10);
  }

  @Test
  void constructor_shouldAcceptZeroTests() {
    TestResults results = new TestResults(0, 0, 0);

    assertThat(results.passed()).isZero();
    assertThat(results.failed()).isZero();
    assertThat(results.total()).isZero();
  }

  @Test
  void constructor_shouldRejectNegativePassed() {
    assertThatThrownBy(() -> new TestResults(-1, 2, 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("passed cannot be negative");
  }

  @Test
  void constructor_shouldRejectNegativeFailed() {
    assertThatThrownBy(() -> new TestResults(8, -1, 8))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("failed cannot be negative");
  }

  @Test
  void constructor_shouldRejectNegativeTotal() {
    assertThatThrownBy(() -> new TestResults(0, 0, -1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("total cannot be negative");
  }

  @Test
  void constructor_shouldRejectMismatchedCounts() {
    assertThatThrownBy(() -> new TestResults(5, 3, 10))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("passed (5) + failed (3) must equal total (10)");
  }

  @Test
  void passRate_shouldCalculateCorrectly() {
    TestResults results = new TestResults(8, 2, 10);

    assertThat(results.passRate()).isEqualTo(0.8);
  }

  @Test
  void passRate_shouldReturnOneForAllPassing() {
    TestResults results = new TestResults(10, 0, 10);

    assertThat(results.passRate()).isEqualTo(1.0);
  }

  @Test
  void passRate_shouldReturnZeroForAllFailing() {
    TestResults results = new TestResults(0, 10, 10);

    assertThat(results.passRate()).isZero();
  }

  @Test
  void passRate_shouldReturnZeroForNoTests() {
    TestResults results = new TestResults(0, 0, 0);

    assertThat(results.passRate()).isZero();
  }

  @Test
  void allPassed_shouldReturnTrueWhenAllPass() {
    TestResults results = new TestResults(10, 0, 10);

    assertThat(results.allPassed()).isTrue();
  }

  @Test
  void allPassed_shouldReturnFalseWhenSomeFail() {
    TestResults results = new TestResults(8, 2, 10);

    assertThat(results.allPassed()).isFalse();
  }

  @Test
  void allPassed_shouldReturnFalseWhenNoTests() {
    TestResults results = new TestResults(0, 0, 0);

    assertThat(results.allPassed()).isFalse();
  }
}
