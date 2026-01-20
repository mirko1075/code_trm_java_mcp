# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**code_trm_java_mcp** is a TRM (Test-time Recursive Memory) MCP server implemented in Java, specifically designed for iterative code refinement in Spring Boot enterprise applications and microservices.

### Core Concept

This server implements a recursive improvement cycle:
1. **LLM (optimizer)** proposes code changes via MCP tools
2. **Server (critic)** evaluates changes using multi-signal evaluation
3. **Weighted scoring** with EMA tracking measures improvement
4. **Halting policy** determines when to stop iterating

### Key Differentiator

Unlike the TypeScript version (`code_trm_mcp`), this implementation is **Java/Spring Boot-focused** with special support for:
- Spring Boot REST APIs and microservices
- Java error parsing (stack traces and compilation errors)
- JUnit 5, Spring Boot Test, and Mockito integration
- Bean validation and data integrity checks
- Java-specific quality tools (Checkstyle, PMD, SpotBugs, SonarLint)

## Development Commands

### Building the Project

```bash
# Build with Maven
mvn clean install

# Build with Gradle
./gradlew clean build

# Skip tests during build
mvn clean install -DskipTests
./gradlew clean build -x test
```

### Running the Server

```bash
# Development mode with Maven
mvn spring-boot:run

# Development mode with Gradle
./gradlew bootRun

# After building JAR
java -jar target/code-trm-java-mcp-0.1.0.jar

# Or with executable JAR
./target/code-trm-java-mcp-0.1.0.jar
```

### Testing and Quality Checks

```bash
# Run all tests
mvn test
./gradlew test

# Run specific test class
mvn test -Dtest=EvaluationServiceTest
./gradlew test --tests EvaluationServiceTest

# Run tests with coverage
mvn test jacoco:report
./gradlew test jacocoTestReport

# Format code (Google Java Format)
mvn fmt:format
./gradlew googleJavaFormat

# Check code style (Checkstyle)
mvn checkstyle:check
./gradlew checkstyleMain

# Static analysis (SpotBugs)
mvn spotbugs:check
./gradlew spotbugsMain

# PMD analysis
mvn pmd:check
./gradlew pmdMain
```

### MCP Configuration

Add to your MCP client (e.g., Claude Code) configuration:

```json
{
  "mcpServers": {
    "code-trm-java": {
      "command": "java",
      "args": ["-jar", "/path/to/code-trm-java-mcp-0.1.0.jar"]
    }
  }
}
```

Or using Maven/Gradle:

```json
{
  "mcpServers": {
    "code-trm-java": {
      "command": "mvn",
      "args": ["spring-boot:run"],
      "cwd": "/path/to/code-trm-java-mcp"
    }
  }
}
```

## Architecture

### High-Level Data Flow

```
┌─────────────────────────────────────────────────────────────┐
│                      LLM Client                              │
│         (Claude Code / Cursor / Codex CLI)                  │
│                                                              │
│  • Proposes code changes (optimizer role)                   │
│  • Submits candidates via MCP tools                         │
│  • Interprets feedback and iterates                         │
└────────────────────┬────────────────────────────────────────┘
                     │ MCP Protocol
                     ▼
┌─────────────────────────────────────────────────────────────┐
│              TRM Java MCP Server                            │
│                (Spring Boot Application)                     │
│                                                              │
│  Session State:                                             │
│  • Current score, EMA, best score                           │
│  • Test results, build status, bean validation              │
│  • Improvement streak tracking                              │
│  • History of evaluations                                   │
│  • Candidate snapshots (for undo)                           │
│                                                              │
│  Evaluation Pipeline:                                       │
│  1. Apply candidate changes                                 │
│  2. Run: build → test → lint → perf                         │
│  3. Parse outputs, extract signals                          │
│  4. Compute weighted score                                  │
│  5. Update EMA and improvement tracking                     │
│  6. Check halting policy                                    │
│  7. Return structured feedback                              │
└────────────────────┬────────────────────────────────────────┘
                     │ Shell Commands (Maven/Gradle)
                     ▼
┌─────────────────────────────────────────────────────────────┐
│              Target Java Spring Boot Project                │
│                                                              │
│  • Source code files (.java)                                │
│  • Bean validation and entity constraints                   │
│  • Test framework (JUnit 5, Spring Boot Test, Mockito)      │
│  • Quality tools (Checkstyle, PMD, SpotBugs)                │
│  • Performance benchmarks (JMH)                             │
│  • REST APIs, services, repositories                        │
└─────────────────────────────────────────────────────────────┘
```

