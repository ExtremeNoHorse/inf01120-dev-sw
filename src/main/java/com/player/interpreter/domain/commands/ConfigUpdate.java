package com.player.interpreter.domain.commands;

import com.player.config.PlayerConfig;
import com.player.config.VoiceConfig;
import java.util.function.BiFunction;

/**
 * Represents a command that updates the player configuration state or triggers an immediate action.
 */
public final class ConfigUpdate implements Command {
  private final BiFunction<PlayerConfig, VoiceConfig, String> updateAction;

  /**
   * Constructs a new {@code ConfigUpdate} with the specified action logic.
   *
   * @param updateAction applies state changes and returns a JFugue token
   * @throws NullPointerException if the provided update action is {@code null}
   */
  public ConfigUpdate(final BiFunction<PlayerConfig, VoiceConfig, String> updateAction) {
    this.updateAction = updateAction;
  }

  @Override
  public SoundToken execute(final PlayerConfig playerConfig, final VoiceConfig voiceConfig) {
    final String result = this.updateAction.apply(playerConfig, voiceConfig);
    if (result == null) {
      return null;
    }
    return result.isEmpty() ? SoundToken.EMPTY : SoundToken.of(result);
  }
}
