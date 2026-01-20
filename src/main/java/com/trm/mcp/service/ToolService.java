package com.trm.mcp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trm.mcp.model.*;
import com.trm.mcp.util.ParameterTranslator;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service implementing the 6 core TRM MCP tool operations.
 *
 * <p>Tools: 1. start - Start a new session 2. submit - Submit candidate changes 3. read - Read file
 * from repository 4. state - Get current session state 5. halt - Force halt iteration 6. end - End
 * session
 */
@Service
public class ToolService {

  private static final Logger log = LoggerFactory.getLogger(ToolService.class);

  private final SessionService sessionService;
  private final EvaluationService evaluationService;
  private final FileOperationService fileService;
  private final ParameterTranslator translator;
  private final ObjectMapper objectMapper;

  public ToolService(
      SessionService sessionService,
      EvaluationService evaluationService,
      FileOperationService fileService,
      ParameterTranslator translator) {
    this.sessionService = sessionService;
    this.evaluationService = evaluationService;
    this.fileService = fileService;
    this.translator = translator;
    this.objectMapper = new ObjectMapper();
  }

  /**
   * Tool 1: Start a new TRM session.
   *
   * @param params Parameters: repo, build, test, lint?, bench?, halt?, weights?, timeout?,
   *     emaAlpha?
   * @return JSON response with sessionId and config
   */
  public String startSession(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.start", params);

      // Extract required parameters
      String repoPath = (String) translated.get("repoPath");
      String buildCmd = (String) translated.get("buildCmd");
      String testCmd = (String) translated.get("testCmd");

      if (repoPath == null || buildCmd == null || testCmd == null) {
        return errorResponse("Missing required parameters: repo, build, test");
      }

      // Extract optional parameters
      String lintCmd = (String) translated.get("lintCmd");
      String perfCmd = (String) translated.get("perfCmd");

      // Extract or use default configs
      WeightsConfig weights = extractWeightsConfig(translated);
      HaltConfig halt = extractHaltConfig(translated);

      int timeoutSec = extractInt(translated, "timeoutSec", 120);
      double emaAlpha = extractDouble(translated, "emaAlpha", 0.9);

      // Create session config
      SessionConfig config =
          new SessionConfig(
              repoPath, buildCmd, testCmd, lintCmd, perfCmd, weights, halt, timeoutSec, emaAlpha);

      // Create session
      SessionState session = sessionService.createSession(config);

      log.info("Started session: {}", session.sessionId());

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", session.sessionId());
      response.put("message", "Session started successfully");
      response.put("config", buildConfigMap(config));

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      log.error("Failed to start session", e);
      return errorResponse("Failed to start session: " + e.getMessage());
    }
  }

  /**
   * Tool 2: Submit candidate changes and run evaluation.
   *
   * @param params Parameters: sid, changes (list of {path, content}), msg?
   * @return JSON response with evaluation results
   */
  public String submitCandidate(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.submit", params);

      String sessionId = (String) translated.get("sessionId");
      if (sessionId == null) {
        return errorResponse("Missing required parameter: sid");
      }

      // Get session
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Apply file changes (if provided)
      @SuppressWarnings("unchecked")
      List<Map<String, Object>> changes = (List<Map<String, Object>>) translated.get("changes");
      if (changes != null && !changes.isEmpty()) {
        applyFileChanges(session, changes);
      }

      // Run evaluation
      CompletableFuture<EvalResult> evalFuture = evaluationService.runEvaluationAsync(session);
      EvalResult evalResult = evalFuture.get();

      // Update session with evaluation result
      SessionState updatedSession = session.withEvaluation(evalResult);
      sessionService.updateSession(updatedSession);

      log.info("Submitted candidate for session {} at step {}", sessionId, evalResult.step());

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("step", evalResult.step());
      response.put("score", evalResult.score());
      response.put("emaScore", evalResult.emaScore());
      response.put("feedback", evalResult.feedback());
      response.put("shouldHalt", evalResult.shouldHalt());
      response.put("haltReasons", evalResult.haltReasons());

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      log.error("Failed to submit candidate", e);
      return errorResponse("Failed to submit candidate: " + e.getMessage());
    }
  }

  /**
   * Tool 3: Read file from repository.
   *
   * @param params Parameters: sid, path
   * @return JSON response with file content
   */
  public String readFile(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.read", params);

      String sessionId = (String) translated.get("sessionId");
      String filePath = (String) translated.get("filePath");

      if (sessionId == null || filePath == null) {
        return errorResponse("Missing required parameters: sid, path");
      }

      // Get session
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Read file
      String fullPath = Paths.get(session.config().repoPath(), filePath).toString();
      String content = fileService.readFile(Paths.get(fullPath));

      log.debug("Read file {} for session {}", filePath, sessionId);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("path", filePath);
      response.put("content", content);

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      log.error("Failed to read file", e);
      return errorResponse("Failed to read file: " + e.getMessage());
    }
  }

  /**
   * Tool 4: Get current session state.
   *
   * @param params Parameters: sid
   * @return JSON response with full session state
   */
  public String getState(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.state", params);

      String sessionId = (String) translated.get("sessionId");
      if (sessionId == null) {
        return errorResponse("Missing required parameter: sid");
      }

      // Get session
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      log.debug("Retrieved state for session {}", sessionId);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", session.sessionId());
      response.put("step", session.step());
      response.put("emaScore", session.emaScore());
      response.put("bestScore", session.bestScore());
      response.put("evaluationCount", session.evaluationCount());
      response.put("config", buildConfigMap(session.config()));

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      log.error("Failed to get state", e);
      return errorResponse("Failed to get state: " + e.getMessage());
    }
  }

  /**
   * Tool 5: Force halt iteration.
   *
   * @param params Parameters: sid, reason?
   * @return JSON response confirming halt
   */
  public String haltIteration(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.halt", params);

      String sessionId = (String) translated.get("sessionId");
      if (sessionId == null) {
        return errorResponse("Missing required parameter: sid");
      }

      String reason = (String) translated.getOrDefault("reason", "Manual halt requested");

      // Get session
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      log.info("Halted iteration for session {}: {}", sessionId, reason);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("halted", true);
      response.put("reason", reason);
      response.put("finalStep", session.step());
      response.put("finalScore", session.emaScore());

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      log.error("Failed to halt iteration", e);
      return errorResponse("Failed to halt iteration: " + e.getMessage());
    }
  }

  /**
   * Tool 6: End session and cleanup.
   *
   * @param params Parameters: sid
   * @return JSON response confirming end
   */
  public String endSession(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.end", params);

      String sessionId = (String) translated.get("sessionId");
      if (sessionId == null) {
        return errorResponse("Missing required parameter: sid");
      }

      // Get session before deleting
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      int totalSteps = session.step();
      double finalScore = session.emaScore();

      // Delete session
      sessionService.deleteSession(sessionId);

      log.info("Ended session {}", sessionId);

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("ended", true);
      response.put("totalSteps", totalSteps);
      response.put("finalScore", finalScore);

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      log.error("Failed to end session", e);
      return errorResponse("Failed to end session: " + e.getMessage());
    }
  }

  // Helper methods

  private String errorResponse(String message) {
    try {
      Map<String, String> error = Map.of("error", message);
      return objectMapper.writeValueAsString(error);
    } catch (Exception e) {
      return "{\"error\": \"" + message.replace("\"", "\\\"") + "\"}";
    }
  }

  private WeightsConfig extractWeightsConfig(Map<String, Object> params) {
    @SuppressWarnings("unchecked")
    Map<String, Object> weightsMap = (Map<String, Object>) params.get("weights");
    if (weightsMap == null) {
      return WeightsConfig.defaults();
    }

    double build = extractDouble(weightsMap, "build", 0.3);
    double test = extractDouble(weightsMap, "test", 0.4);
    double lint = extractDouble(weightsMap, "lint", 0.1);
    double perf = extractDouble(weightsMap, "perf", 0.2);

    return new WeightsConfig(build, test, lint, perf);
  }

  private HaltConfig extractHaltConfig(Map<String, Object> params) {
    @SuppressWarnings("unchecked")
    Map<String, Object> haltMap = (Map<String, Object>) params.get("halt");
    if (haltMap == null) {
      return HaltConfig.defaults();
    }

    int maxSteps = extractInt(haltMap, "maxSteps", 12);
    double passThreshold = extractDouble(haltMap, "passThreshold", 0.95);
    int patienceNoImprove = extractInt(haltMap, "patienceNoImprove", 3);
    int minSteps = extractInt(haltMap, "minSteps", 2);

    return new HaltConfig(maxSteps, passThreshold, patienceNoImprove, minSteps);
  }

  private int extractInt(Map<String, Object> map, String key, int defaultValue) {
    Object value = map.get(key);
    if (value == null) {
      return defaultValue;
    }
    if (value instanceof Number) {
      return ((Number) value).intValue();
    }
    return Integer.parseInt(value.toString());
  }

  private double extractDouble(Map<String, Object> map, String key, double defaultValue) {
    Object value = map.get(key);
    if (value == null) {
      return defaultValue;
    }
    if (value instanceof Number) {
      return ((Number) value).doubleValue();
    }
    return Double.parseDouble(value.toString());
  }

  private Map<String, Object> buildConfigMap(SessionConfig config) {
    Map<String, Object> configMap = new HashMap<>();
    configMap.put("repoPath", config.repoPath());
    configMap.put("buildCmd", config.buildCmd());
    configMap.put("testCmd", config.testCmd());
    if (config.hasLintCmd()) {
      configMap.put("lintCmd", config.lintCmd());
    }
    if (config.hasPerfCmd()) {
      configMap.put("perfCmd", config.perfCmd());
    }
    configMap.put("timeoutSec", config.timeoutSec());
    configMap.put("emaAlpha", config.emaAlpha());
    return configMap;
  }

  private void applyFileChanges(SessionState session, List<Map<String, Object>> changes)
      throws Exception {
    for (Map<String, Object> change : changes) {
      String path = (String) change.get("path");
      String content = (String) change.get("content");

      if (path == null) {
        throw new IllegalArgumentException("File change missing 'path' field");
      }

      String fullPath = Paths.get(session.config().repoPath(), path).toString();

      if (content == null) {
        // Deletion
        fileService.deleteFile(Paths.get(fullPath));
        log.debug("Deleted file: {}", path);
      } else {
        // Write/update
        fileService.writeFile(Paths.get(fullPath), content);
        log.debug("Wrote file: {}", path);
      }
    }
  }
}
