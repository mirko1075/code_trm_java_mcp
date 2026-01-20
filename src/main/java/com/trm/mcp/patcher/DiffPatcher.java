package com.trm.mcp.patcher;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Patcher that applies unified diff format patches.
 *
 * <p>Supports standard unified diff format as used by git diff, patch command, etc.
 *
 * <p>Example diff format:
 *
 * <pre>
 * @@ -1,3 +1,4 @@
 *  line1
 * -line2
 * +line2 modified
 * +new line3
 *  line4
 * </pre>
 */
@Component
public class DiffPatcher implements FilePatcher {

  @Override
  public PatchResult applyPatch(Path filePath, String patch) {
    try {
      // Read original content
      String originalContent = "";
      if (Files.exists(filePath)) {
        originalContent = Files.readString(filePath);
      }

      // Parse and apply diff
      String patchedContent = applyUnifiedDiff(originalContent, patch);

      // Write patched content
      Files.writeString(filePath, patchedContent);

      return PatchResult.success("Diff applied successfully", originalContent, patchedContent);

    } catch (Exception e) {
      String originalContent = "";
      try {
        if (Files.exists(filePath)) {
          originalContent = Files.readString(filePath);
        }
      } catch (Exception ignored) {
        // Ignore read error, already handling patch error
      }
      return PatchResult.failure("Failed to apply diff: " + e.getMessage(), originalContent);
    }
  }

  @Override
  public PatchResult validatePatch(Path filePath, String patch) {
    try {
      // Read original content
      String originalContent = "";
      if (Files.exists(filePath)) {
        originalContent = Files.readString(filePath);
      }

      // Try to apply diff without writing
      String patchedContent = applyUnifiedDiff(originalContent, patch);

      return PatchResult.success(
          "Diff validation successful - patch can be applied", originalContent, patchedContent);

    } catch (Exception e) {
      String originalContent = "";
      try {
        if (Files.exists(filePath)) {
          originalContent = Files.readString(filePath);
        }
      } catch (Exception ignored) {
        // Ignore read error, already handling validation error
      }
      return PatchResult.failure("Diff validation failed: " + e.getMessage(), originalContent);
    }
  }

  @Override
  public String getPatchFormat() {
    return "unified-diff";
  }

  /**
   * Apply unified diff to content.
   *
   * <p>Simplified implementation that handles basic unified diff format. Does not support all edge
   * cases but works for common scenarios.
   *
   * @param originalContent Original file content
   * @param diff Unified diff string
   * @return Patched content
   * @throws IllegalArgumentException if diff format is invalid
   */
  private String applyUnifiedDiff(String originalContent, String diff) {
    String[] originalLines = originalContent.split("\n", -1);
    List<String> patchedLines = new ArrayList<>();

    String[] diffLines = diff.split("\n");
    int originalIndex = 0;
    int diffIndex = 0;

    // Skip diff header lines (---, +++, etc.)
    while (diffIndex < diffLines.length
        && (diffLines[diffIndex].startsWith("---")
            || diffLines[diffIndex].startsWith("+++")
            || diffLines[diffIndex].startsWith("diff ")
            || diffLines[diffIndex].startsWith("index "))) {
      diffIndex++;
    }

    while (diffIndex < diffLines.length) {
      String line = diffLines[diffIndex];

      if (line.startsWith("@@")) {
        // Parse hunk header: @@ -start,count +start,count @@
        String[] parts = line.split(" ");
        if (parts.length >= 3) {
          String oldRange = parts[1]; // -start,count
          String[] oldParts = oldRange.substring(1).split(",");
          int oldStart = Integer.parseInt(oldParts[0]);

          // Copy unchanged lines before this hunk
          while (originalIndex < oldStart - 1 && originalIndex < originalLines.length) {
            patchedLines.add(originalLines[originalIndex]);
            originalIndex++;
          }
        }
        diffIndex++;
        continue;
      }

      if (line.startsWith("-")) {
        // Line removed - skip in original
        originalIndex++;
      } else if (line.startsWith("+")) {
        // Line added - add to patched
        patchedLines.add(line.substring(1));
      } else if (line.startsWith(" ")) {
        // Context line - copy from original
        if (originalIndex < originalLines.length) {
          patchedLines.add(originalLines[originalIndex]);
          originalIndex++;
        }
      } else if (line.trim().isEmpty()) {
        // Empty line in diff - might be context
        if (originalIndex < originalLines.length && originalLines[originalIndex].trim().isEmpty()) {
          patchedLines.add(originalLines[originalIndex]);
          originalIndex++;
        }
      }

      diffIndex++;
    }

    // Copy remaining unchanged lines
    while (originalIndex < originalLines.length) {
      patchedLines.add(originalLines[originalIndex]);
      originalIndex++;
    }

    return String.join("\n", patchedLines);
  }
}
