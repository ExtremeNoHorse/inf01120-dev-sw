package com.player.ui.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.config.Instrument;
import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.interpreter.Timeline;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import org.junit.jupiter.api.Test;

class VoicesPanelTest {
  private static final int MANY_VOICES = 20;
  private static final int MIDI_PROGRAMS = 128;
  private static final int PROGRAM = 127;
  private static final int OCTAVE = 4;
  private static final int VOLUME = 20;

  @Test
  void givenManyVoices_whenRendered_thenHasEveryInstrumentAndScrollableBlocks()
      throws InterruptedException, InvocationTargetException {
    SwingUtilities.invokeAndWait(
        () -> {
          final VoicesPanel panel = new VoicesPanel(null);
          panel.show(
              IntStream.range(0, MANY_VOICES)
                  .mapToObj(index -> state(index, Timeline.Status.STOPPED))
                  .toList());
          final List<Component> components = descendants(panel.component());
          final List<JComboBox<?>> instruments =
              components.stream()
                  .filter(JComboBox.class::isInstance)
                  .<JComboBox<?>>map(c -> (JComboBox<?>) c)
                  .toList();
          assertEquals(MANY_VOICES, instruments.size());
          assertEquals(MIDI_PROGRAMS, instruments.getFirst().getItemCount());
          assertEquals(
              Instrument.getGeneralMidiInstruments().get(PROGRAM),
              instruments.getFirst().getSelectedItem());
          assertEquals(PROGRAM, instruments.getFirst().getSelectedIndex());
          final List<JSpinner> numbers =
              components.stream()
                  .filter(JSpinner.class::isInstance)
                  .map(JSpinner.class::cast)
                  .toList();
          assertEquals(VOLUME, numbers.getFirst().getValue());
          assertEquals(OCTAVE, numbers.get(1).getValue());
          final JScrollPane scroll =
              components.stream()
                  .filter(JScrollPane.class::isInstance)
                  .map(JScrollPane.class::cast)
                  .findFirst()
                  .orElseThrow();
          assertEquals(
              JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, scroll.getVerticalScrollBarPolicy());
          assertTrue(
              scroll.getViewport().getView().getPreferredSize().height > Theme.MIN_WINDOW.height);
          final Container blocks = (Container) scroll.getViewport().getView();
          for (final Component block : blocks.getComponents()) {
            assertTrue(block.getMaximumSize().height >= block.getPreferredSize().height);
          }
        });
  }

  @Test
  void givenPlaybackStates_whenRendered_thenUpdatesValuesAndDisablesOnlySettings()
      throws InterruptedException, InvocationTargetException {
    SwingUtilities.invokeAndWait(
        () -> {
          final VoicesPanel panel = new VoicesPanel(null);
          panel.setEditable(false);
          panel.show(List.of(state(0, Timeline.Status.WAITING)));
          final List<Component> components = descendants(panel.component());
          final JComboBox<?> instrument =
              components.stream()
                  .filter(JComboBox.class::isInstance)
                  .<JComboBox<?>>map(c -> (JComboBox<?>) c)
                  .findFirst()
                  .orElseThrow();
          final List<JSpinner> numbers =
              components.stream()
                  .filter(JSpinner.class::isInstance)
                  .map(JSpinner.class::cast)
                  .toList();
          assertFalse(instrument.isEnabled());
          assertTrue(numbers.stream().noneMatch(Component::isEnabled));
          assertTrue(labels(panel).contains("Aguardando entrada"));
          panel.show(
              List.of(
                  new Timeline.VoiceState(
                      0,
                      0,
                      PlayerConfig.MAX_VOLUME,
                      VoiceConfig.MAX_OCTAVE,
                      Timeline.Status.PAUSED)));
          assertEquals(0, instrument.getSelectedIndex());
          assertEquals(PlayerConfig.MAX_VOLUME, numbers.getFirst().getValue());
          assertEquals(VoiceConfig.MAX_OCTAVE, numbers.get(1).getValue());
          assertTrue(labels(panel).contains("Pausada"));
          panel.show(List.of(state(0, Timeline.Status.PLAYING)));
          assertTrue(labels(panel).contains("Em execução"));
          panel.show(List.of(state(0, Timeline.Status.FINISHED)));
          assertTrue(labels(panel).contains("Finalizada"));
          panel.setEditable(true);
          panel.show(List.of(state(0, Timeline.Status.STOPPED)));
          assertTrue(labels(panel).contains("Parada"));
          assertTrue(instrument.isEnabled());
          assertTrue(numbers.stream().allMatch(Component::isEnabled));
          panel.show(List.of());
          assertTrue(
              descendants(panel.component()).stream().noneMatch(JComboBox.class::isInstance));
        });
  }

  @Test
  void givenDifferentSourceIndicesWithSameCount_whenRendered_thenRebuildsVoiceBlocks()
      throws InterruptedException, InvocationTargetException {
    SwingUtilities.invokeAndWait(
        () -> {
          final VoicesPanel panel = new VoicesPanel(null);
          panel.show(List.of(state(0, Timeline.Status.STOPPED)));
          panel.show(List.of(state(2, Timeline.Status.STOPPED)));
          final List<String> titles =
              descendants(panel.component()).stream()
                  .filter(JPanel.class::isInstance)
                  .map(JPanel.class::cast)
                  .map(JPanel::getBorder)
                  .filter(TitledBorder.class::isInstance)
                  .map(TitledBorder.class::cast)
                  .map(TitledBorder::getTitle)
                  .toList();
          assertEquals(List.of("Voz 3 · Tenor"), titles);
        });
  }

  private static Timeline.VoiceState state(final int index, final Timeline.Status status) {
    return new Timeline.VoiceState(index, PROGRAM, VOLUME, OCTAVE, status);
  }

  private static List<String> labels(final VoicesPanel panel) {
    return descendants(panel.component()).stream()
        .filter(JLabel.class::isInstance)
        .map(JLabel.class::cast)
        .map(JLabel::getText)
        .toList();
  }

  private static List<Component> descendants(final Container container) {
    final List<Component> components = new ArrayList<>();
    for (final Component component : container.getComponents()) {
      components.add(component);
      if (component instanceof Container child) {
        components.addAll(descendants(child));
      }
    }
    return components;
  }
}
