package com.trm.mcp.service;

import com.trm.mcp.model.*;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Service for calculating evaluation scores and determining halting conditions.
 *
 * <p>Implements weighted scoring with EMA (Exponential Moving Average) tracking and halting policy
 * based on success, plateau, or iteration limits.
 */
@Service
public class ScoringService {

  /**
   * Calculates weighted score from evaluation signals.
   *
   * <p>Score calculation: - Build signal: 1.0 if pass, 0.0 otherwise - Test signal: passed / total
   * - Lint signal: 1.0 if pass, 0.0 otherwise (only if configured) - Perf signal: bestValue /
   * currentValue (only if configured)
   *
   * <p>Final score is normalized by sum of active weights.
   *
   * @param buildOk Whether build succeeded
   * @param testResults Test execution results
   * @param lintOk Whether linting passed (null if not configured)
   * @param perfResults Performance benchmark results (null if not configured)
   * @param bestPerfValue Best performance value seen so far (null for first evaluation)
   * @param weights Weights configuration
   * @return Weighted score in range [0.0, 1.0]
   */
  public double calculateWeightedScore(
      boolean buildOk,
      TestResults testResults,
      Boolean lintOk,
      PerfResults perfResults,
      Double bestPerfValue,
      WeightsConfig weights) {

    if (testResults == null) {
      throw new IllegalArgumentException("testResults cannot be null");
    }
    if (weights == null) {
      throw new IllegalArgumentException("weights cannot be null");
    }

    double totalWeight = 0.0;
    double weightedSum = 0.0;

    // Build signal (always present)
    double buildSignal = buildOk ? 1.0 : 0.0;
    weightedSum += weights.build() * buildSignal;
    totalWeight += weights.build();

    // Test signal (always present)
    double testSignal = testResults.passRate();
    weightedSum += weights.test() * testSignal;
    totalWeight += weights.test();

    // Lint signal (optional)
    if (lintOk != null) {
      double lintSignal = lintOk ? 1.0 : 0.0;
      weightedSum += weights.lint() * lintSignal;
      totalWeight += weights.lint();
    }

    // Performance signal (optional, lower is better)
    if (perfResults != null && bestPerfValue != null && bestPerfValue > 0.0) {
      // Normalized perf signal: best / current (higher is better)
      // If current is better (lower), this ratio > 1.0, so cap at 1.0
      double perfSignal = Math.min(1.0, bestPerfValue / perfResults.value());
      weightedSum += weights.perf() * perfSignal;
      totalWeight += weights.perf();
    }

    // Normalize by total weight
    if (totalWeight == 0.0) {
      return 0.0;
    }

    return weightedSum / totalWeight;
  }

  /**
   * Updates exponential moving average score.
   *
   * <p>EMA formula: alpha * currentScore + (1 - alpha) * previousEma
   *
   * @param currentScore Current evaluation score
   * @param previousEma Previous EMA score
   * @param alpha EMA smoothing factor (typically 0.9)
   * @return Updated EMA score
   */
  public double updateEmaScore(double currentScore, double previousEma, double alpha) {
    if (currentScore < 0.0 || currentScore > 1.0) {
      throw new IllegalArgumentException("currentScore must be between 0.0 and 1.0");
    }
    if (previousEma < 0.0 || previousEma > 1.0) {
      throw new IllegalArgumentException("previousEma must be between 0.0 and 1.0");
    }
    if (alpha < 0.0 || alpha > 1.0) {
      throw new IllegalArgumentException("alpha must be between 0.0 and 1.0");
    }

    return alpha * currentScore + (1.0 - alpha) * previousEma;
  }

  /**
   * Determines if iteration should halt based on halting policy.
   *
   * <p>Halting conditions: 1. Success: step >= minSteps AND tests pass AND score >= threshold 2.
   * Plateau: no improvement in bestScore for patience steps 3. Limit: reached maxSteps
   *
   * @param session Current session state
   * @param currentScore Current evaluation score
   * @param testResults Current test results
   * @return HaltDecision indicating whether to halt and reasons
   */
  public HaltDecision shouldHaltIteration(
      SessionState session, double currentScore, TestResults testResults) {

    if (session == null) {
      throw new IllegalArgumentException("session cannot be null");
    }
    if (testResults == null) {
      throw new IllegalArgumentException("testResults cannot be null");
    }
    if (currentScore < 0.0 || currentScore > 1.0) {
      throw new IllegalArgumentException("currentScore must be between 0.0 and 1.0");
    }

    HaltConfig halt = session.config().halt();
    int currentStep = session.step() + 1; // Next step after current evaluation
    List<String> reasons = new ArrayList<>();

    // Check success condition: min steps + tests pass + threshold met
    if (currentStep >= halt.minSteps()
        && testResults.allPassed()
        && currentScore >= halt.passThreshold()) {
      reasons.add("Success: threshold met with passing tests");
      return new HaltDecision(true, reasons);
    }

    // Check limit condition: reached max steps
    if (currentStep >= halt.maxSteps()) {
      reasons.add("Limit: reached maximum steps (" + halt.maxSteps() + ")");
      return new HaltDecision(true, reasons);
    }

    // Check plateau condition: no improvement for patience steps
    if (session.hasHistory() && currentStep >= halt.minSteps()) {
      int stepsWithoutImprovement = countStepsWithoutImprovement(session);
      if (stepsWithoutImprovement >= halt.patienceNoImprove()) {
        reasons.add("Plateau: no improvement for " + stepsWithoutImprovement + " steps");
        return new HaltDecision(true, reasons);
      }
    }

    // Continue iterating
    return HaltDecision.continueIterating();
  }

  /**
   * Counts consecutive steps without improvement in best score.
   *
   * @param session Current session state
   * @return Number of steps without improvement
   */
  private int countStepsWithoutImprovement(SessionState session) {
    if (!session.hasHistory()) {
      return 0;
    }

    double bestScore = session.bestScore();
    int stepsWithoutImprovement = 0;

    // Iterate from most recent to oldest
    List<EvalResult> history = session.history();
    for (int i = history.size() - 1; i >= 0; i--) {
      EvalResult result = history.get(i);
      if (result.score() >= bestScore) {
        // Found improvement, stop counting
        break;
      }
      stepsWithoutImprovement++;
    }

    return stepsWithoutImprovement;
  }

  /**
   * Calculates the initial best performance value from first evaluation.
   *
   * @param perfResults Performance results
   * @param previousBest Previous best value (null if first evaluation)
   * @return Best performance value (lower is better)
   */
  public Double calculateBestPerfValue(PerfResults perfResults, Double previousBest) {
    if (perfResults == null) {
      return previousBest;
    }

    if (previousBest == null) {
      return perfResults.value();
    }

    return Math.min(previousBest, perfResults.value());
  }
}
