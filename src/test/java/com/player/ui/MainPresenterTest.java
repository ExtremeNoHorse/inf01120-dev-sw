package com.player.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.Player;
import com.player.audio.AudioEngine;
import com.player.config.Instrument;
import com.player.config.PlayerConfig;
import com.player.config.Voice;
import com.player.config.VoiceConfig;
import com.player.interpreter.Interpreter;
import com.player.interpreter.Timeline;
import com.player.interpreter.domain.DomainMapper;
import com.player.repository.FileMusicRepository;
import com.player.repository.Music;
import com.player.usecase.MusicLibrary;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;
import org.jfugue.midi.MidiFileManager;
import org.jfugue.pattern.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class MainPresenterTest {
  private static final long LENGTH = 1000;
  private static final int HALF = 500;
  private static final int HALF_VOLUME = 50;
  private static final int LOW_VOLUME = 20;
  private static final int DOUBLED_VOLUME = 40;
  private static final int NEAR_END = 900;
  private static final int VISIBLE_VOICE_COUNT = 4;
  private static final int BASS_INDEX = 3;
  private static final int LAST_LINE_INDEX = 5;
  private static final int REPEATED_SOPRANO_INDEX = 4;
  private static final String START = "start";
  private static final String EDITOR = "editor";
  private static final String NOTE = "C:3";
  private static final String SONG = "Song";
  private static final String SECOND = "B";

  private Path tempDir;
  private FakeEngine engine;
  private FakeView view;
  private MusicLibrary library;
  private Player player;
  private MainPresenter presenter;

  @BeforeEach
  void setUp(@TempDir final Path dir) {
    tempDir = dir;
    engine = new FakeEngine();
    view = new FakeView();
    library = new MusicLibrary(new FileMusicRepository(dir.resolve("musics").toString()));
    player = new Player(new Interpreter(DomainMapper.defaults(), PlayerConfig.defaults()), engine);
    presenter = new MainPresenter(library, player);
    presenter.attach(view);
  }

  @Test
  void givenAttach_thenShowsStartScreenEmptyListAndDefaultSettings() {
    // Then
    assertEquals(START, view.screen);
    assertTrue(view.musics.isEmpty());
    assertEquals(
        List.of(
            PlayerConfig.DEFAULT_OCTAVE_SHIFT,
            PlayerConfig.DEFAULT_BPM,
            PlayerConfig.DEFAULT_VOLUME),
        view.settings);
  }

  @Test
  void givenTypeText_whenNameGiven_thenCreatesAndOpensEditor() {
    // Given
    view.answers.add("Pedra");

    // When
    presenter.onTypeText();

    // Then
    assertEquals(EDITOR, view.screen);
    assertEquals("Pedra", view.selected.getName());
    assertEquals(1, view.musics.size());
  }

  @Test
  void givenTypeText_whenCancelled_thenStaysOnStartScreen() {
    // When
    presenter.onTypeText();

    // Then
    assertEquals(START, view.screen);
    assertTrue(view.musics.isEmpty());
  }

  @Test
  void givenTypeText_whenBlankName_thenShowsError() {
    // Given
    view.answers.add(" ");

    // When
    presenter.onTypeText();

    // Then
    assertEquals(1, view.errors.size());
  }

  @Test
  void givenUpload_whenFileChosen_thenImportsAndOpensIt() throws IOException {
    // Given
    final Path file = tempDir.resolve("poema.txt");
    Files.writeString(file, NOTE);
    view.textFile = file;

    // When
    presenter.onUpload();

    // Then
    assertEquals(EDITOR, view.screen);
    assertEquals(NOTE, view.editorText);
    assertEquals("poema", view.selected.getName());
  }

  @Test
  void givenEditedText_whenSave_thenPersists() {
    // Given
    final Music music = openNew(SONG);
    view.editorText = "D:3";

    // When
    presenter.onSave();

    // Then
    assertEquals("D:3", library.listAll().getFirst().getContent());
    assertEquals("D:3", music.getContent());
  }

  @Test
  void givenNoMusicOpen_whenSaveOrPlay_thenDoesNothing() {
    // When
    presenter.onSave();
    presenter.onPlayPause();

    // Then
    assertNull(engine.played);
    assertTrue(view.errors.isEmpty());
  }

  @Test
  void givenMusic_whenRenamed_thenListShowsNewName() {
    // Given
    final Music music = openNew("Old");
    view.answers.add("New");

    // When
    presenter.onRename(music);

    // Then
    assertEquals("New", view.musics.getFirst().getName());
  }

  @Test
  void givenOpenMusic_whenDeletedAndConfirmed_thenGoesBackToStart() {
    // Given
    final Music music = openNew(SONG);
    view.confirmAnswer = true;

    // When
    presenter.onDelete(music);

    // Then
    assertEquals(START, view.screen);
    assertTrue(view.musics.isEmpty());
  }

  @Test
  void givenOtherMusic_whenDeleted_thenKeepsEditorOpen() {
    // Given
    final Music first = openNew("A");
    openNew(SECOND);
    view.confirmAnswer = true;

    // When
    presenter.onDelete(first);

    // Then
    assertEquals(EDITOR, view.screen);
    assertEquals(1, view.musics.size());
  }

  @Test
  void givenDeleteNotConfirmed_thenKeepsMusic() {
    // Given
    final Music music = openNew(SONG);

    // When
    presenter.onDelete(music);

    // Then
    assertEquals(1, view.musics.size());
  }

  @Test
  void givenOpenMusic_whenExported_thenWritesMidiWithEditorText() {
    // Given
    final Music music = openNew(SONG);
    view.editorText = NOTE;
    view.exportFile = tempDir.resolve("out.mid");

    // When
    presenter.onExport(music);

    // Then
    assertTrue(Files.exists(view.exportFile));
    assertEquals(1, view.infos.size());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" \t\n"})
  void givenMissingText_whenPlayingOrExporting_thenRejectsWithoutOverwritingExistingFile(
      final String text) throws IOException {
    final Music music = openNew(SONG);
    view.editorText = text;
    view.exportFile = tempDir.resolve("existing.mid");
    final String original = "existing recording";
    Files.writeString(view.exportFile, original);

    presenter.onPlayPause();
    presenter.onExport(music);

    assertNull(engine.played);
    assertEquals(2, view.errors.size());
    assertEquals(original, Files.readString(view.exportFile));
    assertTrue(view.configurationEditable);
  }

  @Test
  void givenEmptyMusic_whenExported_thenShowsValidationError() {
    // Given
    final Music music = openNew(SONG);
    openNew("Other");
    view.exportFile = tempDir.resolve("out.mid");

    // When
    presenter.onExport(music);

    // Then
    assertEquals(1, view.errors.size());
    assertFalse(Files.exists(view.exportFile));
  }

  @Test
  void givenText_whenPlayPauseResume_thenTogglesEngine() {
    // Given
    openNew(SONG);
    view.editorText = NOTE;

    // When & Then
    presenter.onPlayPause();
    assertEquals("T120 V0 I6 :CE(7,100) C6qa100", engine.played);
    assertTrue(view.playing);
    assertFalse(view.editorEditable);

    // When & Then
    presenter.onPlayPause();
    assertTrue(engine.paused);
    assertFalse(view.playing);
    assertFalse(view.editorEditable);

    // When & Then
    presenter.onPlayPause();
    assertTrue(engine.resumed);
    assertTrue(view.playing);
    assertFalse(view.editorEditable);
  }

  @Test
  void givenPlayingMusic_whenStopped_thenStopsEngineAndUnlocksEditor() {
    // Given
    openNew(SONG);
    view.editorText = NOTE;
    presenter.onPlayPause();
    assertFalse(view.editorEditable);

    // When
    presenter.onStop();

    // Then
    assertTrue(engine.stopped);
    assertFalse(view.playing);
    assertTrue(view.editorEditable);
    assertEquals(0, view.progress);
    assertTrue(view.highlight.isEmpty());
  }

  @Test
  void givenEmptyText_whenPlay_thenShowsError() {
    // Given
    openNew(SONG);

    // When
    presenter.onPlayPause();

    // Then
    assertNull(engine.played);
    assertEquals(1, view.errors.size());
  }

  @Test
  void givenPlaying_whenTicks_thenShowsProgressAndStopsAtEnd() {
    // Given
    openNew(SONG);
    view.editorText = "ABCD";
    presenter.onPlayPause();

    // When & Then
    engine.active = true;
    engine.position = HALF;
    presenter.onTick();
    assertEquals(HALF, view.progress);
    assertEquals(List.of(2), view.highlight);

    // When & Then
    engine.active = false;
    presenter.onTick();
    assertFalse(view.playing);
    assertEquals(LENGTH, view.progress);
    assertTrue(view.highlight.isEmpty());
    assertTrue(view.configurationEditable);
    assertEquals(Timeline.Status.FINISHED, view.voices.getFirst().status());
  }

  @Test
  void givenPlayStillLoading_whenTick_thenKeepsPlaying() {
    // Given
    openNew(SONG);
    view.editorText = NOTE;
    presenter.onPlayPause();

    // When
    presenter.onTick();

    // Then
    assertTrue(view.playing);
  }

  @Test
  void givenStopped_whenTickRestartSeek_thenEngineUntouched() {
    // When
    presenter.onTick();
    presenter.onRestart();
    presenter.onSeek(HALF);

    // Then
    assertEquals(-1, engine.seek);
  }

  @Test
  void givenPlaying_whenSeekAndRestart_thenMovesEngine() {
    // Given
    openNew(SONG);
    view.editorText = NOTE;
    presenter.onPlayPause();

    // When & Then
    presenter.onSeek(HALF);
    assertEquals(HALF, engine.seek);

    // When & Then
    presenter.onRestart();
    assertEquals(0, engine.seek);
  }

  @Test
  void givenSettingsChange_whenStopped_thenUpdatesViewAndPlayer() {
    // When
    presenter.onOctaveShiftChange(1);
    presenter.onBpmChange(-1);
    presenter.onBpmChange(-1);
    presenter.onVolumeChange(HALF_VOLUME);

    // Then
    assertEquals(List.of(PlayerConfig.DEFAULT_OCTAVE_SHIFT + 1, 100, HALF_VOLUME), view.settings);
    assertEquals(PlayerConfig.DEFAULT_OCTAVE_SHIFT + 1, player.getPlayerConfig().getOctaveShift());
  }

  @Test
  void givenOctaveShift_whenPlaybackStarts_thenShowsShiftAndTransposesAllVoices() {
    // Given
    openNew(SONG);
    view.editorText = "C:3\nC:3";

    // When
    presenter.onOctaveShiftChange(1);
    presenter.onPlayPause();

    // Then
    assertEquals(List.of(1, PlayerConfig.DEFAULT_BPM, PlayerConfig.DEFAULT_VOLUME), view.settings);
    assertEquals("T120 V0 I6 :CE(7,100) C7qa100 V1 I19 :CE(7,100) C6qa80", engine.played);
  }

  @Test
  void givenPlayingOrPaused_whenSettingsChange_thenKeepsInitialSettingsAndDisablesControls() {
    openNew(SONG);
    view.editorText = NOTE;
    presenter.onPlayPause();
    final PlayerConfig initial = player.getPlayerConfig();
    assertFalse(view.configurationEditable);
    changeEverySetting();
    assertEquals(initial, player.getPlayerConfig());
    assertFalse(engine.stopped);

    presenter.onPlayPause();
    assertFalse(view.configurationEditable);
    assertEquals(Timeline.Status.PAUSED, view.voices.getFirst().status());
    changeEverySetting();
    assertEquals(initial, player.getPlayerConfig());
    presenter.onStop();
    assertTrue(view.configurationEditable);
    presenter.onVoiceVolumeChange(0, HALF_VOLUME);
    assertEquals(HALF_VOLUME, view.voices.getFirst().volume());
  }

  private void changeEverySetting() {
    presenter.onVoiceInstrumentChange(0, 0);
    presenter.onVoiceVolumeChange(0, 0);
    presenter.onVoiceOctaveChange(0, 0);
    presenter.onBpmChange(1);
    presenter.onOctaveShiftChange(1);
    presenter.onVolumeChange(0);
  }

  @Test
  void givenTwoMusics_whenNext_thenOpensFollowingOneOnly() {
    // Given
    openNew("A");
    final Music first = view.musics.getFirst();
    openNew(SECOND);
    presenter.onSelect(first);

    // When & Then
    presenter.onNext();
    assertEquals(SECOND, view.selected.getName());

    // When & Then
    presenter.onNext();
    assertEquals(SECOND, view.selected.getName());
  }

  @Test
  void givenSameOrNullSelection_whenSelect_thenIgnores() {
    // Given
    final Music music = openNew("A");
    view.editorText = "edited";

    // When
    presenter.onSelect(music);
    presenter.onSelect(null);

    // Then
    assertEquals("edited", view.editorText);
  }

  @Test
  void givenNoCurrent_whenNext_thenDoesNothing() {
    // When
    presenter.onNext();

    // Then
    assertEquals(START, view.screen);
  }

  @Test
  void givenPlaying_whenNewMusicOrClose_thenStopsEngine() {
    // Given
    openNew(SONG);
    view.editorText = NOTE;
    presenter.onPlayPause();

    // When & Then
    presenter.onNewMusic();
    assertTrue(engine.stopped);
    assertEquals(START, view.screen);

    // When & Then
    presenter.onClose();
    assertFalse(view.playing);
  }

  @Test
  void givenBlankAndTrailingLines_whenTextChanges_thenHidesThemAndKeepsSourceProfiles() {
    openNew(SONG);
    assertTrue(view.voices.isEmpty());
    final String text = " \t\r\nC\r\n\r\nC\r\nC\r\nC\r\n";
    view.editorText = text;
    presenter.onTextChanged();
    assertEquals(VISIBLE_VOICE_COUNT, view.voices.size());
    assertEquals(
        List.of(1, BASS_INDEX, REPEATED_SOPRANO_INDEX, LAST_LINE_INDEX),
        view.voices.stream().map(Timeline.VoiceState::index).toList());
    assertEquals(Voice.ALTO.getBaseOctave(), view.voices.getFirst().octave());
    assertEquals(Voice.SOPRANO.getBaseVolume(), view.voices.get(2).volume());
    assertTrue(view.voices.stream().allMatch(v -> v.status() == Timeline.Status.STOPPED));
    presenter.onVoiceVolumeChange(REPEATED_SOPRANO_INDEX, HALF_VOLUME);
    view.editorText = NOTE;
    presenter.onTextChanged();
    assertEquals(1, view.voices.size());
    view.editorText = text;
    presenter.onTextChanged();
    assertEquals(HALF_VOLUME, view.voices.get(2).volume());
    view.editorText = " \t\n\n";
    presenter.onTextChanged();
    assertTrue(view.voices.isEmpty());
  }

  @Test
  void givenBlankLines_whenPlayingPausingSeekingAndStopping_thenKeepsOnlyNonBlankVoices() {
    openNew(SONG);
    view.editorText = "\nC:1\n \t\nC\n\n";
    presenter.onVoiceVolumeChange(BASS_INDEX, HALF_VOLUME);
    presenter.onPlayPause();
    final List<Integer> indices = List.of(1, BASS_INDEX);
    assertEquals(indices, view.voices.stream().map(Timeline.VoiceState::index).toList());
    assertTrue(engine.played.contains("V3 I70 :CE(7,100) C3a50"));
    assertEquals(HALF_VOLUME, view.voices.getLast().volume());
    presenter.onSeek(HALF);
    assertEquals(Timeline.Status.FINISHED, view.voices.getLast().status());
    presenter.onPlayPause();
    assertEquals(Timeline.Status.PAUSED, view.voices.getFirst().status());
    presenter.onSeek(0);
    assertEquals(Timeline.Status.PAUSED, view.voices.getLast().status());
    presenter.onStop();
    assertEquals(indices, view.voices.stream().map(Timeline.VoiceState::index).toList());
    assertTrue(view.voices.stream().allMatch(v -> v.status() == Timeline.Status.STOPPED));
  }

  @Test
  void givenTwoMusics_whenSwitching_thenPreservesIndependentInitialAndGlobalSettings() {
    final Music first = openNew(SONG);
    view.editorText = "C\nC";
    presenter.onSave();
    presenter.onVoiceVolumeChange(0, HALF_VOLUME);
    presenter.onVoiceInstrumentChange(0, 0);
    presenter.onVoiceOctaveChange(0, 2);
    presenter.onBpmChange(1);
    presenter.onVolumeChange(HALF_VOLUME);
    presenter.onOctaveShiftChange(1);
    final List<Timeline.VoiceState> firstVoices = view.voices;
    final List<Integer> firstGlobals = view.settings;
    final Music second = openNew(SECOND);
    view.editorText = NOTE;
    presenter.onSave();
    presenter.onTextChanged();
    assertEquals(Voice.SOPRANO.getBaseVolume(), view.voices.getFirst().volume());
    assertEquals(PlayerConfig.DEFAULT_BPM, view.settings.get(1));
    presenter.onVoiceVolumeChange(0, LOW_VOLUME);

    presenter.onSelect(first);
    assertEquals(firstVoices, view.voices);
    assertEquals(firstGlobals, view.settings);
    assertEquals(Voice.ALTO.getBaseVolume(), view.voices.getLast().volume());
    presenter.onSelect(second);
    assertEquals(LOW_VOLUME, view.voices.getFirst().volume());
  }

  @Test
  void givenVoiceInputsOutsideLimits_whenStopped_thenClampsAndIgnoresInvalidLineIndices() {
    presenter.onVoiceVolumeChange(0, 0);
    openNew(SONG);
    view.editorText = NOTE;
    presenter.onVoiceInstrumentChange(0, Integer.MAX_VALUE);
    presenter.onVoiceVolumeChange(0, -1);
    presenter.onVoiceOctaveChange(0, Integer.MAX_VALUE);
    assertEquals(PlayerConfig.MAX_VOLUME, view.voices.getFirst().instrument());
    assertEquals(PlayerConfig.MIN_VOLUME, view.voices.getFirst().volume());
    assertEquals(VoiceConfig.MAX_OCTAVE, view.voices.getFirst().octave());
    final List<Timeline.VoiceState> values = view.voices;
    presenter.onVoiceInstrumentChange(-1, 0);
    presenter.onVoiceInstrumentChange(1, 0);
    assertEquals(values, view.voices);
  }

  @Test
  void givenDelayedAndShortVoices_whenPlayingPausingAndSeeking_thenShowsTimedValuesAndStatus() {
    openNew(SONG);
    view.editorText = "[2] C !?C>C\nC:1";
    presenter.onVoiceVolumeChange(0, LOW_VOLUME);
    presenter.onPlayPause();
    assertEquals(Timeline.Status.WAITING, view.voices.getFirst().status());
    assertEquals(Timeline.Status.PLAYING, view.voices.getLast().status());
    assertEquals(LOW_VOLUME, view.voices.getFirst().volume());
    engine.active = true;
    engine.position = NEAR_END;
    presenter.onTick();
    assertEquals(Timeline.Status.PLAYING, view.voices.getFirst().status());
    assertEquals(Timeline.Status.FINISHED, view.voices.getLast().status());
    assertEquals(Instrument.BANDONEON.getProgram(), view.voices.getFirst().instrument());
    assertEquals(DOUBLED_VOLUME, view.voices.getFirst().volume());
    assertEquals(Voice.SOPRANO.getBaseOctave() + 1, view.voices.getFirst().octave());
    assertEquals(PlayerConfig.DEFAULT_BPM + PlayerConfig.BPM_DELTA, view.settings.get(1));

    presenter.onPlayPause();
    assertEquals(Timeline.Status.PAUSED, view.voices.getFirst().status());
    assertEquals(Timeline.Status.FINISHED, view.voices.getLast().status());
    assertFalse(view.configurationEditable);
    presenter.onSeek(0);
    assertEquals(Timeline.Status.WAITING, view.voices.getFirst().status());
    assertEquals(Timeline.Status.PAUSED, view.voices.getLast().status());
    assertEquals(LOW_VOLUME, view.voices.getFirst().volume());
    assertEquals(Voice.SOPRANO.getInstrument().getProgram(), view.voices.getFirst().instrument());
    assertEquals(PlayerConfig.DEFAULT_BPM, view.settings.get(1));
    presenter.onSeek(NEAR_END);
    assertEquals(DOUBLED_VOLUME, view.voices.getFirst().volume());
    presenter.onPlayPause();
    assertEquals(Timeline.Status.PLAYING, view.voices.getFirst().status());
    presenter.onStop();
    assertEquals(LOW_VOLUME, view.voices.getFirst().volume());
    assertTrue(view.configurationEditable);
    assertEquals(Timeline.Status.STOPPED, view.voices.getFirst().status());
  }

  @Test
  void givenMusicFinishesBeforeFirstTick_whenTick_thenShowsFinishedAndEnablesControls() {
    openNew(SONG);
    view.editorText = "C !?C>C";
    presenter.onVoiceVolumeChange(0, LOW_VOLUME);
    engine.active = true;
    presenter.onPlayPause();
    engine.active = false;
    presenter.onTick();
    assertEquals(LOW_VOLUME, view.voices.getFirst().volume());
    assertEquals(Voice.SOPRANO.getBaseOctave(), view.voices.getFirst().octave());
    assertEquals(PlayerConfig.DEFAULT_BPM, view.settings.get(1));
    assertTrue(view.configurationEditable);
    assertEquals(Timeline.Status.FINISHED, view.voices.getFirst().status());
  }

  @Test
  void givenOnlyConfigurationCommands_whenTick_thenFinishesWithoutWaitingForAudio() {
    openNew(SONG);
    view.editorText = "!?";
    presenter.onPlayPause();
    presenter.onTick();
    assertTrue(view.configurationEditable);
    assertFalse(view.playing);
  }

  @Test
  void givenAnotherMusicExportedDuringPause_thenUsesItsSettingsAndKeepsPlaybackState()
      throws IOException, InvalidMidiDataException {
    final Music first = openNew(SONG);
    view.editorText = NOTE;
    presenter.onSave();
    presenter.onVoiceVolumeChange(0, LOW_VOLUME);
    openNew(SECOND);
    view.editorText = NOTE;
    presenter.onVoiceVolumeChange(0, HALF_VOLUME);
    presenter.onPlayPause();
    presenter.onPlayPause();
    final List<Timeline.VoiceState> paused = view.voices;
    view.exportFile = tempDir.resolve("other.mid");
    presenter.onExport(first);
    assertEquals(List.of(LOW_VOLUME), midiVelocities(view.exportFile));
    assertEquals(paused, view.voices);
    assertFalse(view.configurationEditable);
    assertEquals(HALF_VOLUME, player.getPlayerConfig().getVoiceConfig(0).getVolume());
    assertTrue(view.errors.isEmpty());
  }

  private static List<Integer> midiVelocities(final Path path)
      throws IOException, InvalidMidiDataException {
    final List<Integer> velocities = new ArrayList<>();
    for (final Track track : MidiSystem.getSequence(path.toFile()).getTracks()) {
      for (int index = 0; index < track.size(); index++) {
        if (track.get(index).getMessage() instanceof ShortMessage message
            && message.getCommand() == ShortMessage.NOTE_ON
            && message.getData2() > 0) {
          velocities.add(message.getData2());
        }
      }
    }
    return velocities;
  }

  private Music openNew(final String name) {
    view.answers.add(name);
    presenter.onTypeText();
    return view.selected;
  }

  private static final class FakeEngine implements AudioEngine {
    private String played;
    private String exportedPattern;
    private Path exportedPath;
    private boolean paused;
    private boolean resumed;
    private boolean stopped;
    private boolean active;
    private long position;
    private int seek = -1;

    @Override
    public void play(final String pattern) {
      played = pattern;
    }

    @Override
    public void pause() {
      paused = true;
    }

    @Override
    public void resume() {
      resumed = true;
    }

    @Override
    public void stop() {
      stopped = true;
    }

    @Override
    public void seek(final int index) {
      seek = index;
      position = index;
    }

    @Override
    public long getTickPosition() {
      return position;
    }

    @Override
    public long getTickLength() {
      return LENGTH;
    }

    @Override
    public boolean isActive() {
      return active;
    }

    @Override
    public void exportMidi(final String patternStr, final Path targetPath) throws IOException {
      exportedPattern = patternStr;
      exportedPath = targetPath;
      final Path parent = targetPath.getParent();
      if (parent != null && !Files.exists(parent)) {
        Files.createDirectories(parent);
      }
      MidiFileManager.savePatternToMidi(new Pattern(patternStr), targetPath.toFile());
    }
  }

  private static final class FakeView implements MainView {
    private final List<String> answers = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<String> infos = new ArrayList<>();
    private List<Music> musics = List.of();
    private Music selected;
    private String screen = "";
    private String editorText = "";
    private List<Integer> settings = List.of();
    private boolean playing;
    private boolean editorEditable = true;
    private boolean configurationEditable;
    private List<Timeline.VoiceState> voices = List.of();
    private int progress = -1;
    private List<Integer> highlight = List.of();
    private boolean confirmAnswer;
    private Path textFile;
    private Path exportFile;

    @Override
    public void showMusics(final List<Music> list, final Music current) {
      musics = list;
      selected = current;
    }

    @Override
    public void showStartScreen() {
      screen = START;
    }

    @Override
    public void showEditor(final Music music) {
      screen = EDITOR;
      editorText = music.getContent();
    }

    @Override
    public String editorText() {
      return editorText;
    }

    @Override
    public void showSettings(final int octaveShift, final int bpm, final int volume) {
      settings = List.of(octaveShift, bpm, volume);
    }

    @Override
    public void showVoices(final List<Timeline.VoiceState> states) {
      voices = states;
    }

    @Override
    public void setConfigurationEditing(final boolean editable) {
      configurationEditable = editable;
    }

    @Override
    public void showPlayButton() {
      playing = false;
    }

    @Override
    public void showPauseButton() {
      playing = true;
    }

    @Override
    public void enableEditorEditing() {
      editorEditable = true;
    }

    @Override
    public void disableEditorEditing() {
      editorEditable = false;
    }

    @Override
    public void showProgress(final int permille) {
      progress = permille;
    }

    @Override
    public void highlight(final List<Integer> offsets) {
      highlight = offsets;
    }

    @Override
    public void showError(final String message) {
      errors.add(message);
    }

    @Override
    public void showInfo(final String message) {
      infos.add(message);
    }

    @Override
    public Optional<String> askText(final String message, final String initialValue) {
      return answers.isEmpty() ? Optional.empty() : Optional.of(answers.removeFirst());
    }

    @Override
    public boolean confirm(final String message) {
      return confirmAnswer;
    }

    @Override
    public Optional<Path> chooseTextFile() {
      return Optional.ofNullable(textFile);
    }

    @Override
    public Optional<Path> chooseExportFile(final String suggestedName) {
      return Optional.ofNullable(exportFile);
    }
  }
}
