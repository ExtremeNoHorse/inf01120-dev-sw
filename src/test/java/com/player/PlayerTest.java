package com.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.player.audio.AudioEngine;
import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import com.player.exception.ErrorCode;
import com.player.exception.TtmException;
import com.player.interpreter.Interpreter;
import com.player.interpreter.Timeline;
import com.player.interpreter.domain.DomainMapper;
import com.player.repository.Music;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.Track;
import org.jfugue.midi.MidiFileManager;
import org.jfugue.midi.MidiParserListener;
import org.jfugue.pattern.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.staccato.StaccatoParser;

class PlayerTest {
  private static final int NEW_OCTAVE_SHIFT = -2;
  private static final int NEW_VOLUME = 50;
  private static final int VOICE_VOLUME = 20;
  private static final int NEW_BPM = 140;

  private TestAudioEngine mockAudioEngine;
  private Player player;

  static class TestAudioEngine implements AudioEngine {
    private String playedPattern;
    private String exportedPattern;
    private Path exportedPath;
    private boolean paused;
    private boolean resumed;
    private boolean stopped;

    @Override
    public void play(final String pattern) {
      this.playedPattern = pattern;
    }

    @Override
    public void pause() {
      this.paused = true;
    }

    @Override
    public void resume() {
      this.resumed = true;
    }

    @Override
    public void stop() {
      this.stopped = true;
    }

    @Override
    public void seek(final int index) {
      /*no-op*/
    }

    @Override
    public long getTickPosition() {
      return 0;
    }

    @Override
    public long getTickLength() {
      return 0;
    }

    @Override
    public boolean isActive() {
      return false;
    }

    @Override
    public void exportMidi(final String patternStr, final Path targetPath) throws IOException {
      if (Files.isDirectory(targetPath)) {
        throw new IOException("Target path is a directory: " + targetPath);
      }
      final Path parent = targetPath.getParent();
      if (parent != null && !Files.exists(parent)) {
        Files.createDirectories(parent);
      }
      MidiFileManager.savePatternToMidi(new Pattern(patternStr), targetPath.toFile());
      this.exportedPattern = patternStr;
      this.exportedPath = targetPath;
    }

    public String getPlayedPattern() {
      return playedPattern;
    }

    public String getExportedPattern() {
      return exportedPattern;
    }

    public Path getExportedPath() {
      return exportedPath;
    }

    public boolean isPaused() {
      return paused;
    }

    public boolean isResumed() {
      return resumed;
    }

    public boolean isStopped() {
      return stopped;
    }
  }

  @BeforeEach
  void setUp() {
    mockAudioEngine = new TestAudioEngine();
    Interpreter interpreter = new Interpreter(DomainMapper.defaults(), PlayerConfig.defaults());
    player = new Player(interpreter, mockAudioEngine);
  }

  @Test
  void givenMusic_whenPlay_thenInterpretsAndDelegatesToAudioEngine() {
    // Given
    final Music music = new Music("m1", "Song", "C:3D:3");

    // When
    player.play(music);

    // Then
    assertNotNull(mockAudioEngine.getPlayedPattern());
    assertTrue(mockAudioEngine.getPlayedPattern().contains("C6qa100"));
    assertTrue(mockAudioEngine.getPlayedPattern().contains("D6qa100"));
  }

  @Test
  void givenNullMusic_whenPlay_thenThrowsTtmException() {
    // When & Then
    final TtmException ex = assertThrows(TtmException.class, () -> player.play(null));
    assertEquals(ErrorCode.INVALID_INPUT, ex.getCode());
  }

  @Test
  void playbackControls_delegateToAudioEngine() {
    // When & Then
    player.pause();
    assertTrue(mockAudioEngine.isPaused());

    player.resume();
    assertTrue(mockAudioEngine.isResumed());

    player.stop();
    assertTrue(mockAudioEngine.isStopped());
  }

  @Test
  void givenNewConfig_whenConfigure_thenUpdatesPlayerConfig() {
    // Given
    final PlayerConfig newConfig = new PlayerConfig(NEW_OCTAVE_SHIFT, NEW_VOLUME, NEW_BPM);

    // When
    player.configure(newConfig);

    // Then
    assertEquals(newConfig, player.getPlayerConfig());
  }

