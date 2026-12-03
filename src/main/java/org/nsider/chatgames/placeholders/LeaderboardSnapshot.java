package org.nsider.chatgames.placeholders;

import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * The points leaderboard at one moment, read by placeholders from any thread. Never changed
 * after it is built; a cache swaps in a new one.
 *
 * <p>Ranks are "competition" ranks: players with equal points share a rank and the
 * next rank is skipped (1, 2, 2, 4), like 1.9.9's "players with more points + 1".</p>
 */
public final class LeaderboardSnapshot {

    /** Only this many names are looked up; ranks cover everyone. */
    static final int NAMED_ENTRIES = 100;

    public static final LeaderboardSnapshot EMPTY = new LeaderboardSnapshot(
            Collections.<Entry>emptyList(), Collections.<UUID, Integer>emptyMap(), 0);

    private final List<Entry> points;
    private final Map<UUID, Integer> pointsRank;
    private final long totalPoints;

    private LeaderboardSnapshot(List<Entry> points, Map<UUID, Integer> pointsRank, long totalPoints) {
        this.points = points;
        this.pointsRank = pointsRank;
        this.totalPoints = totalPoints;
    }

    /**
     * @param pointRows every player's points, in any order
     * @param names     looks up a player's name; only called for the top {@value #NAMED_ENTRIES}
     */
    @Nonnull
    public static LeaderboardSnapshot build(@Nonnull List<Row> pointRows, @Nonnull Function<UUID, String> names) {
        Map<UUID, String> nameCache = new HashMap<>();
        Function<UUID, String> cachedNames = uuid -> nameCache.computeIfAbsent(uuid, id -> {
            String name = names.apply(id);
            return name == null ? "?" : name;
        });

        List<Row> byPoints = new ArrayList<>();
        long total = 0;
        for (Row row : pointRows) {
            if (row.value > 0) {
                total += (long) row.value;
                byPoints.add(row);
            }
        }
        byPoints.sort(Comparator.comparingDouble((Row r) -> r.value).reversed());

        Map<UUID, Integer> ranks = new HashMap<>();
        List<Entry> named = new ArrayList<>();
        int rank = 0;
        Double previous = null;
        for (int i = 0; i < byPoints.size(); i++) {
            Row row = byPoints.get(i);
            if (previous == null || row.value != previous) rank = i + 1;
            previous = row.value;
            ranks.put(row.uuid, rank);
            if (i < NAMED_ENTRIES) named.add(new Entry(row.uuid, cachedNames.apply(row.uuid), row.value, rank));
        }
        return new LeaderboardSnapshot(Collections.unmodifiableList(named), ranks, total);
    }

    /**
     * @param position 1-based place in the list (not the shared rank)
     * @return null if the list is shorter
     */
    @Nullable
    public Entry points(int position) {
        return position >= 1 && position <= points.size() ? points.get(position - 1) : null;
    }

    /**
     * @return the player's rank by points, or 0 if they have none
     */
    public int pointsRank(@Nonnull UUID uuid) {
        Integer rank = pointsRank.get(uuid);
        return rank == null ? 0 : rank;
    }

    /**
     * @return the points of every player together (what 1.9.9 called "total games won")
     */
    public long getTotalPoints() {
        return totalPoints;
    }

    /** A player's points, as read from the database. */
    public static final class Row {
        final UUID uuid;
        final double value;

        public Row(@Nonnull UUID uuid, double value) {
            this.uuid = uuid;
            this.value = value;
        }
    }

    /** One named place in the leaderboard. */
    public static final class Entry {
        private final UUID uuid;
        private final String name;
        private final double value;
        private final int rank;

        Entry(UUID uuid, String name, double value, int rank) {
            this.uuid = uuid;
            this.name = name;
            this.value = value;
            this.rank = rank;
        }

        public UUID getUuid() { return uuid; }
        public String getName() { return name; }
        public double getValue() { return value; }
        public int getRank() { return rank; }
    }
}
