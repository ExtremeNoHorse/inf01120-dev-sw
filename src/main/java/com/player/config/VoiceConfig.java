package com.player.config;

import java.util.Objects;

/** Mutable playback state for one voice while interpreting a music line. */
public final class VoiceConfig {
  public static final int MIN_OCTAVE = 0;
  public static final int MAX_OCTAVE = 9;

  private static final int MIN_INSTRUMENT = 0;
  private static final int MAX_INSTRUMENT = 127;

  private final Voice voice;
  private int instrument;
  private int octave;
  private int volume;

  private VoiceConfig(final Voice voice, final int octaveShift) {
    this.voice = Objects.requireNonNull(voice, "Voice cannot be null");
    this.setInstrument(voice.getInstrument().getProgram());
    this.setOctave(voice.getBaseOctave() + octaveShift);
    this.setVolume(voice.getBaseVolume());
  }

  /**
   * Creates runtime settings for the requested voice, applying the global octave shift.
   *
   * @param voiceIndex zero-based voice index
   * @param playerConfig global playback settings
   * @return mutable state initialized from that voice's defaults
   */
  public static VoiceConfig forVoice(final int voiceIndex, final PlayerConfig playerConfig) {
    final PlayerConfig settings =
        Objects.requireNonNull(playerConfig, "PlayerConfig cannot be null");
    return new VoiceConfig(Voice.forIndex(voiceIndex), settings.getOctaveShift());
  }

  public int getInstrument() {
    return instrument;
  }

  /**
   * Sets the current voice's instrument identifier with boundary clamping.
   *
   * @param instrument the General MIDI program number
   */
  public void setInstrument(final int instrument) {
    this.instrument = Math.clamp(instrument, MIN_INSTRUMENT, MAX_INSTRUMENT);
  }

  public int getOctave() {
    return octave;
  }

  /**
   * Sets the current voice's octave with boundary clamping.
   *
   * @param octave the octave number
   */
  public void setOctave(final int octave) {
    this.octave = Math.clamp(octave, MIN_OCTAVE, MAX_OCTAVE);
  }

  public int getVolume() {
    return volume;
  }

  /**
   * Sets the current voice's note velocity with boundary clamping.
   *
   * @param volume the MIDI velocity (0-127)
   */
  public void setVolume(final int volume) {
    this.volume = Math.clamp(volume, PlayerConfig.MIN_VOLUME, PlayerConfig.MAX_VOLUME);
  }

  /** Raises the current octave, returning to this voice's default at the upper limit. */
  public void increaseOctaveRelative() {
    this.octave = this.octave == MAX_OCTAVE ? voice.getBaseOctave() : this.octave + 1;
  }

  /** Lowers the current octave, returning to this voice's default at the lower limit. */
  public void decreaseOctaveRelative() {
    this.octave = this.octave == MIN_OCTAVE ? voice.getBaseOctave() : this.octave - 1;
  }

  /** Doubles note velocity, clamping to the MIDI range. */
  public void doubleVolume() {
    this.volume = Math.clamp(this.volume * 2, PlayerConfig.MIN_VOLUME, PlayerConfig.MAX_VOLUME);
  }
}