  @Test
  void givenMusicAndDestination_whenExport_thenCreatesValidMidiFile(@TempDir final Path tempDir)
      throws IOException {
    // Given
    final Music music = new Music("exp-1", "Export Song", "C:3E:3G:3");
    final Path targetPath = tempDir.resolve("output").resolve("exported_music.mid");

    // When
    final Path result = player.export(music, targetPath);

    // Then
    assertEquals(targetPath, result);
    assertEquals(targetPath, mockAudioEngine.getExportedPath());
    assertNotNull(mockAudioEngine.getExportedPattern());
    assertTrue(Files.exists(targetPath));
    assertTrue(Files.size(targetPath) > 0);
    assertTrue(music.hasRecording());
  }

  @Test
  void givenDestinationWithoutParent_whenExport_thenCreatesValidMidiFile() throws IOException {
    // Given
    final Music music = new Music("exp-2", "Export Song", "C:3");
    final Path targetPath = Path.of("coverage-" + System.nanoTime() + ".mid");

    try {
      // When
      final Path result = player.export(music, targetPath);

      // Then
      assertEquals(targetPath, result);
      assertTrue(Files.exists(targetPath));
    } finally {
      Files.deleteIfExists(targetPath);
    }
  }

  @Test
  void givenDirectoryAsExportDestination_whenExport_thenThrowsPersistenceFailure(
      @TempDir final Path tempDir) throws IOException {
    // Given
    final Path directory = tempDir.resolve("existing-directory");
    Files.createDirectory(directory);
    final Music music = new Music("exp-3", "Export Song", "C:3");

    // When & Then
    final TtmException exception =
        assertThrows(TtmException.class, () -> player.export(music, directory));

    assertEquals(ErrorCode.PERSISTENCE_FAILURE, exception.getCode());
  }

  @Test
  void givenNullMusicOrPath_whenExport_thenThrowsTtmException(@TempDir final Path tempDir) {
    final Path targetPath = tempDir.resolve("out.mid");
    final Music music = new Music("1", "S", "A");

    // When & Then
    assertThrows(TtmException.class, () -> player.export(null, targetPath));
    assertThrows(TtmException.class, () -> player.export(music, null));
  }

  @Test
  void givenInitialVoiceSettings_whenPlayingAndExporting_thenProducesTheSameMidiEvents(
      @TempDir final Path dir) throws IOException, InvalidMidiDataException {
    final PlayerConfig settings = new PlayerConfig(1, NEW_VOLUME, NEW_BPM);
    final VoiceConfig voice = settings.getVoiceConfig(0);
    voice.setInstrument(0);
    voice.setOctave(2);
    voice.setVolume(VOICE_VOLUME);
    settings.setVoiceConfig(0, voice);
    player.configure(settings);
    final Music music = new Music("configured", "Configured", "C !?C>C\n[1] C:1");
    final Timeline timeline = player.play(music);
    assertTrue(mockAudioEngine.getPlayedPattern().contains("V0 I0 :CE(7,50) C3a20"));
    assertEquals(VOICE_VOLUME, timeline.voicesAt(0).getFirst().volume());
    assertEquals(Timeline.Status.WAITING, timeline.voicesAt(0).getLast().status());
    final List<String> played = midiEvents(sequence(mockAudioEngine.getPlayedPattern()));
    for (int iteration = 0; iteration < 2; iteration++) {
      final Path exported = player.export(music, dir.resolve(iteration + ".mid"));
      assertEquals(played, midiEvents(MidiSystem.getSequence(exported.toFile())));
      player.play(music);
      assertEquals(played, midiEvents(sequence(mockAudioEngine.getPlayedPattern())));
    }
    assertEquals(settings, player.getPlayerConfig());
    assertEquals(timeline.voicesAt(1), player.play(music).voicesAt(1));
  }

  private static Sequence sequence(final String pattern) {
    final StaccatoParser parser = new StaccatoParser();
    final MidiParserListener listener = new MidiParserListener();
    parser.addParserListener(listener);
    parser.parse(pattern);
    return listener.getSequence();
  }

  private static List<String> midiEvents(final Sequence sequence) {
    final List<String> events = new ArrayList<>();
    for (final Track track : sequence.getTracks()) {
      for (int index = 0; index < track.size(); index++) {
        events.add(
            track.get(index).getTick()
                + ":"
                + HexFormat.of().formatHex(track.get(index).getMessage().getMessage()));
      }
    }
    return events.stream().sorted().toList();
  }
}
