package com.player.ui.swing;

import com.player.interpreter.Timeline;
import com.player.ui.MainPresenter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;

/** Text editor with the "salvar" button and the playback highlight (Telas 2, 3 e 4). */
final class EditorPanel {
  private final JPanel panel = new JPanel(new BorderLayout(0, 10));
  private final JPanel editorWithVoices = new JPanel(new BorderLayout());
  private final VoicesPanel voices;
  private final JTextArea textArea = new JTextArea();
  private final Highlighter.HighlightPainter painter =
      new DefaultHighlighter.DefaultHighlightPainter(Theme.HIGHLIGHT);

  EditorPanel(final MainPresenter presenter) {
    voices = new VoicesPanel(presenter);
    editorWithVoices.add(panel, BorderLayout.CENTER);
    editorWithVoices.add(voices.component(), BorderLayout.EAST);
    panel.setBackground(Theme.BACKGROUND);
    panel.setBorder(Theme.createBorder(Theme.PADDING, Theme.MARGIN));

    final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    toolbar.setOpaque(false);
    toolbar.add(Theme.primaryButton("⤓  salvar", presenter::onSave));
    panel.add(toolbar, BorderLayout.NORTH);

    textArea.setFont(Theme.TEXT);
    textArea.setBackground(Theme.PAPER);
    textArea.setBorder(Theme.createBorder(Theme.PADDING, Theme.PADDING));
    panel.add(new JScrollPane(textArea), BorderLayout.CENTER);
    textArea
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {
              @Override
              public void insertUpdate(final DocumentEvent event) {
                presenter.onTextChanged();
              }

              @Override
              public void removeUpdate(final DocumentEvent event) {
                presenter.onTextChanged();
              }

              @Override
              public void changedUpdate(final DocumentEvent event) {
                presenter.onTextChanged();
              }
            });
  }

  JPanel component() {
    return editorWithVoices;
  }

  void showVoices(final List<Timeline.VoiceState> states) {
    voices.show(states);
  }

  void setConfigurationEditing(final boolean editable) {
    voices.setEditable(editable);
  }

  void setText(final String text) {
    textArea.setText(text);
    textArea.setCaretPosition(0);
  }

  String getText() {
    return textArea.getText();
  }

  void enableEditing() {
    textArea.setEditable(true);
  }

  void disableEditing() {
    textArea.setEditable(false);
  }

  void highlight(final List<Integer> offsets) {
    final Highlighter highlighter = textArea.getHighlighter();
    highlighter.removeAllHighlights();
    try {
      for (final int offset : offsets) {
        highlighter.addHighlight(offset, offset + 1, painter);
      }
    } catch (final BadLocationException _) {
      // The text was edited while playing; the next tick will fix the highlight.
      highlighter.removeAllHighlights();
    }
  }
}
