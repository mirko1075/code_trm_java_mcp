package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PerfResultsTest {

  @Test
  void constructor_shouldAcceptValidResults() {
    PerfResults results = new PerfResults(123.45, "ms/op");

    assertThat(results.value()).isEqualTo(123.45);
    assertThat(results.unit()).isEqualTo("ms/op");
  }

  @Test
  void constructor_shouldAcceptZeroValue() {
    PerfResults results = new PerfResults(0.0, "seconds");

    assertThat(results.value()).isZero();
    assertThat(results.unit()).isEqualTo("seconds");
  }

  @Test
  void constructor_shouldAcceptVariousUnits() {
    assertThatNoException()
        .isThrownBy(
            () -> {
              new PerfResults(1.0, "ms/op");
              new PerfResults(1.0, "seconds");
              new PerfResults(1.0, "ops/s");
              new PerfResults(1.0, "μs");
            });
  }

  @Test
  void constructor_shouldRejectNegativeValue() {
    assertThatThrownBy(() -> new PerfResults(-1.0, "ms/op"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("value cannot be negative");
  }

  @Test
  void constructor_shouldRejectNaNValue() {
    assertThatThrownBy(() -> new PerfResults(Double.NaN, "ms/op"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("value cannot be NaN");
  }

  @Test
  void constructor_shouldRejectInfiniteValue() {
    assertThatThrownBy(() -> new PerfResults(Double.POSITIVE_INFINITY, "ms/op"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("value cannot be infinite");
  }

  @Test
  void constructor_shouldRejectNullUnit() {
    assertThatThrownBy(() -> new PerfResults(123.45, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("unit cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectBlankUnit() {
    assertThatThrownBy(() -> new PerfResults(123.45, "   "))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("unit cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectEmptyUnit() {
    assertThatThrownBy(() -> new PerfResults(123.45, ""))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("unit cannot be null or blank");
  }

  @Test
  void compareTo_shouldReturnNegativeWhenThisIsBetter() {
    PerfResults faster = new PerfResults(100.0, "ms/op");
    PerfResults slower = new PerfResults(200.0, "ms/op");

    assertThat(faster.compareTo(slower)).isNegative();
  }

  @Test
  void compareTo_shouldReturnPositiveWhenOtherIsBetter() {
    PerfResults slower = new PerfResults(200.0, "ms/op");
    PerfResults faster = new PerfResults(100.0, "ms/op");

    assertThat(slower.compareTo(faster)).isPositive();
  }

  @Test
  void compareTo_shouldReturnZeroWhenEqual() {
    PerfResults result1 = new PerfResults(150.0, "ms/op");
    PerfResults result2 = new PerfResults(150.0, "seconds");

    assertThat(result1.compareTo(result2)).isZero();
  }

  @Test
  void isBetterThan_shouldReturnTrueWhenValueIsLower() {
    PerfResults faster = new PerfResults(100.0, "ms/op");
    PerfResults slower = new PerfResults(200.0, "ms/op");

    assertThat(faster.isBetterThan(slower)).isTrue();
  }

  @Test
  void isBetterThan_shouldReturnFalseWhenValueIsHigher() {
    PerfResults slower = new PerfResults(200.0, "ms/op");
    PerfResults faster = new PerfResults(100.0, "ms/op");

    assertThat(slower.isBetterThan(faster)).isFalse();
  }

  @Test
  void isBetterThan_shouldReturnFalseWhenEqual() {
    PerfResults result1 = new PerfResults(150.0, "ms/op");
    PerfResults result2 = new PerfResults(150.0, "ms/op");

    assertThat(result1.isBetterThan(result2)).isFalse();
  }
}