### Core Components

#### 1. MCP Server Layer (`src/main/java/com/trm/mcp/server/McpServer.java`)

**Entry point** for all MCP protocol communication using Spring Boot.

- Handles 16 tools via service methods
- Uses `ParameterTranslator` to convert short → long parameter names for token efficiency
- Routes tool calls to specialized service handlers

**Key handler pattern:**
```java
@Service
public class ToolHandler {

    public List<TextContent> handleToolCall(String name, Map<String, Object> arguments) {
        // 1. Translate short params to long params
        Map<String, Object> args = parameterTranslator.translate(name, arguments);

        // 2. Route to specific handler
        return switch (name) {
            case "trm.start" -> handleStartSession(args);
            case "trm.submit" -> handleSubmitCandidate(args);
            // ... etc
            default -> throw new IllegalArgumentException("Unknown tool: " + name);
        };
    }
}
```

#### 2. Type System (`src/main/java/com/trm/mcp/model/`)

**All data structures use Java records or POJOs** for type safety and immutability.

Key types:
- `SessionState`: Complete session state (includes config, step, scores, history)
- `EvalResult`: Single evaluation result with scores and feedback
- `WeightsConfig`: Evaluation signal weights (build, test, lint, perf)
- `HaltConfig`: Halting policy (maxSteps, passThreshold, patienceNoImprove)
- `TestResults`, `PerfResults`: Parsed evaluation signals
- `CandidateSnapshot`: For undo functionality

**Pattern:** Use Java records for immutable data transfer objects. When modifying, maintain immutability patterns.

```java
public record SessionState(
    String sessionId,
    SessionConfig config,
    int step,
    double emaScore,
    double bestScore,
    List<EvalResult> history
) {}
```

#### 3. Parameter Translation (`src/main/java/com/trm/mcp/util/ParameterTranslator.java`)

**Token optimization layer** - MCP tools use short parameter names, internal code uses descriptive names.

Mapping examples:

- `sid` → `sessionId`
- `repo` → `repoPath`
- `build` → `buildCmd`
- `bench` → `perfCmd`

When adding new tools, add translation here.

```java
@Component
public class ParameterTranslator {
    public Map<String, Object> translate(String toolName, Map<String, Object> args) {
        return switch (toolName) {
            case "trm.start" -> translateStartParams(args);
            case "trm.submit" -> translateSubmitParams(args);
            default -> args;
        };
    }
}
```

#### 4. Evaluation Pipeline (`src/main/java/com/trm/mcp/service/EvaluationService.java`)

**Core evaluation logic** that runs after each candidate submission.

Flow in `runEvaluation()`:

1. Run build (Maven/Gradle compilation) → `okBuild: boolean`
2. Run tests (JUnit, Spring Boot Test) → `TestResults(passed, failed, total)`
3. Run lint (Checkstyle/PMD/SpotBugs) → `okLint: boolean`
4. Run performance benchmark (JMH) → `PerfResults(value, unit)`
5. Calculate weighted score via `ScoringService.calculateWeightedScore()`
6. Update EMA via `ScoringService.updateEmaScore()`
7. Check halting via `ScoringService.shouldHaltIteration()`
8. Update session state and return `EvalResult`

**Important:** Commands run in the target repo directory with configurable timeout using `ProcessBuilder`.

#### 5. Scoring & Halting (`src/main/java/com/trm/mcp/service/ScoringService.java`)

**Three key methods:**

1. **`calculateWeightedScore()`**: Computes weighted average in [0, 1]

   ```java
   score = (w.build * sBuild + w.test * sTests +
            w.lint * sLint + w.perf * sPerf) / sumWeights

   where:
     sBuild = 1 if pass, 0 otherwise
     sTests = passed / total
     sLint = 1 if pass, 0 otherwise
     sPerf = best / current (normalized, lower is better)
   ```

