package com.player.ui;

import com.player.interpreter.Timeline;
import com.player.repository.Music;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Passive view contract of the main window (MVP). Implementations only render what the {@link
 * MainPresenter} tells them and forward user events back to it.
 */
public interface MainView {

  /**
   * Renders the "Minhas músicas" list.
   *
   * @param musics the saved musics
   * @param selected the music to highlight, or {@code null}
   */
  void showMusics(List<Music> musics, Music selected);

  /** Shows the "Como deseja começar?" screen. */
  void showStartScreen();

  /**
   * Shows the text editor with the given music.
   *
   * @param music the music being edited
   */
  void showEditor(Music music);

  /**
   * Returns the text currently typed in the editor.
   *
   * @return the editor text
   */
  String editorText();

  /**
   * Renders the playback settings.
   *
   * @param octaveShift the octave shift applied to all voices
   * @param bpm the current tempo
   * @param volume the current volume (0-127)
   */
  void showSettings(int octaveShift, int bpm, int volume);

  /**
   * Renders each non-blank source line's voice settings and status.
   *
   * @param voices states in source line order, excluding empty lines
   */
  void showVoices(List<Timeline.VoiceState> voices);

  /**
   * Enables configuration controls only while playback is stopped.
   *
   * @param editable whether global and voice configuration can be edited
   */
  void setConfigurationEditing(boolean editable);

  /** Shows the play icon on the playback button. */
  void showPlayButton();

  /** Shows the pause icon on the playback button. */
  void showPauseButton();

  /** Allows editing of the displayed source text. */
  void enableEditorEditing();

  /** Prevents editing of the displayed source text. */
  void disableEditorEditing();

  /**
   * Moves the progress bar.
   *
   * @param permille progress from 0 to 1000
   */
  void showProgress(int permille);

  /**
   * Highlights the characters being played (one per voice line).
   *
   * @param offsets character offsets in the editor text; empty clears the highlight
   */
  void highlight(List<Integer> offsets);

  /**
   * Shows an error message.
   *
   * @param message the message
   */
  void showError(String message);

  /**
   * Shows an information message.
   *
   * @param message the message
   */
  void showInfo(String message);

  /**
   * Asks the user for a line of text.
   *
   * @param message the question
   * @param initialValue the pre-filled answer
   * @return the answer, or empty if canceled
   */
  Optional<String> askText(String message, String initialValue);

  /**
   * Asks the user to confirm an action.
   *
   * @param message the question
   * @return {@code true} if confirmed
   */
  boolean confirm(String message);

  /**
   * Lets the user pick a text file to import.
   *
   * @return the chosen file, or empty if canceled
   */
  Optional<Path> chooseTextFile();

  /**
   * Lets the user pick where to save the exported MIDI file.
   *
   * @param suggestedName the default file name
   * @return the chosen file, or empty if canceled
   */
  Optional<Path> chooseExportFile(String suggestedName);
}
