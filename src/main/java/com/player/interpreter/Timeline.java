package com.player.interpreter;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Playback events and configuration snapshots, measured in beats (quarter notes). */
public final class Timeline {
  /** A voice's playback status. */
  public enum Status {
    STOPPED,
    WAITING,
    PLAYING,
    PAUSED,
    FINISHED
  }

  /**
   * A character that produces a note or a rest.
   *
   * @param offset character position in the source text
   * @param start beat where it starts
   * @param end beat where it ends
   */
  public record Event(int offset, double start, double end) {}

  /**
   * Immutable settings at a point in a voice's execution.
   *
   * @param beat when the settings take effect
   * @param instrument General MIDI program
   * @param volume note velocity
   * @param octave effective octave, including global transposition
   */
  public record VoiceChange(double beat, int instrument, int volume, int octave) {
    /**
     * Captures the mutable execution state.
     *
     * @param beat when the settings take effect
     * @param config current voice settings
     * @return an immutable snapshot
     */
    public static VoiceChange at(final double beat, final VoiceConfig config) {
      return new VoiceChange(beat, config.getInstrument(), config.getVolume(), config.getOctave());
    }
  }

  /**
   * Global tempo at a point in the music.
   *
   * @param beat when the tempo takes effect
   * @param bpm global beats per minute
   */
  public record TempoChange(double beat, int bpm) {}

  /**
   * One source line, including empty lines.
   *
   * @param index zero-based source line / MIDI voice index
   * @param events sounds and rests in order
   * @param changes initial settings and subsequent configuration changes in order
   * @param entry beat after the initial delay
   */
  public record Track(int index, List<Event> events, List<VoiceChange> changes, double entry) {
    public Track {
      events = List.copyOf(events);
      changes = List.copyOf(changes);
    }

    private VoiceState stateAt(final double beat) {
      VoiceChange current = changes.getFirst();
      for (final VoiceChange change : changes) {
        if (change.beat() > beat) {
          break;
        }
        current = change;
      }
      final double end = events.isEmpty() ? 0 : events.getLast().end();
      final Status status =
          beat >= end ? Status.FINISHED : beat < entry ? Status.WAITING : Status.PLAYING;
      return new VoiceState(
          index, current.instrument(), current.volume(), current.octave(), status);
    }
  }

  /**
   * Values and status to display for a voice, without interpreting its text again.
   *
   * @param index zero-based source line / MIDI voice index
   * @param instrument current General MIDI program
   * @param volume current note velocity
   * @param octave current octave
   * @param status current playback status
   */
  public record VoiceState(int index, int instrument, int volume, int octave, Status status) {}

  private final List<Track> voices;
  private final List<TempoChange> tempos;
  private final double length;
  private final int initialBpm;

  /**
   * Creates a timeline from sound events using the standard voice profiles.
   *
   * @param voices events of each source line
   */
  public Timeline(final List<List<Event>> voices) {
    this(
        IntStream.range(0, voices.size())
            .mapToObj(
                index ->
                    new Track(
                        index,
                        voices.get(index),
                        List.of(VoiceChange.at(0, VoiceConfig.defaults(index))),
                        0))
            .toList(),
        PlayerConfig.DEFAULT_BPM,
        List.of());
  }

  /**
   * Creates an immutable execution timeline.
   *
   * @param voices tracks in source line order, including empty lines
   * @param initialBpm configured global tempo
   * @param tempos global tempo changes emitted by the interpreter
   */
  public Timeline(final List<Track> voices, final int initialBpm, final List<TempoChange> tempos) {
    this.voices = List.copyOf(voices);
    this.initialBpm = initialBpm;
    this.tempos = tempos.stream().sorted(Comparator.comparingDouble(TempoChange::beat)).toList();
    this.length =
        voices.stream()
            .flatMap(track -> track.events().stream())
            .mapToDouble(Event::end)
            .max()
            .orElse(0);
  }

  /**
   * Returns tracks with their source line identity and configuration changes.
   *
   * @return immutable tracks
   */
  public List<Track> voices() {
    return voices;
  }

  /**
   * Total length of the music, given by its longest voice.
   *
   * @return length in beats
   */
  public double length() {
    return length;
  }

  /**
   * Reconstructs each voice's settings and status at a playback position, including backward seeks.
   *
   * @param fraction playback progress from 0.0 to 1.0
   * @return current states in source line order
   */
  public List<VoiceState> voicesAt(final double fraction) {
    final double beat = beatAt(fraction);
    return voices.stream().map(track -> track.stateAt(beat)).toList();
  }

  /**
   * Returns the global tempo at a playback position.
   *
   * @param fraction playback progress from 0.0 to 1.0
   * @return global tempo in BPM
   */
  public int bpmAt(final double fraction) {
    final double beat = beatAt(fraction);
    int bpm = initialBpm;
    for (final TempoChange tempo : tempos) {
      if (tempo.beat() > beat) {
        break;
      }
      bpm = tempo.bpm();
    }
    return bpm;
  }

  /**
   * Finds the character sounding in each voice at the given point of the music.
   *
   * @param fraction playback progress from 0.0 to 1.0
   * @return sounding offsets; finished voices are left out
   */
  public List<Integer> offsetsAt(final double fraction) {
    final double beat = beatAt(fraction);
    final List<Integer> offsets = new ArrayList<>();
    for (final Track track : voices) {
      for (final Event event : track.events()) {
        if (event.start() <= beat && beat < event.end()) {
          offsets.add(event.offset());
          break;
        }
      }
    }
    return offsets;
  }

  private double beatAt(final double fraction) {
    return Math.clamp(fraction, 0.0, 1.0) * length;
  }
}
