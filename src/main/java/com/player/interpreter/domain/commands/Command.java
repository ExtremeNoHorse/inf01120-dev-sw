package com.player.interpreter.domain.commands;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;

/**
 * Represents an executable command within the interpreter domain.
 *
 * <p>Implementations of this interface encapsulate specific actions, such as playing a note or
 * updating configuration settings, to be applied to the player's state during the interpretation
 * process.
 */
public interface Command {

  /**
   * Executes the command using the global settings and current voice state.
   *
   * @param playerConfig global playback settings
   * @param voiceConfig mutable settings for the voice being interpreted
   * @return a {@link SoundToken} resulting from the command execution
   */
  SoundToken execute(final PlayerConfig playerConfig, final VoiceConfig voiceConfig);
}
