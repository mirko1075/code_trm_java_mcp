package com.trm.mcp.service;

import static org.assertj.core.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileOperationServiceTest {

  private FileOperationService fileService;

  @TempDir Path tempDir;

  @BeforeEach
  void setUp() {
    fileService = new FileOperationService();
  }

  @Test
  void readFile_shouldReadFileContent() throws IOException {
    Path testFile = tempDir.resolve("test.txt");
    Files.writeString(testFile, "Hello, World!");

    String content = fileService.readFile(testFile);

    assertThat(content).isEqualTo("Hello, World!");
  }

  @Test
  void readFile_shouldReadMultilineContent() throws IOException {
    Path testFile = tempDir.resolve("multiline.txt");
    String expected = "Line 1\nLine 2\nLine 3";
    Files.writeString(testFile, expected);

    String content = fileService.readFile(testFile);

    assertThat(content).isEqualTo(expected);
  }

  @Test
  void readFile_shouldReadUtf8Content() throws IOException {
    Path testFile = tempDir.resolve("utf8.txt");
    String expected = "Special chars: é, ñ, 中文, 🚀";
    Files.writeString(testFile, expected);

    String content = fileService.readFile(testFile);

    assertThat(content).isEqualTo(expected);
  }

  @Test
  void readFile_shouldRejectNullPath() {
    assertThatThrownBy(() -> fileService.readFile(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("filePath cannot be null");
  }

  @Test
  void readFile_shouldThrowWhenFileDoesNotExist() {
    Path nonExistent = tempDir.resolve("nonexistent.txt");

    assertThatThrownBy(() -> fileService.readFile(nonExistent))
        .isInstanceOf(IOException.class)
        .hasMessageContaining("does not exist");
  }

  @Test
  void readFile_shouldThrowWhenPathIsDirectory() throws IOException {
    Path directory = tempDir.resolve("dir");
    Files.createDirectory(directory);

    assertThatThrownBy(() -> fileService.readFile(directory))
        .isInstanceOf(IOException.class)
        .hasMessageContaining("not a regular file");
  }

  @Test
  void writeFile_shouldWriteContent() throws IOException {
    Path testFile = tempDir.resolve("output.txt");
    String content = "Test content";

    fileService.writeFile(testFile, content);

    assertThat(Files.exists(testFile)).isTrue();
    assertThat(Files.readString(testFile)).isEqualTo(content);
  }

  @Test
  void writeFile_shouldOverwriteExistingFile() throws IOException {
    Path testFile = tempDir.resolve("overwrite.txt");
    Files.writeString(testFile, "Old content");

    fileService.writeFile(testFile, "New content");

    assertThat(Files.readString(testFile)).isEqualTo("New content");
  }

  @Test
  void writeFile_shouldCreateParentDirectories() throws IOException {
    Path testFile = tempDir.resolve("subdir/nested/file.txt");

    fileService.writeFile(testFile, "Content");

    assertThat(Files.exists(testFile)).isTrue();
    assertThat(Files.readString(testFile)).isEqualTo("Content");
  }

  @Test
  void writeFile_shouldWriteUtf8Content() throws IOException {
    Path testFile = tempDir.resolve("utf8-out.txt");
    String content = "Special: é, ñ, 中文, 🚀";

    fileService.writeFile(testFile, content);

    assertThat(Files.readString(testFile)).isEqualTo(content);
  }

  @Test
  void writeFile_shouldRejectNullPath() {
    assertThatThrownBy(() -> fileService.writeFile(null, "content"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("filePath cannot be null");
  }

  @Test
  void writeFile_shouldRejectNullContent() {
    Path testFile = tempDir.resolve("test.txt");

    assertThatThrownBy(() -> fileService.writeFile(testFile, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("content cannot be null");
  }

  @Test
  void writeFile_shouldWriteEmptyContent() throws IOException {
    Path testFile = tempDir.resolve("empty.txt");

    fileService.writeFile(testFile, "");

    assertThat(Files.exists(testFile)).isTrue();
    assertThat(Files.readString(testFile)).isEmpty();
  }

  @Test
  void fileExists_shouldReturnTrueForExistingFile() throws IOException {
    Path testFile = tempDir.resolve("exists.txt");
    Files.writeString(testFile, "content");

    assertThat(fileService.fileExists(testFile)).isTrue();
  }

  @Test
  void fileExists_shouldReturnFalseForNonExistentFile() {
    Path testFile = tempDir.resolve("nonexistent.txt");

    assertThat(fileService.fileExists(testFile)).isFalse();
  }

  @Test
  void fileExists_shouldReturnFalseForDirectory() throws IOException {
    Path directory = tempDir.resolve("dir");
    Files.createDirectory(directory);

    assertThat(fileService.fileExists(directory)).isFalse();
  }

  @Test
  void fileExists_shouldReturnFalseForNullPath() {
    assertThat(fileService.fileExists(null)).isFalse();
  }

  @Test
  void deleteFile_shouldDeleteExistingFile() throws IOException {
    Path testFile = tempDir.resolve("delete-me.txt");
    Files.writeString(testFile, "content");

    boolean deleted = fileService.deleteFile(testFile);

    assertThat(deleted).isTrue();
    assertThat(Files.exists(testFile)).isFalse();
  }

  @Test
  void deleteFile_shouldReturnFalseForNonExistentFile() throws IOException {
    Path testFile = tempDir.resolve("nonexistent.txt");

    boolean deleted = fileService.deleteFile(testFile);

    assertThat(deleted).isFalse();
  }

  @Test
  void deleteFile_shouldReturnFalseForNullPath() throws IOException {
    boolean deleted = fileService.deleteFile(null);

    assertThat(deleted).isFalse();
  }

  @Test
  void createParentDirectories_shouldCreateDirectories() throws IOException {
    Path testFile = tempDir.resolve("a/b/c/file.txt");

    fileService.createParentDirectories(testFile);

    assertThat(Files.exists(testFile.getParent())).isTrue();
    assertThat(Files.isDirectory(testFile.getParent())).isTrue();
  }

  @Test
  void createParentDirectories_shouldHandleExistingDirectories() throws IOException {
    Path testFile = tempDir.resolve("existing/file.txt");
    Files.createDirectory(tempDir.resolve("existing"));

    fileService.createParentDirectories(testFile);

    assertThat(Files.exists(testFile.getParent())).isTrue();
  }

  @Test
  void createParentDirectories_shouldRejectNullPath() {
    assertThatThrownBy(() -> fileService.createParentDirectories(null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("filePath cannot be null");
  }

  @Test
  void roundTrip_shouldPreserveContent() throws IOException {
    Path testFile = tempDir.resolve("roundtrip.txt");
    String original = "Multi\nLine\nContent\nWith\nSpecial: 中文";

    fileService.writeFile(testFile, original);
    String readBack = fileService.readFile(testFile);

    assertThat(readBack).isEqualTo(original);
  }
}
