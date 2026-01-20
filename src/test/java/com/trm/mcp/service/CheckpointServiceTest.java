package com.trm.mcp.service;

import static org.junit.jupiter.api.Assertions.*;

import com.trm.mcp.model.Checkpoint;
import com.trm.mcp.model.HaltConfig;
import com.trm.mcp.model.SessionConfig;
import com.trm.mcp.model.SessionState;
import com.trm.mcp.model.WeightsConfig;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for CheckpointService. */
class CheckpointServiceTest {

  private CheckpointService checkpointService;
  private SessionState testSession;

  @BeforeEach
  void setUp() {
    checkpointService = new CheckpointService();

    // Create test session
    WeightsConfig weights = WeightsConfig.defaults();
    HaltConfig halt = HaltConfig.defaults();
    SessionConfig config =
        new SessionConfig(
            "/tmp/test-repo", "mvn compile", "mvn test", null, null, weights, halt, 120, 0.9);
    testSession = SessionState.create("test-session", config);
  }

  @Test
  void saveCheckpoint_shouldStoreCheckpoint() {
    Checkpoint checkpoint = Checkpoint.create("Test checkpoint", testSession);

    checkpointService.saveCheckpoint("test-session", checkpoint);

    Optional<Checkpoint> retrieved =
        checkpointService.getCheckpoint("test-session", checkpoint.checkpointId());
    assertTrue(retrieved.isPresent());
    assertEquals(checkpoint.checkpointId(), retrieved.get().checkpointId());
    assertEquals("Test checkpoint", retrieved.get().label());
  }

  @Test
  void saveCheckpoint_shouldAllowMultipleCheckpoints() {
    Checkpoint cp1 = Checkpoint.create("Checkpoint 1", testSession);
    Checkpoint cp2 = Checkpoint.create("Checkpoint 2", testSession);

    checkpointService.saveCheckpoint("test-session", cp1);
    checkpointService.saveCheckpoint("test-session", cp2);

    List<Checkpoint> checkpoints = checkpointService.listCheckpoints("test-session");
    assertEquals(2, checkpoints.size());
  }

  @Test
  void getCheckpoint_shouldReturnEmptyForNonexistent() {
    Optional<Checkpoint> result = checkpointService.getCheckpoint("test-session", "nonexistent-id");
    assertTrue(result.isEmpty());
  }

  @Test
  void getCheckpoint_shouldReturnEmptyForNullSessionId() {
    Optional<Checkpoint> result = checkpointService.getCheckpoint(null, "some-id");
    assertTrue(result.isEmpty());
  }

  @Test
  void getCheckpoint_shouldReturnEmptyForNullCheckpointId() {
    Optional<Checkpoint> result = checkpointService.getCheckpoint("test-session", null);
    assertTrue(result.isEmpty());
  }

  @Test
  void listCheckpoints_shouldReturnEmptyForNonexistentSession() {
    List<Checkpoint> checkpoints = checkpointService.listCheckpoints("nonexistent-session");
    assertTrue(checkpoints.isEmpty());
  }

  @Test
  void listCheckpoints_shouldReturnEmptyForNullSessionId() {
    List<Checkpoint> checkpoints = checkpointService.listCheckpoints(null);
    assertTrue(checkpoints.isEmpty());
  }

  @Test
  void listCheckpoints_shouldReturnAllCheckpoints() {
    Checkpoint cp1 = Checkpoint.create("CP1", testSession);
    Checkpoint cp2 = Checkpoint.create("CP2", testSession);
    Checkpoint cp3 = Checkpoint.create("CP3", testSession);

    checkpointService.saveCheckpoint("test-session", cp1);
    checkpointService.saveCheckpoint("test-session", cp2);
    checkpointService.saveCheckpoint("test-session", cp3);

    List<Checkpoint> checkpoints = checkpointService.listCheckpoints("test-session");
    assertEquals(3, checkpoints.size());
  }

  @Test
  void deleteCheckpoint_shouldRemoveCheckpoint() {
    Checkpoint checkpoint = Checkpoint.create("To delete", testSession);
    checkpointService.saveCheckpoint("test-session", checkpoint);

    boolean deleted = checkpointService.deleteCheckpoint("test-session", checkpoint.checkpointId());
    assertTrue(deleted);

    Optional<Checkpoint> retrieved =
        checkpointService.getCheckpoint("test-session", checkpoint.checkpointId());
    assertTrue(retrieved.isEmpty());
  }

