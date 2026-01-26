package com.trm.mcp.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * MCP JSON-RPC 2.0 Error object.
 *
 * @param code Error code (standard JSON-RPC codes or custom)
 * @param message Error message
 * @param data Additional error data (optional)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpError(int code, String message, Object data) {

  // Standard JSON-RPC 2.0 error codes
  public static final int PARSE_ERROR = -32700;
  public static final int INVALID_REQUEST = -32600;
  public static final int METHOD_NOT_FOUND = -32601;
  public static final int INVALID_PARAMS = -32602;
  public static final int INTERNAL_ERROR = -32603;

  // MCP-specific error codes (custom range)
  public static final int SESSION_NOT_FOUND = -32000;
  public static final int EVALUATION_FAILED = -32001;
  public static final int FILE_NOT_FOUND = -32002;
  public static final int PATCH_FAILED = -32003;

  /** Create a parse error */
  public static McpError parseError(String message) {
    return new McpError(PARSE_ERROR, message, null);
  }

  /** Create an invalid request error */
  public static McpError invalidRequest(String message) {
    return new McpError(INVALID_REQUEST, message, null);
  }

  /** Create a method not found error */
  public static McpError methodNotFound(String method) {
    return new McpError(METHOD_NOT_FOUND, "Method not found: " + method, null);
  }

  /** Create an invalid params error */
  public static McpError invalidParams(String message) {
    return new McpError(INVALID_PARAMS, message, null);
  }

  /** Create an internal error */
  public static McpError internalError(String message) {
    return new McpError(INTERNAL_ERROR, message, null);
  }
}
