package com.trm.mcp.patcher;

/**
 * Result of applying a patch to a file.
 *
 * @param success Whether the patch was applied successfully
 * @param message Success or error message
 * @param originalContent Original file content before patch
 * @param patchedContent New file content after patch (null if failed)
 */
public record PatchResult(
    boolean success, String message, String originalContent, String patchedContent) {

  /**
   * Create a successful patch result.
   *
   * @param message Success message
   * @param originalContent Original content
   * @param patchedContent Patched content
   * @return Successful PatchResult
   */
  public static PatchResult success(String message, String originalContent, String patchedContent) {
    return new PatchResult(true, message, originalContent, patchedContent);
  }

  /**
   * Create a failed patch result.
   *
   * @param message Error message
   * @param originalContent Original content
   * @return Failed PatchResult
   */
  public static PatchResult failure(String message, String originalContent) {
    return new PatchResult(false, message, originalContent, null);
  }
}
