package com.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.player.exception.TtmException;
import java.awt.HeadlessException;
import java.lang.reflect.Constructor;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class AppTest {
  @Test
  void givenPrivateConstructor_whenInvokedViaReflection_thenCreatesInstance() throws Exception {
    // Given
    final Constructor<App> constructor = App.class.getDeclaredConstructor();
    constructor.setAccessible(true);

    // When
    final App instance = constructor.newInstance();

    // Then
    assertNotNull(instance);
  }

  @Test
  void givenMainMethod_whenInvoked_thenInitializesApplicationOrAbortsOnEnvironment() {
    // When & Then
    try {
      App.main();
    } catch (final HeadlessException | TtmException ex) {
      Assumptions.abort("Environment lacks display or audio/MIDI device: " + ex.getMessage());
    }
  }
}
