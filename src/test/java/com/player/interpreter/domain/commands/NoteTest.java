package com.player.interpreter.domain.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.interpreter.domain.MusicalDuration;
import org.junit.jupiter.api.Test;

class NoteTest {
  private static final int TEST_OCTAVE_5 = 5;
  private static final int TEST_VOLUME_80 = 80;

  @Test
  void givenValidNoteAndConfig_whenExecute_thenReturnsFormattedToken() {
    // Given
    final Note note = new Note("C");
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);
    voiceConfig.setOctave(2);
    voiceConfig.setVolume(10);

    // When
    final SoundToken result = note.execute(settings, voiceConfig);

    // Then
    assertEquals("C2a10", result.token());
    assertEquals(MusicalDuration.QUARTER_NOTE, result.duration());
    assertEquals("C", note.cmd());
    assertNull(note.duration());
  }

  @Test
  void givenNoteWithAccidentalAndDuration_whenExecute_thenReturnsFullJfugueToken() {
    // Given
    final Note sharpNote = new Note("A#", MusicalDuration.QUARTER_NOTE);
    final Note flatNote = new Note("Bb", MusicalDuration.WHOLE_NOTE);
    final PlayerConfig settings = PlayerConfig.defaults();
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(0, settings);
    voiceConfig.setOctave(TEST_OCTAVE_5);
    voiceConfig.setVolume(TEST_VOLUME_80);

    // When
    final SoundToken sharpResult = sharpNote.execute(settings, voiceConfig);
    final SoundToken flatResult = flatNote.execute(settings, voiceConfig);

    // Then
    assertEquals("A#5qa80", sharpResult.token());
    assertEquals(MusicalDuration.QUARTER_NOTE, sharpResult.duration());
    assertEquals(MusicalDuration.QUARTER_NOTE, sharpNote.duration());

    assertEquals("Bb5wa80", flatResult.token());
    assertEquals(MusicalDuration.WHOLE_NOTE, flatResult.duration());
    assertEquals(MusicalDuration.WHOLE_NOTE, flatNote.duration());
  }
}