2. **`updateEmaScore()`**: EMA = alpha * current + (1 - alpha) * prevEma

3. **`shouldHaltIteration()`**: Returns HaltDecision (boolean, reasons) based on:
   - **Success**: step >= minSteps AND tests pass AND score >= threshold
   - **Plateau**: no improvement for patience steps
   - **Limit**: reached maxSteps

#### 6. Session Management (`src/main/java/com/trm/mcp/service/SessionService.java`)

Session storage using Spring-managed in-memory storage:

- `ConcurrentHashMap<String, SessionState>` for thread-safe session storage
- `createSession()`, `getSession()`, `deleteSession()`
- Sessions persist only during server runtime (no disk persistence)
- Optional: Can be extended with Redis/database for distributed deployments

```java
@Service
public class SessionService {
    private final ConcurrentHashMap<String, SessionState> sessions = new ConcurrentHashMap<>();

    public SessionState createSession(SessionConfig config) {
        String id = UUID.randomUUID().toString();
        SessionState state = new SessionState(id, config, 0, 0.0, 0.0, new ArrayList<>());
        sessions.put(id, state);
        return state;
    }
}
```

#### 7. Java Error Parsing (`src/main/java/com/trm/mcp/util/JavaErrorParser.java`)

Parses Java compilation errors, stack traces, and quality tool output:

- **Compilation error parsing**: Extracts error type, message, file, line number
- **Stack trace parsing**: Extracts exception type, message, causal chain
- **Actionable suggestions**:
  - `ClassNotFoundException` → "Add dependency or check classpath"
  - `NoSuchBeanDefinitionException` → "Add @Component/@Bean annotation"
  - `NullPointerException` → "Add null checks or use Optional"
  - `IllegalArgumentException` → "Validate method arguments"
- **Quality tool parsing**: Handles Checkstyle, PMD, SpotBugs XML/text output

Use `formatErrorForLlm()` to generate user-friendly error messages.

#### 8. Test & Performance Parsing (`src/main/java/com/trm/mcp/util/OutputParser.java`)

Extracts signals from command output:

- `parseTestOutput()`: JUnit XML reports, Surefire/Failsafe reports
- `parseBuildOutput()`: Maven/Gradle compilation output
- `parsePerformanceMetric()`: JMH JSON output, custom benchmark results

### Tool Schema Design (`src/main/java/com/trm/mcp/model/ToolSchema.java`)

**16 MCP tools** organized as:

- **Core** (6): start, submit, read, state, halt, end
- **Enhancement** (3): validate, suggest, review
- **Checkpoint** (4): save, restore, list, reset
- **Advanced** (3): undo, lines, fix

All schemas use short parameter names for token efficiency. Descriptions are concise.

```java
public record ToolSchema(
    String name,
    String description,
    Map<String, Object> inputSchema
) {}
```

## Implementation Status

### ✅ Fully Implemented

- Core types and data structures (src/main/java/com/trm/mcp/model/)
- Session management (src/main/java/com/trm/mcp/service/SessionService.java)
- Scoring and EMA tracking (src/main/java/com/trm/mcp/service/ScoringService.java)
- Evaluation pipeline (src/main/java/com/trm/mcp/service/EvaluationService.java)
- Java error parser with suggestions (src/main/java/com/trm/mcp/util/JavaErrorParser.java)
- Test output parsers (src/main/java/com/trm/mcp/util/OutputParser.java)
- Command execution utilities (src/main/java/com/trm/mcp/util/CommandExecutor.java)
- MCP server with 16 tool handlers (src/main/java/com/trm/mcp/server/McpServer.java)
- Parameter translation layer (src/main/java/com/trm/mcp/util/ParameterTranslator.java)

### 🚧 To Be Implemented

The following have placeholder handlers that return "not implemented yet":

- **File patching** (src/main/java/com/trm/mcp/patcher/): Apply diffs/patches/edits to files
- **Candidate validation** (trm.validate): Dry-run before applying
- **Checkpoint management** (trm.save/restore/list): Save/restore session state
- **Baseline reset** (trm.reset): Reset repo to git baseline
- **Undo** (trm.undo): Revert last candidate
- **AI suggestions** (trm.fix, trm.suggest): Generate fix candidates
- **PR review** (trm.review): Analyze pull requests
- **Code analysis** (src/main/java/com/trm/mcp/analyzer/): For generating suggestions
- **File line reading** (trm.lines): Read specific line ranges

