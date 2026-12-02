package com.player.interpreter.domain.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import org.junit.jupiter.api.Test;

class ConfigUpdateTest {

  @Test
  void givenValidAction_whenExecute_thenUpdatesConfigAndReturnsString() {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);
    final ConfigUpdate update =
        new ConfigUpdate(
            (_, voice) -> {
              voice.setOctave(1);
              return "I10";
            });

    // When
    final SoundToken result = update.execute(settings, voiceConfig);

    // Then
    assertNotNull(result);
    assertEquals("I10", result.token());
    assertNull(result.duration());
    assertEquals(1, voiceConfig.getOctave());
    assertEquals(PlayerConfig.DEFAULT_OCTAVE_SHIFT, settings.getOctaveShift());
  }

  @Test
  void givenActionReturningEmptyOrNull_whenExecute_thenReturnsEmptyOrNull() {
    // Given
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);
    final ConfigUpdate emptyUpdate = new ConfigUpdate((_, _) -> "");
    final ConfigUpdate nullUpdate = new ConfigUpdate((_, _) -> null);

    // When & Then
    assertEquals(SoundToken.EMPTY, emptyUpdate.execute(settings, voiceConfig));
    assertNull(nullUpdate.execute(settings, voiceConfig));
  }
}
