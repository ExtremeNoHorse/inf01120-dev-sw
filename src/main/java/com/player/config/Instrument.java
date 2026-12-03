package com.player.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** Named shortcuts for commands and voice defaults in the General MIDI catalog. */
public enum Instrument {
  PIANO(0),
  HARPSICHORD(6),
  TUBULAR_BELLS(14),
  CHURCH_ORGAN(19),
  BANDONEON(23),
  BASSOON(70),
  BAGPIPE(109),
  AGOGO(113);

  private static final int PROGRAM_COUNT = 128;
  private static final Map<Integer, String> GENERAL_MIDI_INSTRUMENTS =
      Collections.unmodifiableMap(loadCatalog());

  private final int program;

  Instrument(final int program) {
    this.program = program;
  }

  public int getProgram() {
    return program;
  }

  public String getName() {
    return GENERAL_MIDI_INSTRUMENTS.get(program);
  }

  /**
   * Returns all 128 instruments loaded from the bundled General MIDI catalog.
   *
   * @return immutable catalog ordered by zero-based MIDI program number (0-127)
   */
  public static Map<Integer, String> getGeneralMidiInstruments() {
    return GENERAL_MIDI_INSTRUMENTS;
  }

  private static Map<Integer, String> loadCatalog() {
    final Properties catalog = new Properties();
    try (InputStream input = Instrument.class.getResourceAsStream("/general-midi.properties")) {
      if (input == null) {
        throw new IllegalStateException("General MIDI catalog not found");
      }
      try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
        catalog.load(reader);
      }
    } catch (final IOException ex) {
      throw new IllegalStateException("Unable to load General MIDI catalog", ex);
    }
    if (catalog.size() != PROGRAM_COUNT) {
      throw new IllegalStateException("General MIDI catalog must contain 128 instruments");
    }
    final Map<Integer, String> instruments = new LinkedHashMap<>();
    for (int program = 0; program < PROGRAM_COUNT; program++) {
      final String name = catalog.getProperty(Integer.toString(program));
      if (name == null || name.isBlank()) {
        throw new IllegalStateException("Invalid General MIDI instrument: " + program);
      }
      instruments.put(program, name);
    }
    return instruments;
  }
}
