package org.nsider.chatgames.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One of the chat games ChatGames Lite comes with.
 *
 * <p>There is one instance per game, so compare them with {@code ==}. The id is the game's
 * section name in the config files (games.yml, messages.yml, rewards.yml) and what
 * players type in {@code /chatgames <game>}.</p>
 */
public final class GameType {

    /** Guarded by GameType.class; {@link #values} is a snapshot, so readers never lock. */
    private static final Map<String, GameType> BY_ID = new LinkedHashMap<>();
    private static volatile GameType[] all = new GameType[0];

    public static final GameType UNSCRAMBLE = builtIn("unscramble");
    public static final GameType MATH = builtIn("math");
    public static final GameType TRIVIA = builtIn("trivia");
    public static final GameType REACTION = builtIn("reaction");
    public static final GameType CLICKABLE = builtIn("clickable");
    public static final GameType RANDOM = builtIn("random");
    public static final GameType UNREVERSE = builtIn("unreverse");
    public static final GameType VARIABLE = builtIn("variable");
    public static final GameType FILLOUT = builtIn("fillout");
    public static final GameType HOVERABLE = builtIn("hoverable");

    private final String id;

    private GameType(String id) {
        this.id = id;
    }

    private static GameType builtIn(String id) {
        return add(new GameType(id));
    }

    /** @return the id, e.g. {@code "unscramble"} */
    public String getId() {
        return id;
    }

    /** @return the game's section name in the config files; the same as {@link #getId()} */
    public String getConfigKey() {
        return id;
    }

    /** @return the id in upper case, e.g. {@code "UNSCRAMBLE"}, as shown in logs */
    public String name() {
        return id.toUpperCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return name();
    }

    /** @return every game, in the order they are declared above */
    public static GameType[] values() {
        return all.clone();
    }

    /**
     * Looks a game up by id, ignoring case.
     *
     * @return the game, or null if no game has that id
     */
    public static GameType fromName(String name) {
        if (name == null) return null;
        String id = name.trim().toLowerCase(Locale.ROOT);
        for (GameType type : all) {
            if (type.id.equals(id)) return type;
        }
        return null;
    }

    private static GameType add(GameType type) {
        synchronized (GameType.class) {
            if (BY_ID.containsKey(type.id)) {
                throw new IllegalArgumentException("A game with the id '" + type.id + "' already exists");
            }
            BY_ID.put(type.id, type);
            List<GameType> types = new ArrayList<>(BY_ID.values());
            all = types.toArray(new GameType[0]);
        }
        return type;
    }
}
