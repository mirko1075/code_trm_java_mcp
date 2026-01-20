package com.trm.mcp.util;

import static org.assertj.core.api.Assertions.*;

import com.trm.mcp.util.JavaErrorParser.ParsedError;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JavaErrorParserTest {

  private JavaErrorParser parser;

  @BeforeEach
  void setUp() {
    parser = new JavaErrorParser();
  }

  @Test
  void parseCompilationErrors_shouldParseStandardFormat() {
    String stderr =
        "/src/Main.java:15: error: cannot find symbol\n"
            + "    System.out.println(unknownVariable);\n"
            + "                       ^\n"
            + "  symbol:   variable unknownVariable\n"
            + "  location: class Main\n";

    List<ParsedError> errors = parser.parseCompilationErrors(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.file()).isEqualTo("/src/Main.java");
    assertThat(error.line()).isEqualTo(15);
    assertThat(error.errorType()).isEqualTo("Compilation Error");
    assertThat(error.message()).contains("cannot find symbol");
    assertThat(error.suggestion()).contains("Check imports");
  }

  @Test
  void parseCompilationErrors_shouldParseMultipleErrors() {
    String stderr =
        "/src/Foo.java:10: error: incompatible types: int cannot be converted to String\n"
            + "/src/Bar.java:25: error: method does not override or implement a method from a supertype\n";

    List<ParsedError> errors = parser.parseCompilationErrors(stderr);

    assertThat(errors).hasSize(2);
    assertThat(errors.get(0).file()).isEqualTo("/src/Foo.java");
    assertThat(errors.get(0).line()).isEqualTo(10);
    assertThat(errors.get(1).file()).isEqualTo("/src/Bar.java");
    assertThat(errors.get(1).line()).isEqualTo(25);
  }

  @Test
  void parseCompilationErrors_shouldReturnEmptyForNoErrors() {
    String stderr = "BUILD SUCCESS";

    List<ParsedError> errors = parser.parseCompilationErrors(stderr);

    assertThat(errors).isEmpty();
  }

  @Test
  void parseCompilationErrors_shouldReturnEmptyForNullInput() {
    List<ParsedError> errors = parser.parseCompilationErrors(null);

    assertThat(errors).isEmpty();
  }

  @Test
  void parseStackTrace_shouldParseNullPointerException() {
    String stderr =
        "java.lang.NullPointerException: Cannot invoke method on null object\n"
            + "    at com.example.Service.process(Service.java:42)\n"
            + "    at com.example.Main.main(Main.java:10)\n";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.errorType()).isEqualTo("java.lang.NullPointerException");
    assertThat(error.message()).contains("Cannot invoke method on null object");
    assertThat(error.file()).isEqualTo("Service.java");
    assertThat(error.line()).isEqualTo(42);
    assertThat(error.suggestion()).contains("Add null checks");
  }

  @Test
  void parseStackTrace_shouldParseClassNotFoundException() {
    String stderr =
        "java.lang.ClassNotFoundException: org.apache.commons.lang3.StringUtils\n"
            + "    at java.base/java.net.URLClassLoader.findClass(URLClassLoader.java:445)\n";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.errorType()).isEqualTo("java.lang.ClassNotFoundException");
    assertThat(error.suggestion()).contains("Add the missing dependency to pom.xml");
  }

  @Test
  void parseStackTrace_shouldParseSpringBeanException() {
    String stderr =
        "org.springframework.beans.factory.NoSuchBeanDefinitionException: No qualifying bean of type 'com.example.UserService'\n"
            + "    at org.springframework.beans.factory.support.DefaultListableBeanFactory.getBean(DefaultListableBeanFactory.java:351)\n";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.errorType()).contains("NoSuchBeanDefinitionException");
    assertThat(error.suggestion()).contains("@Component");
  }

  @Test
  void parseStackTrace_shouldParseIllegalArgumentException() {
    String stderr =
        "java.lang.IllegalArgumentException: Argument cannot be negative\n"
            + "    at com.example.Calculator.sqrt(Calculator.java:20)\n";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.errorType()).contains("IllegalArgumentException");
    assertThat(error.suggestion()).contains("Validate input parameters");
  }

  @Test
  void parseStackTrace_shouldParseIndexOutOfBoundsException() {
    String stderr =
        "java.lang.IndexOutOfBoundsException: Index 5 out of bounds for length 3\n"
            + "    at java.base/java.util.ArrayList.get(ArrayList.java:427)\n";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.suggestion()).contains("Check array/list bounds");
  }

  @Test
  void parseStackTrace_shouldParseSQLException() {
    String stderr =
        "java.sql.SQLException: Access denied for user 'root'@'localhost'\n"
            + "    at com.mysql.cj.jdbc.exceptions.SQLError.createSQLException(SQLError.java:129)\n";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).hasSize(1);
    ParsedError error = errors.get(0);
    assertThat(error.suggestion()).contains("database connection");
  }

  @Test
  void parseStackTrace_shouldReturnEmptyForNoException() {
    String stderr = "Normal output without exceptions";

    List<ParsedError> errors = parser.parseStackTrace(stderr);

    assertThat(errors).isEmpty();
  }

  @Test
  void parseStackTrace_shouldReturnEmptyForNullInput() {
    List<ParsedError> errors = parser.parseStackTrace(null);

    assertThat(errors).isEmpty();
  }

  @Test
  void formatErrorForLlm_shouldFormatSingleError() {
    ParsedError error =
        new ParsedError(
            "Main.java", 15, "NullPointerException", "Object is null", "Add null check");

    String markdown = parser.formatErrorForLlm(List.of(error));

    assertThat(markdown).contains("# Errors Detected");
    assertThat(markdown).contains("**NullPointerException**");
    assertThat(markdown).contains("`Main.java:15`");
    assertThat(markdown).contains("Object is null");
    assertThat(markdown).contains("💡 Suggestion: Add null check");
  }

  @Test
  void formatErrorForLlm_shouldFormatMultipleErrors() {
    ParsedError error1 = new ParsedError("Foo.java", 10, "Error1", "Message1", "Suggestion1");
    ParsedError error2 = new ParsedError("Bar.java", 20, "Error2", "Message2", "Suggestion2");

    String markdown = parser.formatErrorForLlm(List.of(error1, error2));

    assertThat(markdown).contains("## Error 1");
    assertThat(markdown).contains("## Error 2");
    assertThat(markdown).contains("Error1");
    assertThat(markdown).contains("Error2");
  }

  @Test
  void formatErrorForLlm_shouldReturnEmptyForNoErrors() {
    String markdown = parser.formatErrorForLlm(List.of());

    assertThat(markdown).isEmpty();
  }

  @Test
  void formatErrorForLlm_shouldReturnEmptyForNull() {
    String markdown = parser.formatErrorForLlm(null);

    assertThat(markdown).isEmpty();
  }

  @Test
  void extractErrorSummary_shouldExtractCompilationError() {
    String output =
        "/src/Main.java:15: error: cannot find symbol\n"
            + "    System.out.println(unknownVariable);\n";

    String summary = parser.extractErrorSummary(output);

    assertThat(summary).isEqualTo("cannot find symbol");
  }

  @Test
  void extractErrorSummary_shouldExtractExceptionWithMessage() {
    String output =
        "java.lang.NullPointerException: Cannot invoke method on null object\n"
            + "    at com.example.Service.process(Service.java:42)\n";

    String summary = parser.extractErrorSummary(output);

    assertThat(summary).contains("NullPointerException");
    assertThat(summary).contains("Cannot invoke method on null object");
  }

  @Test
  void extractErrorSummary_shouldExtractExceptionWithoutMessage() {
    String output =
        "java.lang.ArrayIndexOutOfBoundsException\n"
            + "    at com.example.Service.get(Service.java:10)\n";

    String summary = parser.extractErrorSummary(output);

    assertThat(summary).isEqualTo("java.lang.ArrayIndexOutOfBoundsException");
  }

  @Test
  void extractErrorSummary_shouldFallbackToFirstLine() {
    String output = "[INFO] Some log message\nActual error on second line";

    String summary = parser.extractErrorSummary(output);

    assertThat(summary).isEqualTo("Actual error on second line");
  }

  @Test
  void extractErrorSummary_shouldTruncateLongLines() {
    String longError = "Error: " + "A".repeat(200);
    String output = longError;

    String summary = parser.extractErrorSummary(output);

    assertThat(summary).hasSize(103); // 100 chars + "..."
    assertThat(summary).endsWith("...");
  }

  @Test
  void extractErrorSummary_shouldReturnEmptyForNull() {
    String summary = parser.extractErrorSummary(null);

    assertThat(summary).isEmpty();
  }

  @Test
  void parsedError_toMarkdown_shouldFormatWithAllFields() {
    ParsedError error =
        new ParsedError(
            "Service.java", 42, "NullPointerException", "Object is null", "Add null check");

    String markdown = error.toMarkdown();

    assertThat(markdown).contains("**NullPointerException**");
    assertThat(markdown).contains("`Service.java:42`");
    assertThat(markdown).contains("Message: Object is null");
    assertThat(markdown).contains("💡 Suggestion: Add null check");
  }

  @Test
  void parsedError_toMarkdown_shouldHandleMissingFile() {
    ParsedError error = new ParsedError(null, 0, "GenericError", "Some message", "Some suggestion");

    String markdown = error.toMarkdown();

    assertThat(markdown).contains("**GenericError**");
    assertThat(markdown).doesNotContain("`");
    assertThat(markdown).contains("Message: Some message");
  }

  @Test
  void parsedError_toMarkdown_shouldHandleMissingSuggestion() {
    ParsedError error = new ParsedError("File.java", 10, "Error", "Message", null);

    String markdown = error.toMarkdown();

    assertThat(markdown).contains("**Error**");
    assertThat(markdown).contains("Message: Message");
    assertThat(markdown).doesNotContain("💡");
  }
}