When implementing these, follow the existing Spring Boot service patterns.

## Spring Boot Application Focus

### Evaluation Signals

**1. Build (default weight: 0.3)**

- Maven compilation (`mvn clean compile`)
- Gradle compilation (`./gradlew clean build -x test`)
- Annotation processing validation
- Bean definition validation
- Example: `mvn clean compile -DskipTests`

**2. Tests (default weight: 0.4)**

- JUnit 5 with XML reports (`mvn test`)
- Spring Boot Test integration tests
- Mockito unit tests
- Parses passed/failed/total from Surefire/Failsafe reports
- Binary pass/fail for halting logic
- Example: `mvn test -Dtest=**/*Test`

**3. Lint (default weight: 0.1)**

- Checkstyle for code style compliance
- PMD for code quality issues
- SpotBugs for bug detection
- SonarLint for code smells
- Example: `mvn checkstyle:check pmd:check spotbugs:check`

**4. Performance (default weight: 0.2)**

- JMH (Java Microbenchmark Harness) benchmarks
- Spring Boot actuator metrics
- Response time profiling
- Memory usage analysis
- Normalized scoring (best/current)
- Example: `mvn clean test -Pbenchmark`

### Weight Configuration

Adjust weights based on task priority:

- **API correctness**: Increase `test` weight (e.g., 0.6)
- **Build stability**: Increase `build` weight (e.g., 0.5)
- **Performance optimization**: Increase `perf` weight (e.g., 0.4)
- **Code quality**: Increase `lint` weight (e.g., 0.3)

Weights don't need to sum to 1.0 - they're normalized automatically.

## How to Extend

### Adding a New Tool

Follow this 4-step pattern:

1. **Define schema** in `src/main/java/com/trm/mcp/model/ToolSchemas.java`:

   ```java
   @Component
   public class ToolSchemas {
       public ToolSchema newTool() {
           return new ToolSchema(
               "trm.newTool",
               "Short description",
               Map.of(
                   "type", "object",
                   "properties", Map.of(
                       "sid", Map.of("type", "string", "description", "Session ID")
                   ),
                   "required", List.of("sid")
               )
           );
       }
   }
   ```

2. **Add parameter translation** in `src/main/java/com/trm/mcp/util/ParameterTranslator.java`:

   ```java
   @Component
   public class ParameterTranslator {
       public Map<String, Object> translate(String toolName, Map<String, Object> args) {
           return switch (toolName) {
               case "trm.newTool" -> translateNewTool(args);
               // ... other cases
               default -> args;
           };
       }

       private Map<String, Object> translateNewTool(Map<String, Object> args) {
           Map<String, Object> translated = new HashMap<>();
           translated.put("sessionId", args.get("sid"));
           // ... map short → long names
           return translated;
       }
   }
   ```

3. **Implement handler** in a service class:

   ```java
   @Service
   public class NewToolService {
       private final SessionService sessionService;

       public List<TextContent> handleNewTool(Map<String, Object> args) {
           String sessionId = (String) args.get("sessionId");
           SessionState session = sessionService.getSession(sessionId);

           if (session == null) {
               return List.of(new TextContent("text",
                   "{\"error\": \"Session not found\"}"));
           }

           // Implementation
           Map<String, Object> result = Map.of("key", "value");
           return List.of(new TextContent("text", toJson(result)));
       }
   }
   ```

4. **Route in main handler** in `McpServer.java`:

   ```java
   @Service
   public class ToolHandler {
       public List<TextContent> handleToolCall(String name, Map<String, Object> arguments) {
           Map<String, Object> args = parameterTranslator.translate(name, arguments);

           return switch (name) {
               case "trm.newTool" -> newToolService.handleNewTool(args);
               // ... other cases
               default -> throw new IllegalArgumentException("Unknown tool: " + name);
           };
       }
   }
   ```

### Adding New Evaluation Signal

Example: Adding security scanning

