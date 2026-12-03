package org.nsider.chatgames.config.settings;

import lombok.Getter;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Enum that defines paths and types for all configuration values across multiple config files.
 */
public enum ConfigPaths {

    /* ----------------------------------------------config.yml---------------------------------------------- */

    /** Whether the plugin should check for updates on startup. */
    CHECK_UPDATE(
            ConfigFile.CONFIG,
            "check-update",
            ConfigType.BOOLEAN
    ),

    /** Storage backend. Lite supports 'SQLite' only. */
    STORAGE_TYPE(
            ConfigFile.CONFIG,
            "Storage",
            ConfigType.STRING
    ),

    /** Name of the database table used to store all ChatGames data. */
    TABLE_NAME(
            ConfigFile.CONFIG,
            "table_name",
            ConfigType.STRING
    ),

    /** SQLite database file name. */
    SQLITE_FILENAME(
            ConfigFile.CONFIG,
            "SQLite.Filename",
            ConfigType.STRING
    ),

    /** List of world names where ChatGames should be disabled. */
    DISABLED_WORLDS(
            ConfigFile.CONFIG,
            "disabled-worlds",
            ConfigType.LIST_STRING
    ),

    /** Chat prefix shown before all ChatGames messages. */
    PREFIX(
            ConfigFile.CONFIG,
            "prefix",
            ConfigType.STRING
    ),

    /** Allows players with 'chatgames.start.*' permission to start games even when disabled. */
    ALLOW_STARTING_WHEN_DISABLED(
            ConfigFile.CONFIG,
            "allow_starting_from_disabled",
            ConfigType.BOOLEAN
    ),

    /** Minimum number of online players required to allow a game to start. */
    MIN_PLAYERS(
            ConfigFile.CONFIG,
            "min_players_online",
            ConfigType.INTEGER
    ),

    /** Fixed interval in minutes between game events. Set to -1 to disable the scheduler. */
    TIME_MINUTES(
            ConfigFile.CONFIG,
            "time_minutes",
            ConfigType.INTEGER
    ),

    /** If true, only players with 'chatgames.play' permission can see or participate in games. */
    REQUIRE_PERMISSION_TO_PLAY(
            ConfigFile.CONFIG,
            "use-permission-toplay",
            ConfigType.BOOLEAN
    ),

    /** Global sound volume used for all ChatGames sounds. */
    GAME_SOUND_VOLUME(
            ConfigFile.CONFIG,
            "GameSounds.volume",
            ConfigType.DOUBLE
    ),

    /** Global sound pitch used for all ChatGames sounds. */
    GAME_SOUND_PITCH(
            ConfigFile.CONFIG,
            "GameSounds.pitch",
            ConfigType.DOUBLE
    ),

    /** Sound played when a player wins a chat game. */
    SOUND_WIN(
            ConfigFile.CONFIG,
            "GameSounds.win",
            ConfigType.STRING
    ),

    /** Sound played when a chat game starts. */
    SOUND_GAME_START(
            ConfigFile.CONFIG,
            "GameSounds.game-start",
            ConfigType.STRING
    ),

    /** Sound played when a chat game expires without a winner. */
    SOUND_TIME_EXPIRED(
            ConfigFile.CONFIG,
            "GameSounds.time-expired",
            ConfigType.STRING
    ),

    /** Sound played when the player's answer is incorrect due to wrong casing. */
    SOUND_WRONG_CASE(
            ConfigFile.CONFIG,
            "GameSounds.wrong-case",
            ConfigType.STRING
    );
    /* -----------------------------------------END OF config.yml----------------------------------------- */

    /* games.yml is read per game by org.nsider.chatgames.games.round.GameSettings */

    @Getter private final ConfigFile source;
    @Getter private final ConfigType type;
    private final String path;

    ConfigPaths(ConfigFile source, String path, ConfigType type) {
        this.source = source;
        this.path = path;
        this.type = type;
    }

    /**
     * @return the currently loaded file this path belongs to
     */
    public FileConfiguration getFile() {
        return source.get();
    }

    public String path() {
        return path;
    }

    /**
     * Defines supported data types for configuration values.
     */
    public enum ConfigType {
        STRING,
        BOOLEAN,
        INTEGER,
        DOUBLE,
        LIST_STRING,
        LIST_INTEGER,
        SECTION
    }
}