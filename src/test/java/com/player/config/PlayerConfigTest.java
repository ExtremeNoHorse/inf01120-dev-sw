package com.player.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class PlayerConfigTest {
  private static final int TEST_OCTAVE_SHIFT_2 = 2;
  private static final int TEST_OCTAVE_SHIFT_1 = 1;
  private static final int TEST_OCTAVE_SHIFT_NEG_2 = -2;
  private static final int TEST_VOL_3 = 3;
  private static final int TEST_VOL_4 = 4;
  private static final int TEST_VOL_10 = 10;
  private static final int TEST_VOL_100 = 100;
  private static final int TEST_BPM_100 = 100;
  private static final int TEST_BPM_120 = 120;
  private static final int TEST_BPM_121 = 121;
  private static final int TEST_BPM_130 = 130;
  private static final int TEST_HIGH_BPM = 999;
  private static final int TEST_NEG_BPM = -10;

  @Test
  void givenValidParameters_whenConstructed_thenSetsGlobalSettings() {
    // Given
    final PlayerConfig config = new PlayerConfig(TEST_OCTAVE_SHIFT_2, TEST_VOL_10, TEST_BPM_100);

    // When & Then
    assertEquals(TEST_OCTAVE_SHIFT_2, config.getOctaveShift());
    assertEquals(TEST_VOL_10, config.getGlobalVolume());
    assertEquals(TEST_BPM_100, config.getGlobalBpm());
  }

  @Test
  void givenDefaultSettings_whenCreated_thenUsesGlobalDefaults() {
    // Given & When
    final PlayerConfig config = PlayerConfig.defaults();

    // Then
    assertEquals(PlayerConfig.DEFAULT_OCTAVE_SHIFT, config.getOctaveShift());
    assertEquals(PlayerConfig.DEFAULT_VOLUME, config.getGlobalVolume());
    assertEquals(PlayerConfig.DEFAULT_BPM, config.getGlobalBpm());
  }

  @Test
  void givenSettings_whenSettersCalled_thenUpdatesAndClampsGlobalValues() {
    // Given
    final PlayerConfig config = PlayerConfig.defaults();

    // When
    config.setOctaveShift(TEST_OCTAVE_SHIFT_1);
    config.setGlobalVolume(TEST_VOL_10);
    config.setGlobalBpm(TEST_BPM_100);

    // Then
    assertEquals(TEST_OCTAVE_SHIFT_1, config.getOctaveShift());
    assertEquals(TEST_VOL_10, config.getGlobalVolume());
    assertEquals(TEST_BPM_100, config.getGlobalBpm());

    config.setOctaveShift(PlayerConfig.MAX_OCTAVE_SHIFT + 1);
    config.setGlobalVolume(PlayerConfig.MAX_VOLUME + 1);
    assertEquals(PlayerConfig.MAX_OCTAVE_SHIFT, config.getOctaveShift());
    assertEquals(PlayerConfig.MAX_VOLUME, config.getGlobalVolume());

    config.setOctaveShift(PlayerConfig.MIN_OCTAVE_SHIFT - 1);
    assertEquals(PlayerConfig.MIN_OCTAVE_SHIFT, config.getOctaveShift());
  }

  @Test
  void givenConfig_whenCopied_thenPreservesGlobalSettings() {
    // Given
    final PlayerConfig config =
        new PlayerConfig(TEST_OCTAVE_SHIFT_NEG_2, TEST_VOL_100, TEST_BPM_130);

    // When
    final PlayerConfig copy = new PlayerConfig(config);

    // Then
    assertEquals(config, copy);
    assertEquals(config.getOctaveShift(), copy.getOctaveShift());
    assertEquals(config.hashCode(), copy.hashCode());
  }

  @Test
  void givenBpmChanges_whenIncreasedOrDecreased_thenClampsToRange() {
    // Given
    final PlayerConfig config = PlayerConfig.defaults();

    // When & Then
    config.increaseBpm(10);
    assertEquals(TEST_BPM_130, config.getGlobalBpm());

    config.decreaseBpm(10);
    assertEquals(TEST_BPM_120, config.getGlobalBpm());

    config.setGlobalBpm(TEST_HIGH_BPM);
    assertEquals(PlayerConfig.MAX_BPM, config.getGlobalBpm());

    config.setGlobalBpm(TEST_NEG_BPM);
    assertEquals(PlayerConfig.MIN_BPM, config.getGlobalBpm());
  }

  @Test
  void givenInitialVoiceSettings_whenCopied_thenVoicesAndMusicConfigsAreIndependent() {
    final PlayerConfig first = PlayerConfig.defaults();
    final VoiceConfig voice = first.getVoiceConfig(0);
    voice.setVolume(TEST_VOL_10);
    first.setVoiceConfig(0, voice);
    final PlayerConfig second = new PlayerConfig(first);
    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());

    voice.setVolume(0);
    first.getVoiceConfig(0).setInstrument(0);
    assertEquals(TEST_VOL_10, first.getVoiceConfig(0).getVolume());
    assertEquals(Instrument.HARPSICHORD.getProgram(), first.getVoiceConfig(0).getInstrument());
    assertEquals(Voice.ALTO.getBaseVolume(), first.getVoiceConfig(1).getVolume());

    final VoiceConfig changed = second.getVoiceConfig(0);
    changed.setOctave(VoiceConfig.MIN_OCTAVE);
    second.setVoiceConfig(0, changed);
    assertNotEquals(first, second);
    assertEquals(Voice.SOPRANO.getBaseOctave(), first.getVoiceConfig(0).getOctave());
  }

  @Test
  void givenConfigs_whenCompared_thenUsesPlaybackSettings() {
    // Given
    final PlayerConfig config = new PlayerConfig(TEST_OCTAVE_SHIFT_2, TEST_VOL_3, TEST_BPM_120);

    // When & Then
    assertNotEquals(new Object(), config);
    assertNotEquals(new PlayerConfig(TEST_OCTAVE_SHIFT_1, TEST_VOL_3, TEST_BPM_120), config);
    assertNotEquals(new PlayerConfig(TEST_OCTAVE_SHIFT_2, TEST_VOL_4, TEST_BPM_120), config);
    assertNotEquals(new PlayerConfig(TEST_OCTAVE_SHIFT_2, TEST_VOL_3, TEST_BPM_121), config);
    assertEquals(config.hashCode(), config.hashCode());
  }
}
