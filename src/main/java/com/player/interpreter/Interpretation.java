package com.player.interpreter;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.exception.ErrorCode;
import com.player.exception.TtmException;
import com.player.interpreter.Interpreter.Result;
import com.player.interpreter.domain.DomainMapper;
import com.player.interpreter.domain.JFugueTokenFactory;
import com.player.interpreter.domain.commands.Command;
import com.player.interpreter.domain.commands.SoundToken;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mutable execution state for a single interpretation. */
final class Interpretation {
  private static final Pattern DELAY_PATTERN = Pattern.compile("^\\[(\\d+)]\\s*");
  private static final String WINDOWS_NEWLINE = "\r\n";
  private static final String SPACE = " ";
  private static final int MAX_DELAY_BEATS = 10_000;

  private final DomainMapper mapper;
  private final PlayerConfig settings;
  private final int initialBpm;
  private final StringBuilder pattern = new StringBuilder();
  private final List<Timeline.Track> tracks = new ArrayList<>();
  private final List<Timeline.TempoChange> tempos = new ArrayList<>();
  private List<Timeline.Event> events;
  private List<Timeline.VoiceChange> changes;
  private int lineStart;
  private int charOffset;
  private double beat;

  private record NoteMatch(int length, SoundToken noteToken) {}

  Interpretation(final DomainMapper mapper, final PlayerConfig settings) {
    this.mapper = mapper;
    this.settings = settings;
    this.initialBpm = settings.getGlobalBpm();
  }

  Result compile(final String text) {
    if (!text.trim().isEmpty()) {
      pattern.append(JFugueTokenFactory.tempo(initialBpm)).append(SPACE);
    }
    final String[] lines = text.split("\\r?\\n", -1);
    for (int voiceIndex = 0; voiceIndex < lines.length; voiceIndex++) {
      final String rawLine = lines[voiceIndex];
      processVoiceLine(rawLine, voiceIndex, settings);
      final int lineEnd = lineStart + rawLine.length();
      lineStart =
          lineEnd + (text.startsWith(WINDOWS_NEWLINE, lineEnd) ? WINDOWS_NEWLINE.length() : 1);
    }
    return new Result(pattern.toString().trim(), new Timeline(tracks, initialBpm, tempos));
  }

  private void processVoiceLine(
      final String rawLine, final int voiceIndex, final PlayerConfig settings) {
    final VoiceConfig voiceConfig = VoiceConfig.forVoice(voiceIndex, settings);
    events = new ArrayList<>();
    changes = new ArrayList<>();
    changes.add(Timeline.VoiceChange.at(0, voiceConfig));
    beat = 0;
    charOffset = lineStart;
    if (rawLine.trim().isEmpty()) {
      tracks.add(new Timeline.Track(voiceIndex, events, changes, 0));
      return;
    }
    pattern.append(JFugueTokenFactory.voice(voiceIndex)).append(SPACE);
    pattern.append(JFugueTokenFactory.instrument(voiceConfig.getInstrument())).append(SPACE);
    pattern.append(JFugueTokenFactory.channelVolume(settings.getGlobalVolume())).append(SPACE);

    String line = rawLine;

    // Check for delay prefix [n]
    final Matcher delayMatcher = DELAY_PATTERN.matcher(line);
    if (delayMatcher.find()) {
      final int delayBeats = delayBeats(delayMatcher.group(1));
      for (int i = 0; i < delayBeats; i++) {
        appendToken(SoundToken.rest());
      }
      line = line.substring(delayMatcher.end());
    }

    final double entry = beat;
    processLineCharacters(
        line, settings, voiceConfig, lineStart + rawLine.length() - line.length());
    tracks.add(new Timeline.Track(voiceIndex, events, changes, entry));
  }

  private static int delayBeats(final String value) {
    try {
      final int delay = Integer.parseInt(value);
      if (delay > MAX_DELAY_BEATS) {
        throw new TtmException(
            ErrorCode.INVALID_INPUT, "O atraso inicial deve ter no máximo 10.000 beats.");
      }
      return delay;
    } catch (final NumberFormatException e) {
      throw new TtmException(ErrorCode.INVALID_INPUT, "O atraso inicial é inválido.", e);
    }
  }

  private void processLineCharacters(
      final String line,
      final PlayerConfig settings,
      final VoiceConfig voiceConfig,
      final int firstOffset) {
    SoundToken lastNoteToken = null;
    int index = 0;
    while (index < line.length()) {
      charOffset = firstOffset + index;
      final String remainder = line.substring(index);

      final NoteMatch noteMatch = tryProcessStructuredNote(remainder, settings, voiceConfig);
      if (noteMatch != null) {
        if (noteMatch.noteToken() != null) {
          lastNoteToken = noteMatch.noteToken();
        }
        index += noteMatch.length();
        continue;
      }

      final char ch = line.charAt(index);
      processSingleCharacter(ch, settings, voiceConfig, lastNoteToken);
      lastNoteToken = null;
      index++;
    }
  }

  private NoteMatch tryProcessStructuredNote(
      final String remainder, final PlayerConfig settings, final VoiceConfig voiceConfig) {
    final String noteToken = DomainMapper.matchNoteToken(remainder);
    if (noteToken == null) {
      return null;
    }
    final SoundToken executedNote = executeCommandToken(noteToken, settings, voiceConfig);
    return new NoteMatch(noteToken.length(), executedNote);
  }

  private SoundToken executeCommandToken(
      final String token, final PlayerConfig settings, final VoiceConfig voiceConfig) {
    final Command cmd = mapper.toDomain(token);
    if (cmd == null) {
      return null;
    }
    final VoiceConfig before = new VoiceConfig(voiceConfig);
    final int bpmBefore = settings.getGlobalBpm();
    final SoundToken result = cmd.execute(settings, voiceConfig);
    if (!before.equals(voiceConfig)) {
      changes.add(Timeline.VoiceChange.at(beat, voiceConfig));
    }
    if (bpmBefore != settings.getGlobalBpm()) {
      tempos.add(new Timeline.TempoChange(beat, settings.getGlobalBpm()));
    }
    if (result != null && !result.token().isEmpty()) {
      appendToken(result);
      return result;
    }
    return null;
  }

  private void processSingleCharacter(
      final char ch,
      final PlayerConfig settings,
      final VoiceConfig voiceConfig,
      final SoundToken lastNoteToken) {
    if (isLowercaseNoteRest(ch)) {
      appendToken(SoundToken.rest());
    } else if (!tryExecuteMappedCommand(ch, settings, voiceConfig)) {
      emitFallbackToken(lastNoteToken);
    }
  }

  private static boolean isLowercaseNoteRest(final char ch) {
    return ch >= 'a' && ch <= 'g';
  }

  private boolean tryExecuteMappedCommand(
      final char ch, final PlayerConfig settings, final VoiceConfig voiceConfig) {
    final String charStr = String.valueOf(ch);
    if (mapper.supports(charStr)) {
      executeCommandToken(charStr, settings, voiceConfig);
      return true;
    }
    return false;
  }

  private void emitFallbackToken(final SoundToken lastNoteToken) {
    appendToken(Objects.requireNonNullElse(lastNoteToken, SoundToken.rest()));
  }

  /** Appends a token to the pattern and, if it is a sound, records when it sounds. */
  private void appendToken(final SoundToken soundToken) {
    this.pattern.append(soundToken.token()).append(SPACE);
    if (soundToken.isSound()) {
      final double end = beat + soundToken.duration().getBeats();
      events.add(new Timeline.Event(charOffset, beat, end));
      beat = end;
    }
  }
}
