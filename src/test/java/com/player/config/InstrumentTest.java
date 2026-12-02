package com.player.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InstrumentTest {
  private static final int PROGRAM_COUNT = 128;

  @Test
  void givenGeneralMidiCatalog_whenLoaded_thenContainsEveryProgramInOrder() {
    final var catalog = Instrument.getGeneralMidiInstruments();

    assertEquals(IntStream.range(0, PROGRAM_COUNT).boxed().toList(), List.copyOf(catalog.keySet()));
    assertFalse(catalog.values().stream().anyMatch(String::isBlank));
  }

  @ParameterizedTest
  @CsvSource({
    "0, Acoustic Grand Piano",
    "8, Celesta",
    "16, Drawbar Organ",
    "24, Acoustic Guitar (nylon)",
    "32, Acoustic Bass",
    "40, Violin",
    "48, String Ensemble 1",
    "56, Trumpet",
    "64, Soprano Sax",
    "72, Piccolo",
    "80, Lead 1 (square)",
    "88, Pad 1 (new age)",
    "96, FX 1 (rain)",
    "104, Sitar",
    "112, Tinkle Bell",
    "120, Guitar Fret Noise",
    "127, Gunshot"
  })
  void givenProgramInEachFamily_whenCatalogQueried_thenReturnsGeneralMidiName(
      final int program, final String name) {
    assertEquals(name, Instrument.getGeneralMidiInstruments().get(program));
  }

  @ParameterizedTest
  @CsvSource({
    "PIANO, 0, Acoustic Grand Piano",
    "HARPSICHORD, 6, Harpsichord",
    "CHURCH_ORGAN, 19, Church Organ",
    "BASSOON, 70, Bassoon",
    "TUBULAR_BELLS, 14, Tubular Bells",
    "BANDONEON, 23, Tango Accordion",
    "BAGPIPE, 109, Bagpipe",
    "AGOGO, 113, Agogo",
    "SEASHORE, 122, Seashore"
  })
  void givenNamedInstrument_whenQueried_thenUsesZeroBasedProgramAndCatalogName(
      final Instrument instrument, final int program, final String name) {
    assertEquals(program, instrument.getProgram());
    assertEquals(name, instrument.getName());
  }

  @Test
  void givenGeneralMidiCatalog_whenModified_thenRejectsChanges() {
    final var catalog = Instrument.getGeneralMidiInstruments();

    assertThrows(UnsupportedOperationException.class, () -> catalog.put(0, "Other instrument"));
  }
}
