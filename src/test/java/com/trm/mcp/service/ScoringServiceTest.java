package com.trm.mcp.service;

import static org.assertj.core.api.Assertions.*;

import com.trm.mcp.model.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScoringServiceTest {

  private ScoringService scoringService;
  private WeightsConfig defaultWeights;

  @BeforeEach
  void setUp() {
    scoringService = new ScoringService();
    defaultWeights = WeightsConfig.defaults(); // build=0.3, test=0.4, lint=0.1, perf=0.2
  }

  @Test
  void calculateWeightedScore_shouldCalculateWithAllSignals() {
    TestResults tests = new TestResults(8, 2, 10); // 80% pass rate
    PerfResults perf = new PerfResults(100.0, "ms/op");

    double score =
        scoringService.calculateWeightedScore(true, tests, true, perf, 150.0, defaultWeights);

    // Expected: (0.3*1.0 + 0.4*0.8 + 0.1*1.0 + 0.2*min(1.0, 150/100)) / 1.0
    // = (0.3 + 0.32 + 0.1 + 0.2) / 1.0 = 0.92
    assertThat(score).isCloseTo(0.92, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldHandleBuildFailure() {
    TestResults tests = new TestResults(10, 0, 10);

    double score =
        scoringService.calculateWeightedScore(false, tests, true, null, null, defaultWeights);

    // Expected: (0.3*0.0 + 0.4*1.0 + 0.1*1.0) / 0.8 = 0.5 / 0.8 = 0.625
    assertThat(score).isCloseTo(0.625, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldHandleTestFailures() {
    TestResults tests = new TestResults(5, 5, 10); // 50% pass rate

    double score =
        scoringService.calculateWeightedScore(true, tests, true, null, null, defaultWeights);

    // Expected: (0.3*1.0 + 0.4*0.5 + 0.1*1.0) / 0.8 = 0.6 / 0.8 = 0.75
    assertThat(score).isCloseTo(0.75, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldHandleNullLint() {
    TestResults tests = new TestResults(10, 0, 10);

    double score =
        scoringService.calculateWeightedScore(true, tests, null, null, null, defaultWeights);

    // Expected: (0.3*1.0 + 0.4*1.0) / 0.7 = 0.7 / 0.7 = 1.0
    assertThat(score).isCloseTo(1.0, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldHandleNullPerf() {
    TestResults tests = new TestResults(10, 0, 10);

    double score =
        scoringService.calculateWeightedScore(true, tests, true, null, null, defaultWeights);

    // Expected: (0.3*1.0 + 0.4*1.0 + 0.1*1.0) / 0.8 = 0.8 / 0.8 = 1.0
    assertThat(score).isCloseTo(1.0, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldCapPerfSignalAtOne() {
    TestResults tests = new TestResults(10, 0, 10);
    PerfResults perf = new PerfResults(50.0, "ms/op"); // Current better than best

    double score =
        scoringService.calculateWeightedScore(true, tests, true, perf, 100.0, defaultWeights);

    // Perf signal: min(1.0, 100/50) = min(1.0, 2.0) = 1.0
    // Expected: (0.3*1.0 + 0.4*1.0 + 0.1*1.0 + 0.2*1.0) / 1.0 = 1.0
    assertThat(score).isCloseTo(1.0, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldHandleWorsePerformance() {
    TestResults tests = new TestResults(10, 0, 10);
    PerfResults perf = new PerfResults(200.0, "ms/op"); // Current worse than best

    double score =
        scoringService.calculateWeightedScore(true, tests, true, perf, 100.0, defaultWeights);

    // Perf signal: min(1.0, 100/200) = 0.5
    // Expected: (0.3*1.0 + 0.4*1.0 + 0.1*1.0 + 0.2*0.5) / 1.0 = 0.9
    assertThat(score).isCloseTo(0.9, within(0.001));
  }

  @Test
  void calculateWeightedScore_shouldRejectNullTestResults() {
    assertThatThrownBy(
            () ->
                scoringService.calculateWeightedScore(true, null, true, null, null, defaultWeights))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("testResults cannot be null");
  }

  @Test
  void calculateWeightedScore_shouldRejectNullWeights() {
    TestResults tests = new TestResults(10, 0, 10);

    assertThatThrownBy(
            () -> scoringService.calculateWeightedScore(true, tests, true, null, null, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("weights cannot be null");
  }

  @Test
  void updateEmaScore_shouldCalculateCorrectEma() {
    double ema = scoringService.updateEmaScore(0.95, 0.80, 0.9);

    // Expected: 0.9 * 0.95 + 0.1 * 0.80 = 0.855 + 0.08 = 0.935
    assertThat(ema).isCloseTo(0.935, within(0.0001));
  }

  @Test
  void updateEmaScore_shouldHandleFirstEvaluation() {
    double ema = scoringService.updateEmaScore(0.85, 0.0, 0.9);

    // Expected: 0.9 * 0.85 + 0.1 * 0.0 = 0.765
    assertThat(ema).isCloseTo(0.765, within(0.0001));
  }

  @Test
  void updateEmaScore_shouldHandleDifferentAlpha() {
    double ema = scoringService.updateEmaScore(0.90, 0.70, 0.5);

    // Expected: 0.5 * 0.90 + 0.5 * 0.70 = 0.45 + 0.35 = 0.80
    assertThat(ema).isCloseTo(0.80, within(0.0001));
  }

  @Test
  void updateEmaScore_shouldRejectInvalidCurrentScore() {
    assertThatThrownBy(() -> scoringService.updateEmaScore(1.5, 0.8, 0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("currentScore must be between 0.0 and 1.0");
  }

  @Test
  void updateEmaScore_shouldRejectInvalidPreviousEma() {
    assertThatThrownBy(() -> scoringService.updateEmaScore(0.9, -0.1, 0.9))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("previousEma must be between 0.0 and 1.0");
  }

  @Test
  void updateEmaScore_shouldRejectInvalidAlpha() {
    assertThatThrownBy(() -> scoringService.updateEmaScore(0.9, 0.8, 1.5))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("alpha must be between 0.0 and 1.0");
  }

  @Test
  void shouldHaltIteration_shouldHaltOnSuccess() {
    SessionConfig config = SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
    SessionState session = SessionState.create(config);

    // Add one evaluation to reach minSteps (default minSteps=2, so need step 1)
    session = session.withEvaluation(createDummyEval(1, 0.90));

    // Step 2 (next evaluation), all tests passed, score above threshold
    TestResults tests = new TestResults(10, 0, 10);
    double score = 0.96;

    HaltDecision decision = scoringService.shouldHaltIteration(session, score, tests);

    assertThat(decision.shouldHalt()).isTrue();
    assertThat(decision.reasons()).contains("Success: threshold met with passing tests");
  }

  @Test
  void shouldHaltIteration_shouldNotHaltWhenBelowMinSteps() {
    SessionConfig config = SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
    SessionState session = SessionState.create(config); // Step 0

    TestResults tests = new TestResults(10, 0, 10);
    double score = 0.96;

    HaltDecision decision = scoringService.shouldHaltIteration(session, score, tests);

    assertThat(decision.shouldHalt()).isFalse();
  }

  @Test
  void shouldHaltIteration_shouldNotHaltWhenTestsFail() {
    SessionConfig config = SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
    SessionState session = SessionState.create(config);
    session = session.withEvaluation(createDummyEval(1, 0.90));
    session = session.withEvaluation(createDummyEval(2, 0.92));

    TestResults tests = new TestResults(8, 2, 10); // 2 failures
    double score = 0.96;

    HaltDecision decision = scoringService.shouldHaltIteration(session, score, tests);

    assertThat(decision.shouldHalt()).isFalse();
  }

  @Test
  void shouldHaltIteration_shouldNotHaltWhenScoreBelowThreshold() {
    SessionConfig config = SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
    SessionState session = SessionState.create(config);
    session = session.withEvaluation(createDummyEval(1, 0.85));
    session = session.withEvaluation(createDummyEval(2, 0.87));

    TestResults tests = new TestResults(10, 0, 10);
    double score = 0.90; // Below 0.95 threshold

    HaltDecision decision = scoringService.shouldHaltIteration(session, score, tests);

    assertThat(decision.shouldHalt()).isFalse();
  }

  @Test
  void shouldHaltIteration_shouldHaltOnMaxSteps() {
    HaltConfig customHalt = new HaltConfig(5, 0.95, 3, 2);
    WeightsConfig weights = WeightsConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/repo", "mvn compile", "mvn test", null, null, weights, customHalt, 120, 0.9);
    SessionState session = SessionState.create(config);

    // Add evaluations up to step 4 (next will be step 5, which is max)
    for (int i = 1; i <= 4; i++) {
      session = session.withEvaluation(createDummyEval(i, 0.80));
    }

    TestResults tests = new TestResults(10, 0, 10);
    double score = 0.85;

    HaltDecision decision = scoringService.shouldHaltIteration(session, score, tests);

    assertThat(decision.shouldHalt()).isTrue();
    assertThat(decision.reasons()).anyMatch(r -> r.contains("Limit"));
  }

  @Test
  void shouldHaltIteration_shouldHaltOnPlateau() {
    HaltConfig customHalt = new HaltConfig(12, 0.95, 3, 2);
    WeightsConfig weights = WeightsConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/repo", "mvn compile", "mvn test", null, null, weights, customHalt, 120, 0.9);
    SessionState session = SessionState.create(config);

    // Best score at step 1: 0.90, then 3 steps without improvement
    session = session.withEvaluation(createDummyEval(1, 0.90));
    session = session.withEvaluation(createDummyEval(2, 0.85));
    session = session.withEvaluation(createDummyEval(3, 0.87));
    session = session.withEvaluation(createDummyEval(4, 0.88));

    TestResults tests = new TestResults(10, 0, 10);
    double score = 0.86;

    HaltDecision decision = scoringService.shouldHaltIteration(session, score, tests);

    assertThat(decision.shouldHalt()).isTrue();
    assertThat(decision.reasons()).anyMatch(r -> r.contains("Plateau"));
  }

  @Test
  void shouldHaltIteration_shouldRejectNullSession() {
    TestResults tests = new TestResults(10, 0, 10);

    assertThatThrownBy(() -> scoringService.shouldHaltIteration(null, 0.95, tests))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("session cannot be null");
  }

  @Test
  void shouldHaltIteration_shouldRejectNullTestResults() {
    SessionConfig config = SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
    SessionState session = SessionState.create(config);

    assertThatThrownBy(() -> scoringService.shouldHaltIteration(session, 0.95, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("testResults cannot be null");
  }

  @Test
  void shouldHaltIteration_shouldRejectInvalidScore() {
    SessionConfig config = SessionConfig.withDefaults("/repo", "mvn compile", "mvn test");
    SessionState session = SessionState.create(config);
    TestResults tests = new TestResults(10, 0, 10);

    assertThatThrownBy(() -> scoringService.shouldHaltIteration(session, 1.5, tests))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("currentScore must be between 0.0 and 1.0");
  }

  @Test
  void calculateBestPerfValue_shouldReturnValueForFirstEvaluation() {
    PerfResults perf = new PerfResults(123.45, "ms/op");

    Double best = scoringService.calculateBestPerfValue(perf, null);

    assertThat(best).isEqualTo(123.45);
  }

  @Test
  void calculateBestPerfValue_shouldReturnMinimumValue() {
    PerfResults perf = new PerfResults(100.0, "ms/op");
    Double previousBest = 150.0;

    Double best = scoringService.calculateBestPerfValue(perf, previousBest);

    assertThat(best).isEqualTo(100.0);
  }

  @Test
  void calculateBestPerfValue_shouldKeepPreviousBestIfBetter() {
    PerfResults perf = new PerfResults(200.0, "ms/op");
    Double previousBest = 150.0;

    Double best = scoringService.calculateBestPerfValue(perf, previousBest);

    assertThat(best).isEqualTo(150.0);
  }

  @Test
  void calculateBestPerfValue_shouldReturnPreviousBestIfNoPerfResults() {
    Double previousBest = 150.0;

    Double best = scoringService.calculateBestPerfValue(null, previousBest);

    assertThat(best).isEqualTo(150.0);
  }

  @Test
  void calculateBestPerfValue_shouldReturnNullIfNoPerfResultsAndNoPrevious() {
    Double best = scoringService.calculateBestPerfValue(null, null);

    assertThat(best).isNull();
  }

  private EvalResult createDummyEval(int step, double score) {
    TestResults tests = new TestResults(10, 0, 10);
    return new EvalResult(
        step, score, score, List.of("Dummy feedback"), tests, true, null, null, false, List.of());
  }
}
