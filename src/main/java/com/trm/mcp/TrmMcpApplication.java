package com.trm.mcp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application class for TRM (Test-time Recursive Memory) MCP Server.
 *
 * <p>This server provides 16 MCP tools for iterative code refinement using multi-signal evaluation
 * (build, test, lint, performance).
 */
@SpringBootApplication
public class TrmMcpApplication {

  private static final Logger log = LoggerFactory.getLogger(TrmMcpApplication.class);

  public static void main(String[] args) {
    log.info("Starting TRM MCP Server");
    SpringApplication.run(TrmMcpApplication.class, args);
  }
}
