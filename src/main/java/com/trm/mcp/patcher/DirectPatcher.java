package com.trm.mcp.patcher;

import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

/**
 * Patcher that replaces entire file content.
 *
 * <p>Simple patcher for direct content replacement. No diff format required - just provide the
 * complete new file content.
 *
 * <p>Use case: When you want to replace entire file rather than applying incremental changes.
 */
@Component
public class DirectPatcher implements FilePatcher {

  @Override
  public PatchResult applyPatch(Path filePath, String newContent) {
    try {
      // Read original content
      String originalContent = "";
      if (Files.exists(filePath)) {
        originalContent = Files.readString(filePath);
      }

      // Write new content
      Files.writeString(filePath, newContent);

      return PatchResult.success("File content replaced successfully", originalContent, newContent);

    } catch (Exception e) {
      return PatchResult.failure("Failed to apply patch: " + e.getMessage(), "");
    }
  }

  @Override
  public PatchResult validatePatch(Path filePath, String newContent) {
    try {
      // Read original content to verify file is accessible
      String originalContent = "";
      if (Files.exists(filePath)) {
        originalContent = Files.readString(filePath);
      }

      // Validate new content is not null/empty
      if (newContent == null) {
        return PatchResult.failure("New content cannot be null", originalContent);
      }

      return PatchResult.success(
          "Patch validation successful - would replace content", originalContent, newContent);

    } catch (Exception e) {
      return PatchResult.failure("Failed to validate patch: " + e.getMessage(), "");
    }
  }

  @Override
  public String getPatchFormat() {
    return "direct";
  }
}
