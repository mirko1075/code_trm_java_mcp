# TRM Java MCP Server

A **Test-time Recursive Memory (TRM)** MCP server implementation in Java Spring Boot for iterative code refinement in Java/Spring projects.

[![Build](https://img.shields.io/badge/build-passing-brightgreen)]()
[![Tests](https://img.shields.io/badge/tests-413%20passing-brightgreen)]()
[![Coverage](https://img.shields.io/badge/coverage-%3E80%25-brightgreen)]()
[![Java](https://img.shields.io/badge/java-21-blue)]()
[![Spring Boot](https://img.shields.io/badge/spring%20boot-3.2.1-blue)]()
[![MCP Tools](https://img.shields.io/badge/MCP%20tools-16%2F16%20complete-brightgreen)]()

## Overview

This MCP server implements a recursive improvement cycle for Java/Spring Boot projects:

1. **LLM (optimizer)** proposes code changes via MCP tools
2. **Server (critic)** evaluates changes using multi-signal evaluation
3. **Weighted scoring** with EMA tracking measures improvement
4. **Halting policy** determines when to stop iterating

### Key Features

- **Multi-signal Evaluation**: Build (0.3) + Test (0.4) + Lint (0.1) + Performance (0.2)
- **EMA Score Tracking**: Smooth score changes with configurable alpha (default: 0.9)
- **Intelligent Halting**: Success, plateau, or iteration limit conditions
- **Java/Spring Focus**: Maven/Gradle, JUnit 5, Checkstyle, JMH integration
- **Error Analysis**: Actionable suggestions for Java/Spring errors
- **Thread-safe**: Concurrent session management with ConcurrentHashMap

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    LLM Client                            │
│             (Claude / Cursor / etc.)                    │
│                                                          │
│  • Proposes code changes (optimizer role)               │
│  • Submits candidates via MCP tools                     │
│  • Interprets feedback and iterates                     │
└────────────────────┬────────────────────────────────────┘
                     │ MCP Protocol
                     ▼
┌─────────────────────────────────────────────────────────┐
│           TRM Java MCP Server                           │
│                                                          │
│  Session State:                                         │
│  • Current score, EMA, best score                       │
│  • Test results, build status                           │
│  • Improvement tracking                                 │
│  • History of evaluations                               │
│                                                          │
│  Evaluation Pipeline:                                   │
│  1. Apply candidate changes                             │
│  2. Run: build → test → lint → perf                     │
│  3. Parse outputs, extract signals                      │
│  4. Compute weighted score                              │
│  5. Update EMA and improvement tracking                 │
│  6. Check halting policy                                │
│  7. Return structured feedback                          │
└────────────────────┬────────────────────────────────────┘
                     │ Maven/Gradle Commands
                     ▼
┌─────────────────────────────────────────────────────────┐
│        Target Java/Spring Boot Project                  │
│                                                          │
│  • Source code files (.java)                            │
│  • Build scripts (pom.xml, build.gradle)                │
│  • Test framework (JUnit 5, TestNG)                     │
│  • Linters (Checkstyle, PMD, SpotBugs)                  │
│  • Performance benchmarks (JMH)                         │
└─────────────────────────────────────────────────────────┘
```

## Installation

### Prerequisites

- **Java 21** or higher
- **Maven 3.8+** or **Gradle 8+**
- Git (optional, for git operations)

### Build from Source

```bash
# Clone repository
git clone <repository-url>
cd code_trm_java_mcp

# Build with Maven
mvn clean package

# The JAR will be at: target/code-trm-java-mcp-0.1.0.jar
```

### Verify Installation

```bash
# Run tests
mvn test

# Check coverage
mvn jacoco:report
# Report: target/site/jacoco/index.html

# Run linter
mvn checkstyle:check
```

## Configuration

### Claude Desktop / MCP Client

Add to your MCP client configuration:

**Claude Desktop (`~/.claude/claude_desktop_config.json`):**

```json
{
  "mcpServers": {
    "trm-java": {
      "command": "java",
      "args": [
        "-jar",
        "/absolute/path/to/code-trm-java-mcp-0.1.0.jar"
      ]
    }
  }
}
```

**Alternative (if installed globally):**

```json
{
  "mcpServers": {
    "trm-java": {
      "command": "code-trm-java-mcp"
    }
  }
}
```

### Server Configuration

Edit `src/main/resources/application.yml`:

```yaml
trm:
  evaluation:
    default-weights:
      build: 0.3   # Build signal weight
      test: 0.4    # Test signal weight
      lint: 0.1    # Lint signal weight
      perf: 0.2    # Performance signal weight
  halting:
    max-steps: 12         # Maximum iterations
    threshold: 0.95       # Success threshold
    patience: 3           # Steps without improvement
    min-steps: 2          # Minimum steps before success
```

## Usage

### Quick Start

1. **Start Session**
```
Use tool: trm.start
Parameters:
  repo: /path/to/your/java/project
  build: mvn compile
  test: mvn test
  lint: mvn checkstyle:check  (optional)
  bench: mvn jmh:run          (optional)
```

2. **Submit Changes**
```
Use tool: trm.submit
Parameters:
  sid: <session-id-from-start>
  changes:
    - path: src/main/java/Foo.java
      content: <new-content>
    - path: src/test/java/FooTest.java
      content: <test-content>
```

3. **Check State**
```
Use tool: trm.state
Parameters:
  sid: <session-id>
```

4. **End Session**
```
Use tool: trm.end
Parameters:
  sid: <session-id>
```

### Example Workflow

```
Claude: "I need to improve test coverage in my Spring Boot API"

1. trm.start → sessionId: "abc-123"
   - repo: /workspace/my-api
   - build: mvn compile
   - test: mvn test
   - lint: mvn checkstyle:check

2. trm.read → Read UserService.java
   - path: src/main/java/com/api/UserService.java

3. trm.submit → Step 1, score: 0.75
   - Add new test cases
   - Evaluation: build ✅, tests 8/10, lint ✅

4. trm.submit → Step 2, score: 0.92
   - Fix failing tests
   - Evaluation: build ✅, tests 10/10, lint ✅
   - shouldHalt: true (threshold met)

5. trm.end → Session ended
   - totalSteps: 2
   - finalScore: 0.92
```

## MCP Tools

### Core Tools (6)

#### 1. `trm.start` - Start Session

Start a new TRM evaluation session.

**Parameters:**
- `repo` (string, required): Absolute path to repository
- `build` (string, required): Build command (e.g., `mvn compile`)
- `test` (string, required): Test command (e.g., `mvn test`)
- `lint` (string, optional): Lint command (e.g., `mvn checkstyle:check`)
- `bench` (string, optional): Performance command (e.g., `mvn jmh:run`)
- `halt` (object, optional): Halting policy
  - `max`: Maximum steps (default: 12)
  - `threshold`: Success threshold (default: 0.95)
  - `patience`: Steps without improvement (default: 3)
  - `min`: Minimum steps (default: 2)
- `weights` (object, optional): Evaluation weights
  - `build`: Build weight (default: 0.3)
  - `test`: Test weight (default: 0.4)
  - `lint`: Lint weight (default: 0.1)
  - `perf`: Performance weight (default: 0.2)
- `timeout` (integer, optional): Command timeout in seconds (default: 120)

**Returns:**
```json
{
  "sessionId": "uuid",
  "message": "Session started successfully",
  "config": { ... }
}
```

#### 2. `trm.submit` - Submit Candidate

Submit code changes and run evaluation.

**Parameters:**
- `sid` (string, required): Session ID
- `changes` (array, optional): File changes
  - `path` (string): File path relative to repo
  - `content` (string): New file content (null for deletion)
- `msg` (string, optional): Commit message

**Returns:**
```json
{
  "step": 1,
  "score": 0.85,
  "emaScore": 0.87,
  "feedback": ["✅ Build passed", "⚠️ Tests: 8/10 passed"],
  "shouldHalt": false,
  "haltReasons": []
}
```

#### 3. `trm.read` - Read File

Read file from repository.

**Parameters:**
- `sid` (string, required): Session ID
- `path` (string, required): File path relative to repo

**Returns:**
```json
{
  "path": "src/Main.java",
  "content": "package com.example;\n..."
}
```

#### 4. `trm.state` - Get State

Get current session state.

**Parameters:**
- `sid` (string, required): Session ID

**Returns:**
```json
{
  "sessionId": "uuid",
  "step": 3,
  "emaScore": 0.92,
  "bestScore": 0.95,
  "evaluationCount": 3,
  "config": { ... }
}
```

#### 5. `trm.halt` - Halt Iteration

Force halt current iteration.

**Parameters:**
- `sid` (string, required): Session ID
- `reason` (string, optional): Halt reason

**Returns:**
```json
{
  "sessionId": "uuid",
  "halted": true,
  "reason": "Manual halt requested",
  "finalStep": 5,
  "finalScore": 0.88
}
```

#### 6. `trm.end` - End Session

End session and cleanup.

**Parameters:**
- `sid` (string, required): Session ID

**Returns:**
```json
{
  "sessionId": "uuid",
  "ended": true,
  "totalSteps": 5,
  "finalScore": 0.88
}
```

### Enhancement Tools (3)

#### 7. `trm.validate` - Validate Candidate

Dry-run validation of candidate changes without applying them.

**Parameters:**
- `sid` (string, required): Session ID
- `changes` (array, required): File changes to validate
  - `path` (string): File path relative to repo
  - `content` (string): New file content

**Returns:**
```json
{
  "sessionId": "uuid",
  "valid": true,
  "filesChecked": 2,
  "results": [
    {"path": "src/Main.java", "valid": true, "message": "Patch validation successful"},
    {"path": "src/Test.java", "valid": true, "message": "Patch validation successful"}
  ],
  "message": "All changes validated successfully"
}
```

#### 8. `trm.suggest` - Generate Suggestions

Generate improvement suggestions based on evaluation history and patterns.

**Parameters:**
- `sid` (string, required): Session ID
- `scope` (string, optional): Suggestion scope - "all", "build", "test", "lint", "spring" (default: "all")

**Returns:**
```json
{
  "sessionId": "uuid",
  "scope": "all",
  "step": 3,
  "currentScore": 0.75,
  "suggestionsCount": 4,
  "suggestions": [
    {
      "category": "test-failures",
      "title": "2 test(s) failing",
      "recommendation": "Review test failures. Common fixes: update assertions, fix null pointer exceptions...",
      "priority": 9
    },
    {
      "category": "low-score",
      "title": "Score is below 0.7 after 3 iterations",
      "recommendation": "Focus on: 1) Fix all build errors, 2) Get tests passing, 3) Address lint issues",
      "priority": 8
    }
  ]
}
```

#### 9. `trm.review` - Review Code

Analyze code changes for quality, security, and best practices violations.

**Parameters:**
- `sid` (string, required): Session ID
- `changes` (array, optional): File changes to review
  - `path` (string): File path relative to repo
  - `content` (string): File content to review

**Returns:**
```json
{
  "sessionId": "uuid",
  "filesReviewed": 2,
  "totalIssues": 3,
  "overallRating": "good",
  "overallComments": ["Minor issues found - easy to fix"],
  "fileReviews": [
    {
      "file": "src/Main.java",
      "issuesCount": 2,
      "issues": [
        {
          "category": "security",
          "severity": "warning",
          "message": "Possible SQL injection risk - use parameterized queries",
          "location": "Line 45"
        },
        {
          "category": "best-practice",
          "severity": "info",
          "message": "Prefer constructor injection over field injection",
          "location": "Line 12"
        }
      ]
    }
  ]
}
```

### Checkpoint Tools (4)

#### 10. `trm.save` - Save Checkpoint

Save current session state as checkpoint.

**Parameters:**
- `sid` (string, required): Session ID
- `label` (string, optional): Checkpoint label (default: "Checkpoint")

**Returns:**
```json
{
  "sessionId": "uuid",
  "checkpointId": "checkpoint-uuid",
  "label": "Before refactoring",
  "timestamp": 1234567890,
  "step": 3,
  "score": 0.85,
  "message": "Checkpoint saved successfully"
}
```

#### 11. `trm.restore` - Restore Checkpoint

Restore session from saved checkpoint.

**Parameters:**
- `sid` (string, required): Session ID
- `checkpointId` (string, required): Checkpoint ID to restore

**Returns:**
```json
{
  "sessionId": "uuid",
  "checkpointId": "checkpoint-uuid",
  "label": "Before refactoring",
  "restoredStep": 3,
  "restoredScore": 0.85,
  "message": "Session restored from checkpoint successfully"
}
```

#### 12. `trm.list` - List Checkpoints

List all checkpoints for a session.

**Parameters:**
- `sid` (string, required): Session ID

**Returns:**
```json
{
  "sessionId": "uuid",
  "count": 2,
  "checkpoints": [
    {
      "checkpointId": "cp-1",
      "label": "After build fix",
      "step": 2,
      "score": 0.75,
      "timestamp": 1234567890,
      "date": "2024-01-20T10:30:00Z"
    },
    {
      "checkpointId": "cp-2",
      "label": "Before refactoring",
      "step": 3,
      "score": 0.85,
      "timestamp": 1234567900,
      "date": "2024-01-20T10:35:00Z"
    }
  ]
}
```

#### 13. `trm.reset` - Reset to Baseline

Reset repository to clean git state.

**Parameters:**
- `sid` (string, required): Session ID
- `commit` (string, optional): Git commit reference (default: "HEAD")

**Returns:**
```json
{
  "sessionId": "uuid",
  "commit": "HEAD",
  "message": "Repository reset to HEAD successfully",
  "sessionReset": true,
  "step": 0,
  "gitOutput": "HEAD is now at abc1234 Initial commit"
}
```

### Advanced Tools (3)

#### 14. `trm.undo` - Undo Last Candidate

Revert the most recent candidate submission.

**Parameters:**
- `sid` (string, required): Session ID

**Returns:**
```json
{
  "sessionId": "uuid",
  "message": "Successfully undid last candidate submission",
  "previousStep": 3,
  "currentStep": 2,
  "filesRestored": 2,
  "restoredFiles": ["src/Main.java", "src/Test.java"],
  "currentScore": 0.75
}
```

#### 15. `trm.lines` - Read File Lines

Read specific line ranges from files.

**Parameters:**
- `sid` (string, required): Session ID
- `path` (string, required): File path relative to repo
- `lines` (string, required): Line range specification (e.g., "1-10,25-30,50")

**Returns:**
```json
{
  "sessionId": "uuid",
  "path": "src/Main.java",
  "totalLines": 100,
  "requestedLines": "1-5,20",
  "returnedLines": 6,
  "lines": [
    {"line": 1, "content": "package com.example;"},
    {"line": 2, "content": ""},
    {"line": 3, "content": "import java.util.List;"},
    {"line": 4, "content": ""},
    {"line": 5, "content": "public class Main {"},
    {"line": 20, "content": "    public static void main(String[] args) {"}
  ]
}
```

#### 16. `trm.fix` - Generate Error Fix

Generate automated fix suggestions for specific errors.

**Parameters:**
- `sid` (string, required): Session ID
- `errorText` (string, required): Error message text to analyze
- `errorType` (string, optional): Error type - "compile", "runtime", "test", "unknown" (default: "unknown")

**Returns:**
```json
{
  "sessionId": "uuid",
  "errorType": "runtime",
  "errorAnalysis": "NullPointerException at line 42 in UserService.java...",
  "fixCount": 2,
  "fixes": [
    {
      "fixId": "null-check",
      "title": "Add null check",
      "description": "Add null check before accessing object: if (obj != null) { ... }",
      "rationale": "Prevents NullPointerException by checking for null values",
      "confidence": 95
    },
    {
      "fixId": "use-optional",
      "title": "Use Optional",
      "description": "Wrap return type in Optional<T> and use .orElse() or .orElseThrow()",
      "rationale": "Modern Java approach to handling potentially null values",
      "confidence": 80
    }
  ]
}
```

## Evaluation Signals

### 1. Build Signal (weight: 0.3)

Executes build command to verify compilation.

**Command Examples:**
- Maven: `mvn compile` or `mvn clean compile`
- Gradle: `gradle build -x test` or `./gradlew compileJava`

**Scoring:**
- Pass: 1.0
- Fail: 0.0

### 2. Test Signal (weight: 0.4)

Runs test suite and parses results.

**Command Examples:**
- Maven: `mvn test` or `mvn verify`
- Gradle: `gradle test` or `./gradlew test`

**Supported Formats:**
- JUnit Surefire: `Tests run: X, Failures: Y, Errors: Z`

**Scoring:**
- Score = passed / total
- Example: 8/10 passed = 0.8

### 3. Lint Signal (weight: 0.1)

Runs code quality checks.

**Command Examples:**
- Checkstyle: `mvn checkstyle:check`
- PMD: `mvn pmd:check`
- SpotBugs: `mvn spotbugs:check`

**Scoring:**
- Pass: 1.0
- Fail: 0.0

### 4. Performance Signal (weight: 0.2)

Runs performance benchmarks.

**Command Examples:**
- JMH: `mvn jmh:run`
- Custom: `time mvn package`

**Supported Formats:**
- JMH: `Score: 123.45 ms/op`
- Time: `Time: 2.5 seconds`
- Duration: `Duration: 150 ms`
- Elapsed: `Elapsed: 0.5 s`

**Scoring:**
- Score = min(1.0, best_value / current_value)
- Lower is better (faster)

## Weighted Scoring

Final score is calculated as:

```
score = (w_build × s_build + w_test × s_test + w_lint × s_lint + w_perf × s_perf) / sum(active_weights)
```

Active weights are those where the signal is configured and executed.

**Example:**
- Build: 1.0 (weight: 0.3) → 0.3
- Test: 0.8 (8/10, weight: 0.4) → 0.32
- Lint: 1.0 (weight: 0.1) → 0.1
- Perf: 0.9 (weight: 0.2) → 0.18

**Final score:** (0.3 + 0.32 + 0.1 + 0.18) / 1.0 = 0.90

## EMA Tracking

Exponential Moving Average smooths score changes:

```
EMA = α × current_score + (1 - α) × previous_ema
```

Default α = 0.9 (90% weight on current score)

**Example:**
- Step 1: score = 0.80, EMA = 0.80
- Step 2: score = 0.90, EMA = 0.9 × 0.90 + 0.1 × 0.80 = 0.89
- Step 3: score = 0.85, EMA = 0.9 × 0.85 + 0.1 × 0.89 = 0.854

## Halting Policy

Iteration halts when one of these conditions is met:

### 1. Success
- `step >= minSteps` (default: 2)
- All tests passing
- `score >= passThreshold` (default: 0.95)

### 2. Plateau
- No improvement in `bestScore` for `patienceNoImprove` steps (default: 3)
- Only checked after `minSteps`

### 3. Limit
- `step >= maxSteps` (default: 12)

## Error Handling

The server provides actionable suggestions for common Java/Spring errors:

**NullPointerException:**
> Add null checks before accessing object members. Consider using Optional<T> for nullable values.

**NoSuchBeanDefinitionException:**
> Add @Component, @Service, @Repository, or @Bean annotation to the class. Ensure component scanning includes the package.

**ClassNotFoundException:**
> Add the missing dependency to pom.xml. Run 'mvn clean install' to update dependencies.

**Compilation Errors:**
> Check imports and ensure the class/method/variable is defined. If it's from a library, add the dependency to pom.xml.

## Development

### Project Structure

```
src/
├── main/
│   ├── java/com/trm/mcp/
│   │   ├── model/           # 11 records (177 tests)
│   │   │   ├── SessionState.java
│   │   │   ├── SessionConfig.java
│   │   │   ├── EvalResult.java
│   │   │   └── ...
│   │   ├── service/         # 5 services (109 tests)
│   │   │   ├── SessionService.java
│   │   │   ├── ScoringService.java
│   │   │   ├── EvaluationService.java
│   │   │   ├── FileOperationService.java
│   │   │   └── ToolService.java
│   │   ├── util/            # 4 utilities (79 tests)
│   │   │   ├── CommandExecutor.java
│   │   │   ├── OutputParser.java
│   │   │   ├── JavaErrorParser.java
│   │   │   └── ParameterTranslator.java
│   │   └── TrmMcpApplication.java
│   └── resources/
│       ├── application.yml
│       └── logback-spring.xml
└── test/                    # 365 tests, >80% coverage
```

### Testing

```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=SessionServiceTest

# Run with coverage
mvn jacoco:report

# Run linter
mvn checkstyle:check

# Format code
mvn fmt:format
```

### Key Design Patterns

1. **Java Records**: All DTOs use immutable records
2. **Spring DI**: Dependency injection for all services
3. **CompletableFuture**: Async command execution
4. **ConcurrentHashMap**: Thread-safe session storage
5. **Strategy Pattern**: Pluggable parsers and evaluators

### Code Quality

- **Tests**: 365 tests, all passing
- **Coverage**: >80% line coverage (JaCoCo)
- **Linting**: Checkstyle with Google Java Style
- **Formatting**: Google Java Format (auto-applied)

## Performance

- **Session Creation**: <10ms
- **File Operations**: <50ms (local filesystem)
- **Command Execution**: Depends on build/test duration
- **Concurrent Sessions**: Supported (thread-safe)

## Troubleshooting

### Build Fails

**Issue:** `mvn compile` fails

**Solution:**
- Check Java version: `java -version` (need 21+)
- Clean and rebuild: `mvn clean compile`
- Check for compilation errors in output

### Tests Don't Parse

**Issue:** Test results not recognized

**Solution:**
- Ensure Surefire format: `Tests run: X, Failures: Y, Errors: Z`
- Check test output: `mvn test -X` (debug mode)
- Verify test framework (JUnit 5 supported)

### Session Not Found

**Issue:** `Session not found: xyz`

**Solution:**
- Check session ID is correct
- Session may have been ended with `trm.end`
- Server restart clears all sessions (in-memory)

### Command Timeout

**Issue:** Commands timing out

**Solution:**
- Increase timeout: `timeout: 300` in `trm.start`
- Check command actually completes
- Use faster build: `mvn compile -T 4` (parallel)

## Limitations

- **In-memory Only**: Sessions not persisted (lost on restart)
- **Single Repository**: One repo per session
- **STDIO Transport**: Currently supports STDIO only
- **JUnit 5**: Primary test framework support
- **Maven/Gradle**: Build tool support

## Contributing

1. Fork the repository
2. Create feature branch: `git checkout -b feature/amazing-feature`
3. Make changes with tests
4. Ensure all tests pass: `mvn test`
5. Run linter: `mvn checkstyle:check`
6. Commit changes: `git commit -m 'feat: add amazing feature'`
7. Push to branch: `git push origin feature/amazing-feature`
8. Open Pull Request

**Commit Convention:**
- `feat:` New feature
- `fix:` Bug fix
- `docs:` Documentation
- `test:` Tests
- `refactor:` Refactoring

## License

This project is licensed under the MIT License.

## Credits & Acknowledgments

This Java/Spring Boot implementation is **heavily inspired by and based on** the original Python implementation:

🙏 **[code_trm_python_mcp](https://github.com/andreahaku/code_trm_python_mcp)** by [@andreahaku](https://github.com/andreahaku)

The core TRM logic, evaluation pipeline, scoring algorithms, and MCP tool design have been adapted from the Python version to work with Java/Spring Boot ecosystems. Key differences include:

- **Language**: Python → Java 21
- **Framework**: FastAPI → Spring Boot 3.2
- **Focus**: General development → Java/Spring Boot projects
- **Test Frameworks**: pytest → JUnit 5, Mockito, Spring Boot Test
- **Build Tools**: Python packaging → Maven/Gradle
- **Error Parsing**: Python errors → Java compilation errors and stack traces
- **Quality Tools**: pylint, mypy → Checkstyle, PMD, SpotBugs

**Special thanks** to Andrea for the original implementation and the TRM concept implementation in the MCP ecosystem!

## References

- **Original TRM Paper**: [arXiv:2510.04871v1](https://arxiv.org/abs/2510.04871)
- **MCP Protocol**: https://modelcontextprotocol.io
- **Python Implementation** (Original): https://github.com/andreahaku/code_trm_python_mcp
- **Spring Boot**: https://spring.io/projects/spring-boot
- **JUnit 5**: https://junit.org/junit5/
- **Maven**: https://maven.apache.org/
- **Gradle**: https://gradle.org/

## Related Projects

- **llm-memory-mcp**: Memory augmentation for LLMs
- **code-analysis-context-python-mcp**: Python code analysis

---

**Last Updated**: 2026-01-21
**Status**: Production Ready (v0.1.0)
**Java Version**: 21+
**Spring Boot Version**: 3.2.1

**Tests**: 365 passing | **Coverage**: >80% | **Build**: ✅ Passing
