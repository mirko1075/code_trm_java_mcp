package com.trm.mcp.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trm.mcp.protocol.*;
import com.trm.mcp.service.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * MCP STDIO Server implementing JSON-RPC 2.0 protocol over standard input/output.
 *
 * <p>Reads MCP requests from STDIN, routes to appropriate tool service, and writes responses to
 * STDOUT.
 */
@Component
public class McpStdioServer implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(McpStdioServer.class);

  private final ObjectMapper objectMapper;
  private final ToolSchemas toolSchemas;
  private final ToolService toolService;
  private final EnhancementTools enhancementTools;
  private final CheckpointTools checkpointTools;
  private final AdvancedTools advancedTools;

  private boolean initialized = false;
  private static final String SERVER_NAME = "code-trm-java-mcp";
  private static final String SERVER_VERSION = "0.1.0";

  public McpStdioServer(
      ObjectMapper objectMapper,
      ToolSchemas toolSchemas,
      ToolService toolService,
      EnhancementTools enhancementTools,
      CheckpointTools checkpointTools,
      AdvancedTools advancedTools) {
    this.objectMapper = objectMapper;
    this.toolSchemas = toolSchemas;
    this.toolService = toolService;
    this.enhancementTools = enhancementTools;
    this.checkpointTools = checkpointTools;
    this.advancedTools = advancedTools;
  }

  @Override
  public void run(String... args) throws Exception {
    log.info("Starting MCP STDIO Server: {} v{}", SERVER_NAME, SERVER_VERSION);

    try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.trim().isEmpty()) {
          continue;
        }

        try {
          // Parse request
          McpRequest request = objectMapper.readValue(line, McpRequest.class);
          log.debug("Received request: {} (id: {})", request.method(), request.id());

          // Handle request
          McpResponse response = handleRequest(request);

          // Write response (skip if notification)
          if (!request.isNotification() && response != null) {
            String responseJson = objectMapper.writeValueAsString(response);
            System.out.println(responseJson);
            System.out.flush();
          }

        } catch (Exception e) {
          log.error("Error processing request", e);
          McpResponse errorResponse =
              McpResponse.error(
                  null, McpError.PARSE_ERROR, "Failed to parse request: " + e.getMessage());
          System.out.println(objectMapper.writeValueAsString(errorResponse));
          System.out.flush();
        }
      }
    } catch (Exception e) {
      log.error("Fatal error in STDIO server", e);
      System.exit(1);
    }

    log.info("MCP STDIO Server shutting down");
  }

  /** Handle an MCP request and return appropriate response */
  private McpResponse handleRequest(McpRequest request) {
    try {
      String method = request.method();
      Map<String, Object> params = request.params() != null ? request.params() : Map.of();

      // Handle MCP protocol methods
      return switch (method) {
        case "initialize" -> handleInitialize(request.id(), params);
        case "tools/list" -> handleToolsList(request.id());
        case "tools/call" -> handleToolsCall(request.id(), params);
        case "notifications/initialized" -> null; // Notification, no response
        default -> McpResponse.error(
            request.id(), McpError.METHOD_NOT_FOUND, "Unknown method: " + method);
      };

    } catch (Exception e) {
      log.error("Error handling request", e);
      return McpResponse.error(
          request.id(), McpError.INTERNAL_ERROR, "Internal error: " + e.getMessage());
    }
  }

  /** Handle initialize request */
  private McpResponse handleInitialize(Object requestId, Map<String, Object> params) {
    log.info("Initializing MCP server");
    initialized = true;

    Map<String, Object> result = new HashMap<>();
    result.put("protocolVersion", "2024-11-05");
    result.put(
        "serverInfo",
        Map.of(
            "name", SERVER_NAME,
            "version", SERVER_VERSION));
    result.put("capabilities", Map.of("tools", Map.of()));

    return McpResponse.success(requestId, result);
  }

  /** Handle tools/list request */
  private McpResponse handleToolsList(Object requestId) {
    if (!initialized) {
      return McpResponse.error(requestId, McpError.INVALID_REQUEST, "Server not initialized");
    }

    List<Map<String, Object>> tools = toolSchemas.getAllTools();
    Map<String, Object> result = Map.of("tools", tools);

    log.debug("Returning {} tools", tools.size());
    return McpResponse.success(requestId, result);
  }

  /** Handle tools/call request */
  private McpResponse handleToolsCall(Object requestId, Map<String, Object> params) {
    if (!initialized) {
      return McpResponse.error(requestId, McpError.INVALID_REQUEST, "Server not initialized");
    }

    String toolName = (String) params.get("name");
    @SuppressWarnings("unchecked")
    Map<String, Object> arguments =
        (Map<String, Object>) params.getOrDefault("arguments", Map.of());

    if (toolName == null) {
      return McpResponse.error(requestId, McpError.INVALID_PARAMS, "Missing 'name' parameter");
    }

    log.debug("Calling tool: {} with arguments: {}", toolName, arguments);

    try {
      String resultJson = routeToolCall(toolName, arguments);

      Map<String, Object> result =
          Map.of("content", List.of(Map.of("type", "text", "text", resultJson)), "isError", false);

      return McpResponse.success(requestId, result);

    } catch (Exception e) {
      log.error("Tool call failed: {}", toolName, e);
      return McpResponse.error(
          requestId, McpError.INTERNAL_ERROR, "Tool execution failed: " + e.getMessage());
    }
  }

  /** Route tool call to appropriate service */
  private String routeToolCall(String toolName, Map<String, Object> arguments) throws Exception {
    return switch (toolName) {
        // Core tools (6)
      case "trm.start" -> toolService.startSession(arguments);
      case "trm.submit" -> toolService.submitCandidate(arguments);
      case "trm.read" -> toolService.readFile(arguments);
      case "trm.state" -> toolService.getState(arguments);
      case "trm.halt" -> toolService.haltIteration(arguments);
      case "trm.end" -> toolService.endSession(arguments);

        // Enhancement tools (3)
      case "trm.validate" -> enhancementTools.validateCandidate(arguments);
      case "trm.suggest" -> enhancementTools.generateSuggestions(arguments);
      case "trm.review" -> enhancementTools.reviewCode(arguments);

        // Checkpoint tools (4)
      case "trm.save" -> checkpointTools.saveCheckpoint(arguments);
      case "trm.restore" -> checkpointTools.restoreCheckpoint(arguments);
      case "trm.list" -> checkpointTools.listCheckpoints(arguments);
      case "trm.reset" -> checkpointTools.resetToBaseline(arguments);

        // Advanced tools (3)
      case "trm.undo" -> advancedTools.undoLastCandidate(arguments);
      case "trm.lines" -> advancedTools.readFileLines(arguments);
      case "trm.fix" -> advancedTools.generateErrorFix(arguments);

      default -> throw new IllegalArgumentException("Unknown tool: " + toolName);
    };
  }
}
