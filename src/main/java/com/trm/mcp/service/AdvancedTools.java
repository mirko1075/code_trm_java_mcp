package com.trm.mcp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trm.mcp.model.SessionState;
import com.trm.mcp.util.ParameterTranslator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Advanced Tools - Specialized MCP operations for code manipulation.
 *
 * <p>These tools provide advanced code manipulation features: - trm.undo: Revert last candidate
 * submission (Placeholder) - trm.lines: Read specific line ranges from files (IMPLEMENTED) -
 * trm.fix: Generate automated fixes for errors (Placeholder)
 */
@Service
public class AdvancedTools {

  private final ObjectMapper objectMapper;
  private final SessionService sessionService;
  private final ParameterTranslator translator;

  public AdvancedTools(
      ObjectMapper objectMapper, SessionService sessionService, ParameterTranslator translator) {
    this.objectMapper = objectMapper;
    this.sessionService = sessionService;
    this.translator = translator;
  }

  /**
   * Tool: trm.undo - Revert last candidate submission.
   *
   * <p>Undoes the most recent candidate: - Reverts file changes from last submit - Restores
   * previous file state from snapshot - Decrements step counter - Removes last evaluation from
   * history
   *
   * @param params Tool parameters (sid)
   * @return JSON response with undo status
   */
  public String undoLastCandidate(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.undo", params);
      String sessionId = (String) translated.get("sessionId");

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Check if there's anything to undo
      if (session.step() == 0) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", "Nothing to undo - session is at step 0");
        response.put("sessionId", sessionId);
        response.put("step", 0);
        return objectMapper.writeValueAsString(response);
      }

      // Check if snapshot exists
      if (session.lastSnapshot() == null || !session.lastSnapshot().hasFiles()) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", "No snapshot available for undo");
        response.put("sessionId", sessionId);
        response.put("step", session.step());
        return objectMapper.writeValueAsString(response);
      }

      Path repoPath = Paths.get(session.config().repoPath());

      // Restore files from snapshot
      List<String> restoredFiles = new ArrayList<>();
      for (Map.Entry<String, String> entry : session.lastSnapshot().fileContents().entrySet()) {
        String filePath = entry.getKey();
        String content = entry.getValue();

        try {
          Path targetFile = repoPath.resolve(filePath);
          Files.writeString(targetFile, content);
          restoredFiles.add(filePath);
        } catch (Exception e) {
          // Log error but continue with other files
          System.err.println("Failed to restore " + filePath + ": " + e.getMessage());
        }
      }

      // Update session state
      int newStep = session.step() - 1;
      List<com.trm.mcp.model.EvalResult> newHistory = new ArrayList<>(session.history());
      if (!newHistory.isEmpty()) {
        newHistory.remove(newHistory.size() - 1);
      }

      // Recalculate best score and EMA from history
      double newBestScore = 0.0;
      double newEmaScore = 0.0;
      if (!newHistory.isEmpty()) {
        newBestScore =
            newHistory.stream().mapToDouble(com.trm.mcp.model.EvalResult::score).max().orElse(0.0);
        newEmaScore = newHistory.get(newHistory.size() - 1).emaScore();
      }

      SessionState updatedSession =
          new SessionState(
              session.sessionId(),
              session.config(),
              newStep,
              newEmaScore,
              newBestScore,
              newHistory,
              com.trm.mcp.model.CandidateSnapshot.empty(newStep));

      sessionService.updateSession(updatedSession);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("message", "Successfully undid last candidate submission");
      response.put("previousStep", session.step());
      response.put("currentStep", newStep);
      response.put("filesRestored", restoredFiles.size());
      response.put("restoredFiles", restoredFiles);
      response.put("currentScore", newEmaScore);

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.undo", e.getMessage());
    }
  }

  /**
   * Tool: trm.lines - Read specific line ranges from files.
   *
   * <p>Reads file content by line ranges: - Supports multiple ranges (e.g., "1-10,25-30") -
   * Efficient for large files - Includes line numbers - Returns line content
   *
   * @param params Tool parameters (sid, path, lines)
   * @return JSON response with line content
   */
  public String readFileLines(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.lines", params);

      String sessionId = (String) translated.get("sessionId");
      String filePath = (String) translated.get("path");
      String linesSpec = (String) translated.get("lines");

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      Path repoPath = Paths.get(session.config().repoPath());
      Path targetFile = repoPath.resolve(filePath);

      // Read file
      if (!Files.exists(targetFile)) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", "File not found: " + filePath);
        response.put("path", filePath);
        return objectMapper.writeValueAsString(response);
      }

      List<String> allLines = Files.readAllLines(targetFile);

      // Parse line ranges (e.g., "1-10,25-30,50")
      List<LineRange> ranges = parseLineRanges(linesSpec);

      // Extract requested lines
      List<Map<String, Object>> lineResults = new ArrayList<>();
      for (LineRange range : ranges) {
        for (int lineNum = range.start; lineNum <= range.end; lineNum++) {
          if (lineNum >= 1 && lineNum <= allLines.size()) {
            Map<String, Object> lineEntry = new HashMap<>();
            lineEntry.put("line", lineNum);
            lineEntry.put("content", allLines.get(lineNum - 1)); // Convert to 0-indexed
            lineResults.add(lineEntry);
          }
        }
      }

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("path", filePath);
      response.put("totalLines", allLines.size());
      response.put("requestedLines", linesSpec);
      response.put("returnedLines", lineResults.size());
      response.put("lines", lineResults);

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.lines", e.getMessage());
    }
  }

  /**
   * Parse line range specification.
   *
   * <p>Supports formats: - "5" - single line - "1-10" - range - "1-10,25-30,50" - multiple ranges
   *
   * @param spec Line range specification
   * @return List of parsed line ranges
   */
  private List<LineRange> parseLineRanges(String spec) {
    List<LineRange> ranges = new ArrayList<>();

    if (spec == null || spec.trim().isEmpty()) {
      return ranges;
    }

    String[] parts = spec.split(",");
    for (String part : parts) {
      part = part.trim();
      if (part.contains("-")) {
        String[] rangeParts = part.split("-");
        int start = Integer.parseInt(rangeParts[0].trim());
        int end = Integer.parseInt(rangeParts[1].trim());
        ranges.add(new LineRange(start, end));
      } else {
        int lineNum = Integer.parseInt(part);
        ranges.add(new LineRange(lineNum, lineNum));
      }
    }

    return ranges;
  }

  /** Simple record for line range. */
  private record LineRange(int start, int end) {}

  /**
   * Tool: trm.fix - Generate automated fix for error.
   *
   * <p>Would generate fix candidates for errors: - Analyze error type and context - Generate
   * multiple fix options - Rank by confidence - Return fix suggestions with diffs
   *
   * @param params Tool parameters (sid, errorId or errorText)
   * @return JSON response indicating not implemented
   */
  public String generateErrorFix(Map<String, Object> params) {
    try {
      Map<String, Object> response = new HashMap<>();
      response.put("error", "Not implemented yet");
      response.put("tool", "trm.fix");
      response.put(
          "description",
          "Generate fix - would analyze error and provide automated fix suggestions");
      return objectMapper.writeValueAsString(response);
    } catch (Exception e) {
      return errorResponse("trm.fix", e.getMessage());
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
