package com.player.config;

import java.util.Objects;

/** Initial settings or independent mutable playback state for one voice. */
public final class VoiceConfig {
  public static final int MIN_OCTAVE = 0;
  public static final int MAX_OCTAVE = 9;

  private static final int MIN_INSTRUMENT = 0;
  private static final int MAX_INSTRUMENT = 127;

  private final Voice voice;
  private int instrument;
  private int octave;
  private int volume;

  private VoiceConfig(final Voice voice) {
    this.voice = Objects.requireNonNull(voice, "Voice cannot be null");
    this.setInstrument(voice.getInstrument().getProgram());
    this.setOctave(voice.getBaseOctave());
    this.setVolume(voice.getBaseVolume());
  }

  /**
   * Copies a voice's settings without sharing mutable state.
   *
   * @param source the voice settings to copy
   */
  public VoiceConfig(final VoiceConfig source) {
    this.voice = source.voice;
    this.instrument = source.instrument;
    this.octave = source.octave;
    this.volume = source.volume;
  }

  /**
   * Creates untransposed initial settings from the four cycling voice profiles.
   *
   * @param voiceIndex zero-based source line index
   * @return independent initial settings
   */
  public static VoiceConfig defaults(final int voiceIndex) {
    return new VoiceConfig(Voice.forIndex(voiceIndex));
  }

  /**
   * Creates runtime settings for the requested voice, applying the global octave shift.
   *
   * @param voiceIndex zero-based voice index
   * @param playerConfig global playback settings
   * @return independent state initialized from configured values or voice defaults
   */
  public static VoiceConfig forVoice(final int voiceIndex, final PlayerConfig playerConfig) {
    final PlayerConfig settings =
        Objects.requireNonNull(playerConfig, "PlayerConfig cannot be null");
    final VoiceConfig config = settings.getVoiceConfig(voiceIndex);
    config.setOctave(config.getOctave() + settings.getOctaveShift());
    return config;
  }

  public int getInstrument() {
    return instrument;
  }

  public Voice getVoice() {
    return voice;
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

  @Override
  public boolean equals(final Object obj) {
    return obj instanceof VoiceConfig other
        && voice == other.voice
        && instrument == other.instrument
        && octave == other.octave
        && volume == other.volume;
  }

  @Override
  public int hashCode() {
    return Objects.hash(voice, instrument, octave, volume);
  }
}
