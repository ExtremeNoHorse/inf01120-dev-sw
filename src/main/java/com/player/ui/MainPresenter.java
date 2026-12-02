package com.player.ui;

import com.player.Player;
import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.exception.TtmException;
import com.player.interpreter.Timeline;
import com.player.repository.Music;
import com.player.usecase.MusicLibrary;
import com.player.validation.InputValidator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * Presenter of the main window (MVP). Holds the screen state and turns user events into use case
 * calls, so the Swing code stays free of business rules and this class is testable without a GUI.
 */
public final class MainPresenter {
  private static final int PROGRESS_SCALE = 1000;

  private enum PlaybackState {
    STOPPED,
    PLAYING,
    PAUSED
  }

  private final MusicLibrary library;
  private final Player player;
  private final InputValidator validator;
  private final PlayerConfig defaultSettings;
  private final Map<String, PlayerConfig> musicSettings = new HashMap<>();
  private MainView view;
  private Music current;
  private Timeline timeline = new Timeline(List.of());
  private List<Integer> visibleVoiceIndices = List.of();
  private PlaybackState state = PlaybackState.STOPPED;
  private boolean sessionStarted;

  /**
   * Constructs the presenter with the use cases it coordinates.
   *
   * @param library the music library use cases
   * @param player the playback coordinator
   * @param validator the input validator applied before playing or exporting
   */
  public MainPresenter(
      final MusicLibrary library, final Player player, final InputValidator validator) {
    this.library = Objects.requireNonNull(library, "Library cannot be null");
    this.player = Objects.requireNonNull(player, "Player cannot be null");
    this.validator = Objects.requireNonNull(validator, "Validator cannot be null");
    this.defaultSettings = player.getPlayerConfig();
  }

  /**
   * Binds the view and renders the initial screen.
   *
   * @param mainView the view to drive
   */
  public void attach(final MainView mainView) {
    this.view = Objects.requireNonNull(mainView, "View cannot be null");
    refreshList();
    view.showStartScreen();
    showSettings();
    view.showVoices(List.of());
    view.setConfigurationEditing(true);
  }

  /** Handles "Nova Música": goes back to the start screen. */
  public void onNewMusic() {
    stop();
    current = null;
    player.configure(defaultSettings);
    refreshList();
    view.showStartScreen();
    showSettings();
    view.showVoices(List.of());
  }

  /** Handles "Digitar Texto": asks a name and opens an empty music. */
  public void onTypeText() {
    view.askText("Nome da nova música:", "Nova Música")
        .ifPresent(name -> run(() -> open(library.create(name))));
  }

  /** Handles "Fazer Upload": imports a text file as a new music. */
  public void onUpload() {
    view.chooseTextFile().ifPresent(path -> run(() -> open(library.importFile(path))));
  }

  /**
   * Handles a click on a music of the list.
   *
   * @param music the selected music
   */
  public void onSelect(final Music music) {
    if (music != null && !music.equals(current)) {
      open(music);
    }
  }

  /** Handles "salvar": persists the editor text into the current music. */
  public void onSave() {
    if (current != null) {
      run(() -> library.saveContent(current, view.editorText()));
    }
  }

  /**
   * Handles "renomear" from the context menu.
   *
   * @param music the music to rename
   */
  public void onRename(final Music music) {
    view.askText("Novo nome:", music.getName())
        .ifPresent(
            name ->
                run(
                    () -> {
                      library.rename(music, name);
                      refreshList();
                    }));
  }

  /**
   * Handles "deletar" from the context menu.
   *
   * @param music the music to delete
   */
  public void onDelete(final Music music) {
    if (!view.confirm("Deletar \"" + music.getName() + "\"?")) {
      return;
    }
    run(
        () -> {
          library.delete(music);
          musicSettings.remove(music.getId());
          if (music.equals(current)) {
            onNewMusic();
          } else {
            refreshList();
          }
        });
  }

  /**
   * Handles "exportar música": saves the interpreted music as a MIDI file.
   *
   * @param music the music to export
   */
  public void onExport(final Music music) {
    final Music source = music.equals(current) ? withEditorText(music) : music;
    view.chooseExportFile(music.getName() + ".mid")
        .ifPresent(
            path ->
                run(
                    () -> {
                      validator.validate(source.getContent());
                      view.showInfo(
                          "Música exportada em " + player.export(source, path, settingsFor(music)));
                    }));
  }

