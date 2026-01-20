package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WeightsConfigTest {

  @Test
  void defaults_shouldReturnValidConfiguration() {
    WeightsConfig config = WeightsConfig.defaults();

    assertThat(config.build()).isEqualTo(0.3);
    assertThat(config.test()).isEqualTo(0.4);
    assertThat(config.lint()).isEqualTo(0.1);
    assertThat(config.perf()).isEqualTo(0.2);
  }

  @Test
  void constructor_shouldAcceptValidWeights() {
    WeightsConfig config = new WeightsConfig(0.2, 0.5, 0.1, 0.2);

    assertThat(config.build()).isEqualTo(0.2);
    assertThat(config.test()).isEqualTo(0.5);
    assertThat(config.lint()).isEqualTo(0.1);
    assertThat(config.perf()).isEqualTo(0.2);
  }

  @Test
  void constructor_shouldAllowZeroWeights() {
    WeightsConfig config = new WeightsConfig(0.0, 1.0, 0.0, 0.0);

    assertThat(config.build()).isZero();
    assertThat(config.test()).isEqualTo(1.0);
    assertThat(config.lint()).isZero();
    assertThat(config.perf()).isZero();
  }

  @Test
  void constructor_shouldRejectNegativeBuildWeight() {
    assertThatThrownBy(() -> new WeightsConfig(-0.1, 0.4, 0.1, 0.2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("build weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectBuildWeightAboveOne() {
    assertThatThrownBy(() -> new WeightsConfig(1.1, 0.4, 0.1, 0.2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("build weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectNegativeTestWeight() {
    assertThatThrownBy(() -> new WeightsConfig(0.3, -0.1, 0.1, 0.2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("test weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectTestWeightAboveOne() {
    assertThatThrownBy(() -> new WeightsConfig(0.3, 1.5, 0.1, 0.2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("test weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectNegativeLintWeight() {
    assertThatThrownBy(() -> new WeightsConfig(0.3, 0.4, -0.1, 0.2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("lint weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectLintWeightAboveOne() {
    assertThatThrownBy(() -> new WeightsConfig(0.3, 0.4, 1.1, 0.2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("lint weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectNegativePerfWeight() {
    assertThatThrownBy(() -> new WeightsConfig(0.3, 0.4, 0.1, -0.1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("perf weight must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectPerfWeightAboveOne() {
    assertThatThrownBy(() -> new WeightsConfig(0.3, 0.4, 0.1, 1.5))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("perf weight must be between 0.0 and 1.0");
  }

  @Test
  void sum_shouldReturnTotalOfAllWeights() {
    WeightsConfig config = new WeightsConfig(0.3, 0.4, 0.1, 0.2);

    assertThat(config.sum()).isEqualTo(1.0);
  }

  @Test
  void sum_shouldWorkForNonNormalizedWeights() {
    WeightsConfig config = new WeightsConfig(0.5, 0.5, 0.25, 0.25);

    assertThat(config.sum()).isEqualTo(1.5);
  }

  @Test
  void defaults_shouldSumToOne() {
    WeightsConfig config = WeightsConfig.defaults();

    assertThat(config.sum()).isEqualTo(1.0);
  }
}
