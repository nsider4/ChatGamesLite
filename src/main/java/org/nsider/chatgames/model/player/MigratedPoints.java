package org.nsider.chatgames.model.player;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.nsider.chatgames.utils.annotations.Nonnull;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.UUID;

/**
 * migrated-points.yml: the 1.2.1 points and toggle of players the upgrade matched to a UUID
 * ({@code <uuid>: {name, points, toggled}}), written to the database once it is open.
 *
 * <p>Each player's points are set, not added, so applying the file again after a crash (before it
 * was removed) changes nothing. The file is removed only after every row is written.</p>
 */
public final class MigratedPoints {

    private MigratedPoints() {}

    /**
     * Writes the staged players and removes the file. Blocks on the database: call it from the
     * player-data thread, before any player's data loads.
     *
     * @return how many players were written (0 if there is no file)
     * @throws IOException  if the file can't be read (it is kept)
     * @throws SQLException if a row can't be written (the file is kept, to try again next start)
     */
    public static int apply(@Nonnull File file, @Nonnull PlayerRepository repository) throws IOException, SQLException {
        if (!file.isFile()) return 0;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        } catch (InvalidConfigurationException e) {
            throw new IOException(file.getName() + " isn't valid YAML", e);
        }
        int written = 0;
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection entry = yaml.getConfigurationSection(key);
            UUID uuid = parse(key);
            if (entry == null || uuid == null) continue;
            ChatGamesPlayer player = repository.load(uuid);
            player.setPoints(entry.getInt("points"));
            player.setToggled(entry.getBoolean("toggled", true));
            repository.save(player.snapshot());
            written++;
        }
        Files.delete(file.toPath());
        return written;
    }

    private static UUID parse(String key) {
        try {
            return UUID.fromString(key);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
