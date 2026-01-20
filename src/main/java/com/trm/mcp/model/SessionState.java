package com.trm.mcp.model;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Immutable state of a complete TRM evaluation session.
 *
 * @param sessionId Unique identifier for the session
 * @param config Session configuration (repo, commands, weights, halting policy)
 * @param step Current iteration step number
 * @param emaScore Current exponential moving average score
 * @param bestScore Best score achieved so far
 * @param history List of all evaluation results (ordered chronologically)
 * @param lastSnapshot Snapshot of last candidate's file state (for undo)
 */
public record SessionState(
    String sessionId,
    SessionConfig config,
    int step,
    double emaScore,
    double bestScore,
    List<EvalResult> history,
    CandidateSnapshot lastSnapshot) {

  /**
   * Creates a new session with generated session ID and initial state.
   *
   * @param config Session configuration
   * @return New SessionState with step=0, no history, no snapshot
   */
  public static SessionState create(SessionConfig config) {
    String sessionId = UUID.randomUUID().toString();
    return new SessionState(sessionId, config, 0, 0.0, 0.0, List.of(), CandidateSnapshot.empty(0));
  }

  /**
   * Creates a new session with specified session ID.
   *
   * @param sessionId Custom session ID
   * @param config Session configuration
   * @return New SessionState with step=0, no history, no snapshot
   */
  public static SessionState create(String sessionId, SessionConfig config) {
    return new SessionState(sessionId, config, 0, 0.0, 0.0, List.of(), CandidateSnapshot.empty(0));
  }

  /** Compact constructor for validation and defensive copying. */
  public SessionState {
    if (sessionId == null || sessionId.isBlank()) {
      throw new IllegalArgumentException("sessionId cannot be null or blank");
    }
    if (config == null) {
      throw new IllegalArgumentException("config cannot be null");
    }
    if (step < 0) {
      throw new IllegalArgumentException("step cannot be negative");
    }
    if (emaScore < 0.0 || emaScore > 1.0) {
      throw new IllegalArgumentException("emaScore must be between 0.0 and 1.0");
    }
    if (bestScore < 0.0 || bestScore > 1.0) {
      throw new IllegalArgumentException("bestScore must be between 0.0 and 1.0");
    }
    if (history == null) {
      throw new IllegalArgumentException("history cannot be null");
    }
    if (lastSnapshot == null) {
      throw new IllegalArgumentException("lastSnapshot cannot be null");
    }

    // Defensive copy of mutable list
    history = List.copyOf(history);
  }

  /**
   * Creates a new SessionState with updated step and evaluation result added to history.
   *
   * @param evalResult The new evaluation result to add
   * @return New SessionState with incremented step and updated history
   */
  public SessionState withEvaluation(EvalResult evalResult) {
    List<EvalResult> updatedHistory = new java.util.ArrayList<>(history);
    updatedHistory.add(evalResult);

    return new SessionState(
        sessionId,
        config,
        step + 1,
        evalResult.emaScore(),
        Math.max(bestScore, evalResult.score()),
        updatedHistory,
        lastSnapshot);
  }

  /**
   * Creates a new SessionState with updated snapshot.
   *
   * @param snapshot The new candidate snapshot
   * @return New SessionState with updated lastSnapshot
   */
  public SessionState withSnapshot(CandidateSnapshot snapshot) {
    return new SessionState(sessionId, config, step, emaScore, bestScore, history, snapshot);
  }

  /**
   * Creates a new SessionState with updated best score.
   *
   * @param newBestScore The new best score
   * @return New SessionState with updated bestScore
   */
  public SessionState withBestScore(double newBestScore) {
    if (newBestScore < 0.0 || newBestScore > 1.0) {
      throw new IllegalArgumentException("bestScore must be between 0.0 and 1.0");
    }
    return new SessionState(sessionId, config, step, emaScore, newBestScore, history, lastSnapshot);
  }

  /**
   * Gets the most recent evaluation result.
   *
   * @return Optional containing the last evaluation result, or empty if no history
   */
  public Optional<EvalResult> lastEvaluation() {
    if (history.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(history.get(history.size() - 1));
  }

  /**
   * Checks if this session has any evaluation history.
   *
   * @return true if history is not empty
   */
  public boolean hasHistory() {
    return !history.isEmpty();
  }

  /**
   * Checks if the session should halt based on the last evaluation.
   *
   * @return true if last evaluation indicates halting
   */
  public boolean shouldHalt() {
    return lastEvaluation().map(EvalResult::shouldHalt).orElse(false);
  }

  /**
   * Gets the number of evaluations performed.
   *
   * @return Size of history list
   */
  public int evaluationCount() {
    return history.size();
  }
}
