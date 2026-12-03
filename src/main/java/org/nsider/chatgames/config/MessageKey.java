package org.nsider.chatgames.config;

/**
 * Enum representing the different message keys used in the ChatGames plugin.
 * Each key corresponds to a message that can be retrieved from configuration files
 * or has a default message value. This is used to centralize all messages in the plugin.
 */
public enum MessageKey {
    CONFIG_RELOADED(
            "messages",
            "config_reloaded",
            "&cMessage has not been configured"
    ),
    CONFIG_RELOAD_FAILED(
            "messages",
            "config_reload_failed",
            "&cSome files failed to load; check the console. Those files keep their previous values."
    ),
    CONFIG_RELOAD_FAILED_FILE(
            "messages",
            "config_reload_failed_file",
            "&8- &e%file%&7: line %line%, column %column%"
    ),
    CONFIG_RELOAD_FAILED_UNREADABLE(
            "messages",
            "config_reload_failed_unreadable",
            "&8- &e%file%&7: the file could not be read"
    ),
    UNKNOWN_COMMAND(
            "messages",
            "unknown_command",
            "&cMessage has not been configured"
    ),
    NOT_ENOUGH_PERMISSIONS(
            "messages",
            "not_enough_permissions",
            "&cMessage has not been configured"
    ),
    CANNOT_START_DISABLED(
            "messages",
            "cannot_start_from_disabled",
            "&cMessage has not been configured"
    ),
    PLAYER_ONLY_COMMAND(
            "messages",
            "player_only_command",
            "&cMessage has not been configured"
    ),
    WRONG_CASE(
            "messages",
            "wrong_case",
            "&cMessage has not been configured"
    ),
    PLAYER_NOT_FOUND(
            "messages",
            "player_not_found",
            "&cMessage has not been configured"
    ),
    PLAYER_POINTS(
            "messages",
            "player_points",
            "&cMessage has not been configured"
    ),
    GAME_STARTED(
            "messages",
            "game_started",
            "&cMessage has not been configured"
    ),
    TOGGLE_GAME(
            "messages",
            "toggle_game",
            "&8[%prefix%&8] &fYou have toggled &a%state% &fchat events!"
    ),
    STATE_ON(
            "messages",
            "state-ON",
            "ON"
    ),
    STATE_OFF(
            "messages",
            "state-OFF",
            "OFF"
    ),
    PLAYER_POINTS_OTHER(
            "messages",
            "player_points_other",
            "&8[%prefix%&8] &c%player% &fhas &a%amount% &fpoints!"
    ),
    DATA_LOADING(
            "messages",
            "data_loading",
            "&8[%prefix%&8] &cThat player's data is still loading, try again in a moment."
    ),
    USAGE(
            "messages",
            "usage",
            "&8[%prefix%&8] &cUsage: &f%usage%"
    ),
    GAME_ALREADY_RUNNING(
            "messages",
            "game_already_running",
            "&8[%prefix%&8] &cA chat game is already running! Use &f/chatgames stop &cto end it first."
    ),
    GAME_NOT_STARTED(
            "messages",
            "game_not_started",
            "&8[%prefix%&8] &cThe %game% game couldn't start with those values. Check the console for details."
    ),
    NO_GAMES_ENABLED(
            "messages",
            "no_games_enabled",
            "&8[%prefix%&8] &cNo games are enabled at the moment."
    ),
    GAME_STOPPED(
            "messages",
            "game_stopped",
            "&8[%prefix%&8] &fThe current game has been stopped with no winner."
    ),
    NO_GAME_RUNNING(
            "messages",
            "no_game_running",
            "&8[%prefix%&8] &cNo chat game is running right now."
    ),
    UNKNOWN_GAME(
            "messages",
            "unknown_game",
            "&8[%prefix%&8] &cThere is no game called &f%game%&c."
    ),
    NO_WINNER_PLACEHOLDER(
            "messages",
            "no_winner_placeholder",
            "---"
    ),
    HINT_MESSAGE(
            "messages",
            "hint_message",
            "&8[%prefix%&8] &eHint: &f%hint%"
    ),
    COUNTDOWN_ACTIONBAR(
            "messages",
            "countdown_actionbar",
            "&e%seconds%s &7left"
    ),
    TOP_HEADER(
            "messages",
            "top.header",
            "&b&m---------&e&lTOP CHAT&b&m---------"
    ),
    TOP_SEPARATORS(
            "messages",
            "top.separators",
            ""
    ),
    TOP_FORMAT(
            "messages",
            "top.format",
            "&c%spot%. &f%player% &8| &e&l%points% &7points"
    ),
    TOP_PLAYER_STAT_FORMAT(
            "messages",
            "top.player-stat-format",
            "&7You`ve got &e&l%player_points% &7wins"
    ),
    TOP_FOOTER(
            "messages",
            "top.footer",
            "&b&m---------------------------"
    ),
    TOP_NO_DATA(
            "messages",
            "top.no_data_message",
            "&8[%prefix%&8] &cThere is no data yet! Win a chat game and get points!"
    );

    private final String fileName;
    private final String path;
    private final String defaultValue;

    /**
     * Constructor for the MessageKey enum, defining the file name, path, and default value for the message.
     *
     * @param fileName The name of the file where the message is stored.
     * @param path The path within the file to retrieve the message.
     * @param defaultValue The default message value if the message cannot be found in the file.
     */
    MessageKey(String fileName, String path, String defaultValue) {
        this.fileName = fileName;
        this.path = path;
        this.defaultValue = defaultValue;
    }

    /**
     * Retrieves the file name associated with this message key.
     *
     * @return The file name.
     */
    public String getFileName() {
        return fileName;
    }

    /**
     * Retrieves the path within the file associated with this message key.
     *
     * @return The path to the message.
     */
    public String getPath() {
        return path;
    }

    /**
     * Retrieves the default value for the message associated with this key.
     *
     * @return The default message.
     */
    public String getDefaultValue() {
        return defaultValue;
    }
}
