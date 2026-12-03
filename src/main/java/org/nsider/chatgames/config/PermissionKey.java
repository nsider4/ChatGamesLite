package org.nsider.chatgames.config;

import org.nsider.chatgames.utils.annotations.Nonnull;

/**
 * Every permission the plugin checks. plugin.yml declares the same list;
 * {@code PluginYmlTest.everyPermissionKeyIsDeclared} fails the build if the two drift apart.
 */
public enum PermissionKey {
    START_TYPE("chatgames.start.<type>", "Allows starting one game by command, e.g. chatgames.start.unscramble.", "op"),
    START_ALL("chatgames.start.*", "Allows starting any game, and starting games from disabled worlds.", "op"),
    STOP("chatgames.stop", "Allows stopping the running game with no winner.", "op"),
    TOP("chatgames.top", "Allows viewing the top players by points.", "true"),
    POINTS("chatgames.points", "Allows checking your own points.", "true"),
    POINTS_OTHERS("chatgames.points.others", "Allows checking another player's points.", "op"),
    PLAY("chatgames.play", "Allows playing chat games. Only checked when use-permission-toplay is true.", "true"),
    TOGGLE("chatgames.toggle", "Allows toggling chat games on or off for yourself.", "true"),
    HELP("chatgames.help", "Allows viewing the command list.", "true"),
    RELOAD("chatgames.reload", "Allows reloading the configuration files.", "op");

    /** The games Lite has, as named in games.yml; each has a {@code chatgames.start.<game>} permission. */
    public static final String[] GAMES = {"unscramble", "unreverse", "reaction", "fillout", "random",
            "math", "variable", "trivia", "clickable", "hoverable"};

    private final String permission;
    private final String description;
    private final String defaultValue;

    PermissionKey(String permission, String description, String defaultValue) {
        this.permission = permission;
        this.description = description;
        this.defaultValue = defaultValue;
    }

    /**
     * @param game a game's name as in games.yml, e.g. "unscramble"
     * @return the permission to start it, e.g. "chatgames.start.unscramble"
     */
    @Nonnull
    public static String startPermission(@Nonnull String game) {
        return "chatgames.start." + game;
    }

    public String getPermission() {
        return permission;
    }

    public String getDescription() {
        return description;
    }

    /**
     * @return "op" or "true", as in plugin.yml
     */
    public String getDefaultValue() {
        return defaultValue;
    }
}
