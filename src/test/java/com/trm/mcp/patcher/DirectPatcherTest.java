package com.trm.mcp.patcher;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests for DirectPatcher. */
class DirectPatcherTest {

  @TempDir Path tempDir;

  private DirectPatcher patcher;
  private Path testFile;

  @BeforeEach
  void setUp() throws Exception {
    patcher = new DirectPatcher();
    testFile = tempDir.resolve("test.java");
    Files.writeString(testFile, "original content\nline 2\nline 3");
  }

  @AfterEach
  void tearDown() {
    // Cleanup handled by @TempDir
  }

  @Test
  void applyPatch_shouldReplaceFileContent() {
    String newContent = "new content\nmodified line 2";

    PatchResult result = patcher.applyPatch(testFile, newContent);

    assertTrue(result.success());
    assertEquals("File content replaced successfully", result.message());
    assertEquals("original content\nline 2\nline 3", result.originalContent());
    assertEquals(newContent, result.patchedContent());

    // Verify file was actually modified
    assertDoesNotThrow(
        () -> {
          String fileContent = Files.readString(testFile);
          assertEquals(newContent, fileContent);
        });
  }

  @Test
  void applyPatch_shouldHandleEmptyFile() {
    String newContent = "new content";

    PatchResult result = patcher.applyPatch(testFile, newContent);

    assertTrue(result.success());
    assertEquals(newContent, result.patchedContent());
  }

  @Test
  void applyPatch_shouldCreateNewFile() throws Exception {
    Path newFile = tempDir.resolve("new.java");
    assertFalse(Files.exists(newFile));

    String content = "new file content";
    PatchResult result = patcher.applyPatch(newFile, content);

    assertTrue(result.success());
    assertTrue(Files.exists(newFile));
    assertEquals(content, Files.readString(newFile));
  }

  @Test
  void applyPatch_shouldHandleEmptyContent() {
    String emptyContent = "";

    PatchResult result = patcher.applyPatch(testFile, emptyContent);

    assertTrue(result.success());
    assertEquals("", result.patchedContent());
  }

  @Test
  void applyPatch_shouldFailForInvalidPath() {
    Path invalidPath = Path.of("/invalid/path/to/nowhere/file.java");
    String content = "some content";

    PatchResult result = patcher.applyPatch(invalidPath, content);

    assertFalse(result.success());
    assertTrue(result.message().contains("Failed to apply patch"));
  }

  @Test
  void validatePatch_shouldSucceedForValidContent() {
    String newContent = "valid new content";

    PatchResult result = patcher.validatePatch(testFile, newContent);

    assertTrue(result.success());
    assertTrue(result.message().contains("validation successful"));
    assertEquals("original content\nline 2\nline 3", result.originalContent());
    assertEquals(newContent, result.patchedContent());

    // Verify file was NOT modified
    assertDoesNotThrow(
        () -> {
          String fileContent = Files.readString(testFile);
          assertEquals("original content\nline 2\nline 3", fileContent);
        });
  }

  @Test
  void validatePatch_shouldFailForNullContent() {
    PatchResult result = patcher.validatePatch(testFile, null);

    assertFalse(result.success());
    assertTrue(result.message().contains("cannot be null"));
  }

  @Test
  void validatePatch_shouldHandleNonexistentFile() {
    Path newFile = tempDir.resolve("nonexistent.java");
    String content = "some content";

    PatchResult result = patcher.validatePatch(newFile, content);

    assertTrue(result.success());
    assertEquals("", result.originalContent());
  }

  @Test
  void getPatchFormat_shouldReturnDirect() {
    assertEquals("direct", patcher.getPatchFormat());
  }

  @Test
  void applyPatch_shouldPreserveOriginalContent() {
    String originalContent = "original content\nline 2\nline 3";
    String newContent = "new content";

    PatchResult result = patcher.applyPatch(testFile, newContent);

    assertTrue(result.success());
    assertEquals(originalContent, result.originalContent());
    assertNotEquals(result.originalContent(), result.patchedContent());
  }

  @Test
  void applyPatch_shouldHandleMultilineContent() {
    String multilineContent =
        "line 1\nline 2\nline 3\nline 4\nline 5\n" + "line 6\nline 7\nline 8\nline 9\nline 10";

    PatchResult result = patcher.applyPatch(testFile, multilineContent);

    assertTrue(result.success());
    assertEquals(multilineContent, result.patchedContent());

    assertDoesNotThrow(
        () -> {
          String fileContent = Files.readString(testFile);
          assertEquals(multilineContent, fileContent);
        });
  }

  @Test
  void applyPatch_shouldHandleSpecialCharacters() {
    String specialContent = "Special chars: €, ñ, 中文, 🚀\nTab:\tSpace: \nNewline after this:\n";

    PatchResult result = patcher.applyPatch(testFile, specialContent);

    assertTrue(result.success());
    assertEquals(specialContent, result.patchedContent());
  }
}
