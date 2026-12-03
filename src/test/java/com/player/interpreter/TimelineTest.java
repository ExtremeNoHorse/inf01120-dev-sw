package com.player.interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.config.Instrument;
import com.player.config.PlayerConfig;
import com.player.config.Voice;
import com.player.interpreter.domain.DomainMapper;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TimelineTest {
  private static final int VOICE_COUNT = 6;
  private static final int REPEATED_SOPRANO_INDEX = 4;
  private static final double WHOLE_PLUS_QUARTER = 5.0;
  private static final double HALFWAY = 0.5;
  private static final double NEAR_END = 0.9;
  private static final double BEYOND_END = 1.5;
  private static final int SECOND_NOTE = 4;
  private static final int AFTER_DELAY = 4;
  private static final int SECOND_LINE_START = 4;
  private static final int SECOND_LINE_START_CRLF = 5;

  private final Interpreter interpreter =
      new Interpreter(DomainMapper.defaults(), PlayerConfig.defaults());

  @Test
  void givenDifferentDurations_whenHalfway_thenStillOnTheLongNote() {
    // Given & When
    // "C:1" lasts 4 beats and "D:3" lasts 1: halfway (2.5 beats) is still the whole note
    final Timeline timeline =
        interpreter.compile("C:1 D:3", interpreter.getPlayerConfig()).timeline();

    // Then
    assertEquals(WHOLE_PLUS_QUARTER, timeline.length());
    assertEquals(List.of(0), timeline.offsetsAt(HALFWAY));
    assertEquals(List.of(SECOND_NOTE), timeline.offsetsAt(NEAR_END));
  }

  @Test
  void givenDelayPrefix_whenStarting_thenHighlightsThePrefixThenTheNote() {
    // Given & When
    final Timeline timeline =
        interpreter.compile("[1] C:3", interpreter.getPlayerConfig()).timeline();

    // Then
    assertEquals(List.of(0), timeline.offsetsAt(0.0));
    assertEquals(List.of(AFTER_DELAY), timeline.offsetsAt(HALFWAY));
  }

  @Test
  void givenShorterSecondVoice_whenItEnds_thenOnlyTheLongerVoiceIsHighlighted() {
    // Given & When
    final Timeline timeline =
        interpreter.compile("C:1\nC:3", interpreter.getPlayerConfig()).timeline();

    // Then
    assertEquals(List.of(0, SECOND_LINE_START), timeline.offsetsAt(0.0));
    assertEquals(List.of(0), timeline.offsetsAt(HALFWAY));
  }

  @Test
  void givenWindowsLineBreaks_whenInterpret_thenOffsetsPointToTheText() {
    // Given & When
    final Timeline timeline =
        interpreter.compile("C:3\r\nD:3", interpreter.getPlayerConfig()).timeline();

    // Then
    assertEquals(List.of(0, SECOND_LINE_START_CRLF), timeline.offsetsAt(0.0));
  }

  @Test
  void givenSilentCommandsOrEmptyText_whenInterpret_thenNothingIsHighlighted() {
    // Given & When & Then
    assertTrue(
        interpreter.compile("", interpreter.getPlayerConfig()).timeline().offsetsAt(0.0).isEmpty());
    assertTrue(
        interpreter
            .compile("C:3", interpreter.getPlayerConfig())
            .timeline()
            .offsetsAt(BEYOND_END)
            .isEmpty());
    assertEquals(0.0, interpreter.compile("??", interpreter.getPlayerConfig()).timeline().length());
  }

  @Test
  void givenEmptyLinesAndTrailingNewline_whenCompiled_thenRetainsSourceIndicesAndProfiles() {
    final Timeline timeline =
        interpreter.compile("C\r\n\r\nC\r\nC\r\nC\r\n", interpreter.getPlayerConfig()).timeline();
    final List<Timeline.VoiceState> states = timeline.voicesAt(0);
    assertEquals(VOICE_COUNT, states.size());
    assertEquals(
        IntStream.range(0, VOICE_COUNT).boxed().toList(),
        states.stream().map(Timeline.VoiceState::index).toList());
    assertEquals(Timeline.Status.FINISHED, states.get(1).status());
    assertEquals(Voice.TENOR.getBaseOctave(), states.get(2).octave());
    assertEquals(Voice.SOPRANO.getBaseOctave(), states.get(REPEATED_SOPRANO_INDEX).octave());
    assertEquals(Voice.ALTO.getBaseOctave(), states.getLast().octave());
    assertEquals(
        VOICE_COUNT,
        interpreter
            .compile("\n\n\n\n\n", interpreter.getPlayerConfig())
            .timeline()
            .voices()
            .size());
  }

  @Test
  void givenCommandsAfterDelay_whenSeekingBothWays_thenReconstructsStatesAndGlobalTempo() {
    final Timeline timeline =
        interpreter.compile("[2] C !?C>C\nC:1", interpreter.getPlayerConfig()).timeline();
    final Timeline.VoiceState waiting = timeline.voicesAt(0).getFirst();
    assertEquals(Timeline.Status.WAITING, waiting.status());
    assertEquals(Voice.SOPRANO.getBaseVolume(), waiting.volume());
    assertEquals(PlayerConfig.DEFAULT_BPM, timeline.bpmAt(0));

    final Timeline.VoiceState changed = timeline.voicesAt(NEAR_END).getFirst();
    assertEquals(Timeline.Status.PLAYING, changed.status());
    assertEquals(Instrument.BANDONEON.getProgram(), changed.instrument());
    assertEquals(PlayerConfig.MAX_VOLUME, changed.volume());
    assertEquals(Voice.SOPRANO.getBaseOctave() + 1, changed.octave());
    assertEquals(PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA, timeline.bpmAt(NEAR_END));
    assertEquals(Timeline.Status.FINISHED, timeline.voicesAt(NEAR_END).getLast().status());
    assertEquals(waiting, timeline.voicesAt(-1).getFirst());
    assertEquals(PlayerConfig.DEFAULT_BPM, timeline.bpmAt(0));
    assertTrue(timeline.voicesAt(1).stream().allMatch(v -> v.status() == Timeline.Status.FINISHED));
  }

  @Test
  void givenTempoChangesInDifferentVoices_whenSeeking_thenUsesBeatOrderAndMidiTieOrder() {
    final Timeline timeline =
        interpreter.compile("C:1>C\nC<C:1", interpreter.getPlayerConfig()).timeline();
    assertEquals(PlayerConfig.DEFAULT_BPM, timeline.bpmAt(0));
    assertEquals(PlayerConfig.DEFAULT_BPM, timeline.bpmAt(HALFWAY));
    assertEquals(PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA, timeline.bpmAt(NEAR_END));
    final Timeline tied = interpreter.compile("C>C\nC>C", interpreter.getPlayerConfig()).timeline();
    assertEquals(PlayerConfig.DEFAULT_BPM + 2 * PlayerConfig.BPM_DELTA, tied.bpmAt(HALFWAY));
  }

  @Test
  void givenTimelineSnapshots_whenAnotherInterpretationRuns_thenKeepsItsEventsAndSettings() {
    final Timeline first = interpreter.compile("C !?C", interpreter.getPlayerConfig()).timeline();
    final List<Timeline.VoiceState> states = first.voicesAt(HALFWAY);
    interpreter.compile("C\nC", interpreter.getPlayerConfig()).pattern();
    assertEquals(states, first.voicesAt(HALFWAY));
    assertEquals(2, first.length());
    assertThrows(UnsupportedOperationException.class, () -> first.voices().clear());
    assertThrows(
        UnsupportedOperationException.class, () -> first.voices().getFirst().changes().clear());
  }
}
