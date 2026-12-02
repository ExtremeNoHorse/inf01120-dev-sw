package com.player.interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.exception.ErrorCode;
import com.player.exception.TtmException;
import com.player.interpreter.domain.DomainMapper;
import com.player.interpreter.domain.commands.Command;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InterpreterTest {
  private static final int CUSTOM_BPM = 90;
  private static final int LOW_VOLUME = 20;
  private static final int DOUBLED_VOLUME = 40;
  private static final int CUSTOM_OCTAVE = 4;
  private static final String SINGLE_NOTE = "C";

  private Interpreter interpreter;

  @BeforeEach
  void setUp() {
    interpreter = new Interpreter(DomainMapper.defaults(), PlayerConfig.defaults());
  }

  @Test
  void givenNullInput_whenInterpret_thenThrowsTtmException() {
    // Given & When & Then
    final TtmException ex =
        assertThrows(
            TtmException.class,
            () -> interpreter.compile(null, interpreter.getPlayerConfig()).pattern());
    assertEquals(ErrorCode.INVALID_INPUT, ex.getCode());
  }

  @Test
  void givenEmptyInput_whenInterpret_thenReturnsEmptyString() {
    // Given & When & Then
    assertEquals("", interpreter.compile("", interpreter.getPlayerConfig()).pattern());
    assertEquals("", interpreter.compile("   ", interpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenSingleLineNotesWithoutSpaces_whenInterpret_thenBuildsVoice0WithDefaultVolume() {
    // Given
    final String input = "C:3D:3E:3";

    // When
    final String result = interpreter.compile(input, interpreter.getPlayerConfig()).pattern();

    // Then
    assertTrue(result.startsWith("T120 V0 I6 "));
    assertTrue(result.contains("C6qa100"));
    assertTrue(result.contains("D6qa100"));
    assertTrue(result.contains("E6qa100"));
  }

  @Test
  void givenSpacesBetweenNotes_whenInterpret_thenDoublesVolumePerMappingRule() {
    // Given
    final String input = "C:3 D:3";

    // When
    final String result = interpreter.compile(input, interpreter.getPlayerConfig()).pattern();

    // Then
    assertTrue(result.contains("C6qa100"));
    assertTrue(result.contains("D6qa127"));
  }

  @Test
  void givenNoteWithoutDuration_whenInterpret_thenUsesJfugueDefaultDuration() {
    // Given & When & Then
    assertEquals(
        "T120 V0 I6 :CE(7,100) C6a100",
        interpreter.compile(SINGLE_NOTE, interpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenMultipleLines_whenInterpret_thenGeneratesPolyphonicVoices() {
    // Given
    final String text = "C:3\nE:3\nG:3\nC:1";

    // When
    final String result = interpreter.compile(text, interpreter.getPlayerConfig()).pattern();

    // Then
    assertTrue(result.contains("V0 I6 :CE(7,100) C6qa100"));
    assertTrue(result.contains("V1 I19 :CE(7,100) E5qa80"));
    assertTrue(result.contains("V2 I0 :CE(7,100) G4qa60"));
    assertTrue(result.contains("V3 I70 :CE(7,100) C3wa40"));
  }

  @Test
  void givenInstrumentCommand_whenInterpret_thenAffectsOnlyItsVoice() {
    // When
    final String result = interpreter.compile("OC\nC", interpreter.getPlayerConfig()).pattern();

    // Then
    assertEquals("T120 V0 I6 :CE(7,100) I109 C6a100 V1 I19 :CE(7,100) C5a80", result);
  }

  @Test
  void givenBlankVoiceLine_whenInterpret_thenSkipsIt() {
    // Given
    final String text = String.join(System.lineSeparator(), "C:3", "   ", "D:3");

    // When
    final String result = interpreter.compile(text, interpreter.getPlayerConfig()).pattern();

    // Then
    assertTrue(result.contains("V0 I6 :CE(7,100) C6qa100"));
    assertFalse(result.contains("V1 I19"));
    assertTrue(result.contains("V2 I0 :CE(7,100) D4qa60"));
  }

  @ParameterizedTest
  @CsvSource({
    "'[3] A:3', 'V0 I6 :CE(7,100) Rq Rq Rq A6qa100'",
    "'A#:3Bb:2', 'A#6qa100'",
    "'A#:3Bb:2', 'Bb6ha100'",
    "'C:3H', 'C6qa100 C6qa100'",
    "'HC:3', 'Rq C6qa100'",
    "'ab', 'Rq Rq'"
  })
  void givenTextCommand_whenInterpret_thenGeneratesExpectedToken(
      final String text, final String expectedToken) {
    assertTrue(
        interpreter.compile(text, interpreter.getPlayerConfig()).pattern().contains(expectedToken));
  }

  @Test
  void givenControlBetweenNoteAndFallback_whenInterpret_thenFallbackEmitsRest() {
    // Given & When & Then
    assertEquals(
        "T120 V0 I6 :CE(7,100) A6a100 I23 Rq",
        interpreter.compile("A!H", interpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenConsecutiveFallbacks_whenInterpret_thenOnlyFirstRepeatsPreviousNote() {
    // Given & When & Then
    assertEquals(
        "T120 V0 I6 :CE(7,100) A6a100 A6a100 Rq",
        interpreter.compile("AHH", interpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenDelayAboveMaximum_whenInterpret_thenThrowsInvalidInput() {
    // When
    final TtmException error =
        assertThrows(
            TtmException.class,
            () -> interpreter.compile("[10001] A:3", interpreter.getPlayerConfig()).pattern());

    // Then
    assertEquals(ErrorCode.INVALID_INPUT, error.getCode());
  }

  @Test
  void givenOctaveAndTempoAndInstrumentChanges_whenInterpret_thenAppliesUpdates() {
    // Given
    final String text = ">!?C";

    // When
    final String result = interpreter.compile(text, interpreter.getPlayerConfig()).pattern();

    // Then
    assertTrue(result.contains("T130"));
    assertTrue(result.contains("I23"));
    assertTrue(result.contains("C7a100"));
  }

  @Test
  void givenTempoChangeInOneVoice_whenInterpret_thenKeepsItGlobalForAllVoices() {
    // When
    final String result =
        interpreter.compile("C:3>C:3\nC:3C:3", interpreter.getPlayerConfig()).pattern();

    // Then
    assertEquals(
        "T120 V0 I6 :CE(7,100) C6qa100 T130 C6qa100 V1 I19 :CE(7,100) C5qa80 C5qa80", result);
    assertEquals(PlayerConfig.DEFAULT_BPM, interpreter.getPlayerConfig().getGlobalBpm());
  }

  @Test
  void givenVoiceOctaveCommand_whenInterpret_thenChangesOnlyThatVoice() {
    // When
    final String result = interpreter.compile("?C:3\nC:3", interpreter.getPlayerConfig()).pattern();

    // Then
    assertEquals("T120 V0 I6 :CE(7,100) C7qa100 V1 I19 :CE(7,100) C5qa80", result);
  }

  @Test
  void givenUserSettings_whenInterpret_thenShiftsEveryVoiceAndUsesGlobalBpm() {
    // Given: all voices one octave up, half volume and 90 BPM
    final PlayerConfig settings = PlayerConfig.defaults();
    settings.setGlobalBpm(CUSTOM_BPM);
    settings.setOctaveShift(1);
    settings.setGlobalVolume(settings.getGlobalVolume() / 2);

    // When
    interpreter.configure(settings);
    final String result = interpreter.compile("C:3\nC:3", interpreter.getPlayerConfig()).pattern();

    // Then: octaves go 6 -> 7 and 5 -> 6; velocities stay, channel volume becomes 50
    assertEquals("T" + CUSTOM_BPM + " V0 I6 :CE(7,50) C7qa100 V1 I19 :CE(7,50) C6qa80", result);
  }

  @Test
  void givenConstructorSettings_whenChangedExternally_thenKeepsOriginalSettings() {
    final PlayerConfig settings = PlayerConfig.defaults();
    final Interpreter configured = new Interpreter(DomainMapper.defaults(), settings);

    settings.setGlobalBpm(CUSTOM_BPM);
    settings.setGlobalVolume(0);
    settings.setOctaveShift(1);

    assertEquals(
        "T120 V0 I6 :CE(7,100) A6a100",
        configured.compile("A", configured.getPlayerConfig()).pattern());
  }

  @Test
  void givenConfiguredSettings_whenChangedExternally_thenKeepsConfiguredSettings() {
    final PlayerConfig settings = new PlayerConfig(1, 0, CUSTOM_BPM);
    interpreter.configure(settings);

    settings.setGlobalBpm(PlayerConfig.DEFAULT_BPM);
    settings.setGlobalVolume(PlayerConfig.DEFAULT_VOLUME);
    settings.setOctaveShift(PlayerConfig.DEFAULT_OCTAVE_SHIFT);

    assertEquals(
        "T" + CUSTOM_BPM + " V0 I6 :CE(7,0) A7a100",
        interpreter.compile("A", interpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenSettingsWithZeroVolume_whenInterpret_thenMutesChannelButKeepsVelocity() {
    // Given
    final PlayerConfig settings =
        new PlayerConfig(PlayerConfig.DEFAULT_OCTAVE_SHIFT, 0, PlayerConfig.DEFAULT_BPM);

    // When
    interpreter.configure(settings);

    // Then
    assertEquals(
        "T120 V0 I6 :CE(7,0) C6qa100",
        interpreter.compile("C:3", interpreter.getPlayerConfig()).pattern());
  }

  @ParameterizedTest
  @CsvSource({"1, 7, 6, 5, 4", "-1, 5, 4, 3, 2", "3, 9, 8, 7, 6", "-6, 0, 0, 0, 0"})
  void givenOctaveShift_whenInterpret_thenPreservesVoiceRegistersAndOctaveLimits(
      final int octaveShift,
      final int sopranoOctave,
      final int altoOctave,
      final int tenorOctave,
      final int bassOctave) {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();
    settings.setOctaveShift(octaveShift);
    interpreter.configure(settings);

    // When
    final String result =
        interpreter.compile("C\nC\nC\nC", interpreter.getPlayerConfig()).pattern();

    // Then
    assertEquals(
        ("T120 V0 I6 :CE(7,100) C%da100 V1 I19 :CE(7,100) C%da80 "
                + "V2 I0 :CE(7,100) C%da60 V3 I70 :CE(7,100) C%da40")
            .formatted(sopranoOctave, altoOctave, tenorOctave, bassOctave),
        result);
  }

  @Test
  void givenInitialVoices_whenPlayingCommandsRepeatedly_thenDoesNotChangeInitialSettings() {
    final PlayerConfig settings = new PlayerConfig(1, 50, CUSTOM_BPM);
    final VoiceConfig voice = settings.getVoiceConfig(0);
    voice.setInstrument(0);
    voice.setVolume(LOW_VOLUME);
    voice.setOctave(CUSTOM_OCTAVE);
    settings.setVoiceConfig(0, voice);
    interpreter.configure(settings);
    final PlayerConfig initial = interpreter.getPlayerConfig();

    final String text = "C !?C>C\nC";
    final Interpreter.Result first = interpreter.compile(text, initial);
    final String expected =
        "T90 V0 I0 :CE(7,50) C5a20 I23 C6a40 T100 C6a40 " + "V1 I19 :CE(7,50) C6a80";
    assertEquals(expected, first.pattern());
    assertEquals(expected, interpreter.compile(text, interpreter.getPlayerConfig()).pattern());
    assertEquals(initial, interpreter.getPlayerConfig());
    assertEquals(initial, settings);
    assertEquals(
        "T90 V0 I0 :CE(7,50) C5a20",
        interpreter.compile(SINGLE_NOTE, interpreter.getPlayerConfig()).pattern());
    assertEquals(LOW_VOLUME, first.timeline().voicesAt(0).getFirst().volume());
    assertEquals(DOUBLED_VOLUME, first.timeline().voicesAt(1).getFirst().volume());
  }

  @ParameterizedTest
  @CsvSource({"9, 3, 9", "0, -6, 0", "4, 1, 5"})
  void givenConfiguredOctave_whenTransposed_thenClampsTheEffectiveOctave(
      final int octave, final int shift, final int expected) {
    final PlayerConfig settings = new PlayerConfig(shift, 0, CUSTOM_BPM);
    final VoiceConfig voice = settings.getVoiceConfig(0);
    voice.setOctave(octave);
    settings.setVoiceConfig(0, voice);
    assertEquals(
        "T90 V0 I6 :CE(7,0) C" + expected + "a100",
        interpreter.compile(SINGLE_NOTE, settings).pattern());
    assertEquals(octave, settings.getVoiceConfig(0).getOctave());
  }

  @Test
  void givenMappedNullCommand_whenInterpret_thenSkipsTheToken() {
    // Given
    final Map<String, Command> table = new HashMap<>();
    table.put(SINGLE_NOTE, null);
    final Interpreter customInterpreter =
        new Interpreter(new DomainMapper(table), PlayerConfig.defaults());

    // When & Then
    assertEquals(
        "T120 V0 I6 :CE(7,100)",
        customInterpreter.compile(SINGLE_NOTE, customInterpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenCommandReturningNull_whenInterpret_thenSkipsItsResult() {
    // Given
    final Map<String, Command> table = new HashMap<>();
    table.put("?", (playerConfig, voiceConfig) -> null);
    final Interpreter customInterpreter =
        new Interpreter(new DomainMapper(table), PlayerConfig.defaults());

    // When & Then
    assertEquals(
        "T120 V0 I6 :CE(7,100)",
        customInterpreter.compile("?", customInterpreter.getPlayerConfig()).pattern());
  }

  @Test
  void givenLowercaseOutsideNoteRange_whenInterpret_thenProducesRest() {
    // Given & When & Then
    assertTrue(interpreter.compile("h", interpreter.getPlayerConfig()).pattern().contains("Rq"));
  }
}