1. **Update `WeightsConfig`** record in `src/main/java/com/trm/mcp/model/WeightsConfig.java`:

   ```java
   public record WeightsConfig(
       double build,
       double test,
       double lint,
       double perf,
       double security  // New signal
   ) {
       public static WeightsConfig defaults() {
           return new WeightsConfig(0.3, 0.4, 0.1, 0.2, 0.1);
       }
   }
   ```

2. **Update scoring** in `src/main/java/com/trm/mcp/service/ScoringService.java`:

   ```java
   @Service
   public class ScoringService {
       public double calculateWeightedScore(
           Boolean okBuild,
           TestResults testResults,
           Boolean okLint,
           PerfResults perfResults,
           Boolean okSecurity,  // New parameter
           WeightsConfig weights
       ) {
           List<Double> components = new ArrayList<>();
           double totalWeight = 0.0;

           // ... existing signal calculations

           // Security signal
           if (okSecurity != null) {
               double sSecurity = okSecurity ? 1.0 : 0.0;
               components.add(weights.security() * sSecurity);
               totalWeight += weights.security();
           }

           return components.stream().mapToDouble(Double::doubleValue).sum() / totalWeight;
       }
   }
   ```

3. **Add command execution** in `src/main/java/com/trm/mcp/service/EvaluationService.java`:

   ```java
   @Service
   public class EvaluationService {
       public EvalResult runEvaluation(SessionState session) {
           List<String> feedback = new ArrayList<>();
           // ... existing signals

           // 5. Run security scan
           Boolean okSecurity = null;
           if (session.config().securityCmd() != null) {
               CommandResult result = commandExecutor.execute(
                   session.config().securityCmd(),
                   session.config().repoPath(),
                   session.config().timeout()
               );
               okSecurity = result.isSuccess();
               feedback.add(okSecurity ? "✅ Security scan passed" : "❌ Security issues found");
           }

           // Update score calculation
           double score = scoringService.calculateWeightedScore(
               okBuild, testResults, okLint, perfResults,
               okSecurity,  // Pass new parameter
               session.config().weights()
           );

           // ... rest of evaluation
       }
   }
   ```

4. **Update `SessionConfig`** record in `src/main/java/com/trm/mcp/model/SessionConfig.java`:

   ```java
   public record SessionConfig(
       String repoPath,
       String buildCmd,
       String testCmd,
       String lintCmd,
       String perfCmd,
       String securityCmd,  // New field
       WeightsConfig weights,
       HaltConfig halt,
       int timeout
   ) {}
   ```

## Key Implementation Patterns

### 1. Command Execution with ProcessBuilder

All shell commands must use `CommandExecutor` service:

```java
@Service
public class CommandExecutor {
    public CommandResult execute(String command, Path workingDir, int timeoutSec) {
        try {
            ProcessBuilder pb = new ProcessBuilder()
                .command("sh", "-c", command)
                .directory(workingDir.toFile())
                .redirectErrorStream(false);

            Process process = pb.start();
            boolean finished = process.waitFor(timeoutSec, TimeUnit.SECONDS);

            if (!finished) {
                process.destroy();
                throw new TimeoutException("Command timed out");
            }

            String stdout = new String(process.getInputStream().readAllBytes());
            String stderr = new String(process.getErrorStream().readAllBytes());
            int exitCode = process.exitValue();

            return new CommandResult(exitCode == 0, stdout, stderr, exitCode);
        } catch (Exception e) {
            return new CommandResult(false, "", e.getMessage(), -1);
        }
    }
}
```

### 2. Error Handling

All handlers should catch exceptions and return error JSON:

```java
@Service
public class ToolHandler {
    public List<TextContent> handleTool(Map<String, Object> args) {
        try {
            // Handler logic
            Map<String, Object> result = processRequest(args);
            return List.of(new TextContent("text", objectMapper.writeValueAsString(result)));
        } catch (Exception e) {
            Map<String, String> error = Map.of("error", e.getMessage());
            return List.of(new TextContent("text", toJson(error)));
        }
    }
}
```

### 3. Session Validation

Always validate session exists:

```java
@Service
public class BaseToolHandler {
    protected SessionState validateSession(String sessionId) {
        SessionState session = sessionService.getSession(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        return session;
    }
}
```

### 4. Record Usage

