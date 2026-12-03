package com.player.ui.swing;

import com.player.config.Instrument;
import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.interpreter.Timeline;
import com.player.ui.MainPresenter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/** Scrollable voice settings and playback status, driven by the presenter. */
final class VoicesPanel {
  private static final int WIDTH = 310;
  private final JPanel panel = new JPanel(new BorderLayout(0, Theme.GAP));
  private final JPanel blocks = new JPanel();
  private final List<VoiceBlock> voices = new ArrayList<>();
  private List<Integer> voiceIndices = List.of();
  private final MainPresenter presenter;
  private boolean editable = true;
  private boolean updating;

  VoicesPanel(final MainPresenter presenter) {
    this.presenter = presenter;
    panel.setPreferredSize(new Dimension(WIDTH, 0));
    panel.setBackground(Theme.BACKGROUND);
    panel.setBorder(Theme.createBorder(Theme.PADDING, Theme.PADDING));
    final JLabel title = new JLabel("Vozes");
    title.setFont(Theme.TITLE);
    panel.add(title, BorderLayout.NORTH);
    blocks.setLayout(new BoxLayout(blocks, BoxLayout.Y_AXIS));
    blocks.setBackground(Theme.BACKGROUND);
    final JScrollPane scroll = new JScrollPane(blocks);
    scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.getVerticalScrollBar().setUnitIncrement(Theme.PADDING);
    panel.add(scroll, BorderLayout.CENTER);
  }

  JPanel component() {
    return panel;
  }

  void show(final List<Timeline.VoiceState> states) {
    updating = true;
    final List<Integer> indices = states.stream().map(Timeline.VoiceState::index).toList();
    if (!indices.equals(voiceIndices)) {
      voiceIndices = indices;
      blocks.removeAll();
      voices.clear();
      for (final Timeline.VoiceState state : states) {
        final VoiceBlock block = new VoiceBlock(state.index());
        voices.add(block);
        blocks.add(block.panel);
      }
      blocks.revalidate();
      blocks.repaint();
    }
    for (int index = 0; index < states.size(); index++) {
      voices.get(index).show(states.get(index));
    }
    updating = false;
  }

  void setEditable(final boolean editable) {
    this.editable = editable;
    voices.forEach(block -> block.setEditable(editable));
  }

  private final class VoiceBlock {
    private final JPanel panel = new JPanel(new BorderLayout(0, Theme.GAP));
    private final JLabel status = new JLabel("Parada");
    private final JComboBox<String> instrument =
        new JComboBox<>(Instrument.getGeneralMidiInstruments().values().toArray(String[]::new));
    private final JSpinner volume =
        new JSpinner(
            new SpinnerNumberModel(
                PlayerConfig.DEFAULT_VOLUME, PlayerConfig.MIN_VOLUME, PlayerConfig.MAX_VOLUME, 1));
    private final JSpinner octave =
        new JSpinner(
            new SpinnerNumberModel(
                VoiceConfig.MIN_OCTAVE, VoiceConfig.MIN_OCTAVE, VoiceConfig.MAX_OCTAVE, 1));

    private VoiceBlock(final int index) {
      final String profile =
          switch (VoiceConfig.defaults(index).getVoice()) {
            case SOPRANO -> "Soprano";
            case ALTO -> "Alto";
            case TENOR -> "Tenor";
            case BASS -> "Baixo";
          };
      panel.setBorder(BorderFactory.createTitledBorder("Voz " + (index + 1) + " · " + profile));
      panel.setBackground(Theme.PAPER);
      panel.add(status, BorderLayout.NORTH);
      final JPanel settings = new JPanel(new BorderLayout(0, Theme.GAP));
      settings.setOpaque(false);
      final JLabel instrumentLabel = new JLabel("Instrumento");
      instrumentLabel.setLabelFor(instrument);
      settings.add(instrumentLabel, BorderLayout.NORTH);
      settings.add(instrument, BorderLayout.CENTER);
      final JPanel numbers = new JPanel(new GridLayout(2, 2, Theme.GAP, Theme.GAP));
      numbers.setOpaque(false);
      final JLabel volumeLabel = new JLabel("Volume");
      volumeLabel.setLabelFor(volume);
      numbers.add(volumeLabel);
      numbers.add(volume);
      final JLabel octaveLabel = new JLabel("Oitava");
      octaveLabel.setLabelFor(octave);
      numbers.add(octaveLabel);
      numbers.add(octave);
      settings.add(numbers, BorderLayout.SOUTH);
      panel.add(settings, BorderLayout.CENTER);
      panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
      instrument.addActionListener(
          _ -> {
            if (!updating && editable) {
              presenter.onVoiceInstrumentChange(index, instrument.getSelectedIndex());
            }
          });
      volume.addChangeListener(
          _ -> {
            if (!updating && editable) {
              presenter.onVoiceVolumeChange(index, (int) volume.getValue());
            }
          });
      octave.addChangeListener(
          _ -> {
            if (!updating && editable) {
              presenter.onVoiceOctaveChange(index, (int) octave.getValue());
            }
          });
      setEditable(editable);
    }

    private void show(final Timeline.VoiceState state) {
      status.setText(
          switch (state.status()) {
            case STOPPED -> "Parada";
            case WAITING -> "Aguardando entrada";
            case PLAYING -> "Em execução";
            case PAUSED -> "Pausada";
            case FINISHED -> "Finalizada";
          });
      instrument.setSelectedIndex(state.instrument());
      volume.setValue(state.volume());
      octave.setValue(state.octave());
    }

    private void setEditable(final boolean editable) {
      instrument.setEnabled(editable);
      volume.setEnabled(editable);
      octave.setEnabled(editable);
    }
  }
}
