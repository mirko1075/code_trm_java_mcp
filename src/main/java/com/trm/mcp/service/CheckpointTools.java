package com.trm.mcp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trm.mcp.model.Checkpoint;
import com.trm.mcp.model.SessionState;
import com.trm.mcp.util.CommandExecutor;
import com.trm.mcp.util.ParameterTranslator;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Checkpoint Tools - Session state management via checkpoints.
 *
 * <p>These tools provide checkpoint and restore functionality: - trm.save: Save current session
 * state as checkpoint (IMPLEMENTED) - trm.restore: Restore session from checkpoint (IMPLEMENTED) -
 * trm.list: List available checkpoints (IMPLEMENTED) - trm.reset: Reset repository to git baseline
 * (IMPLEMENTED)
 */
@Service
public class CheckpointTools {

  private final ObjectMapper objectMapper;
  private final SessionService sessionService;
  private final CheckpointService checkpointService;
  private final ParameterTranslator translator;
  private final CommandExecutor commandExecutor;

  public CheckpointTools(
      ObjectMapper objectMapper,
      SessionService sessionService,
      CheckpointService checkpointService,
      ParameterTranslator translator,
      CommandExecutor commandExecutor) {
    this.objectMapper = objectMapper;
    this.sessionService = sessionService;
    this.checkpointService = checkpointService;
    this.translator = translator;
    this.commandExecutor = commandExecutor;
  }

  /**
   * Tool: trm.save - Save current session state as checkpoint.
   *
   * <p>Saves complete session snapshot: - Complete session state - Evaluation history - Score
   * tracking - Configuration - Returns checkpoint ID
   *
   * @param params Tool parameters (sid, label)
   * @return JSON response with checkpoint ID
   */
  public String saveCheckpoint(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.save", params);

      String sessionId = (String) translated.get("sessionId");
      String label = (String) translated.getOrDefault("label", "Checkpoint");

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Create checkpoint
      Checkpoint checkpoint = Checkpoint.create(label, session);

      // Save checkpoint
      checkpointService.saveCheckpoint(sessionId, checkpoint);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("checkpointId", checkpoint.checkpointId());
      response.put("label", checkpoint.label());
      response.put("timestamp", checkpoint.timestamp());
      response.put("step", session.step());
      response.put("score", session.emaScore());
      response.put("message", "Checkpoint saved successfully");

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.save", e.getMessage());
    }
  }

  /**
   * Tool: trm.restore - Restore session from checkpoint.
   *
   * <p>Restores session to checkpoint state: - Replaces current session state with checkpoint state
   * - Preserves all evaluation history from checkpoint - Restores scores and step counter - Returns
   * restoration status
   *
   * @param params Tool parameters (sid, checkpointId)
   * @return JSON response with restoration status
   */
  public String restoreCheckpoint(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.restore", params);

      String sessionId = (String) translated.get("sessionId");
      String checkpointId = (String) translated.get("checkpointId");

      // Validate session exists
      sessionService
          .getSession(sessionId)
          .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Get checkpoint
      Checkpoint checkpoint =
          checkpointService
              .getCheckpoint(sessionId, checkpointId)
              .orElseThrow(
                  () -> new IllegalArgumentException("Checkpoint not found: " + checkpointId));

      // Restore session state from checkpoint
      SessionState restoredState = checkpoint.sessionState();
      sessionService.updateSession(restoredState);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("checkpointId", checkpointId);
      response.put("label", checkpoint.label());
      response.put("restoredStep", restoredState.step());
      response.put("restoredScore", restoredState.emaScore());
      response.put("message", "Session restored from checkpoint successfully");

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.restore", e.getMessage());
    }
  }

  /**
   * Tool: trm.list - List available checkpoints for session.
   *
   * <p>Lists all checkpoints: - Checkpoint IDs and labels - Creation timestamps - Associated scores
   * and steps - Total checkpoint count - Returns checkpoint list
   *
   * @param params Tool parameters (sid)
   * @return JSON response with checkpoint list
   */
  public String listCheckpoints(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.list", params);

      String sessionId = (String) translated.get("sessionId");

      // Validate session exists
      sessionService
          .getSession(sessionId)
          .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Get checkpoint summaries
      List<Map<String, Object>> checkpoints = checkpointService.getCheckpointSummaries(sessionId);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("count", checkpoints.size());
      response.put("checkpoints", checkpoints);
      response.put(
          "message",
          checkpoints.isEmpty()
              ? "No checkpoints found for this session"
              : checkpoints.size() + " checkpoint(s) found");

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.list", e.getMessage());
    }
  }

  /**
   * Tool: trm.reset - Reset repository to git baseline.
   *
   * <p>Resets working directory to clean git state: - Discards all uncommitted changes - Resets to
   * HEAD or specified commit - Resets session to step 0 - Returns reset status
   *
   * @param params Tool parameters (sid, commit)
   * @return JSON response with reset status
   */
  public String resetToBaseline(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.reset", params);

      String sessionId = (String) translated.get("sessionId");
      String commit = (String) translated.getOrDefault("commit", "HEAD");

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      Path repoPath = Paths.get(session.config().repoPath());

      // Execute git reset --hard
      String resetCommand = "git reset --hard " + commit;
      com.trm.mcp.model.CommandResult resetResult =
          commandExecutor.executeAsync(resetCommand, repoPath, 30).get();

      if (!resetResult.success()) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", "Git reset failed: " + resetResult.stderr());
        response.put("sessionId", sessionId);
        return objectMapper.writeValueAsString(response);
      }

      // Execute git clean -fd to remove untracked files
      String cleanCommand = "git clean -fd";
      com.trm.mcp.model.CommandResult cleanResult =
          commandExecutor.executeAsync(cleanCommand, repoPath, 30).get();

      // Reset session to initial state
      SessionState resetSession = SessionState.create(session.sessionId(), session.config());
      sessionService.updateSession(resetSession);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("commit", commit);
      response.put("message", "Repository reset to " + commit + " successfully");
      response.put("sessionReset", true);
      response.put("step", 0);
      response.put("gitOutput", resetResult.stdout().trim());
      if (cleanResult.success()) {
        response.put("cleanOutput", cleanResult.stdout().trim());
      }

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.reset", e.getMessage());
    }
  }

  private String errorResponse(String toolName, String message) {
    try {
      Map<String, Object> response = new HashMap<>();
      response.put("error", message);
      response.put("tool", toolName);
      return objectMapper.writeValueAsString(response);
    } catch (Exception e) {
      return "{\"error\": \"Failed to serialize error response\"}";
    }
  }
}
