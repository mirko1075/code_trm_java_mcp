package com.trm.mcp.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FileChangeTest {

  @Test
  void constructor_shouldAcceptValidChange() {
    FileChange change = new FileChange("src/Main.java", "public class Main {}", "diff content");

    assertThat(change.path()).isEqualTo("src/Main.java");
    assertThat(change.content()).isEqualTo("public class Main {}");
    assertThat(change.diff()).isEqualTo("diff content");
  }

  @Test
  void constructor_shouldAcceptNullContent() {
    FileChange change = new FileChange("file.txt", null, null);

    assertThat(change.content()).isNull();
  }

  @Test
  void constructor_shouldAcceptNullDiff() {
    FileChange change = new FileChange("file.txt", "content", null);

    assertThat(change.diff()).isNull();
  }

  @Test
  void constructor_shouldRejectNullPath() {
    assertThatThrownBy(() -> new FileChange(null, "content", null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("path cannot be null or blank");
  }

  @Test
  void constructor_shouldRejectBlankPath() {
    assertThatThrownBy(() -> new FileChange("   ", "content", null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("path cannot be null or blank");
  }

  @Test
  void of_shouldCreateChangeWithoutDiff() {
    FileChange change = FileChange.of("file.txt", "new content");

    assertThat(change.path()).isEqualTo("file.txt");
    assertThat(change.content()).isEqualTo("new content");
    assertThat(change.diff()).isNull();
  }

  @Test
  void delete_shouldCreateDeletionChange() {
    FileChange change = FileChange.delete("obsolete.txt");

    assertThat(change.path()).isEqualTo("obsolete.txt");
    assertThat(change.content()).isNull();
    assertThat(change.diff()).isNull();
  }

  @Test
  void isDeletion_shouldReturnTrueWhenContentIsNull() {
    FileChange change = FileChange.delete("file.txt");

    assertThat(change.isDeletion()).isTrue();
  }

  @Test
  void isDeletion_shouldReturnFalseWhenContentPresent() {
    FileChange change = FileChange.of("file.txt", "content");

    assertThat(change.isDeletion()).isFalse();
  }

  @Test
  void hasDiff_shouldReturnTrueWhenDiffPresent() {
    FileChange change = new FileChange("file.txt", "content", "diff");

    assertThat(change.hasDiff()).isTrue();
  }

  @Test
  void hasDiff_shouldReturnFalseWhenDiffIsNull() {
    FileChange change = FileChange.of("file.txt", "content");

    assertThat(change.hasDiff()).isFalse();
  }

  @Test
  void hasDiff_shouldReturnFalseWhenDiffIsEmpty() {
    FileChange change = new FileChange("file.txt", "content", "");

    assertThat(change.hasDiff()).isFalse();
  }
}