Prefer Java records for immutable data structures:

```java
// Good - Immutable record
public record MyResult(
    double value,
    String message
) {}

MyResult result = new MyResult(0.95, "Success");

// Avoid - Mutable classes for DTOs
public class MyResult {
    private double value;
    private String message;
    // getters/setters...
}
```

### 5. Output Parsing

Use dedicated parser services for consistency:

```java
@Service
public class OutputParser {
    public TestResults parseTestOutput(String output, String framework) {
        // Parse JUnit XML or Surefire reports
        if ("junit".equals(framework)) {
            return parseJunitXml(output);
        }
        return null;
    }

    public Double parsePerformanceMetric(String output) {
        // Extract numeric values from JMH JSON output
        Pattern pattern = Pattern.compile("Score:\\s+(\\d+\\.?\\d*)");
        Matcher matcher = pattern.matcher(output);
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1));
        }
        return null;
    }
}
```

### 6. Dependency Injection

Always use Spring's dependency injection:

```java
@Service
public class EvaluationService {
    private final SessionService sessionService;
    private final ScoringService scoringService;
    private final CommandExecutor commandExecutor;

    // Constructor injection (preferred)
    public EvaluationService(
        SessionService sessionService,
        ScoringService scoringService,
        CommandExecutor commandExecutor
    ) {
        this.sessionService = sessionService;
        this.scoringService = scoringService;
        this.commandExecutor = commandExecutor;
    }
}
```

## Common Development Tasks

### Debugging Session State

Sessions are stored in `SessionService`:

```java
@Service
public class DebugController {
    private final SessionService sessionService;

    @GetMapping("/debug/sessions")
    public Map<String, SessionState> getAllSessions() {
        return sessionService.getAllSessions();
    }

    @GetMapping("/debug/session/{id}")
    public SessionState getSession(@PathVariable String id) {
        SessionState session = sessionService.getSession(id);
        if (session != null) {
            System.out.println("Step: " + session.step() +
                             ", Score: " + session.emaScore());
        }
        return session;
    }
}
```

### Testing a Single Tool

```java
@SpringBootTest
class ToolHandlerTest {
    @Autowired
    private ToolHandler toolHandler;

    @Test
    void testStartSession() {
        Map<String, Object> args = Map.of(
            "repo", "/path/to/project",
            "test", "mvn test",
            "halt", Map.of(
                "max", 5,
                "threshold", 0.9,
                "patience", 2
            )
        );

        List<TextContent> result = toolHandler.handleToolCall("trm.start", args);
        System.out.println(result.get(0).text());

        assertNotNull(result);
        assertFalse(result.isEmpty());
    }
}
```

### Examining Evaluation Results

```java
@Service
public class EvaluationInspector {
    private final SessionService sessionService;

    public void inspectLastEvaluation(String sessionId) {
        SessionState session = sessionService.getSession(sessionId);
        if (session != null && !session.history().isEmpty()) {
            EvalResult lastEval = session.history().get(session.history().size() - 1);
            System.out.println("Score: " + lastEval.score());
            System.out.println("Feedback: " + lastEval.feedback());
            System.out.println("Should halt: " + lastEval.shouldHalt());
            System.out.println("Reasons: " + lastEval.reasons());
        }
    }
}
```

### Running Integration Tests

```java
@SpringBootTest
@AutoConfigureMockMvc
class IntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void testFullEvaluationCycle() throws Exception {
        // Start session
        String startResponse = mockMvc.perform(post("/tools/trm.start")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"repo\":\"/path\",\"test\":\"mvn test\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        // Extract session ID and continue workflow
        Map<String, Object> session = objectMapper.readValue(startResponse, Map.class);
        String sessionId = (String) session.get("sessionId");

        // Submit candidate
        mockMvc.perform(post("/tools/trm.submit")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"sid\":\"" + sessionId + "\",\"changes\":[...]}"))
            .andExpect(status().isOk());
    }
}
```

## Key Differences from TypeScript Version

