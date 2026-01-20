package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SessionStateTest {

  private SessionConfig createDefaultConfig() {
    return SessionConfig.withDefaults("/path/to/repo", "mvn compile", "mvn test");
  }

  @Test
  void create_shouldGenerateSessionIdAndInitializeState() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    assertThat(state.sessionId()).isNotBlank();
    assertThat(state.config()).isEqualTo(config);
    assertThat(state.step()).isZero();
    assertThat(state.emaScore()).isZero();
    assertThat(state.bestScore()).isZero();
    assertThat(state.history()).isEmpty();
    assertThat(state.lastSnapshot().step()).isZero();
    assertThat(state.lastSnapshot().hasFiles()).isFalse();
  }

  @Test
  void create_withCustomSessionId_shouldUseProvidedId() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create("custom-session-123", config);

    assertThat(state.sessionId()).isEqualTo("custom-session-123");
    assertThat(state.config()).isEqualTo(config);
    assertThat(state.step()).isZero();
  }

  @Test
  void constructor_shouldAcceptValidState() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());
    CandidateSnapshot snapshot = CandidateSnapshot.empty(1);

    SessionState state =
        new SessionState("session-id", config, 1, 0.95, 0.95, List.of(eval), snapshot);

    assertThat(state.sessionId()).isEqualTo("session-id");
    assertThat(state.config()).isEqualTo(config);
    assertThat(state.step()).isEqualTo(1);
    assertThat(state.emaScore()).isEqualTo(0.95);
    assertThat(state.bestScore()).isEqualTo(0.95);
    assertThat(state.history()).containsExactly(eval);
    assertThat(state.lastSnapshot()).isEqualTo(snapshot);
  }

  @Test
  void constructor_shouldMakeDefensiveCopyOfHistory() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());
    List<EvalResult> mutableHistory = new ArrayList<>();
    mutableHistory.add(eval);

    SessionState state =
        new SessionState(
            "session-id", config, 1, 0.95, 0.95, mutableHistory, CandidateSnapshot.empty(1));

    EvalResult eval2 =
        new EvalResult(
            2, 0.96, 0.96, List.of("Success"), tests, true, null, null, false, List.of());
    mutableHistory.add(eval2);

    assertThat(state.history()).containsExactly(eval);
  }

  @Test
  void constructor_shouldRejectNullSessionId() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(
            () ->
                new SessionState(null, config, 0, 0.0, 0.0, List.of(), CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("sessionId cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectBlankSessionId() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(
            () ->
                new SessionState("   ", config, 0, 0.0, 0.0, List.of(), CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("sessionId cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectNullConfig() {
    assertThatThrownBy(
            () ->
                new SessionState(
                    "session-id", null, 0, 0.0, 0.0, List.of(), CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("config cannot be null");
  }

  @Test
  void constructor_shouldRejectNegativeStep() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(
            () ->
                new SessionState(
                    "session-id", config, -1, 0.0, 0.0, List.of(), CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("step cannot be negative");
  }

  @Test
  void constructor_shouldRejectInvalidEmaScore() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(
            () ->
                new SessionState(
                    "session-id", config, 0, 1.5, 0.0, List.of(), CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("emaScore must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectInvalidBestScore() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(
            () ->
                new SessionState(
                    "session-id", config, 0, 0.0, -0.1, List.of(), CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("bestScore must be between 0.0 and 1.0");
  }

  @Test
  void constructor_shouldRejectNullHistory() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(
            () ->
                new SessionState(
                    "session-id", config, 0, 0.0, 0.0, null, CandidateSnapshot.empty(0)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("history cannot be null");
  }

  @Test
  void constructor_shouldRejectNullSnapshot() {
    SessionConfig config = createDefaultConfig();
    assertThatThrownBy(() -> new SessionState("session-id", config, 0, 0.0, 0.0, List.of(), null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("lastSnapshot cannot be null");
  }

  @Test
  void withEvaluation_shouldAddEvaluationAndIncrementStep() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());

    SessionState updated = state.withEvaluation(eval);

    assertThat(updated.step()).isEqualTo(1);
    assertThat(updated.emaScore()).isEqualTo(0.95);
    assertThat(updated.bestScore()).isEqualTo(0.95);
    assertThat(updated.history()).containsExactly(eval);
  }

  @Test
  void withEvaluation_shouldUpdateBestScoreWhenNewScoreIsHigher() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval1 =
        new EvalResult(1, 0.85, 0.85, List.of("Good"), tests, true, null, null, false, List.of());
    SessionState state = SessionState.create(config).withEvaluation(eval1);

    EvalResult eval2 =
        new EvalResult(2, 0.92, 0.90, List.of("Better"), tests, true, null, null, false, List.of());
    SessionState updated = state.withEvaluation(eval2);

    assertThat(updated.bestScore()).isEqualTo(0.92);
  }

  @Test
  void withEvaluation_shouldKeepBestScoreWhenNewScoreIsLower() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval1 =
        new EvalResult(1, 0.95, 0.95, List.of("Great"), tests, true, null, null, false, List.of());
    SessionState state = SessionState.create(config).withEvaluation(eval1);

    EvalResult eval2 =
        new EvalResult(2, 0.85, 0.92, List.of("Worse"), tests, true, null, null, false, List.of());
    SessionState updated = state.withEvaluation(eval2);

    assertThat(updated.bestScore()).isEqualTo(0.95);
  }

  @Test
  void withSnapshot_shouldUpdateLastSnapshot() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);
    CandidateSnapshot newSnapshot =
        new CandidateSnapshot(1, java.util.Map.of("file.java", "content"));

    SessionState updated = state.withSnapshot(newSnapshot);

    assertThat(updated.lastSnapshot()).isEqualTo(newSnapshot);
    assertThat(updated.step()).isEqualTo(state.step());
    assertThat(updated.emaScore()).isEqualTo(state.emaScore());
  }

  @Test
  void withBestScore_shouldUpdateBestScore() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    SessionState updated = state.withBestScore(0.98);

    assertThat(updated.bestScore()).isEqualTo(0.98);
  }

  @Test
  void withBestScore_shouldRejectInvalidScore() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    assertThatThrownBy(() -> state.withBestScore(1.5))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("bestScore must be between 0.0 and 1.0");
  }

  @Test
  void lastEvaluation_shouldReturnLastEvalWhenHistoryPresent() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval1 =
        new EvalResult(1, 0.85, 0.85, List.of("First"), tests, true, null, null, false, List.of());
    EvalResult eval2 =
        new EvalResult(2, 0.90, 0.88, List.of("Second"), tests, true, null, null, false, List.of());

    SessionState state = SessionState.create(config).withEvaluation(eval1).withEvaluation(eval2);

    assertThat(state.lastEvaluation()).isPresent().contains(eval2);
  }

  @Test
  void lastEvaluation_shouldReturnEmptyWhenNoHistory() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    assertThat(state.lastEvaluation()).isEmpty();
  }

  @Test
  void hasHistory_shouldReturnTrueWhenHistoryPresent() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval =
        new EvalResult(
            1, 0.95, 0.95, List.of("Success"), tests, true, null, null, false, List.of());
    SessionState state = SessionState.create(config).withEvaluation(eval);

    assertThat(state.hasHistory()).isTrue();
  }

  @Test
  void hasHistory_shouldReturnFalseWhenNoHistory() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    assertThat(state.hasHistory()).isFalse();
  }

  @Test
  void shouldHalt_shouldReturnTrueWhenLastEvaluationIndicatesHalt() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval =
        new EvalResult(
            5,
            0.98,
            0.97,
            List.of("Done"),
            tests,
            true,
            null,
            null,
            true,
            List.of("Threshold met"));
    SessionState state = SessionState.create(config).withEvaluation(eval);

    assertThat(state.shouldHalt()).isTrue();
  }

  @Test
  void shouldHalt_shouldReturnFalseWhenLastEvaluationDoesNotIndicateHalt() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval =
        new EvalResult(
            1, 0.85, 0.85, List.of("Continue"), tests, true, null, null, false, List.of());
    SessionState state = SessionState.create(config).withEvaluation(eval);

    assertThat(state.shouldHalt()).isFalse();
  }

  @Test
  void shouldHalt_shouldReturnFalseWhenNoHistory() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    assertThat(state.shouldHalt()).isFalse();
  }

  @Test
  void evaluationCount_shouldReturnHistorySize() {
    SessionConfig config = createDefaultConfig();
    TestResults tests = new TestResults(10, 0, 10);
    EvalResult eval1 =
        new EvalResult(1, 0.85, 0.85, List.of("First"), tests, true, null, null, false, List.of());
    EvalResult eval2 =
        new EvalResult(2, 0.90, 0.88, List.of("Second"), tests, true, null, null, false, List.of());
    EvalResult eval3 =
        new EvalResult(3, 0.92, 0.90, List.of("Third"), tests, true, null, null, false, List.of());

    SessionState state =
        SessionState.create(config)
            .withEvaluation(eval1)
            .withEvaluation(eval2)
            .withEvaluation(eval3);

    assertThat(state.evaluationCount()).isEqualTo(3);
  }

  @Test
  void evaluationCount_shouldReturnZeroWhenNoHistory() {
    SessionConfig config = createDefaultConfig();
    SessionState state = SessionState.create(config);

    assertThat(state.evaluationCount()).isZero();
  }
}
