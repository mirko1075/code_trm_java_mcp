package com.trm.mcp.util;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Utility for translating short MCP tool parameter names to long names.
 *
 * <p>MCP tools use short parameter names for token efficiency, but internal code uses descriptive
 * names for clarity.
 *
 * <p>Example mappings: - sid → sessionId - repo → repoPath - build → buildCmd
 */
@Component
public class ParameterTranslator {

  private static final Logger log = LoggerFactory.getLogger(ParameterTranslator.class);

  // Global parameter mappings (used across multiple tools)
  private static final Map<String, String> GLOBAL_MAPPINGS =
      Map.of(
          "sid", "sessionId",
          "repo", "repoPath",
          "build", "buildCmd",
          "test", "testCmd",
          "lint", "lintCmd",
          "bench", "perfCmd",
          "perf", "perfCmd",
          "msg", "message",
          "path", "filePath",
          "timeout", "timeoutSec");

  /**
   * Translates parameter map from short names to long names.
   *
   * @param toolName Name of the MCP tool (for context-specific mappings)
   * @param params Parameters map with short names
   * @return New map with translated parameter names
   */
  @SuppressWarnings("unchecked")
  public Map<String, Object> translate(String toolName, Map<String, Object> params) {
    if (params == null || params.isEmpty()) {
      return Map.of();
    }

    Map<String, Object> translated = new HashMap<>();

    for (Map.Entry<String, Object> entry : params.entrySet()) {
      String shortName = entry.getKey();
      Object value = entry.getValue();

      // Check for nested maps (like halt, weights configs)
      if (value instanceof Map) {
        value = translateNestedConfig(shortName, (Map<String, Object>) value);
      }

      // Translate parameter name
      String longName = GLOBAL_MAPPINGS.getOrDefault(shortName, shortName);
      translated.put(longName, value);

      if (!shortName.equals(longName)) {
        log.debug("Translated parameter: {} -> {}", shortName, longName);
      }
    }

    return translated;
  }

  /**
   * Translates nested configuration maps (halt, weights).
   *
   * @param configName Name of the configuration (e.g., "halt", "weights")
   * @param config Configuration map
   * @return Translated configuration map
   */
  private Map<String, Object> translateNestedConfig(String configName, Map<String, Object> config) {
    Map<String, Object> translated = new HashMap<>();

    for (Map.Entry<String, Object> entry : config.entrySet()) {
      String shortKey = entry.getKey();
      Object value = entry.getValue();

      String longKey = translateConfigKey(configName, shortKey);
      translated.put(longKey, value);

      if (!shortKey.equals(longKey)) {
        log.debug(
            "Translated config key: {}.{} -> {}.{}", configName, shortKey, configName, longKey);
      }
    }

    return translated;
  }

  /**
   * Translates configuration-specific keys.
   *
   * @param configName Name of the configuration
   * @param shortKey Short key name
   * @return Long key name
   */
  private String translateConfigKey(String configName, String shortKey) {
    switch (configName) {
      case "halt":
        return translateHaltKey(shortKey);
      case "weights":
        return translateWeightsKey(shortKey);
      default:
        return shortKey;
    }
  }

  /** Translates halt configuration keys. */
  private String translateHaltKey(String shortKey) {
    return switch (shortKey) {
      case "max" -> "maxSteps";
      case "threshold" -> "passThreshold";
      case "patience" -> "patienceNoImprove";
      case "min" -> "minSteps";
      default -> shortKey;
    };
  }

  /** Translates weights configuration keys. */
  private String translateWeightsKey(String shortKey) {
    return switch (shortKey) {
      case "dataQual" -> "build"; // Adapted: dataQuality → build for Java
      case "perf" -> "perf";
      default -> shortKey; // build, test, lint stay the same
    };
  }

  /**
   * Gets the long name for a short parameter name.
   *
   * @param shortName Short parameter name
   * @return Long parameter name or original if not mapped
   */
  public String getLongName(String shortName) {
    return GLOBAL_MAPPINGS.getOrDefault(shortName, shortName);
  }

  /**
   * Gets the short name for a long parameter name (reverse lookup).
   *
   * @param longName Long parameter name
   * @return Short parameter name or original if not mapped
   */
  public String getShortName(String longName) {
    return GLOBAL_MAPPINGS.entrySet().stream()
        .filter(e -> e.getValue().equals(longName))
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(longName);
  }

  /**
   * Checks if a parameter name is a short name.
   *
   * @param name Parameter name
   * @return true if name is in the short names map
   */
  public boolean isShortName(String name) {
    return GLOBAL_MAPPINGS.containsKey(name);
  }

  /**
   * Checks if a parameter name is a long name.
   *
   * @param name Parameter name
   * @return true if name is in the long names values
   */
  public boolean isLongName(String name) {
    return GLOBAL_MAPPINGS.containsValue(name);
  }
}
