package com.player.interpreter;

import com.player.config.PlayerConfig;
import com.player.exception.ErrorCode;
import com.player.exception.TtmException;
import com.player.interpreter.domain.DomainMapper;

/**
 * Interprets textual input into JFugue musical patterns, applying polyphonic voice separation and
 * mapping rules.
 */
public final class Interpreter {
  private final DomainMapper mapper;
  private PlayerConfig playerConfig;

  /**
   * Pattern and playback metadata produced by the same interpretation.
   *
   * @param pattern compiled JFugue pattern
   * @param timeline immutable playback timeline
   */
  public record Result(String pattern, Timeline timeline) {}

  /**
   * Constructs an {@code Interpreter} with a specified domain mapper and base configuration.
   *
   * @param mapper the domain mapper to resolve commands
   * @param playerConfig the playback configuration
   */
  public Interpreter(final DomainMapper mapper, final PlayerConfig playerConfig) {
    this.mapper = mapper;
    this.playerConfig = new PlayerConfig(playerConfig);
  }

  /**
   * Replaces the playback configuration used by the next interpretations.
   *
   * @param config the new playback configuration
   */
  public void configure(final PlayerConfig config) {
    this.playerConfig = new PlayerConfig(config);
  }

  /**
   * Retrieves a copy of the current playback configuration.
   *
   * @return a new {@link PlayerConfig} instance with current settings
   */
  public PlayerConfig getPlayerConfig() {
    return new PlayerConfig(playerConfig);
  }

  /**
   * Computes when each character of the text sounds, so the playback position can be traced back to
   * the source text.
   *
   * @param text the input text, where each line corresponds to an independent voice
   * @return the timeline with one entry per source line, including empty lines
   * @throws TtmException if input is null
   */
  public Timeline timeline(final String text) {
    return compile(text, playerConfig).timeline();
  }

  /**
   * Interprets text using independent execution settings.
   *
   * @param text input text with one voice per source line
   * @return compiled JFugue pattern
   * @throws TtmException if input is null
   */
  public String interpret(final String text) {
    return compile(text, playerConfig).pattern();
  }

  /**
   * Compiles audio and UI metadata from one isolated execution state.
   *
   * @param text input text with one voice per source line
   * @param config global and initial per-voice settings
   * @return compiled pattern and timeline
   * @throws TtmException if input is null
   */
  public Result compile(final String text, final PlayerConfig config) {
    if (text == null) {
      throw new TtmException(ErrorCode.INVALID_INPUT, "Input text cannot be null");
    }
    return new Interpretation(mapper, new PlayerConfig(config)).compile(text);
  }
}
