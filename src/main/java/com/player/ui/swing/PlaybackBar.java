package com.player.ui.swing;

import com.player.config.PlayerConfig;
import com.player.ui.MainPresenter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;

/** Bottom bar: progress, octave shift, previous, play/pause, next, BPM and volume (croqui). */
final class PlaybackBar {
  private static final int PROGRESS_MAX = 1000;
  private static final String PLAY = "▶";
  private static final String PAUSE = "❚❚";

  private final JPanel panel = new JPanel(new BorderLayout(0, Theme.GAP));
  private final JSlider progress = new JSlider(0, PROGRESS_MAX, 0);
  private final JSlider volume =
      new JSlider(PlayerConfig.MIN_VOLUME, PlayerConfig.MAX_VOLUME, PlayerConfig.MAX_VOLUME);
  private final JLabel octaveShiftLabel = valueBox();
  private final JLabel bpmLabel = valueBox();
  private final JButton playButton;
  private final List<JButton> settingButtons = new ArrayList<>();
  private boolean updating;

  PlaybackBar(final MainPresenter presenter) {
    panel.setBackground(Theme.BACKGROUND);
    panel.setBorder(Theme.createBorder(Theme.GAP, Theme.MARGIN));

    progress.setOpaque(false);
    progress.addChangeListener(
        _ -> {
          if (!updating && !progress.getValueIsAdjusting()) {
            presenter.onSeek(progress.getValue());
          }
        });
    panel.add(progress, BorderLayout.NORTH);

    playButton = Theme.iconButton(PLAY, "Tocar | pausar", presenter::onPlayPause);
    playButton.setFont(Theme.PLAY_ICON);

    final JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.GAP, 0));
    controls.setOpaque(false);
    controls.add(
        settingButton(
            "−", "Diminuir oitava de todas as vozes", () -> presenter.onOctaveShiftChange(-1)));
    octaveShiftLabel.setToolTipText("Deslocamento de oitava de todas as vozes");
    controls.add(octaveShiftLabel);
    controls.add(
        settingButton(
            "+", "Aumentar oitava de todas as vozes", () -> presenter.onOctaveShiftChange(1)));
    controls.add(Theme.iconButton("|◀", "Voltar ao início", presenter::onRestart));
    controls.add(playButton);
    controls.add(Theme.iconButton("■", "Parar", presenter::onStop));
    controls.add(Theme.iconButton("▶|", "Próxima música", presenter::onNext));
    controls.add(settingButton("−", "Diminuir BPM", () -> presenter.onBpmChange(-1)));
    controls.add(bpmLabel);
    controls.add(settingButton("+", "Aumentar BPM", () -> presenter.onBpmChange(1)));
    panel.add(controls, BorderLayout.CENTER);

    volume.setOpaque(false);
    volume.setPreferredSize(Theme.VOLUME_SIZE);
    volume.addChangeListener(
        _ -> {
          if (!updating && !volume.getValueIsAdjusting()) {
            presenter.onVolumeChange(volume.getValue());
          }
        });
    final JPanel volumeRow = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.GAP, 0));
    volumeRow.setOpaque(false);
    volumeRow.add(new JLabel("Volume"));
    volumeRow.add(volume);
    panel.add(volumeRow, BorderLayout.SOUTH);
  }

  JPanel component() {
    return panel;
  }

  void showSettings(final int octaveShift, final int bpm, final int volumeValue) {
    octaveShiftLabel.setText(box("DESLOC.<br>OITAVA", octaveShift));
    bpmLabel.setText(box("BPM", bpm));
    updating = true;
    volume.setValue(volumeValue);
    updating = false;
  }

  void showPlayButton() {
    playButton.setText(PLAY);
  }

  void showPauseButton() {
    playButton.setText(PAUSE);
  }

  void showProgress(final int permille) {
    if (!progress.getValueIsAdjusting()) {
      updating = true;
      progress.setValue(permille);
      updating = false;
    }
  }

  void setConfigurationEditing(final boolean editable) {
    settingButtons.forEach(button -> button.setEnabled(editable));
    volume.setEnabled(editable);
  }

  private JButton settingButton(final String text, final String tooltip, final Runnable action) {
    final JButton button = Theme.iconButton(text, tooltip, action);
    settingButtons.add(button);
    return button;
  }

  private static JLabel valueBox() {
    final JLabel label = new JLabel("", SwingConstants.CENTER);
    label.setPreferredSize(Theme.VALUE_BOX);
    label.setBorder(BorderFactory.createLineBorder(Theme.SIDEBAR.darker()));
    return label;
  }

  private static String box(final String title, final int value) {
    return "<html><center>" + title + "<br>" + value + "</center></html>";
  }
}