  @Test
  void deleteCheckpoint_shouldReturnFalseForNonexistent() {
    boolean deleted = checkpointService.deleteCheckpoint("test-session", "nonexistent-id");
    assertFalse(deleted);
  }

  @Test
  void deleteCheckpoint_shouldReturnFalseForNullSessionId() {
    boolean deleted = checkpointService.deleteCheckpoint(null, "some-id");
    assertFalse(deleted);
  }

  @Test
  void deleteCheckpoint_shouldReturnFalseForNullCheckpointId() {
    boolean deleted = checkpointService.deleteCheckpoint("test-session", null);
    assertFalse(deleted);
  }

  @Test
  void deleteAllCheckpoints_shouldRemoveAllForSession() {
    Checkpoint cp1 = Checkpoint.create("CP1", testSession);
    Checkpoint cp2 = Checkpoint.create("CP2", testSession);

    checkpointService.saveCheckpoint("test-session", cp1);
    checkpointService.saveCheckpoint("test-session", cp2);

    checkpointService.deleteAllCheckpoints("test-session");

    List<Checkpoint> checkpoints = checkpointService.listCheckpoints("test-session");
    assertTrue(checkpoints.isEmpty());
  }

  @Test
  void deleteAllCheckpoints_shouldHandleNullSessionId() {
    assertDoesNotThrow(() -> checkpointService.deleteAllCheckpoints(null));
  }

  @Test
  void getCheckpointCount_shouldReturnCorrectCount() {
    assertEquals(0, checkpointService.getCheckpointCount("test-session"));

    Checkpoint cp1 = Checkpoint.create("CP1", testSession);
    Checkpoint cp2 = Checkpoint.create("CP2", testSession);

    checkpointService.saveCheckpoint("test-session", cp1);
    assertEquals(1, checkpointService.getCheckpointCount("test-session"));

    checkpointService.saveCheckpoint("test-session", cp2);
    assertEquals(2, checkpointService.getCheckpointCount("test-session"));
  }

  @Test
  void getCheckpointCount_shouldReturnZeroForNullSessionId() {
    assertEquals(0, checkpointService.getCheckpointCount(null));
  }

  @Test
  void getCheckpointSummaries_shouldReturnSummaryMaps() {
    Checkpoint checkpoint = Checkpoint.create("Test checkpoint", testSession);
    checkpointService.saveCheckpoint("test-session", checkpoint);

    List<Map<String, Object>> summaries = checkpointService.getCheckpointSummaries("test-session");

    assertEquals(1, summaries.size());
    Map<String, Object> summary = summaries.get(0);
    assertEquals(checkpoint.checkpointId(), summary.get("checkpointId"));
    assertEquals("Test checkpoint", summary.get("label"));
    assertEquals(0, summary.get("step"));
  }

  @Test
  void clearAll_shouldRemoveAllCheckpoints() {
    Checkpoint cp1 = Checkpoint.create("CP1", testSession);
    Checkpoint cp2 = Checkpoint.create("CP2", testSession);

    checkpointService.saveCheckpoint("session1", cp1);
    checkpointService.saveCheckpoint("session2", cp2);

    checkpointService.clearAll();

    assertEquals(0, checkpointService.getCheckpointCount("session1"));
    assertEquals(0, checkpointService.getCheckpointCount("session2"));
  }

  @Test
  void checkpointService_shouldBeThreadSafe() throws InterruptedException {
    // Create multiple threads saving checkpoints concurrently
    Thread t1 =
        new Thread(
            () -> {
              for (int i = 0; i < 10; i++) {
                Checkpoint cp = Checkpoint.create("T1-CP" + i, testSession);
                checkpointService.saveCheckpoint("test-session", cp);
              }
            });

    Thread t2 =
        new Thread(
            () -> {
              for (int i = 0; i < 10; i++) {
                Checkpoint cp = Checkpoint.create("T2-CP" + i, testSession);
                checkpointService.saveCheckpoint("test-session", cp);
              }
            });

    t1.start();
    t2.start();
    t1.join();
    t2.join();

    // Should have 20 checkpoints total
    assertEquals(20, checkpointService.getCheckpointCount("test-session"));
  }
}