  /** Handles the play/pause button. */
  public void onPlayPause() {
    switch (state) {
      case PLAYING -> {
        player.pause();
        setState(PlaybackState.PAUSED);
        showProgress();
      }
      case PAUSED -> {
        player.resume();
        setState(PlaybackState.PLAYING);
        showProgress();
      }
      default -> run(this::play);
    }
  }

  /** Handles the stop button. */
  public void onStop() {
    stop();
  }

  /** Handles the "previous" button: restarts the current music. */
  public void onRestart() {
    if (state != PlaybackState.STOPPED) {
      player.seek(0);
      showPlaybackAt(0);
    }
  }

  /** Handles the "next" button: opens the next music of the list. */
  public void onNext() {
    final List<Music> musics = library.listAll();
    final int next = musics.indexOf(current) + 1;
    if (current != null && next < musics.size()) {
      open(musics.get(next));
    }
  }

  /**
   * Handles a drag on the progress bar.
   *
   * @param permille target position from 0 to 1000
   */
  public void onSeek(final int permille) {
    if (state != PlaybackState.STOPPED) {
      final double fraction = (double) Math.clamp(permille, 0, PROGRESS_SCALE) / PROGRESS_SCALE;
      player.seek((int) (player.getTickLength() * fraction));
      showPlaybackAt(fraction);
    }
  }

  /**
   * Handles the global octave shift "-" and "+" buttons.
   *
   * @param delta octaves to add (negative to lower)
   */
  public void onOctaveShiftChange(final int delta) {
    updateSettings(cfg -> cfg.setOctaveShift(cfg.getOctaveShift() + delta));
  }

  /**
   * Handles the BPM "-" and "+" buttons.
   *
   * @param steps number of {@link PlayerConfig#BPM_DELTA} steps to add (negative to slow down)
   */
  public void onBpmChange(final int steps) {
    updateSettings(cfg -> cfg.increaseBpm(steps * PlayerConfig.BPM_DELTA));
  }

  /**
   * Handles the volume slider.
   *
   * @param volume the new volume (0-127)
   */
  public void onVolumeChange(final int volume) {
    updateSettings(cfg -> cfg.setGlobalVolume(volume));
  }

  /** Periodic callback (driven by the view's timer) that updates progress and detects the end. */
  public void onTick() {
    if (state == PlaybackState.STOPPED) {
      return;
    }
    if (player.isActive()) {
      sessionStarted = true;
      showProgress();
    } else if (sessionStarted || timeline.length() == 0) {
      player.stop();
      setState(PlaybackState.STOPPED);
      view.showProgress(PROGRESS_SCALE);
      view.highlight(List.of());
      showSettings();
      showInitialVoices(Timeline.Status.FINISHED);
    }
  }

  /** Handles the window closing: stops any playback. */
  public void onClose() {
    stop();
  }

  private void open(final Music music) {
    stop();
    current = music;
    refreshList();
    player.configure(settingsFor(music));
    view.showEditor(music);
    showSettings();
    showInitialVoices();
  }

  private void play() {
    if (current == null) {
      return;
    }
    final String text = view.editorText();
    validator.validate(text);
    visibleVoiceIndices = voiceIndices();
    timeline = player.play(withEditorText(current));
    sessionStarted = player.isActive();
    setState(PlaybackState.PLAYING);
    showPlaybackAt(0);
  }

  private void stop() {
    if (state != PlaybackState.STOPPED) {
      player.stop();
    }
    setState(PlaybackState.STOPPED);
    view.showProgress(0);
    view.highlight(List.of());
    showSettings();
    showInitialVoices();
  }

  /** Updates voice blocks when source lines are added or removed while stopped. */
  public void onTextChanged() {
    if (state == PlaybackState.STOPPED) {
      showInitialVoices();
    }
  }

  /**
   * Updates a source line's initial instrument.
   *
   * @param index zero-based source line index
   * @param instrument General MIDI program
   */
  public void onVoiceInstrumentChange(final int index, final int instrument) {
    updateVoice(index, config -> config.setInstrument(instrument));
  }