| Feature | TypeScript (code_trm_mcp) | Java (code_trm_java_mcp) |
|---------|---------------------------|--------------------------|
| **Language** | TypeScript/JavaScript | Java |
| **Focus** | General web dev | Enterprise Spring Boot apps |
| **Build signal** | TypeScript compilation | Maven/Gradle compilation |
| **Test frameworks** | Jest, Vitest | JUnit 5, Spring Boot Test, Mockito |
| **Linting** | ESLint | Checkstyle, PMD, SpotBugs |
| **Error parsing** | TS errors (TS2304, etc.) | Java compilation errors, stack traces |
| **File types** | .ts, .js, .tsx, .jsx | .java |
| **Dependencies** | npm packages | Maven/Gradle dependencies |
| **Concurrency** | async/await | CompletableFuture, Spring async |
| **Type system** | TypeScript interfaces | Java records, interfaces |
| **DI framework** | None (or manual) | Spring Framework |
| **Data structures** | Plain objects, classes | Records, POJOs with annotations |

## Tips for Development

1. **Read before modifying**: Always read existing code to understand Spring Boot patterns
2. **Maintain parameter translation**: Keep short names in MCP layer, camelCase names internally
3. **Use Java records**: Prefer immutable records for DTOs and value objects
4. **Leverage Spring DI**: Use constructor injection for all dependencies
5. **Parse output carefully**: JUnit XML and Maven/Gradle output have specific formats
6. **Configure weights thoughtfully**: Adjust for task (testing vs build vs performance)
7. **EMA smoothing**: Helps avoid score noise, alpha typically 0.9
8. **Halting policy**: Prevents infinite loops, typical maxSteps: 12, threshold: 0.95
9. **Token efficiency**: Short parameter names in MCP tools save tokens
10. **Error feedback**: Provide actionable suggestions using `JavaErrorParser`
11. **Thread safety**: Use `ConcurrentHashMap` for session storage
12. **Async execution**: Consider `@Async` and `CompletableFuture` for long-running operations
13. **Bean validation**: Use `@Valid` and constraint annotations for input validation
14. **Logging**: Use SLF4J with Logback for consistent logging
15. **Testing**: Write both unit tests (Mockito) and integration tests (Spring Boot Test)

## Useful References

- Original TRM paper: arXiv:2510.04871v1
- MCP protocol: <https://modelcontextprotocol.io>
- TypeScript version: <https://github.com/andreahaku/code_trm_mcp>
- Spring Boot documentation: <https://spring.io/projects/spring-boot>
- JUnit 5 documentation: <https://junit.org/junit5/docs/current/user-guide/>
- Maven documentation: <https://maven.apache.org/guides/>
- Gradle documentation: <https://docs.gradle.org/current/userguide/userguide.html>
- Checkstyle rules: <https://checkstyle.sourceforge.io/>
- PMD rules: <https://pmd.github.io/>
- SpotBugs documentation: <https://spotbugs.github.io/>
- JMH (Java Microbenchmark Harness): <https://openjdk.org/projects/code-tools/jmh/>

## Spring Boot Specific Considerations

### Application Properties

Configure MCP server settings in `application.yml`:

```yaml
trm:
  mcp:
    max-sessions: 100
    default-timeout: 120
    ema-alpha: 0.9
  evaluation:
    default-weights:
      build: 0.3
      test: 0.4
      lint: 0.1
      perf: 0.2
  halting:
    max-steps: 12
    threshold: 0.95
    patience: 3
```

### Bean Configuration

Define common beans in a configuration class:

```java
@Configuration
public class TrmConfiguration {
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
            .setSerializationInclusion(JsonInclude.Include.NON_NULL)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Bean
    public ExecutorService commandExecutor() {
        return Executors.newFixedThreadPool(10);
    }
}
```

### Logging Configuration

Use SLF4J with structured logging:

```java
@Service
public class EvaluationService {
    private static final Logger log = LoggerFactory.getLogger(EvaluationService.class);

    public EvalResult runEvaluation(SessionState session) {
        log.info("Starting evaluation for session: {}", session.sessionId());
        log.debug("Session config: {}", session.config());

        // Evaluation logic

        log.info("Evaluation complete. Score: {}", result.score());
        return result;
    }
}
```

---

**Last Updated**: 2026-01-20
**Status**: Planning - Architecture defined, implementation pending
**Java Version**: 17+
**Spring Boot Version**: 3.2+
