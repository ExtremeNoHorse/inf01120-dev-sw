package com.player.audio;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Interface abstracting audio playback mechanisms, isolating third-party sound libraries like
 * JFugue.
 */
public interface AudioEngine {

  /**
   * Plays the given musical pattern string.
   *
   * @param pattern the JFugue pattern to play
   */
  void play(final String pattern);

  /** Pauses the currently running playback. */
  void pause();

  /** Resumes playback from the paused state. */
  void resume();

  /** Stops playback and resets state. */
  void stop();

  /**
   * Exports music as MIDI file.
   *
   * @param patternStr text used to play the music
   * @param targetPath path in which the MIDI file will be saved
   * @throws IOException if creating directories or writing the MIDI file fails
   */
  void exportMidi(String patternStr, Path targetPath) throws IOException;

  /**
   * Seeks to a specific tick position in the audio stream.
   *
   * @param index tick or millisecond index to seek to
   */
  void seek(final int index);

  /**
   * Reports the current playback position.
   *
   * @return current tick position, or 0 when nothing is loaded
   */
  long getTickPosition();

  /**
   * Reports the total length of the loaded music.
   *
   * @return total length in ticks, or 0 when nothing is loaded
   */
  long getTickLength();

  /**
   * Checks whether a music is loaded and not finished (playing or paused).
   *
   * @return {@code true} while a playback session is active
   */
  boolean isActive();
}
