#!/bin/bash
# Test script for MCP server

set -e

echo "Testing MCP Server..."
echo "====================="
echo

# Start server in background
echo "Starting server..."
java -jar target/code-trm-java-mcp-0.1.0.jar > /tmp/mcp-server-output.txt 2>&1 &
SERVER_PID=$!

# Give server time to start
echo "Waiting for server to start..."
sleep 3

# Test 1: Initialize
echo "Test 1: Sending initialize request..."
echo '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"test","version":"1.0"}}}' > /tmp/mcp-test-input.txt

# Test 2: List tools
echo "Test 2: Sending tools/list request..."
echo '{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}' >> /tmp/mcp-test-input.txt

# Send requests
cat /tmp/mcp-test-input.txt | nc -q 1 localhost 8080 2>/dev/null || {
    # If nc fails, try using the jar directly with file input
    timeout 5 bash -c "cat /tmp/mcp-test-input.txt | java -jar target/code-trm-java-mcp-0.1.0.jar" 2>&1
}

# Clean up
kill $SERVER_PID 2>/dev/null || true

echo
echo "Server output:"
cat /tmp/mcp-server-output.txt 2>/dev/null || echo "No output captured"

echo
echo "Done!"
