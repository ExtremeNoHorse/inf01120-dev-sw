package com.player.interpreter.domain.commands;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.interpreter.domain.JFugueTokenFactory;
import com.player.interpreter.domain.MusicalDuration;

/**
 * Represents a musical note command that reads the current voice state to generate a JFugue token.
 *
 * <p>Supports accidentals (e.g., "#", "b") and duration figures (e.g., semibreve, semínima).
 */
public record Note(String cmd, MusicalDuration duration) implements Command {

  /**
   * Constructs a new {@code Note} command with no explicit duration (default behavior).
   *
   * @param cmd the musical note character and optional accidental (e.g., "A", "C#", "Bb")
   * @throws NullPointerException if the provided command character is {@code null}
   */
  public Note(final String cmd) {
    this(cmd, null);
  }

  /**
   * Retrieves the raw note command name including accidentals.
   *
   * @return the command string
   */
  @Override
  public String cmd() {
    return cmd;
  }

  /**
   * Retrieves the musical duration figure, if set.
   *
   * @return the {@link MusicalDuration}, or {@code null} if none
   */
  @Override
  public MusicalDuration duration() {
    return duration;
  }

  @Override
  public SoundToken execute(final PlayerConfig playerConfig, final VoiceConfig voiceConfig) {
    final MusicalDuration effectiveDuration =
        this.duration != null ? this.duration : MusicalDuration.QUARTER_NOTE;
    final String jFugueToken = buildJfugueToken(this.cmd, this.duration, voiceConfig);
    return new SoundToken(jFugueToken, effectiveDuration);
  }

  private static String buildJfugueToken(
      final String jfugueNote, final MusicalDuration duration, final VoiceConfig voiceConfig) {
    final String durationToken = duration != null ? duration.getJfugueToken() : "";
    return JFugueTokenFactory.note(
        jfugueNote, voiceConfig.getOctave(), durationToken, voiceConfig.getVolume());
  }
}
