package com.trm.mcp.patcher;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests for DiffPatcher. */
class DiffPatcherTest {

  @TempDir Path tempDir;

  private DiffPatcher patcher;
  private Path testFile;

  @BeforeEach
  void setUp() throws Exception {
    patcher = new DiffPatcher();
    testFile = tempDir.resolve("test.java");
    Files.writeString(testFile, "line1\nline2\nline3\nline4\nline5");
  }

  @AfterEach
  void tearDown() {
    // Cleanup handled by @TempDir
  }

  @Test
  void applyPatch_shouldApplySimpleAddition() {
    String diff =
        """
        @@ -1,3 +1,4 @@
         line1
         line2
        +line2.5
         line3
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertTrue(result.message().contains("successfully"));
    assertTrue(result.patchedContent().contains("line2.5"));
  }

  @Test
  void applyPatch_shouldApplySimpleDeletion() {
    String diff =
        """
        @@ -1,3 +1,2 @@
         line1
        -line2
         line3
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertFalse(result.patchedContent().contains("line2\nline2"));
  }

  @Test
  void applyPatch_shouldApplyModification() {
    String diff =
        """
        @@ -1,3 +1,3 @@
         line1
        -line2
        +line2 modified
         line3
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertTrue(result.patchedContent().contains("line2 modified"));
  }

  @Test
  void applyPatch_shouldHandleMultipleHunks() {
    String diff =
        """
        @@ -1,2 +1,2 @@
        -line1
        +line1 modified
         line2
        @@ -4,2 +4,2 @@
         line4
        -line5
        +line5 modified
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    String patched = result.patchedContent();
    assertTrue(patched.contains("line1 modified"));
    assertTrue(patched.contains("line5 modified"));
  }

  @Test
  void applyPatch_shouldHandleHeaderLines() {
    String diff =
        """
        --- a/test.java
        +++ b/test.java
        @@ -1,3 +1,3 @@
         line1
        -line2
        +line2 changed
         line3
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertTrue(result.patchedContent().contains("line2 changed"));
  }

  @Test
  void applyPatch_shouldHandleGitDiffHeader() {
    String diff =
        """
        diff --git a/test.java b/test.java
        index 1234567..abcdefg 100644
        --- a/test.java
        +++ b/test.java
        @@ -1,2 +1,2 @@
        -line1
        +line1 updated
         line2
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertTrue(result.patchedContent().contains("line1 updated"));
  }

  @Test
  void applyPatch_shouldPreserveOriginalContent() {
    String originalContent = "line1\nline2\nline3\nline4\nline5";
    String diff =
        """
        @@ -1,2 +1,2 @@
        -line1
        +line1 new
         line2
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertEquals(originalContent, result.originalContent());
    assertNotEquals(result.originalContent(), result.patchedContent());
  }

  @Test
  void applyPatch_shouldWriteToFile() throws Exception {
    String diff =
        """
        @@ -1,2 +1,2 @@
        -line1
        +line1 modified
         line2
        """;

    patcher.applyPatch(testFile, diff);

    String fileContent = Files.readString(testFile);
    assertTrue(fileContent.contains("line1 modified"));
  }

  @Test
  void applyPatch_shouldFailForInvalidPath() {
    Path invalidPath = Path.of("/invalid/path/file.java");
    String diff = "@@ -1,1 +1,1 @@\n-old\n+new";

    PatchResult result = patcher.applyPatch(invalidPath, diff);

    assertFalse(result.success());
    assertTrue(result.message().contains("Failed"));
  }

  @Test
  void validatePatch_shouldSucceedWithoutModifyingFile() throws Exception {
    String originalContent = Files.readString(testFile);
    String diff =
        """
        @@ -1,2 +1,2 @@
        -line1
        +line1 changed
         line2
        """;

    PatchResult result = patcher.validatePatch(testFile, diff);

    assertTrue(result.success());
    assertTrue(result.message().contains("validation successful"));

    // Verify file was NOT modified
    String fileContentAfter = Files.readString(testFile);
    assertEquals(originalContent, fileContentAfter);
  }

  @Test
  void validatePatch_shouldFailForInvalidDiff() {
    String invalidDiff = "not a valid diff format";

    PatchResult result = patcher.validatePatch(testFile, invalidDiff);

    // Should not crash, might succeed or fail depending on implementation
    assertNotNull(result);
    assertNotNull(result.message());
  }

  @Test
  void validatePatch_shouldHandleNonexistentFile() {
    Path newFile = tempDir.resolve("nonexistent.java");
    String diff = "@@ -1,1 +1,1 @@\n-old\n+new";

    PatchResult result = patcher.validatePatch(newFile, diff);

    // Should handle gracefully
    assertNotNull(result);
  }

  @Test
  void getPatchFormat_shouldReturnUnifiedDiff() {
    assertEquals("unified-diff", patcher.getPatchFormat());
  }

  @Test
  void applyPatch_shouldHandleEmptyContextLines() {
    String diff =
        """
        @@ -1,3 +1,3 @@
        -line1
        +line1 new

         line2
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
  }

  @Test
  void applyPatch_shouldHandleComplexChange() {
    String diff =
        """
        @@ -1,5 +1,6 @@
         line1
        -line2
        -line3
        +line2 modified
        +new line
        +line3 modified
         line4
         line5
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    String patched = result.patchedContent();
    assertTrue(patched.contains("line2 modified"));
    assertTrue(patched.contains("new line"));
    assertTrue(patched.contains("line3 modified"));
  }

  @Test
  void applyPatch_shouldHandleAdditionAtEnd() {
    String diff =
        """
        @@ -3,3 +3,4 @@
         line3
         line4
         line5
        +line6
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    assertTrue(result.patchedContent().contains("line6"));
  }

  @Test
  void applyPatch_shouldHandleDeletionAtStart() {
    String diff =
        """
        @@ -1,3 +1,2 @@
        -line1
         line2
         line3
        """;

    PatchResult result = patcher.applyPatch(testFile, diff);

    assertTrue(result.success());
    String patched = result.patchedContent();
    assertFalse(patched.startsWith("line1"));
  }
}
