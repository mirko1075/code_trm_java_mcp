package com.trm.mcp.model;

import java.util.Map;

/**
 * Snapshot of file contents at a specific iteration step (for undo functionality).
 *
 * @param step The iteration step number when this snapshot was taken
 * @param fileContents Map of file paths to their contents at this step
 */
public record CandidateSnapshot(int step, Map<String, String> fileContents) {

  /**
   * Validates snapshot values.
   *
   * @throws IllegalArgumentException if step is negative or fileContents is null
   */
  public CandidateSnapshot {
    if (step < 0) {
      throw new IllegalArgumentException("step cannot be negative");
    }
    if (fileContents == null) {
      throw new IllegalArgumentException("fileContents cannot be null");
    }
    // Make defensive copy for immutability
    fileContents = Map.copyOf(fileContents);
  }

  /**
   * Creates an empty snapshot for the given step.
   *
   * @param step the iteration step number
   * @return CandidateSnapshot with empty file contents
   */
  public static CandidateSnapshot empty(int step) {
    return new CandidateSnapshot(step, Map.of());
  }

  /**
   * Checks if this snapshot has any file contents.
   *
   * @return true if fileContents map is non-empty
   */
  public boolean hasFiles() {
    return !fileContents.isEmpty();
  }

  /**
   * Gets the content for a specific file path.
   *
   * @param path the file path to look up
   * @return the file content, or null if path not in snapshot
   */
  public String getContent(String path) {
    return fileContents.get(path);
  }

  /**
   * Checks if this snapshot contains a specific file path.
   *
   * @param path the file path to check
   * @return true if the path exists in fileContents
   */
  public boolean containsFile(String path) {
    return fileContents.containsKey(path);
  }
}
