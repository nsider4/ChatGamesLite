package org.nsider.chatgames.api;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

/**
 * A player's place in a finished chat game.
 */
public final class PlayerResult {

    private final UUID uuid;
    private final double time;
    private final int place;

    public PlayerResult(UUID uuid, double time, int place) {
        this.uuid = uuid;
        this.time = time;
        this.place = place;
    }

    public UUID getUuid() {
        return uuid;
    }

    /** @return seconds from the start of the game to the player's answer */
    public double getTime() {
        return time;
    }

    /** @return 1 for the first winner */
    public int getPlace() {
        return place;
    }

    public OfflinePlayer getPlayer() {
        return Bukkit.getOfflinePlayer(uuid);
    }
}
