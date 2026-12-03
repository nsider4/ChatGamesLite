package org.nsider.chatgames.model.player;

import java.util.UUID;

/**
 * Everything ChatGames Lite stores about one player, kept in memory while they are online:
 * points and the two personal switches.
 *
 * <p>Wins arrive on chat threads (and on region threads under Folia) while saves
 * run on the player-data thread, so every method is synchronized on this object.
 * Nothing here touches the database or the server.</p>
 */
public final class ChatGamesPlayer {

    private final UUID uuid;

    private int points;
    private boolean toggled = true;
    private boolean soundEnabled = true;

    public ChatGamesPlayer(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() {
        return uuid;
    }

    public synchronized int getPoints() {
        return points;
    }

    /**
     * @return the new total; never below zero
     */
    public synchronized int addPoints(int amount) {
        points = Math.max(0, points + amount);
        return points;
    }

    public synchronized void setPoints(int points) {
        this.points = Math.max(0, points);
    }

    public synchronized boolean isToggled() {
        return toggled;
    }

    public synchronized void setToggled(boolean toggled) {
        this.toggled = toggled;
    }

    public synchronized boolean isSoundEnabled() {
        return soundEnabled;
    }

    public synchronized void setSoundEnabled(boolean soundEnabled) {
        this.soundEnabled = soundEnabled;
    }

    /**
     * Copies what needs saving. A failed save needs no hand-back: the next save copies everything again.
     */
    synchronized Snapshot snapshot() {
        return new Snapshot(uuid, points, toggled, soundEnabled);
    }

    /**
     * An unchanging copy of a player's data, safe to write from another thread.
     */
    static final class Snapshot {
        final UUID uuid;
        final int points;
        final boolean toggled;
        final boolean soundEnabled;

        Snapshot(UUID uuid, int points, boolean toggled, boolean soundEnabled) {
            this.uuid = uuid;
            this.points = points;
            this.toggled = toggled;
            this.soundEnabled = soundEnabled;
        }
    }
}
