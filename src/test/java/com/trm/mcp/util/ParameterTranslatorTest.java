package com.trm.mcp.util;

import static org.assertj.core.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ParameterTranslatorTest {

  private ParameterTranslator translator;

  @BeforeEach
  void setUp() {
    translator = new ParameterTranslator();
  }

  @Test
  void translate_shouldTranslateGlobalMappings() {
    Map<String, Object> params =
        Map.of(
            "sid", "session-123",
            "repo", "/path/to/repo",
            "build", "mvn compile",
            "test", "mvn test");

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsEntry("sessionId", "session-123");
    assertThat(translated).containsEntry("repoPath", "/path/to/repo");
    assertThat(translated).containsEntry("buildCmd", "mvn compile");
    assertThat(translated).containsEntry("testCmd", "mvn test");
  }

  @Test
  void translate_shouldPreserveUnmappedParameters() {
    Map<String, Object> params = Map.of("customParam", "value123", "sid", "session-456");

    Map<String, Object> translated = translator.translate("trm.tool", params);

    assertThat(translated).containsEntry("customParam", "value123");
    assertThat(translated).containsEntry("sessionId", "session-456");
  }

  @Test
  void translate_shouldHandleEmptyParams() {
    Map<String, Object> translated = translator.translate("trm.tool", Map.of());

    assertThat(translated).isEmpty();
  }

  @Test
  void translate_shouldHandleNullParams() {
    Map<String, Object> translated = translator.translate("trm.tool", null);

    assertThat(translated).isEmpty();
  }

  @Test
  void translate_shouldTranslateLintCommand() {
    Map<String, Object> params = Map.of("lint", "mvn checkstyle:check");

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsEntry("lintCmd", "mvn checkstyle:check");
  }

  @Test
  void translate_shouldTranslatePerfCommand() {
    Map<String, Object> params = Map.of("bench", "mvn jmh:run");

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsEntry("perfCmd", "mvn jmh:run");
  }

  @Test
  void translate_shouldTranslatePerfAsPerf() {
    Map<String, Object> params = Map.of("perf", "time mvn package");

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsEntry("perfCmd", "time mvn package");
  }

  @Test
  void translate_shouldTranslateMessage() {
    Map<String, Object> params = Map.of("msg", "Test message");

    Map<String, Object> translated = translator.translate("trm.submit", params);

    assertThat(translated).containsEntry("message", "Test message");
  }

  @Test
  void translate_shouldTranslatePath() {
    Map<String, Object> params = Map.of("path", "src/Main.java");

    Map<String, Object> translated = translator.translate("trm.read", params);

    assertThat(translated).containsEntry("filePath", "src/Main.java");
  }

  @Test
  void translate_shouldTranslateTimeout() {
    Map<String, Object> params = Map.of("timeout", 180);

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsEntry("timeoutSec", 180);
  }

  @Test
  void translate_shouldTranslateHaltConfig() {
    Map<String, Object> haltConfig = Map.of("max", 15, "threshold", 0.98, "patience", 4, "min", 3);
    Map<String, Object> params = Map.of("sid", "session-789", "halt", haltConfig);

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsKey("halt");
    @SuppressWarnings("unchecked")
    Map<String, Object> translatedHalt = (Map<String, Object>) translated.get("halt");

    assertThat(translatedHalt).containsEntry("maxSteps", 15);
    assertThat(translatedHalt).containsEntry("passThreshold", 0.98);
    assertThat(translatedHalt).containsEntry("patienceNoImprove", 4);
    assertThat(translatedHalt).containsEntry("minSteps", 3);
  }

  @Test
  void translate_shouldTranslateWeightsConfig() {
    Map<String, Object> weightsConfig =
        Map.of(
            "build", 0.4,
            "test", 0.3,
            "lint", 0.1,
            "perf", 0.2);
    Map<String, Object> params = Map.of("sid", "session-999", "weights", weightsConfig);

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsKey("weights");
    @SuppressWarnings("unchecked")
    Map<String, Object> translatedWeights = (Map<String, Object>) translated.get("weights");

    assertThat(translatedWeights).containsEntry("build", 0.4);
    assertThat(translatedWeights).containsEntry("test", 0.3);
    assertThat(translatedWeights).containsEntry("lint", 0.1);
    assertThat(translatedWeights).containsEntry("perf", 0.2);
  }

  @Test
  void translate_shouldTranslateDataQualToBuild() {
    Map<String, Object> weightsConfig = Map.of("dataQual", 0.5, "test", 0.5);
    Map<String, Object> params = Map.of("weights", weightsConfig);

    Map<String, Object> translated = translator.translate("trm.start", params);

    @SuppressWarnings("unchecked")
    Map<String, Object> translatedWeights = (Map<String, Object>) translated.get("weights");

    assertThat(translatedWeights).containsEntry("build", 0.5);
    assertThat(translatedWeights).containsEntry("test", 0.5);
  }

  @Test
  void getLongName_shouldReturnLongNameForKnownShort() {
    assertThat(translator.getLongName("sid")).isEqualTo("sessionId");
    assertThat(translator.getLongName("repo")).isEqualTo("repoPath");
    assertThat(translator.getLongName("build")).isEqualTo("buildCmd");
    assertThat(translator.getLongName("test")).isEqualTo("testCmd");
  }

  @Test
  void getLongName_shouldReturnOriginalForUnknownShort() {
    assertThat(translator.getLongName("unknownParam")).isEqualTo("unknownParam");
  }

  @Test
  void getShortName_shouldReturnShortNameForKnownLong() {
    assertThat(translator.getShortName("sessionId")).isEqualTo("sid");
    assertThat(translator.getShortName("repoPath")).isEqualTo("repo");
    assertThat(translator.getShortName("buildCmd")).isEqualTo("build");
    assertThat(translator.getShortName("testCmd")).isEqualTo("test");
  }

  @Test
  void getShortName_shouldReturnOriginalForUnknownLong() {
    assertThat(translator.getShortName("unknownParam")).isEqualTo("unknownParam");
  }

  @Test
  void isShortName_shouldReturnTrueForKnownShort() {
    assertThat(translator.isShortName("sid")).isTrue();
    assertThat(translator.isShortName("repo")).isTrue();
    assertThat(translator.isShortName("build")).isTrue();
  }

  @Test
  void isShortName_shouldReturnFalseForUnknownName() {
    assertThat(translator.isShortName("sessionId")).isFalse();
    assertThat(translator.isShortName("unknownParam")).isFalse();
  }

  @Test
  void isLongName_shouldReturnTrueForKnownLong() {
    assertThat(translator.isLongName("sessionId")).isTrue();
    assertThat(translator.isLongName("repoPath")).isTrue();
    assertThat(translator.isLongName("buildCmd")).isTrue();
  }

  @Test
  void isLongName_shouldReturnFalseForUnknownName() {
    assertThat(translator.isLongName("sid")).isFalse();
    assertThat(translator.isLongName("unknownParam")).isFalse();
  }

  @Test
  void translate_shouldHandleComplexNestedStructure() {
    Map<String, Object> haltConfig = Map.of("max", 10, "threshold", 0.95);
    Map<String, Object> weightsConfig = Map.of("build", 0.3, "test", 0.7);
    Map<String, Object> params =
        Map.of(
            "sid",
            "session-complex",
            "repo",
            "/workspace/project",
            "halt",
            haltConfig,
            "weights",
            weightsConfig);

    Map<String, Object> translated = translator.translate("trm.start", params);

    assertThat(translated).containsEntry("sessionId", "session-complex");
    assertThat(translated).containsEntry("repoPath", "/workspace/project");
    assertThat(translated).containsKey("halt");
    assertThat(translated).containsKey("weights");
  }
}
