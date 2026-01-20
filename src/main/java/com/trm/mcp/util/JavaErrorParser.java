package com.trm.mcp.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Utility for parsing Java compilation errors and runtime exceptions.
 *
 * <p>Generates actionable suggestions for common Java and Spring Boot errors.
 */
@Component
public class JavaErrorParser {

  private static final Logger log = LoggerFactory.getLogger(JavaErrorParser.class);

  // Compilation error pattern: "file.java:[line,col] error: message"
  private static final Pattern COMPILATION_ERROR_PATTERN =
      Pattern.compile("([^:]+\\.java):(\\d+):\\s*error:\\s*(.+)");

  // Stack trace patterns
  private static final Pattern EXCEPTION_PATTERN =
      Pattern.compile("^([A-Za-z0-9.]+Exception):\\s*(.*)$", Pattern.MULTILINE);
  private static final Pattern STACK_TRACE_PATTERN =
      Pattern.compile("at\\s+([\\w.$]+)\\(([^:]+):(\\d+)\\)");

  /** Represents a parsed error with location and context. */
  public record ParsedError(
      String file, int line, String errorType, String message, String suggestion) {

    public String toMarkdown() {
      StringBuilder md = new StringBuilder();
      md.append("**").append(errorType).append("**");
      if (file != null && !file.isBlank()) {
        md.append(" in `").append(file);
        if (line > 0) {
          md.append(":").append(line);
        }
        md.append("`");
      }
      md.append("\n\n");
      if (message != null && !message.isBlank()) {
        md.append("Message: ").append(message).append("\n\n");
      }
      if (suggestion != null && !suggestion.isBlank()) {
        md.append("💡 Suggestion: ").append(suggestion);
      }
      return md.toString();
    }
  }

  /**
   * Parses compilation errors from javac output.
   *
   * @param stderr Standard error output from javac
   * @return List of parsed compilation errors
   */
  public List<ParsedError> parseCompilationErrors(String stderr) {
    List<ParsedError> errors = new ArrayList<>();

    if (stderr == null || stderr.isBlank()) {
      return errors;
    }

    Matcher matcher = COMPILATION_ERROR_PATTERN.matcher(stderr);
    while (matcher.find()) {
      String file = matcher.group(1).trim();
      int line = Integer.parseInt(matcher.group(2));
      String message = matcher.group(3).trim();

      String suggestion = generateCompilationSuggestion(message);

      errors.add(new ParsedError(file, line, "Compilation Error", message, suggestion));
    }

    log.debug("Parsed {} compilation errors", errors.size());
    return errors;
  }

  /**
   * Parses stack trace from runtime exception output.
   *
   * @param stderr Standard error output containing stack trace
   * @return List of parsed exceptions
   */
  public List<ParsedError> parseStackTrace(String stderr) {
    List<ParsedError> errors = new ArrayList<>();

    if (stderr == null || stderr.isBlank()) {
      return errors;
    }

    // Find exception type and message
    Matcher exceptionMatcher = EXCEPTION_PATTERN.matcher(stderr);
    if (!exceptionMatcher.find()) {
      return errors;
    }

    String exceptionType = exceptionMatcher.group(1);
    String exceptionMessage = exceptionMatcher.group(2);

    // Find first stack trace element for location
    Matcher stackMatcher = STACK_TRACE_PATTERN.matcher(stderr);
    String file = null;
    int line = 0;

    if (stackMatcher.find()) {
      file = stackMatcher.group(2);
      if (!file.equals("Unknown Source")) {
        try {
          line = Integer.parseInt(stackMatcher.group(3));
        } catch (NumberFormatException e) {
          log.warn("Could not parse line number: {}", stackMatcher.group(3));
        }
      }
    }

    String suggestion = generateRuntimeSuggestion(exceptionType, exceptionMessage);

    errors.add(new ParsedError(file, line, exceptionType, exceptionMessage, suggestion));

    log.debug("Parsed stack trace: {} at {}:{}", exceptionType, file, line);
    return errors;
  }

  /**
   * Formats list of errors as markdown for LLM consumption.
   *
   * @param errors List of parsed errors
   * @return Markdown-formatted error report
   */
  public String formatErrorForLlm(List<ParsedError> errors) {
    if (errors == null || errors.isEmpty()) {
      return "";
    }

    StringBuilder markdown = new StringBuilder();
    markdown.append("# Errors Detected\n\n");

    for (int i = 0; i < errors.size(); i++) {
      markdown.append("## Error ").append(i + 1).append("\n\n");
      markdown.append(errors.get(i).toMarkdown());
      markdown.append("\n\n---\n\n");
    }

    return markdown.toString();
  }