  /**
   * Updates a source line's initial note velocity.
   *
   * @param index zero-based source line index
   * @param volume MIDI velocity
   */
  public void onVoiceVolumeChange(final int index, final int volume) {
    updateVoice(index, config -> config.setVolume(volume));
  }

  /**
   * Updates a source line's initial octave, before global transposition.
   *
   * @param index zero-based source line index
   * @param octave untransposed octave
   */
  public void onVoiceOctaveChange(final int index, final int octave) {
    updateVoice(index, config -> config.setOctave(octave));
  }

  private void updateVoice(final int index, final Consumer<VoiceConfig> change) {
    if (current != null && voiceIndices().contains(index)) {
      updateSettings(
          settings -> {
            final VoiceConfig config = settings.getVoiceConfig(index);
            change.accept(config);
            settings.setVoiceConfig(index, config);
          });
    }
  }

  private void updateSettings(final Consumer<PlayerConfig> change) {
    if (state != PlaybackState.STOPPED) {
      return;
    }
    final PlayerConfig settings = player.getPlayerConfig();
    change.accept(settings);
    player.configure(settings);
    if (current != null) {
      musicSettings.put(current.getId(), new PlayerConfig(settings));
    }
    showSettings();
    showInitialVoices();
  }

  private PlayerConfig settingsFor(final Music music) {
    return musicSettings.computeIfAbsent(music.getId(), _ -> new PlayerConfig(defaultSettings));
  }

  private List<Integer> voiceIndices() {
    final String[] lines = view.editorText().split("\\r?\\n", -1);
    return IntStream.range(0, lines.length)
        .filter(index -> !lines[index].trim().isEmpty())
        .boxed()
        .toList();
  }

  private void showInitialVoices() {
    showInitialVoices(Timeline.Status.STOPPED);
  }

  private void showInitialVoices(final Timeline.Status status) {
    visibleVoiceIndices = current == null ? List.of() : voiceIndices();
    final PlayerConfig settings = player.getPlayerConfig();
    view.showVoices(
        visibleVoiceIndices.stream()
            .map(
                index -> {
                  final VoiceConfig config = settings.getVoiceConfig(index);
                  return new Timeline.VoiceState(
                      index,
                      config.getInstrument(),
                      config.getVolume(),
                      config.getOctave(),
                      status);
                })
            .toList());
  }

  private void showProgress() {
    final long length = player.getTickLength();
    if (length > 0) {
      showPlaybackAt((double) player.getTickPosition() / length);
    }
  }

  private void showPlaybackAt(final double fraction) {
    final PlayerConfig settings = player.getPlayerConfig();
    view.showProgress((int) (fraction * PROGRESS_SCALE));
    view.highlight(timeline.offsetsAt(fraction));
    view.showSettings(
        settings.getOctaveShift(), timeline.bpmAt(fraction), settings.getGlobalVolume());
    view.showVoices(
        timeline.voicesAt(fraction).stream()
            .filter(voice -> visibleVoiceIndices.contains(voice.index()))
            .map(
                voice ->
                    state == PlaybackState.PAUSED && voice.status() == Timeline.Status.PLAYING
                        ? new Timeline.VoiceState(
                            voice.index(),
                            voice.instrument(),
                            voice.volume(),
                            voice.octave(),
                            Timeline.Status.PAUSED)
                        : voice)
            .toList());
  }

  private void showSettings() {
    final PlayerConfig settings = player.getPlayerConfig();
    view.showSettings(
        settings.getOctaveShift(), settings.getGlobalBpm(), settings.getGlobalVolume());
  }

  private void setState(final PlaybackState newState) {
    state = newState;
    if (newState == PlaybackState.PLAYING) {
      view.showPauseButton();
    } else {
      view.showPlayButton();
    }
    view.setConfigurationEditing(newState == PlaybackState.STOPPED);
    if (newState == PlaybackState.STOPPED) {
      view.enableEditorEditing();
    } else {
      view.disableEditorEditing();
    }
  }

  private void refreshList() {
    view.showMusics(library.listAll(), current);
  }

  private Music withEditorText(final Music music) {
    return new Music(music.getId(), music.getName(), view.editorText());
  }

  private void run(final Runnable action) {
    try {
      action.run();
    } catch (final TtmException e) {
      view.showError(e.getMessage());
    }
  }
}
