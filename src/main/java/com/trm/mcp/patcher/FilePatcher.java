package com.trm.mcp.patcher;

import java.nio.file.Path;

/**
 * Interface for applying patches to files.
 *
 * <p>Implementations support different patch formats: - Unified diff format (standard git/patch
 * format) - Direct content replacement - Line-based edits
 */
public interface FilePatcher {

  /**
   * Apply a patch to a file.
   *
   * @param filePath Path to the file to patch
   * @param patch Patch content (format depends on implementation)
   * @return Result of patch application
   */
  PatchResult applyPatch(Path filePath, String patch);

  /**
   * Validate a patch without applying it.
   *
   * @param filePath Path to the file to patch
   * @param patch Patch content
   * @return Result indicating if patch would succeed
   */
  PatchResult validatePatch(Path filePath, String patch);

  /**
   * Get the patch format supported by this patcher.
   *
   * @return Format name (e.g., "unified-diff", "direct", "line-edit")
   */
  String getPatchFormat();
}
