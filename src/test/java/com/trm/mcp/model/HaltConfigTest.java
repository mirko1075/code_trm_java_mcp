package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HaltConfigTest {

  @Test
  void defaults_shouldReturnValidConfiguration() {
    HaltConfig config = HaltConfig.defaults();

    assertThat(config.maxSteps()).isEqualTo(12);
    assertThat(config.passThreshold()).isEqualTo(0.95);
    assertThat(config.patienceNoImprove()).isEqualTo(3);
    assertThat(config.minSteps()).isEqualTo(2);
  }

  @Test
  void constructor_shouldAcceptValidParameters() {
    HaltConfig config = new HaltConfig(10, 0.9, 5, 3);

    assertThat(config.maxSteps()).isEqualTo(10);
    assertThat(config.passThreshold()).isEqualTo(0.9);
    assertThat(config.patienceNoImprove()).isEqualTo(5);
    assertThat(config.minSteps()).isEqualTo(3);
  }

  @Test
  void constructor_shouldRejectInvalidMaxSteps() {
    assertThatThrownBy(() -> new HaltConfig(0, 0.95, 3, 2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("maxSteps must be >= 1");
  }

  @Test
  void constructor_shouldRejectPassThresholdBelowZero() {
    assertThatThrownBy(() -> new HaltConfig(12, -0.1, 3, 2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("passThreshold must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectPassThresholdAboveOne() {
    assertThatThrownBy(() -> new HaltConfig(12, 1.1, 3, 2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("passThreshold must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectInvalidPatienceNoImprove() {
    assertThatThrownBy(() -> new HaltConfig(12, 0.95, 0, 2))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("patienceNoImprove must be >= 1");
  }

  @Test
  void constructor_shouldRejectInvalidMinSteps() {
    assertThatThrownBy(() -> new HaltConfig(12, 0.95, 3, 0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("minSteps must be >= 1");
  }

  @Test
  void constructor_shouldRejectMinStepsGreaterThanMaxSteps() {
    assertThatThrownBy(() -> new HaltConfig(10, 0.95, 3, 15))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("minSteps cannot exceed maxSteps");
  }

  @Test
  void constructor_shouldAllowMinStepsEqualToMaxSteps() {
    HaltConfig config = new HaltConfig(10, 0.95, 3, 10);
    assertThat(config.minSteps()).isEqualTo(config.maxSteps());
  }
}
