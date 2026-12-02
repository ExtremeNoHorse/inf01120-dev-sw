package com.player.config;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Global playback settings and untransposed initial settings indexed by source line. */
public final class PlayerConfig {
  public static final int DEFAULT_BPM = 120;
  public static final int MIN_BPM = 20;
  public static final int MAX_BPM = 300;
  public static final int BPM_DELTA = 10;

  public static final int DEFAULT_VOLUME = 100;
  public static final int MIN_VOLUME = 0;
  public static final int MAX_VOLUME = 127;

  public static final int DEFAULT_OCTAVE_SHIFT = 0;
  // Preserve the existing octave control's transposition range.
  public static final int MIN_OCTAVE_SHIFT = -6;
  public static final int MAX_OCTAVE_SHIFT = 3;

  private int octaveShift;
  private int globalVolume;
  private int globalBpm;
  private final Map<Integer, VoiceConfig> voices = new HashMap<>();

  /**
   * Constructs global settings with the octave shift, channel volume, and tempo.
   *
   * @param octaveShift the octave shift applied to all voices
   * @param globalVolume the global MIDI channel volume (0-127)
   * @param globalBpm the global tempo in beats per minute
   */
  public PlayerConfig(final int octaveShift, final int globalVolume, final int globalBpm) {
    this.setOctaveShift(octaveShift);
    this.setGlobalVolume(globalVolume);
    this.setGlobalBpm(globalBpm);
  }

  /**
   * Copies the global settings and each voice's initial settings.
   *
   * @param source the settings to copy
   */
  public PlayerConfig(final PlayerConfig source) {
    this.octaveShift = source.octaveShift;
    this.globalVolume = source.globalVolume;
    this.globalBpm = source.globalBpm;
    source.voices.forEach((index, config) -> voices.put(index, new VoiceConfig(config)));
  }

  /**
   * Returns independent initial settings for a source line, falling back to its voice profile.
   *
   * @param voiceIndex zero-based source line index, including empty lines
   * @return a copy of the initial settings, before global transposition
   */
  public VoiceConfig getVoiceConfig(final int voiceIndex) {
    final VoiceConfig config = voices.get(voiceIndex);
    return config == null ? VoiceConfig.defaults(voiceIndex) : new VoiceConfig(config);
  }

  /**
   * Stores a copy of a source line's initial settings.
   *
   * @param voiceIndex zero-based source line index
   * @param config initial settings, before global transposition
   */
  public void setVoiceConfig(final int voiceIndex, final VoiceConfig config) {
    voices.put(voiceIndex, new VoiceConfig(config));
  }

  /**
   * Creates the default global playback settings.
   *
   * @return the default playback settings
   */
  public static PlayerConfig defaults() {
    return new PlayerConfig(DEFAULT_OCTAVE_SHIFT, DEFAULT_VOLUME, DEFAULT_BPM);
  }

  /**
   * Returns the octave shift applied to each voice's configured initial octave.
   *
   * @return the octave shift for all voices
   */
  public int getOctaveShift() {
    return octaveShift;
  }

  /**
   * Sets the octave shift, clamped to the global control's range.
   *
   * @param octaveShift the octave shift applied to all voices
   */
  public void setOctaveShift(final int octaveShift) {
    this.octaveShift = Math.clamp(octaveShift, MIN_OCTAVE_SHIFT, MAX_OCTAVE_SHIFT);
  }

  public int getGlobalVolume() {
    return globalVolume;
  }

  /**
   * Sets global MIDI channel volume with boundary clamping.
   *
   * @param globalVolume the MIDI channel volume (0-127)
   */
  public void setGlobalVolume(final int globalVolume) {
    this.globalVolume = Math.clamp(globalVolume, MIN_VOLUME, MAX_VOLUME);
  }

  public int getGlobalBpm() {
    return globalBpm;
  }

  /**
   * Sets tempo in BPM with boundary clamping.
   *
   * @param globalBpm the tempo in beats per minute
   */
  public void setGlobalBpm(final int globalBpm) {
    this.globalBpm = Math.clamp(globalBpm, MIN_BPM, MAX_BPM);
  }

  /**
   * Increases global BPM by delta.
   *
   * @param delta the increase in beats per minute
   */
  public void increaseBpm(final int delta) {
    this.setGlobalBpm(this.globalBpm + delta);
  }

  /**
   * Decreases global BPM by delta.
   *
   * @param delta the decrease in beats per minute
   */
  public void decreaseBpm(final int delta) {
    this.setGlobalBpm(this.globalBpm - delta);
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof PlayerConfig other)) {
      return false;
    }
    return this.octaveShift == other.octaveShift
        && this.globalVolume == other.globalVolume
        && this.globalBpm == other.globalBpm
        && this.voices.equals(other.voices);
  }

  @Override
  public int hashCode() {
    return Objects.hash(this.octaveShift, this.globalVolume, this.globalBpm, this.voices);
  }
}
