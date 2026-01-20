package com.trm.mcp.model;

/**
 * Represents a file change in a candidate submission.
 *
 * @param path The file path relative to repository root
 * @param content The new content for the file (null means delete file)
 * @param diff Optional diff/patch content (may be null)
 */
public record FileChange(String path, String content, String diff) {

  /**
   * Validates file change values.
   *
   * @throws IllegalArgumentException if path is null or blank
   */
  public FileChange {
    if (path == null || path.isBlank()) {
      throw new IllegalArgumentException("path cannot be null or blank");
    }
  }

  /**
   * Creates a FileChange with only path and content (no diff).
   *
   * @param path the file path
   * @param content the new content
   * @return FileChange with null diff
   */
  public static FileChange of(String path, String content) {
    return new FileChange(path, content, null);
  }

  /**
   * Creates a FileChange for file deletion.
   *
   * @param path the file path to delete
   * @return FileChange with null content and diff
   */
  public static FileChange delete(String path) {
    return new FileChange(path, null, null);
  }

  /**
   * Checks if this change is a deletion.
   *
   * @return true if content is null
   */
  public boolean isDeletion() {
    return content == null;
  }

  /**
   * Checks if this change has a diff.
   *
   * @return true if diff is non-null and non-empty
   */
  public boolean hasDiff() {
    return diff != null && !diff.isEmpty();
  }
}
