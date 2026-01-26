package com.trm.mcp.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * MCP JSON-RPC 2.0 Response message.
 *
 * @param jsonrpc Protocol version (always "2.0")
 * @param id Request ID being responded to
 * @param result Success result (null if error)
 * @param error Error details (null if success)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpResponse(String jsonrpc, Object id, Object result, McpError error) {

  /** Create a success response */
  public static McpResponse success(Object id, Object result) {
    return new McpResponse("2.0", id, result, null);
  }

  /** Create an error response */
  public static McpResponse error(Object id, int code, String message) {
    return new McpResponse("2.0", id, null, new McpError(code, message, null));
  }

  /** Create an error response with data */
  public static McpResponse error(Object id, int code, String message, Object data) {
    return new McpResponse("2.0", id, null, new McpError(code, message, data));
  }
}