  /** Generates suggestion for compilation error. */
  private String generateCompilationSuggestion(String message) {
    String lower = message.toLowerCase();

    if (lower.contains("cannot find symbol")) {
      return "Check imports and ensure the class/method/variable is defined. "
          + "If it's from a library, add the dependency to pom.xml.";
    }

    if (lower.contains("class, interface, or enum expected")) {
      return "Check for syntax errors like missing braces or semicolons. "
          + "Ensure the file structure is correct.";
    }

    if (lower.contains("incompatible types")) {
      return "Check type compatibility. You may need type casting or conversion. "
          + "Verify generic type parameters match.";
    }

    if (lower.contains("method does not override")) {
      return "Ensure method signature matches the superclass/interface method exactly. "
          + "Check parameter types, return type, and access modifiers.";
    }

    if (lower.contains("unreachable statement")) {
      return "Remove code after return/throw statements or fix control flow logic.";
    }

    return "Review the error message and check Java syntax and semantics.";
  }

  /** Generates suggestion for runtime exception. */
  private String generateRuntimeSuggestion(String exceptionType, String message) {
    switch (exceptionType) {
      case "NullPointerException":
      case "java.lang.NullPointerException":
        return "Add null checks before accessing object members. "
            + "Consider using Optional<T> for nullable values.";

      case "ClassNotFoundException":
      case "java.lang.ClassNotFoundException":
      case "NoClassDefFoundError":
        return "Add the missing dependency to pom.xml. "
            + "Run 'mvn clean install' to update dependencies.";

      case "NoSuchBeanDefinitionException":
      case "org.springframework.beans.factory.NoSuchBeanDefinitionException":
        return "Add @Component, @Service, @Repository, or @Bean annotation to the class. "
            + "Ensure component scanning includes the package.";

      case "IllegalArgumentException":
      case "java.lang.IllegalArgumentException":
        return "Validate input parameters before method calls. "
            + "Check for null values, empty strings, or out-of-range values.";

      case "IllegalStateException":
      case "java.lang.IllegalStateException":
        return "Review the method call sequence. Ensure objects are properly initialized "
            + "before use.";

      case "IndexOutOfBoundsException":
      case "java.lang.IndexOutOfBoundsException":
      case "ArrayIndexOutOfBoundsException":
        return "Check array/list bounds before accessing elements. "
            + "Ensure index is within range [0, size-1].";

      case "ConcurrentModificationException":
      case "java.util.ConcurrentModificationException":
        return "Avoid modifying collections while iterating. "
            + "Use Iterator.remove() or collect modifications and apply after iteration.";

      case "SQLException":
      case "java.sql.SQLException":
        return "Check database connection and query syntax. "
            + "Verify database credentials in application.properties.";

      case "IOException":
      case "java.io.IOException":
        return "Check file paths and permissions. Ensure files exist and are accessible. "
            + "Handle file operations in try-with-resources blocks.";

      default:
        if (exceptionType.contains("Exception")) {
          return "Review the exception message for specific details. "
              + "Check the stack trace for the exact location of the error.";
        }
        return "Investigate the error type and message for more context.";
    }
  }

  /**
   * Extracts error summary from output (first error message).
   *
   * @param output Error output
   * @return First error message or empty string
   */
  public String extractErrorSummary(String output) {
    if (output == null || output.isBlank()) {
      return "";
    }

    // Try compilation error first
    Matcher compilationMatcher = COMPILATION_ERROR_PATTERN.matcher(output);
    if (compilationMatcher.find()) {
      return compilationMatcher.group(3).trim();
    }

    // Try exception
    Matcher exceptionMatcher = EXCEPTION_PATTERN.matcher(output);
    if (exceptionMatcher.find()) {
      String exceptionType = exceptionMatcher.group(1);
      String exceptionMessage = exceptionMatcher.group(2);
      if (exceptionMessage != null && !exceptionMessage.isBlank()) {
        return exceptionType + ": " + exceptionMessage;
      }
      return exceptionType;
    }

    // Fallback: first non-empty line
    String[] lines = output.split("\n");
    for (String line : lines) {
      String trimmed = line.trim();
      if (!trimmed.isEmpty() && !trimmed.startsWith("[")) {
        return trimmed.length() > 100 ? trimmed.substring(0, 100) + "..." : trimmed;
      }
    }

    return "";
  }
}
