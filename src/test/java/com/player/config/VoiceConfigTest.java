package com.player.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VoiceConfigTest {
  private static final int LOW_VOICE_VOLUME = 20;
  private static final int DOUBLED_VOICE_VOLUME = 40;

  @Test
  void givenVoiceIndex_whenCreated_thenUsesVoiceDefaults() {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();

    // When
    final VoiceConfig soprano = VoiceConfig.forVoice(0, settings);
    final VoiceConfig alto = VoiceConfig.forVoice(1, settings);
    final VoiceConfig tenor = VoiceConfig.forVoice(2, settings);
    final VoiceConfig bass = VoiceConfig.forVoice(3, settings);
    final VoiceConfig repeatedSoprano = VoiceConfig.forVoice(4, settings);

    // Then
    assertVoiceDefaults(soprano, Voice.SOPRANO);
    assertVoiceDefaults(alto, Voice.ALTO);
    assertVoiceDefaults(tenor, Voice.TENOR);
    assertVoiceDefaults(bass, Voice.BASS);
    assertVoiceDefaults(repeatedSoprano, Voice.SOPRANO);
  }

  @Test
  void givenGlobalOctaveShift_whenVoiceConfigsCreated_thenPreservesTheirRegisterSpacing() {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();
    settings.setOctaveShift(1);

    // When
    final VoiceConfig soprano = VoiceConfig.forVoice(0, settings);
    final VoiceConfig alto = VoiceConfig.forVoice(1, settings);
    final VoiceConfig tenor = VoiceConfig.forVoice(2, settings);
    final VoiceConfig bass = VoiceConfig.forVoice(3, settings);

    // Then
    assertEquals(Voice.SOPRANO.getBaseOctave() + 1, soprano.getOctave());
    assertEquals(Voice.ALTO.getBaseOctave() + 1, alto.getOctave());
    assertEquals(Voice.TENOR.getBaseOctave() + 1, tenor.getOctave());
    assertEquals(Voice.BASS.getBaseOctave() + 1, bass.getOctave());
  }

  @Test
  void givenVoiceConfig_whenChanged_thenLeavesOtherVoicesAndGlobalSettingsUntouched() {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig soprano = VoiceConfig.forVoice(0, settings);
    final VoiceConfig alto = VoiceConfig.forVoice(1, settings);

    // When
    soprano.setInstrument(Instrument.AGOGO.getProgram());
    soprano.increaseOctaveRelative();
    soprano.doubleVolume();

    // Then
    assertEquals(Instrument.AGOGO.getProgram(), soprano.getInstrument());
    assertEquals(Voice.SOPRANO.getBaseOctave() + 1, soprano.getOctave());
    assertEquals(PlayerConfig.MAX_VOLUME, soprano.getVolume());
    assertVoiceDefaults(alto, Voice.ALTO);
    assertEquals(PlayerConfig.DEFAULT_OCTAVE_SHIFT, settings.getOctaveShift());
    assertEquals(PlayerConfig.DEFAULT_VOLUME, settings.getGlobalVolume());
  }

  @Test
  void givenOctaveAtBoundary_whenChanged_thenReturnsToVoiceDefault() {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig soprano = VoiceConfig.forVoice(0, settings);
    final VoiceConfig alto = VoiceConfig.forVoice(1, settings);
    soprano.setOctave(VoiceConfig.MAX_OCTAVE);
    alto.setOctave(VoiceConfig.MIN_OCTAVE);

    // When
    soprano.increaseOctaveRelative();
    alto.decreaseOctaveRelative();

    // Then
    assertEquals(Voice.SOPRANO.getBaseOctave(), soprano.getOctave());
    assertEquals(Voice.ALTO.getBaseOctave(), alto.getOctave());
  }

  @Test
  void givenLowVoiceVolume_whenDoubled_thenDoublesWithoutGoingOverMidiLimit() {
    // Given
    final VoiceConfig voice = VoiceConfig.forVoice(0, PlayerConfig.defaults());
    voice.setVolume(LOW_VOICE_VOLUME);

    // When
    voice.doubleVolume();

    // Then
    assertEquals(DOUBLED_VOICE_VOLUME, voice.getVolume());
  }

  private static void assertVoiceDefaults(final VoiceConfig actual, final Voice expected) {
    assertEquals(expected.getBaseOctave(), actual.getOctave());
    assertEquals(expected.getBaseVolume(), actual.getVolume());
    assertEquals(expected.getInstrument().getProgram(), actual.getInstrument());
  }
}
