package org.nsider.chatgames.placeholders;

import org.junit.jupiter.api.Test;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.model.player.ChatGamesPlayer;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlaceholderResolverTest {

    private static final UUID ALEX = id(1);
    private static final UUID STEVE = id(2);
    private static final UUID NOTCH = id(3);
    private static final Map<UUID, String> NAMES = new HashMap<>();

    static {
        NAMES.put(ALEX, "Alex");
        NAMES.put(STEVE, "Steve");
        NAMES.put(NOTCH, "Notch");
    }

    private static UUID id(int n) {
        return new UUID(0, n);
    }

    private static LeaderboardSnapshot board() {
        List<LeaderboardSnapshot.Row> points = Arrays.asList(
                new LeaderboardSnapshot.Row(ALEX, 10),
                new LeaderboardSnapshot.Row(STEVE, 25),
                new LeaderboardSnapshot.Row(NOTCH, 3));
        return LeaderboardSnapshot.build(points, NAMES::get);
    }

    private static ChatGamesPlayer alex() {
        ChatGamesPlayer data = new ChatGamesPlayer(ALEX);
        data.setPoints(10);
        return data;
    }

    private static String resolve(String id, ChatGamesPlayer data, PlaceholderResolver.Status status) {
        return new PlaceholderResolver(board(), data, status, "-").resolve(id);
    }

    private static String resolve(String id) {
        return resolve(id, alex(), new PlaceholderResolver.Status(null, 42));
    }

    @Test
    void liteIdsResolve() {
        assertEquals("Steve", resolve("top_1"));
        assertEquals("Alex", resolve("top_2"));
        assertEquals("Notch", resolve("top_3"));
        assertEquals("10", resolve("points_top_2"));
        assertEquals("25", resolve("points_top_1"));
        assertEquals("-", resolve("top_9"), "an empty place shows the empty value");
        assertEquals("-", resolve("top_0"));
        assertEquals("-", resolve("points_top_9"));
        assertNull(resolve("nonsense"));
        assertNull(resolve("wins"), "ids that are Premium only are unknown in Lite");
        assertNull(resolve("fastest_1"));
    }

    @Test
    void personalValues() {
        assertEquals("10", resolve("points"));
        assertEquals("10", resolve("POINTS"), "ids ignore case");
        assertEquals("true", resolve("toggle"));
        ChatGamesPlayer off = alex();
        off.setToggled(false);
        assertEquals("false", resolve("toggle", off, new PlaceholderResolver.Status(null, 42)));
    }

    @Test
    void withoutCachedDataPointsAreZeroAndLeaderboardStillWorks() {
        PlaceholderResolver.Status idle = new PlaceholderResolver.Status(null, -1);
        assertEquals("0", resolve("points", null, idle));
        assertEquals("true", resolve("toggle", null, idle));
        assertEquals("Steve", resolve("top_1", null, idle));
    }

    @Test
    void gameStatus() {
        assertEquals("false", resolve("game_running"));
        assertEquals("-", resolve("current_game"));
        assertEquals("42", resolve("next_game_in"));

        PlaceholderResolver.Status running = new PlaceholderResolver.Status(GameType.UNSCRAMBLE, 42);
        assertEquals("true", resolve("game_running", alex(), running));
        assertEquals("unscramble", resolve("current_game", alex(), running));
        assertEquals("-", resolve("next_game_in", alex(), running));
        assertEquals("-", resolve("next_game_in", alex(), new PlaceholderResolver.Status(null, -1)), "rotation off");
    }
}
