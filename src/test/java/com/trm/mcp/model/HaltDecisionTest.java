package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class HaltDecisionTest {

  @Test
  void constructor_shouldAcceptValidDecision() {
    HaltDecision decision = new HaltDecision(true, List.of("reason1", "reason2"));

    assertThat(decision.shouldHalt()).isTrue();
    assertThat(decision.reasons()).containsExactly("reason1", "reason2");
  }

  @Test
  void constructor_shouldAcceptEmptyReasons() {
    HaltDecision decision = new HaltDecision(false, List.of());

    assertThat(decision.shouldHalt()).isFalse();
    assertThat(decision.reasons()).isEmpty();
  }

  @Test
  void constructor_shouldMakeDefensiveCopy() {
    List<String> mutableList = new java.util.ArrayList<>();
    mutableList.add("reason");
    HaltDecision decision = new HaltDecision(true, mutableList);

    mutableList.add("another");

    assertThat(decision.reasons()).containsExactly("reason");
  }

  @Test
  void constructor_shouldRejectNullReasons() {
    assertThatThrownBy(() -> new HaltDecision(true, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("reasons cannot be null");
  }

  @Test
  void continueIterating_shouldReturnContinueDecision() {
    HaltDecision decision = HaltDecision.continueIterating();

    assertThat(decision.shouldHalt()).isFalse();
    assertThat(decision.reasons()).isEmpty();
  }

  @Test
  void halt_withSingleReason_shouldReturnHaltDecision() {
    HaltDecision decision = HaltDecision.halt("max steps reached");

    assertThat(decision.shouldHalt()).isTrue();
    assertThat(decision.reasons()).containsExactly("max steps reached");
  }

  @Test
  void halt_withMultipleReasons_shouldReturnHaltDecision() {
    HaltDecision decision = HaltDecision.halt(List.of("reason1", "reason2", "reason3"));

    assertThat(decision.shouldHalt()).isTrue();
    assertThat(decision.reasons()).containsExactly("reason1", "reason2", "reason3");
  }

  @Test
  void shouldContinue_shouldReturnTrueWhenNotHalting() {
    HaltDecision decision = new HaltDecision(false, List.of());

    assertThat(decision.shouldContinue()).isTrue();
  }

  @Test
  void shouldContinue_shouldReturnFalseWhenHalting() {
    HaltDecision decision = new HaltDecision(true, List.of("reason"));

    assertThat(decision.shouldContinue()).isFalse();
  }

  @Test
  void formattedReasons_shouldJoinMultipleReasons() {
    HaltDecision decision = new HaltDecision(true, List.of("reason1", "reason2", "reason3"));

    assertThat(decision.formattedReasons()).isEqualTo("reason1; reason2; reason3");
  }

  @Test
  void formattedReasons_shouldReturnSingleReason() {
    HaltDecision decision = HaltDecision.halt("single reason");

    assertThat(decision.formattedReasons()).isEqualTo("single reason");
  }

  @Test
  void formattedReasons_shouldReturnEmptyStringForNoReasons() {
    HaltDecision decision = HaltDecision.continueIterating();

    assertThat(decision.formattedReasons()).isEmpty();
  }
}
