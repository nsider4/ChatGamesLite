package org.nsider.chatgames.placeholders;

import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.model.player.ChatGamesPlayer;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.util.Locale;

/**
 * Works out a {@code %chatgames_<id>%} value from data already in memory: the player's
 * cached data and the latest {@link LeaderboardSnapshot}. It never touches the database
 * or the server, so any thread may call it (scoreboard plugins ask from their own).
 *
 * <p>Ids: {@code points}, {@code toggle}, {@code top_<n>}, {@code points_top_<n>},
 * {@code game_running}, {@code current_game}, {@code next_game_in}. Without the player's data
 * (not loaded yet) {@code points} is 0 and {@code toggle} is true.</p>
 */
public final class PlaceholderResolver {

    /** What is happening right now, for the game placeholders. */
    public static final class Status {
        @Nullable final GameType currentGame;
        /** Seconds until the rotation's next game, or -1 if none is scheduled. */
        final long nextGameSeconds;

        public Status(@Nullable GameType currentGame, long nextGameSeconds) {
            this.currentGame = currentGame;
            this.nextGameSeconds = nextGameSeconds;
        }
    }

    private final LeaderboardSnapshot board;
    @Nullable private final ChatGamesPlayer data;
    private final Status status;
    private final String empty;

    /**
     * @param empty what to show when there is nothing to show (an empty leaderboard place, no game)
     */
    public PlaceholderResolver(@Nonnull LeaderboardSnapshot board, @Nullable ChatGamesPlayer data,
                               @Nonnull Status status, @Nonnull String empty) {
        this.board = board;
        this.data = data;
        this.status = status;
        this.empty = empty;
    }

    /**
     * @param id the part after {@code chatgames_}, any case
     * @return the value, or null if no such placeholder exists
     */
    @Nullable
    public String resolve(@Nonnull String id) {
        String key = id.toLowerCase(Locale.ROOT);
        switch (key) {
            case "points": return data == null ? "0" : String.valueOf(data.getPoints());
            case "toggle": return String.valueOf(data == null || data.isToggled());
            case "game_running": return String.valueOf(status.currentGame != null);
            case "current_game": return status.currentGame == null ? empty : status.currentGame.getConfigKey();
            case "next_game_in":
                return status.currentGame != null || status.nextGameSeconds < 0 ? empty : String.valueOf(status.nextGameSeconds);
            default:
                break;
        }
        // points_top_ first: "top_" is not a prefix of it, but keep the longer id obvious
        if (key.startsWith("points_top_")) {
            LeaderboardSnapshot.Entry entry = board.points(number(key.substring("points_top_".length())));
            return entry == null ? empty : String.valueOf((long) entry.getValue());
        }
        if (key.startsWith("top_")) {
            LeaderboardSnapshot.Entry entry = board.points(number(key.substring("top_".length())));
            return entry == null ? empty : entry.getName();
        }
        return null;
    }

    private static boolean isNumber(String text) {
        if (text.isEmpty() || text.length() > 6) return false;
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) return false;
        }
        return true;
    }

    /** @return the number, or 0 (never a valid place) if it isn't one */
    private static int number(String text) {
        return isNumber(text) ? Integer.parseInt(text) : 0;
    }
}
