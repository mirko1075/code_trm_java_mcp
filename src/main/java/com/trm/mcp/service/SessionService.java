package com.trm.mcp.service;

import com.trm.mcp.model.SessionConfig;
import com.trm.mcp.model.SessionState;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Thread-safe service for managing TRM evaluation sessions.
 *
 * <p>Stores sessions in-memory using ConcurrentHashMap for thread-safe access. Sessions are not
 * persisted to disk and will be lost when the server restarts.
 */
@Service
public class SessionService {

  private final ConcurrentHashMap<String, SessionState> sessions = new ConcurrentHashMap<>();

  /**
   * Creates a new session with the given configuration.
   *
   * @param config Session configuration
   * @return The newly created session state
   */
  public SessionState createSession(SessionConfig config) {
    if (config == null) {
      throw new IllegalArgumentException("config cannot be null");
    }

    SessionState newSession = SessionState.create(config);
    sessions.put(newSession.sessionId(), newSession);
    return newSession;
  }

  /**
   * Creates a new session with a custom session ID.
   *
   * @param sessionId Custom session ID
   * @param config Session configuration
   * @return The newly created session state
   * @throws IllegalStateException if a session with the given ID already exists
   */
  public SessionState createSession(String sessionId, SessionConfig config) {
    if (sessionId == null || sessionId.isBlank()) {
      throw new IllegalArgumentException("sessionId cannot be null or blank");
    }
    if (config == null) {
      throw new IllegalArgumentException("config cannot be null");
    }

    SessionState newSession = SessionState.create(sessionId, config);
    SessionState existing = sessions.putIfAbsent(sessionId, newSession);

    if (existing != null) {
      throw new IllegalStateException("Session with ID " + sessionId + " already exists");
    }

    return newSession;
  }

  /**
   * Retrieves a session by ID.
   *
   * @param sessionId The session ID to look up
   * @return Optional containing the session state, or empty if not found
   */
  public Optional<SessionState> getSession(String sessionId) {
    if (sessionId == null || sessionId.isBlank()) {
      return Optional.empty();
    }
    return Optional.ofNullable(sessions.get(sessionId));
  }

  /**
   * Updates an existing session with new state.
   *
   * @param updatedSession The updated session state
   * @throws IllegalStateException if the session does not exist
   */
  public void updateSession(SessionState updatedSession) {
    if (updatedSession == null) {
      throw new IllegalArgumentException("updatedSession cannot be null");
    }

    SessionState replaced = sessions.replace(updatedSession.sessionId(), updatedSession);

    if (replaced == null) {
      throw new IllegalStateException(
          "Cannot update non-existent session: " + updatedSession.sessionId());
    }
  }

  /**
   * Deletes a session by ID.
   *
   * @param sessionId The session ID to delete
   * @return true if the session was deleted, false if it didn't exist
   */
  public boolean deleteSession(String sessionId) {
    if (sessionId == null || sessionId.isBlank()) {
      return false;
    }
    return sessions.remove(sessionId) != null;
  }

  /**
   * Gets all active sessions.
   *
   * @return Unmodifiable map of all sessions (sessionId → SessionState)
   */
  public Map<String, SessionState> getAllSessions() {
    return Map.copyOf(sessions);
  }

  /**
   * Checks if a session exists.
   *
   * @param sessionId The session ID to check
   * @return true if the session exists
   */
  public boolean sessionExists(String sessionId) {
    if (sessionId == null || sessionId.isBlank()) {
      return false;
    }
    return sessions.containsKey(sessionId);
  }

  /**
   * Gets the number of active sessions.
   *
   * @return Count of active sessions
   */
  public int getSessionCount() {
    return sessions.size();
  }

  /** Clears all sessions. Primarily for testing. */
  public void clearAllSessions() {
    sessions.clear();
  }
}
