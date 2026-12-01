package com.player.interpreter.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.config.Instrument;
import com.player.config.PlayerConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DomainMapperCommandTest {
  private static final int DIGIT_FOUR_NEW_INSTRUMENT = 14;
  private static final int BAGPIPE_PROGRAM = 110;

  @Test
  void givenDefaultMapper_whenMappingTempoControls_thenUpdatesBpm() {
    // Given
    final DomainMapper mapper = DomainMapper.createDefault();
    final PlayerConfig config = PlayerConfig.forVoice(0, PlayerConfig.DEFAULT_BPM);

    // When & Then
    assertEquals(
        "T" + (PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA),
        mapper.toDomain(">").execute(config).token());
    assertEquals(PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA, config.getBpm());

    assertEquals("T" + PlayerConfig.DEFAULT_BPM, mapper.toDomain("<").execute(config).token());
    assertEquals(PlayerConfig.DEFAULT_BPM, config.getBpm());
  }

  @Test
  void givenDefaultMapper_whenMappingVoiceControls_thenUpdatesOctaveAndVolume() {
    // Given
    final DomainMapper mapper = DomainMapper.createDefault();
    final PlayerConfig config = PlayerConfig.forVoice(0, PlayerConfig.DEFAULT_BPM);
    final int baseOctave = config.getOctave();

    // When & Then
    mapper.toDomain("?").execute(config);
    assertEquals(baseOctave + 1, config.getOctave());

    mapper.toDomain("V").execute(config);
    assertEquals(baseOctave, config.getOctave());

    mapper.toDomain(".").execute(config);
    assertEquals(baseOctave - 1, config.getOctave());

    mapper.toDomain(" ").execute(config);
    assertEquals(PlayerConfig.MAX_VOLUME, config.getVolume());
  }

  @Test
  void givenDefaultMapper_whenMappingInstrumentControls_thenReturnsInstrumentTokens() {
    // Given
    final DomainMapper mapper = DomainMapper.createDefault();
    final PlayerConfig config = PlayerConfig.forVoice(0, PlayerConfig.DEFAULT_BPM);

    // When & Then
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.BANDONEON.getProgram()),
        mapper.toDomain("!").execute(config).token());
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.TUBULAR_BELLS.getProgram()),
        mapper.toDomain(";").execute(config).token());
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.AGOGO.getProgram()),
        mapper.toDomain(",").execute(config).token());
    assertEquals(
        JFugueTokenFactory.instrument(Instrument.TUBULAR_BELLS.getProgram()),
        mapper.toDomain("3").execute(config).token());

    config.setInstrument(10);
    assertEquals(
        JFugueTokenFactory.instrument(DIGIT_FOUR_NEW_INSTRUMENT),
        mapper.toDomain("4").execute(config).token());
  }

  @ParameterizedTest
  @ValueSource(strings = {"O", "o", "I", "i", "U", "u"})
  void givenDefaultMapper_whenMappingBagpipeVowel_thenSelectsInstrument110(final String vowel) {
    // Given
    final DomainMapper mapper = DomainMapper.createDefault();
    final PlayerConfig config = PlayerConfig.forVoice(0, PlayerConfig.DEFAULT_BPM);

    // When & Then
    assertTrue(mapper.supports(vowel));
    assertEquals("I" + BAGPIPE_PROGRAM, mapper.toDomain(vowel).execute(config).token());
    assertEquals(BAGPIPE_PROGRAM, config.getInstrument());
  }
}
