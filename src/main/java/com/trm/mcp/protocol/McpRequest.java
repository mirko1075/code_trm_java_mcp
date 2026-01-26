package com.trm.mcp.protocol;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * MCP JSON-RPC 2.0 Request message.
 *
 * @param jsonrpc Protocol version (always "2.0")
 * @param id Request ID for matching responses
 * @param method Method name (e.g., "tools/list", "tools/call")
 * @param params Request parameters (optional)
 */
public record McpRequest(
    String jsonrpc, Object id, String method, @JsonProperty("params") Map<String, Object> params) {

  public McpRequest {
    if (jsonrpc == null || !jsonrpc.equals("2.0")) {
      throw new IllegalArgumentException("jsonrpc must be '2.0'");
    }
  }

  /** Check if this is a notification (no response expected) */
  public boolean isNotification() {
    return id == null;
  }

  /** Get method name without prefix (e.g., "tools/call" -> "call") */
  public String getMethodName() {
    if (method == null) return null;
    int idx = method.lastIndexOf('/');
    return idx >= 0 ? method.substring(idx + 1) : method;
  }
}
