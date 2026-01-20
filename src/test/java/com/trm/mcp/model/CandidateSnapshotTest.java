package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CandidateSnapshotTest {

  @Test
  void constructor_shouldAcceptValidSnapshot() {
    Map<String, String> files = Map.of("file1.txt", "content1", "file2.txt", "content2");
    CandidateSnapshot snapshot = new CandidateSnapshot(5, files);

    assertThat(snapshot.step()).isEqualTo(5);
    assertThat(snapshot.fileContents()).isEqualTo(files);
  }

  @Test
  void constructor_shouldAcceptEmptyFileContents() {
    CandidateSnapshot snapshot = new CandidateSnapshot(0, Map.of());

    assertThat(snapshot.step()).isZero();
    assertThat(snapshot.fileContents()).isEmpty();
  }

  @Test
  void constructor_shouldMakeDefensiveCopy() {
    Map<String, String> mutableMap = new HashMap<>();
    mutableMap.put("file.txt", "content");
    CandidateSnapshot snapshot = new CandidateSnapshot(1, mutableMap);

    mutableMap.put("another.txt", "more content");

    assertThat(snapshot.fileContents()).hasSize(1);
    assertThat(snapshot.fileContents()).containsOnlyKeys("file.txt");
  }

  @Test
  void constructor_shouldRejectNegativeStep() {
    assertThatThrownBy(() -> new CandidateSnapshot(-1, Map.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("step cannot be negative");
  }

  @Test
  void constructor_shouldRejectNullFileContents() {
    assertThatThrownBy(() -> new CandidateSnapshot(1, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("fileContents cannot be null");
  }

  @Test
  void empty_shouldCreateEmptySnapshot() {
    CandidateSnapshot snapshot = CandidateSnapshot.empty(3);

    assertThat(snapshot.step()).isEqualTo(3);
    assertThat(snapshot.fileContents()).isEmpty();
  }

  @Test
  void hasFiles_shouldReturnTrueWhenFilesPresent() {
    CandidateSnapshot snapshot = new CandidateSnapshot(1, Map.of("file.txt", "content"));

    assertThat(snapshot.hasFiles()).isTrue();
  }

  @Test
  void hasFiles_shouldReturnFalseWhenEmpty() {
    CandidateSnapshot snapshot = CandidateSnapshot.empty(1);

    assertThat(snapshot.hasFiles()).isFalse();
  }

  @Test
  void getContent_shouldReturnContentForExistingFile() {
    CandidateSnapshot snapshot =
        new CandidateSnapshot(1, Map.of("file.txt", "file content", "other.txt", "other content"));

    assertThat(snapshot.getContent("file.txt")).isEqualTo("file content");
  }

  @Test
  void getContent_shouldReturnNullForNonExistentFile() {
    CandidateSnapshot snapshot = new CandidateSnapshot(1, Map.of("file.txt", "content"));

    assertThat(snapshot.getContent("missing.txt")).isNull();
  }

  @Test
  void containsFile_shouldReturnTrueForExistingFile() {
    CandidateSnapshot snapshot = new CandidateSnapshot(1, Map.of("file.txt", "content"));

    assertThat(snapshot.containsFile("file.txt")).isTrue();
  }

  @Test
  void containsFile_shouldReturnFalseForNonExistentFile() {
    CandidateSnapshot snapshot = new CandidateSnapshot(1, Map.of("file.txt", "content"));

    assertThat(snapshot.containsFile("missing.txt")).isFalse();
  }
}
