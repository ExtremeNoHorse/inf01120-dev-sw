package com.player.interpreter.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.config.Instrument;
import com.player.config.PlayerConfig;
import com.player.config.Voice;
import com.player.config.VoiceConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DomainMapperCommandTest {
  private static final int DIGIT_FOUR_NEW_INSTRUMENT = 14;
  private static final int BAGPIPE_PROGRAM = 110;

  @Test
  void givenDefaultMapper_whenMappingTempoControls_thenUpdatesBpm() {
    // Given
    final DomainMapper mapper = DomainMapper.defaults();
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);

    // When & Then
    assertEquals(
        "T" + (PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA),
        mapper.toDomain(">").execute(settings, voiceConfig).token());
    assertEquals(PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA, settings.getGlobalBpm());

    assertEquals(
        "T" + PlayerConfig.DEFAULT_BPM,
        mapper.toDomain("<").execute(settings, voiceConfig).token());
    assertEquals(PlayerConfig.DEFAULT_BPM, settings.getGlobalBpm());
    assertEquals(Voice.SOPRANO.getBaseOctave(), voiceConfig.getOctave());
  }

  @Test
  void givenDefaultMapper_whenMappingVoiceControls_thenUpdatesOctaveAndVolume() {
    // Given
    final DomainMapper mapper = DomainMapper.defaults();
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);
    final int baseOctave = voiceConfig.getOctave();

    // When & Then
    mapper.toDomain("?").execute(settings, voiceConfig);
    assertEquals(baseOctave + 1, voiceConfig.getOctave());

    mapper.toDomain("V").execute(settings, voiceConfig);
    assertEquals(baseOctave, voiceConfig.getOctave());

    mapper.toDomain(".").execute(settings, voiceConfig);
    assertEquals(baseOctave - 1, voiceConfig.getOctave());

    mapper.toDomain(" ").execute(settings, voiceConfig);
    assertEquals(PlayerConfig.MAX_VOLUME, voiceConfig.getVolume());
    assertEquals(Voice.SOPRANO.getBaseVolume(), settings.getGlobalVolume());
  }

  @Test
  void givenDefaultMapper_whenMappingInstrumentControls_thenReturnsInstrumentTokens() {
    // Given
    final DomainMapper mapper = DomainMapper.defaults();
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);

    // When & Then
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.BANDONEON.getProgram()),
        mapper.toDomain("!").execute(settings, voiceConfig).token());
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.TUBULAR_BELLS.getProgram()),
        mapper.toDomain(";").execute(settings, voiceConfig).token());
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.AGOGO.getProgram()),
        mapper.toDomain(",").execute(settings, voiceConfig).token());
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.TUBULAR_BELLS.getProgram()),
        mapper.toDomain("3").execute(settings, voiceConfig).token());

    voiceConfig.setInstrument(10);
    assertEquals(
        JFugueTokenFactory.instrument(DIGIT_FOUR_NEW_INSTRUMENT),
        mapper.toDomain("4").execute(settings, voiceConfig).token());
  }

  @ParameterizedTest
  @ValueSource(strings = {"O", "o", "I", "i", "U", "u"})
  void givenDefaultMapper_whenMappingBagpipeVowel_thenSelectsInstrument110(final String vowel) {
    // Given
    final DomainMapper mapper = DomainMapper.defaults();
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);

    // When & Then
    assertTrue(mapper.supports(vowel));
    assertEquals(
        "I" + BAGPIPE_PROGRAM, mapper.toDomain(vowel).execute(settings, voiceConfig).token());
    assertEquals(BAGPIPE_PROGRAM, voiceConfig.getInstrument());
  }
}
