package com.trm.mcp.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Spring configuration for MCP server.
 *
 * <p>Configures JSON serialization for MCP protocol messages.
 */
@Configuration
public class McpConfiguration {

  /**
   * Configure ObjectMapper for MCP JSON-RPC protocol.
   *
   * @return Configured ObjectMapper
   */
  @Bean
  @Primary
  public ObjectMapper objectMapper() {
    ObjectMapper mapper = new ObjectMapper();

    // Don't include null fields in JSON output
    mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

    // Don't fail on unknown properties
    mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    // Don't write dates as timestamps
    mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

    // Pretty print for debugging (can disable in production)
    mapper.configure(SerializationFeature.INDENT_OUTPUT, false);

    return mapper;
  }
}
