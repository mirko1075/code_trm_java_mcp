package com.trm.mcp.protocol;

import java.util.*;
import org.springframework.stereotype.Component;

/**
 * Defines MCP tool schemas for all 16 TRM tools.
 *
 * <p>Tools are organized into 4 categories: - Core (6): start, submit, read, state, halt, end -
 * Enhancement (3): validate, suggest, review - Checkpoint (4): save, restore, list, reset -
 * Advanced (3): undo, lines, fix
 */
@Component
public class ToolSchemas {

  /**
   * Get all tool schemas as a list.
   *
   * @return List of tool schema maps
   */
  public List<Map<String, Object>> getAllTools() {
    return List.of(
        // Core tools (6)
        toolStart(),
        toolSubmit(),
        toolRead(),
        toolState(),
        toolHalt(),
        toolEnd(),
        // Enhancement tools (3)
        toolValidate(),
        toolSuggest(),
        toolReview(),
        // Checkpoint tools (4)
        toolSave(),
        toolRestore(),
        toolList(),
        toolReset(),
        // Advanced tools (3)
        toolUndo(),
        toolLines(),
        toolFix());
  }

  // ============ CORE TOOLS (6) ============

  private Map<String, Object> toolStart() {
    return Map.of(
        "name", "trm.start",
        "description", "Init session with eval commands & halt policy.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "repo", Map.of("type", "string", "description", "Repository path"),
                        "build",
                            Map.of(
                                "type",
                                "string",
                                "description",
                                "Build command (e.g. 'mvn clean compile')"),
                        "test",
                            Map.of(
                                "type", "string", "description", "Test command (e.g. 'mvn test')"),
                        "lint", Map.of("type", "string", "description", "Lint command (optional)"),
                        "bench",
                            Map.of(
                                "type",
                                "string",
                                "description",
                                "Performance benchmark command (optional)"),
                        "timeout",
                            Map.of(
                                "type",
                                "number",
                                "default",
                                120,
                                "description",
                                "Command timeout in seconds"),
                        "weights",
                            Map.of(
                                "type", "object",
                                "properties",
                                    Map.of(
                                        "build", Map.of("type", "number", "default", 0.3),
                                        "test", Map.of("type", "number", "default", 0.5),
                                        "lint", Map.of("type", "number", "default", 0.1),
                                        "perf", Map.of("type", "number", "default", 0.1)),
                                "description", "Evaluation signal weights"),
                        "halt",
                            Map.of(
                                "type",
                                "object",
                                "properties",
                                Map.of(
                                    "max", Map.of("type", "number", "default", 12),
                                    "threshold", Map.of("type", "number", "default", 0.95),
                                    "patience", Map.of("type", "number", "default", 3),
                                    "min", Map.of("type", "number", "default", 1)),
                                "required",
                                List.of("max", "threshold", "patience"),
                                "description",
                                "Halting policy")),
                "required", List.of("repo", "build", "test", "halt")));
  }

  private Map<String, Object> toolSubmit() {
    return Map.of(
        "name", "trm.submit",
        "description", "Apply changes & eval. Prefer diff/patch modes.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "candidate", Map.of("type", "object", "description", "Changes to apply"),
                        "reason", Map.of("type", "string", "description", "Reason for changes")),
                "required", List.of("sid", "candidate")));
  }

  private Map<String, Object> toolRead() {
    return Map.of(
        "name", "trm.read",
        "description", "Read file contents.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "paths",
                            Map.of(
                                "type", "array",
                                "items", Map.of("type", "string"),
                                "description", "File paths to read")),
                "required", List.of("sid", "paths")));
  }

  private Map<String, Object> toolState() {
    return Map.of(
        "name", "trm.state",
        "description", "Get session state.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties", Map.of("sid", Map.of("type", "string", "description", "Session ID")),
                "required", List.of("sid")));
  }

  private Map<String, Object> toolHalt() {
    return Map.of(
        "name", "trm.halt",
        "description", "Get halt decision.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties", Map.of("sid", Map.of("type", "string", "description", "Session ID")),
                "required", List.of("sid")));
  }

  private Map<String, Object> toolEnd() {
    return Map.of(
        "name", "trm.end",
        "description", "End session.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties", Map.of("sid", Map.of("type", "string", "description", "Session ID")),
                "required", List.of("sid")));
  }

  // ============ ENHANCEMENT TOOLS (3) ============

  private Map<String, Object> toolValidate() {
    return Map.of(
        "name", "trm.validate",
        "description", "Validate changes (dry-run).",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "candidate",
                            Map.of("type", "object", "description", "Changes to validate")),
                "required", List.of("sid", "candidate")));
  }

  private Map<String, Object> toolSuggest() {
    return Map.of(
        "name", "trm.suggest",
        "description", "Get AI suggestions.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "scope",
                            Map.of(
                                "type",
                                "string",
                                "description",
                                "Scope: all, build, test, lint, perf")),
                "required", List.of("sid")));
  }

  private Map<String, Object> toolReview() {
    return Map.of(
        "name", "trm.review",
        "description", "Detailed PR review from URL or diff.",
        "inputSchema",
            Map.of(
                "type",
                "object",
                "properties",
                Map.of(
                    "url", Map.of("type", "string", "description", "PR URL (optional)"),
                    "diff", Map.of("type", "string", "description", "Diff content (optional)"),
                    "files", Map.of("type", "array", "description", "Files to review (optional)"),
                    "focus",
                        Map.of(
                            "type",
                            "array",
                            "items",
                            Map.of("type", "string"),
                            "description",
                            "Focus areas"))));
  }

  // ============ CHECKPOINT TOOLS (4) ============

  private Map<String, Object> toolSave() {
    return Map.of(
        "name", "trm.save",
        "description", "Save checkpoint.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "desc", Map.of("type", "string", "description", "Checkpoint description")),
                "required", List.of("sid")));
  }

  private Map<String, Object> toolRestore() {
    return Map.of(
        "name", "trm.restore",
        "description", "Restore checkpoint.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "cid", Map.of("type", "string", "description", "Checkpoint ID")),
                "required", List.of("sid", "cid")));
  }

  private Map<String, Object> toolList() {
    return Map.of(
        "name", "trm.list",
        "description", "List checkpoints.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties", Map.of("sid", Map.of("type", "string", "description", "Session ID")),
                "required", List.of("sid")));
  }

  private Map<String, Object> toolReset() {
    return Map.of(
        "name", "trm.reset",
        "description", "Reset to baseline.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties", Map.of("sid", Map.of("type", "string", "description", "Session ID")),
                "required", List.of("sid")));
  }

  // ============ ADVANCED TOOLS (3) ============

  private Map<String, Object> toolUndo() {
    return Map.of(
        "name", "trm.undo",
        "description", "Undo last candidate.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties", Map.of("sid", Map.of("type", "string", "description", "Session ID")),
                "required", List.of("sid")));
  }

  private Map<String, Object> toolLines() {
    return Map.of(
        "name", "trm.lines",
        "description", "Read line range.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "file", Map.of("type", "string", "description", "File path"),
                        "start", Map.of("type", "number", "description", "Start line"),
                        "end", Map.of("type", "number", "description", "End line")),
                "required", List.of("sid", "file", "start", "end")));
  }

  private Map<String, Object> toolFix() {
    return Map.of(
        "name", "trm.fix",
        "description", "Generate fix candidates.",
        "inputSchema",
            Map.of(
                "type", "object",
                "properties",
                    Map.of(
                        "sid", Map.of("type", "string", "description", "Session ID"),
                        "errorText", Map.of("type", "string", "description", "Error message"),
                        "errorType",
                            Map.of(
                                "type",
                                "string",
                                "description",
                                "Error type: compilation, runtime, test")),
                "required", List.of("sid")));
  }
}
