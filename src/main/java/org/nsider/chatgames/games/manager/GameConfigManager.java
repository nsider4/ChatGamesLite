package org.nsider.chatgames.games.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;
import org.nsider.chatgames.config.settings.ListConfigValue;
import org.nsider.chatgames.games.round.GameSettings;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.util.List;

/**
 * Settings shared by every game: per-game sections, the rotation delay, worlds and sounds.
 */
public class GameConfigManager {

    /** The game's current settings from games.yml. */
    @Nonnull
    public GameSettings settings(@Nonnull GameType type) {
        return new GameSettings(type, section(ConfigManager.getGames(), type));
    }

    /** The game's section in a config file. */
    @Nullable
    public static ConfigurationSection section(@Nonnull ConfigurationSection root, @Nonnull GameType type) {
        return root.getConfigurationSection(type.getConfigKey());
    }

    /** @return ticks between rotation games (time_minutes) */
    public long getNextGameDelay() {
        return ConfigValue.getInt(ConfigPaths.TIME_MINUTES) * 20L * 60L;
    }

    public List<String> getDisabledWorlds() {
        return ListConfigValue.getStringList(ConfigPaths.DISABLED_WORLDS);
    }

    public float getGameSoundVolume() {
        return (float) ConfigValue.getDouble(ConfigPaths.GAME_SOUND_VOLUME);
    }

    public float getGameSoundPitch() {
        return (float) ConfigValue.getDouble(ConfigPaths.GAME_SOUND_PITCH);
    }

    /** @param type the key under GameSounds, e.g. "win" */
    public String getGameSound(String type) {
        return ConfigManager.getConfig().getString("GameSounds." + type, "");
    }
}
