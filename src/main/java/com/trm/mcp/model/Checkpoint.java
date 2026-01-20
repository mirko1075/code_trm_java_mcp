package com.trm.mcp.model;

/**
 * Complete checkpoint of session state for save/restore functionality.
 *
 * @param checkpointId Unique identifier for this checkpoint
 * @param label Optional user-provided label/description
 * @param sessionState Complete session state at checkpoint time
 * @param timestamp When checkpoint was created (milliseconds since epoch)
 */
public record Checkpoint(
    String checkpointId, String label, SessionState sessionState, long timestamp) {

  /**
   * Create a new checkpoint with generated ID.
   *
   * @param label User label for checkpoint
   * @param sessionState Session state to checkpoint
   * @return New Checkpoint instance
   */
  public static Checkpoint create(String label, SessionState sessionState) {
    String checkpointId = java.util.UUID.randomUUID().toString();
    return new Checkpoint(checkpointId, label, sessionState, System.currentTimeMillis());
  }

  /**
   * Get summary information about this checkpoint.
   *
   * @return Map with checkpoint summary details
   */
  public java.util.Map<String, Object> toSummary() {
    java.util.Map<String, Object> summary = new java.util.HashMap<>();
    summary.put("checkpointId", checkpointId);
    summary.put("label", label);
    summary.put("step", sessionState.step());
    summary.put("score", sessionState.emaScore());
    summary.put("bestScore", sessionState.bestScore());
    summary.put("timestamp", timestamp);
    summary.put("date", java.time.Instant.ofEpochMilli(timestamp).toString());
    return summary;
  }
}
