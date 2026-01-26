package com.trm.mcp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trm.mcp.model.SessionState;
import com.trm.mcp.patcher.DirectPatcher;
import com.trm.mcp.patcher.PatchResult;
import com.trm.mcp.util.ParameterTranslator;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Enhancement Tools - Advanced MCP operations for code quality and validation.
 *
 * <p>These tools provide code quality and validation features: - trm.validate: Dry-run validation
 * before applying changes (IMPLEMENTED) - trm.suggest: Generate AI-powered improvement suggestions
 * (Placeholder) - trm.review: Analyze pull requests or code changes (Placeholder)
 */
@Service
public class EnhancementTools {

  private final ObjectMapper objectMapper;
  private final SessionService sessionService;
  private final ParameterTranslator translator;
  private final DirectPatcher patcher;

  public EnhancementTools(
      ObjectMapper objectMapper,
      SessionService sessionService,
      ParameterTranslator translator,
      DirectPatcher patcher) {
    this.objectMapper = objectMapper;
    this.sessionService = sessionService;
    this.translator = translator;
    this.patcher = patcher;
  }

  /**
   * Tool: trm.validate - Dry-run validation of candidate changes.
   *
   * <p>Validates changes without applying them to the filesystem. Checks: - Patch can be applied
   * successfully - File paths are valid - Changes are well-formed - Returns validation report with
   * pass/fail for each file
   *
   * @param params Tool parameters (sid, changes)
   * @return JSON response with validation results
   */
  @SuppressWarnings("unchecked")
  public String validateCandidate(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.validate", params);

      String sessionId = (String) translated.get("sessionId");
      List<Map<String, Object>> changes = (List<Map<String, Object>>) translated.get("changes");

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      Path repoPath = Paths.get(session.config().repoPath());

      // Validate each change
      List<Map<String, Object>> validationResults = new ArrayList<>();
      boolean allValid = true;

      for (Map<String, Object> change : changes) {
        String filePath = (String) change.get("path");
        String content = (String) change.get("content");

        Map<String, Object> fileResult = new HashMap<>();
        fileResult.put("path", filePath);

        try {
          Path targetFile = repoPath.resolve(filePath);
          PatchResult patchResult = patcher.validatePatch(targetFile, content);

          fileResult.put("valid", patchResult.success());
          fileResult.put("message", patchResult.message());

          if (!patchResult.success()) {
            allValid = false;
          }
        } catch (Exception e) {
          fileResult.put("valid", false);
          fileResult.put("message", "Validation error: " + e.getMessage());
          allValid = false;
        }

        validationResults.add(fileResult);
      }

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("valid", allValid);
      response.put("filesChecked", validationResults.size());
      response.put("results", validationResults);
      response.put(
          "message",
          allValid ? "All changes validated successfully" : "Some changes failed validation");

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.validate", e.getMessage());
    }
  }

  /**
   * Tool: trm.suggest - Generate improvement suggestions based on evaluation history.
   *
   * <p>Analyzes session evaluation history and provides suggestions: - Common failure patterns -
   * Score improvement opportunities - Best practices recommendations - Returns ranked suggestions
   *
   * @param params Tool parameters (sid, scope)
   * @return JSON response with suggestions
   */
  @SuppressWarnings("unchecked")
  public String generateSuggestions(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.suggest", params);

      String sessionId = (String) translated.get("sessionId");
      String scope = (String) translated.getOrDefault("scope", "all");

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      // Analyze evaluation history
      List<Map<String, Object>> suggestions = new ArrayList<>();

      // Check if there's history
      if (session.history().isEmpty()) {
        suggestions.add(
            createSuggestion(
                "initial",
                "No evaluation history yet",
                "Submit a candidate to start receiving targeted suggestions",
                1));
      } else {
        // Analyze latest evaluation
        var latestEval = session.history().get(session.history().size() - 1);

        // Build-related suggestions
        if ("all".equals(scope) || "build".equals(scope)) {
          if (!latestEval.buildOk()) {
            suggestions.add(
                createSuggestion(
                    "build-failure",
                    "Build is failing",
                    "Check compilation errors. Common fixes: verify imports, fix syntax errors, "
                        + "ensure all dependencies are in pom.xml/build.gradle",
                    10));
          }
        }

        // Test-related suggestions
        if ("all".equals(scope) || "test".equals(scope)) {
          if (latestEval.testResults() != null && latestEval.testResults().failed() > 0) {
            int failedTests = latestEval.testResults().failed();
            suggestions.add(
                createSuggestion(
                    "test-failures",
                    failedTests + " test(s) failing",
                    "Review test failures. Common fixes: update assertions, fix null pointer "
                        + "exceptions, mock dependencies properly, verify test data",
                    9));
          }

          if (latestEval.testResults() != null && latestEval.testResults().total() == 0) {
            suggestions.add(
                createSuggestion(
                    "no-tests",
                    "No tests found",
                    "Add JUnit tests. Create test classes in src/test/java with @Test methods",
                    7));
          }
        }

        // Lint-related suggestions
        if ("all".equals(scope) || "lint".equals(scope)) {
          if (latestEval.lintOk() != null && !latestEval.lintOk()) {
            suggestions.add(
                createSuggestion(
                    "lint-violations",
                    "Code quality issues detected",
                    "Fix linting violations. Run: mvn checkstyle:check or gradle check. "
                        + "Common issues: formatting, unused imports, naming conventions",
                    5));
          }
        }

        // Score improvement suggestions
        if (session.step() > 2 && session.emaScore() < 0.7) {
          suggestions.add(
              createSuggestion(
                  "low-score",
                  "Score is below 0.7 after " + session.step() + " iterations",
                  "Focus on: 1) Fix all build errors, 2) Get tests passing, 3) Address lint "
                      + "issues. Consider using trm.undo to revert problematic changes",
                  8));
        }

        // Plateau detection
        if (session.history().size() >= 3) {
          boolean plateau = true;
          double lastScore = session.history().get(session.history().size() - 1).score();
          for (int i = session.history().size() - 3; i < session.history().size(); i++) {
            if (Math.abs(session.history().get(i).score() - lastScore) > 0.05) {
              plateau = false;
              break;
            }
          }
          if (plateau) {
            suggestions.add(
                createSuggestion(
                    "plateau",
                    "Score has plateaued",
                    "Try different approach: refactor code structure, improve test coverage, "
                        + "or use trm.save to checkpoint before experimenting",
                    6));
          }
        }
      }

      // Spring Boot specific suggestions (always relevant)
      if ("all".equals(scope) || "spring".equals(scope)) {
        suggestions.add(
            createSuggestion(
                "spring-best-practices",
                "Spring Boot Best Practices",
                "Use: @RestController for REST APIs, @Service for business logic, @Repository "
                    + "for data access. Add @Transactional for database operations. Use constructor "
                    + "injection over field injection",
                3));
      }

      // Sort suggestions by priority (descending)
      suggestions.sort(
          (a, b) -> ((Integer) b.get("priority")).compareTo((Integer) a.get("priority")));

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("scope", scope);
      response.put("step", session.step());
      response.put("currentScore", session.emaScore());
      response.put("suggestionsCount", suggestions.size());
      response.put("suggestions", suggestions);

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.suggest", e.getMessage());
    }
  }

  private Map<String, Object> createSuggestion(
      String category, String title, String recommendation, int priority) {
    Map<String, Object> suggestion = new HashMap<>();
    suggestion.put("category", category);
    suggestion.put("title", title);
    suggestion.put("recommendation", recommendation);
    suggestion.put("priority", priority);
    return suggestion;
  }

  /**
   * Tool: trm.review - Analyze code changes for quality and best practices.
   *
   * <p>Reviews file changes and provides feedback: - Code quality checks - Security concerns -
   * Spring Boot best practices - Naming conventions - Returns detailed review report
   *
   * @param params Tool parameters (sid, changes)
   * @return JSON response with review feedback
   */
  @SuppressWarnings("unchecked")
  public String reviewCode(Map<String, Object> params) {
    try {
      // Translate parameters
      Map<String, Object> translated = translator.translate("trm.review", params);

      String sessionId = (String) translated.get("sessionId");
      List<Map<String, Object>> changes =
          (List<Map<String, Object>>) translated.getOrDefault("changes", List.of());

      // Validate session exists
      SessionState session =
          sessionService
              .getSession(sessionId)
              .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

      Path repoPath = Paths.get(session.config().repoPath());

      // Review results
      List<Map<String, Object>> fileReviews = new ArrayList<>();
      List<String> overallIssues = new ArrayList<>();
      int totalIssues = 0;

      // Review each file change
      for (Map<String, Object> change : changes) {
        String filePath = (String) change.get("path");
        String content = (String) change.get("content");

        if (content == null || content.isEmpty()) {
          continue;
        }

        Map<String, Object> fileReview = new HashMap<>();
        fileReview.put("file", filePath);
        List<Map<String, Object>> issues = new ArrayList<>();

        // Check file naming conventions
        if (filePath.endsWith(".java")) {
          String fileName = filePath.substring(filePath.lastIndexOf('/') + 1);
          if (!Character.isUpperCase(fileName.charAt(0))) {
            issues.add(
                createIssue(
                    "naming",
                    "warning",
                    "Java class file should start with uppercase letter",
                    fileName));
          }
        }

        // Analyze code content
        String[] lines = content.split("\n");

        // Check for common anti-patterns
        for (int i = 0; i < lines.length; i++) {
          String line = lines[i];
          int lineNum = i + 1;

          // Security: Hardcoded credentials
          if (line.contains("password") && (line.contains("=") || line.contains(":"))) {
            if (!line.contains("${") && !line.contains("System.getenv")) {
              issues.add(
                  createIssue(
                      "security",
                      "error",
                      "Possible hardcoded password detected",
                      "Line " + lineNum));
            }
          }

          // Security: SQL injection risk
          if (line.contains("createQuery")
              && line.contains("+")
              && !line.contains("NamedParameterJdbcTemplate")) {
            issues.add(
                createIssue(
                    "security",
                    "warning",
                    "Possible SQL injection risk - use parameterized queries",
                    "Line " + lineNum));
          }

          // Spring: Field injection
          if (line.trim().startsWith("@Autowired") && i + 1 < lines.length) {
            String nextLine = lines[i + 1].trim();
            if (nextLine.startsWith("private") && !nextLine.contains("final")) {
              issues.add(
                  createIssue(
                      "best-practice",
                      "info",
                      "Prefer constructor injection over field injection",
                      "Line " + lineNum));
            }
          }

          // Code quality: System.out.println
          if (line.contains("System.out.println") || line.contains("System.err.println")) {
            issues.add(
                createIssue(
                    "code-quality",
                    "info",
                    "Use logging framework (SLF4J) instead of System.out",
                    "Line " + lineNum));
          }

          // Code quality: Empty catch blocks
          if (line.trim().equals("} catch (Exception e) {")) {
            if (i + 1 < lines.length && lines[i + 1].trim().equals("}")) {
              issues.add(
                  createIssue(
                      "code-quality",
                      "warning",
                      "Empty catch block - log or handle exception",
                      "Line " + lineNum));
            }
          }

          // Performance: String concatenation in loops
          if ((line.contains("for ") || line.contains("while "))
              && i + 1 < lines.length
              && lines[i + 1].contains("+=")
              && lines[i + 1].contains("String")) {
            issues.add(
                createIssue(
                    "performance",
                    "info",
                    "Use StringBuilder for string concatenation in loops",
                    "Line " + lineNum));
          }
        }

        // Check for Spring Boot specific patterns
        if (content.contains("@RestController") && !content.contains("@RequestMapping")) {
          issues.add(
              createIssue(
                  "best-practice",
                  "info",
                  "Consider adding @RequestMapping to controller for consistent API paths",
                  "Class level"));
        }

        if (content.contains("@Service") && content.contains("@Transactional")) {
          // Good practice - no issue
        } else if (content.contains("@Repository") && !content.contains("@Transactional")) {
          issues.add(
              createIssue(
                  "best-practice",
                  "info",
                  "Consider adding @Transactional for database operations",
                  "Class level"));
        }

        fileReview.put("issuesCount", issues.size());
        fileReview.put("issues", issues);
        fileReviews.add(fileReview);
        totalIssues += issues.size();
      }

      // Overall assessment
      String overallRating;
      if (totalIssues == 0) {
        overallRating = "excellent";
        overallIssues.add("No issues found - code looks good!");
      } else if (totalIssues <= 3) {
        overallRating = "good";
        overallIssues.add("Minor issues found - easy to fix");
      } else if (totalIssues <= 10) {
        overallRating = "fair";
        overallIssues.add("Several issues found - review recommendations");
      } else {
        overallRating = "needs-improvement";
        overallIssues.add("Many issues found - significant refactoring recommended");
      }

      // Build response
      Map<String, Object> response = new HashMap<>();
      response.put("sessionId", sessionId);
      response.put("filesReviewed", fileReviews.size());
      response.put("totalIssues", totalIssues);
      response.put("overallRating", overallRating);
      response.put("overallComments", overallIssues);
      response.put("fileReviews", fileReviews);

      return objectMapper.writeValueAsString(response);

    } catch (Exception e) {
      return errorResponse("trm.review", e.getMessage());
    }
  }

  private Map<String, Object> createIssue(
      String category, String severity, String message, String location) {
    Map<String, Object> issue = new HashMap<>();
    issue.put("category", category);
    issue.put("severity", severity);
    issue.put("message", message);
    issue.put("location", location);
    return issue;
  }

  private String errorResponse(String toolName, String message) {
    try {
      Map<String, Object> response = new HashMap<>();
      response.put("error", message);
      response.put("tool", toolName);
      return objectMapper.writeValueAsString(response);
    } catch (Exception e) {
      return "{\"error\": \"Failed to serialize error response\"}";
    }
  }
}
