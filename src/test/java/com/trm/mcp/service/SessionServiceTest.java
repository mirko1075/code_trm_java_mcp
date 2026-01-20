package com.trm.mcp.service;

import static org.assertj.core.api.Assertions.*;

import com.trm.mcp.model.SessionConfig;
import com.trm.mcp.model.SessionState;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SessionServiceTest {

  private SessionService sessionService;
  private SessionConfig defaultConfig;

  @BeforeEach
  void setUp() {
    sessionService = new SessionService();
    defaultConfig = SessionConfig.withDefaults("/path/to/repo", "mvn compile", "mvn test");
  }

  @Test
  void createSession_shouldGenerateIdAndStoreSession() {
    SessionState session = sessionService.createSession(defaultConfig);

    assertThat(session.sessionId()).isNotBlank();
    assertThat(session.config()).isEqualTo(defaultConfig);
    assertThat(session.step()).isZero();

    Optional<SessionState> retrieved = sessionService.getSession(session.sessionId());
    assertThat(retrieved).isPresent().contains(session);
  }

  @Test
  void createSession_shouldRejectNullConfig() {
    assertThatThrownBy(() -> sessionService.createSession(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("config cannot be null");
  }

  @Test
  void createSession_withCustomId_shouldUseProvidedId() {
    SessionState session = sessionService.createSession("custom-123", defaultConfig);

    assertThat(session.sessionId()).isEqualTo("custom-123");

    Optional<SessionState> retrieved = sessionService.getSession("custom-123");
    assertThat(retrieved).isPresent().contains(session);
  }

  @Test
  void createSession_withCustomId_shouldRejectNullId() {
    assertThatThrownBy(() -> sessionService.createSession(null, defaultConfig))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("sessionId cannot be null or blank");
  }

  @Test
  void createSession_withCustomId_shouldRejectBlankId() {
    assertThatThrownBy(() -> sessionService.createSession("   ", defaultConfig))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("sessionId cannot be null or blank");
  }

  @Test
  void createSession_withCustomId_shouldRejectDuplicateId() {
    sessionService.createSession("duplicate-id", defaultConfig);

    assertThatThrownBy(() -> sessionService.createSession("duplicate-id", defaultConfig))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("Session with ID duplicate-id already exists");
  }

  @Test
  void getSession_shouldReturnSessionWhenExists() {
    SessionState created = sessionService.createSession("test-session", defaultConfig);

    Optional<SessionState> retrieved = sessionService.getSession("test-session");

    assertThat(retrieved).isPresent().contains(created);
  }

  @Test
  void getSession_shouldReturnEmptyWhenNotFound() {
    Optional<SessionState> retrieved = sessionService.getSession("non-existent");

    assertThat(retrieved).isEmpty();
  }

  @Test
  void getSession_shouldReturnEmptyForNullId() {
    Optional<SessionState> retrieved = sessionService.getSession(null);

    assertThat(retrieved).isEmpty();
  }

  @Test
  void getSession_shouldReturnEmptyForBlankId() {
    Optional<SessionState> retrieved = sessionService.getSession("   ");

    assertThat(retrieved).isEmpty();
  }

  @Test
  void updateSession_shouldReplaceExistingSession() {
    SessionState original = sessionService.createSession("update-test", defaultConfig);
    SessionState updated = original.withBestScore(0.95);

    sessionService.updateSession(updated);

    Optional<SessionState> retrieved = sessionService.getSession("update-test");
    assertThat(retrieved).isPresent();
    assertThat(retrieved.get().bestScore()).isEqualTo(0.95);
  }

  @Test
  void updateSession_shouldRejectNullSession() {
    assertThatThrownBy(() -> sessionService.updateSession(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("updatedSession cannot be null");
  }

  @Test
  void updateSession_shouldThrowWhenSessionDoesNotExist() {
    SessionState nonExistent = SessionState.create("ghost-session", defaultConfig);

    assertThatThrownBy(() -> sessionService.updateSession(nonExistent))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("Cannot update non-existent session: ghost-session");
  }

  @Test
  void deleteSession_shouldRemoveSession() {
    sessionService.createSession("delete-me", defaultConfig);

    boolean deleted = sessionService.deleteSession("delete-me");

    assertThat(deleted).isTrue();
    assertThat(sessionService.getSession("delete-me")).isEmpty();
  }

  @Test
  void deleteSession_shouldReturnFalseWhenSessionDoesNotExist() {
    boolean deleted = sessionService.deleteSession("non-existent");

    assertThat(deleted).isFalse();
  }

  @Test
  void deleteSession_shouldReturnFalseForNullId() {
    boolean deleted = sessionService.deleteSession(null);

    assertThat(deleted).isFalse();
  }

  @Test
  void deleteSession_shouldReturnFalseForBlankId() {
    boolean deleted = sessionService.deleteSession("   ");

    assertThat(deleted).isFalse();
  }

  @Test
  void getAllSessions_shouldReturnAllSessions() {
    SessionState session1 = sessionService.createSession("session-1", defaultConfig);
    SessionState session2 = sessionService.createSession("session-2", defaultConfig);

    Map<String, SessionState> allSessions = sessionService.getAllSessions();

    assertThat(allSessions).hasSize(2);
    assertThat(allSessions.get("session-1")).isEqualTo(session1);
    assertThat(allSessions.get("session-2")).isEqualTo(session2);
  }

  @Test
  void getAllSessions_shouldReturnEmptyMapWhenNoSessions() {
    Map<String, SessionState> allSessions = sessionService.getAllSessions();

    assertThat(allSessions).isEmpty();
  }

  @Test
  void getAllSessions_shouldReturnUnmodifiableMap() {
    sessionService.createSession("session-1", defaultConfig);
    Map<String, SessionState> allSessions = sessionService.getAllSessions();

    assertThatThrownBy(() -> allSessions.put("new-session", SessionState.create(defaultConfig)))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void sessionExists_shouldReturnTrueWhenSessionExists() {
    sessionService.createSession("existing", defaultConfig);

    assertThat(sessionService.sessionExists("existing")).isTrue();
  }

  @Test
  void sessionExists_shouldReturnFalseWhenSessionDoesNotExist() {
    assertThat(sessionService.sessionExists("non-existent")).isFalse();
  }

  @Test
  void sessionExists_shouldReturnFalseForNullId() {
    assertThat(sessionService.sessionExists(null)).isFalse();
  }

  @Test
  void sessionExists_shouldReturnFalseForBlankId() {
    assertThat(sessionService.sessionExists("   ")).isFalse();
  }

  @Test
  void getSessionCount_shouldReturnZeroInitially() {
    assertThat(sessionService.getSessionCount()).isZero();
  }

  @Test
  void getSessionCount_shouldReturnCorrectCount() {
    sessionService.createSession("session-1", defaultConfig);
    sessionService.createSession("session-2", defaultConfig);
    sessionService.createSession("session-3", defaultConfig);

    assertThat(sessionService.getSessionCount()).isEqualTo(3);
  }

  @Test
  void getSessionCount_shouldDecrementAfterDeletion() {
    sessionService.createSession("session-1", defaultConfig);
    sessionService.createSession("session-2", defaultConfig);

    sessionService.deleteSession("session-1");

    assertThat(sessionService.getSessionCount()).isEqualTo(1);
  }

  @Test
  void clearAllSessions_shouldRemoveAllSessions() {
    sessionService.createSession("session-1", defaultConfig);
    sessionService.createSession("session-2", defaultConfig);

    sessionService.clearAllSessions();

    assertThat(sessionService.getSessionCount()).isZero();
    assertThat(sessionService.getAllSessions()).isEmpty();
  }

  @Test
  void concurrentAccess_shouldHandleMultipleThreadsSafely() throws InterruptedException {
    int threadCount = 10;
    int operationsPerThread = 100;
    ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(threadCount);
    AtomicInteger successCount = new AtomicInteger(0);

    for (int i = 0; i < threadCount; i++) {
      final int threadId = i;
      executor.submit(
          () -> {
            try {
              startLatch.await();
              for (int j = 0; j < operationsPerThread; j++) {
                String sessionId = "thread-" + threadId + "-session-" + j;
                sessionService.createSession(sessionId, defaultConfig);
                if (sessionService.sessionExists(sessionId)) {
                  successCount.incrementAndGet();
                }
              }
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            } finally {
              doneLatch.countDown();
            }
          });
    }

    startLatch.countDown();
    boolean finished = doneLatch.await(10, TimeUnit.SECONDS);

    assertThat(finished).isTrue();
    assertThat(successCount.get()).isEqualTo(threadCount * operationsPerThread);
    assertThat(sessionService.getSessionCount()).isEqualTo(threadCount * operationsPerThread);

    executor.shutdown();
  }
}
