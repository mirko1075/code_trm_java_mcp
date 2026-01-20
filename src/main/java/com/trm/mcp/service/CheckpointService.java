package com.trm.mcp.service;

import com.trm.mcp.model.Checkpoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Thread-safe service for managing session checkpoints.
 *
 * <p>Stores checkpoints in-memory per session. Each session can have multiple checkpoints for
 * save/restore functionality.
 */
@Service
public class CheckpointService {

  // Map: sessionId -> List<Checkpoint>
  private final ConcurrentHashMap<String, List<Checkpoint>> checkpoints = new ConcurrentHashMap<>();

  /**
   * Save a checkpoint for a session.
   *
   * @param sessionId Session ID
   * @param checkpoint Checkpoint to save
   */
  public void saveCheckpoint(String sessionId, Checkpoint checkpoint) {
    if (sessionId == null || checkpoint == null) {
      throw new IllegalArgumentException("sessionId and checkpoint cannot be null");
    }

    checkpoints.compute(
        sessionId,
        (key, existing) -> {
          if (existing == null) {
            existing = new ArrayList<>();
          }
          existing.add(checkpoint);
          return existing;
        });
  }

  /**
   * Get a specific checkpoint by ID.
   *
   * @param sessionId Session ID
   * @param checkpointId Checkpoint ID
   * @return Optional containing checkpoint if found
   */
  public Optional<Checkpoint> getCheckpoint(String sessionId, String checkpointId) {
    if (sessionId == null || checkpointId == null) {
      return Optional.empty();
    }

    List<Checkpoint> sessionCheckpoints = checkpoints.get(sessionId);
    if (sessionCheckpoints == null) {
      return Optional.empty();
    }

    return sessionCheckpoints.stream()
        .filter(cp -> cp.checkpointId().equals(checkpointId))
        .findFirst();
  }

  /**
   * List all checkpoints for a session.
   *
   * @param sessionId Session ID
   * @return List of checkpoints (empty if none exist)
   */
  public List<Checkpoint> listCheckpoints(String sessionId) {
    if (sessionId == null) {
      return List.of();
    }

    List<Checkpoint> sessionCheckpoints = checkpoints.get(sessionId);
    return sessionCheckpoints != null ? List.copyOf(sessionCheckpoints) : List.of();
  }

  /**
   * Delete a specific checkpoint.
   *
   * @param sessionId Session ID
   * @param checkpointId Checkpoint ID
   * @return true if checkpoint was deleted
   */
  public boolean deleteCheckpoint(String sessionId, String checkpointId) {
    if (sessionId == null || checkpointId == null) {
      return false;
    }

    List<Checkpoint> before = checkpoints.get(sessionId);
    if (before == null) {
      return false;
    }

    int sizeBefore = before.size();

    checkpoints.compute(
        sessionId,
        (key, existing) -> {
          if (existing == null) {
            return null;
          }
          existing.removeIf(cp -> cp.checkpointId().equals(checkpointId));
          return existing.isEmpty() ? null : existing;
        });

    List<Checkpoint> after = checkpoints.get(sessionId);
    int sizeAfter = after != null ? after.size() : 0;
    return sizeAfter < sizeBefore;
  }

  /**
   * Delete all checkpoints for a session.
   *
   * @param sessionId Session ID
   */
  public void deleteAllCheckpoints(String sessionId) {
    if (sessionId != null) {
      checkpoints.remove(sessionId);
    }
  }

  /**
   * Get checkpoint count for a session.
   *
   * @param sessionId Session ID
   * @return Number of checkpoints
   */
  public int getCheckpointCount(String sessionId) {
    if (sessionId == null) {
      return 0;
    }

    List<Checkpoint> sessionCheckpoints = checkpoints.get(sessionId);
    return sessionCheckpoints != null ? sessionCheckpoints.size() : 0;
  }

  /**
   * Get checkpoint summaries for a session.
   *
   * @param sessionId Session ID
   * @return List of checkpoint summary maps
   */
  public List<Map<String, Object>> getCheckpointSummaries(String sessionId) {
    return listCheckpoints(sessionId).stream()
        .map(Checkpoint::toSummary)
        .collect(Collectors.toList());
  }

  /** Clear all checkpoints. Primarily for testing. */
  public void clearAll() {
    checkpoints.clear();
  }
}
