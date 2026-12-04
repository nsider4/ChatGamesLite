package org.nsider.chatgames;

import lombok.Getter;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.bukkit.plugin.PluginDescriptionFile;

import org.nsider.chatgames.commands.ChatGamesCommand;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.config.LiteLegacyMigration;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;
import org.nsider.chatgames.database.SqliteConnection;
import org.nsider.chatgames.games.manager.GameConfigManager;
import org.nsider.chatgames.games.manager.GameManager;
import org.nsider.chatgames.games.utils.GameUtils;
import org.nsider.chatgames.listeners.ChatListener;
import org.nsider.chatgames.listeners.LoginListener;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.model.player.PendingPoints;
import org.nsider.chatgames.model.player.PlayerRepository;
import org.nsider.chatgames.other.UpdateChecker;
import org.nsider.chatgames.placeholders.ChatGamesExpansion;
import org.nsider.chatgames.placeholders.LeaderboardCache;
import org.nsider.chatgames.reward.RewardManager;
import org.nsider.chatgames.tasks.MainTask;
import org.nsider.chatgames.utils.management.ChatGamesScheduler;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Level;

public class ChatGames extends JavaPlugin {

    private static final long AUTOSAVE_TICKS = 5 * 60 * 20L;
    private static final String DEFAULT_TABLE = "chatgames";
    private static final int SPIGOT_RESOURCE_ID = 105831;
    private static final long UPDATE_CHECK_TICKS = 12 * 60 * 60 * 20L;

    private boolean placeHolderAPIEnabled = false;
    @Getter private final Random random = new Random();
    @Getter private ChatGamesScheduler scheduler;
    private SqliteConnection database;
    private PlayerRepository repository;
    @Getter private GameConfigManager gameConfigManager;
    @Getter private RewardManager rewardManager;
    @Getter private GameUtils gameUtils;
    @Getter private GameManager gameManager;
    @Getter private MainTask mainTask;
    @Getter private LeaderboardCache leaderboardCache;
    @Getter private UpdateChecker updateChecker;
    private ChatGamesExpansion expansion;
    // Loaded on the player-data thread, read there on join
    private volatile PendingPoints pendingPoints;
    // Set by the update check (async), read on join
    private volatile String latestVersion;

    public ChatGames() {
        super();
    }

    /** For tests, which have no server to load the plugin. */
    protected ChatGames(JavaPluginLoader loader, PluginDescriptionFile description, File dataFolder, File file) {
        super(loader, description, dataFolder, file);
    }

    @Override
    public void onEnable() {
        if (getServer().getPluginManager().getPlugin("ChatGames-Premium") != null) {
            getLogger().severe("ChatGames-Premium is installed; Lite turns itself off. Remove the Lite jar.");
            setEnabled(false);
            return;
        }
        if (!runMigrations()) {
            setEnabled(false);
            return;
        }
        placeHolderAPIEnabled = getServer().getPluginManager().getPlugin("PlaceholderAPI") != null;

        MessageUtils.initialize(this);
        ConfigManager.initialize(this);
        scheduler = new ChatGamesScheduler(this);

        // The database and player data come before the games: a win needs somewhere to go
        if (!connectDatabase()) {
            getLogger().severe("Disabling ChatGames: the database is unavailable.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        // Before anyone's data loads, so a cached copy can't overwrite the moved points. If it fails, no
        // games: points won now would be overwritten when the rest are moved on a later start
        if (!ChatGamesPlayerManager.applyMigratedPoints(new File(getDataFolder(), LiteLegacyMigration.MIGRATED_POINTS))) {
            getLogger().severe("Disabling ChatGames: the 1.2.1 points could not be moved into the database (see above). Nothing was changed; the next start tries again.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        File pendingFile = new File(getDataFolder(), LiteLegacyMigration.PENDING_POINTS);
        ChatGamesPlayerManager.runAfterSaves(() -> {
            if (pendingFile.isFile()) pendingPoints = PendingPoints.load(pendingFile, getLogger());
        });
        ChatGamesPlayerManager.loadOnlinePlayers();
        scheduler.asyncTimer(ChatGamesPlayerManager::saveAll, AUTOSAVE_TICKS, AUTOSAVE_TICKS);

        gameConfigManager = new GameConfigManager();
        rewardManager = new RewardManager(this);
        gameUtils = new GameUtils(this);
        gameManager = new GameManager(this);
        mainTask = new MainTask(this);
        leaderboardCache = new LeaderboardCache(this, repository);
        getServer().getPluginManager().registerEvents(new LoginListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        PluginCommand command = getCommand("chatgames");
        if (command != null) {
            new ChatGamesCommand(this).bind(command);
        } else {
            getLogger().severe("The chatgames command is missing from plugin.yml; it can't be used.");
        }
        mainTask.enable();
        if (placeHolderAPIEnabled) {
            expansion = new ChatGamesExpansion(this);
            expansion.register();
            leaderboardCache.start();
        }
        checkForUpdate();
    }

    @Override
    public void onDisable() {
        if (mainTask != null) mainTask.cancel();
        if (leaderboardCache != null) leaderboardCache.stop();
        if (expansion != null) expansion.unregister();
        if (gameManager != null) gameManager.endGame();
        if (scheduler != null) scheduler.cancelAll();
        // Waits until every player is saved; closing the file first would lose the last wins
        ChatGamesPlayerManager.shutdown();
        if (database != null) database.close();
    }

    /**
     * Upgrades a 1.2.1 folder before the config loads. Points of players this server knows move to
     * the database once it opens (migrated-points.yml); the rest wait in pending-points.yml.
     *
     * @return false if the upgrade couldn't finish; the plugin then stays off, and the next start resumes it
     */
    private boolean runMigrations() {
        File folder = getDataFolder();
        if (!LiteLegacyMigration.isNeeded(folder)) return true;
        getLogger().info("Found a ChatGames 1.2.1 folder; upgrading it to 2.0.0.");
        Map<UUID, String> names = new HashMap<>();
        for (OfflinePlayer player : getServer().getOfflinePlayers()) names.put(player.getUniqueId(), player.getName());
        try {
            LiteLegacyMigration.Result result = LiteLegacyMigration.run(folder, this::getResource, LiteLegacyMigration.knownPlayers(names));
            for (String problem : result.problems) getLogger().warning("1.2.1 upgrade: " + problem);
            StringBuilder carried = new StringBuilder();
            for (Map.Entry<String, Integer> file : result.carried.entrySet()) {
                carried.append(carried.length() == 0 ? "" : ", ").append(file.getKey()).append(' ').append(file.getValue());
            }
            getLogger().info("Upgraded from 1.2.1. Changed values carried: " + carried + ". Players moved: " + result.playersMoved
                    + ", pending until they join: " + result.playersPending + ". Old files: " + result.backup.getPath());
            return true;
        } catch (IOException | RuntimeException e) {
            getLogger().log(Level.SEVERE, "Could not finish upgrading the 1.2.1 files; ChatGames stays off. Nothing was lost:"
                    + " the old files are in " + new File(folder, "backups").getPath() + " and the next start continues the upgrade.", e);
            return false;
        }
    }

    /** @return the 1.2.1 points waiting for players to join, or null if there are none (read on the player-data thread) */
    public PendingPoints getPendingPoints() {
        return pendingPoints;
    }

    /**
     * Opens chatgames-data.db and starts the player-data thread. Lite only has SQLite; any other
     * Storage value is warned about and ignored.
     *
     * @return false if the database could not be opened
     */
    private boolean connectDatabase() {
        String storage = ConfigValue.getString(ConfigPaths.STORAGE_TYPE);
        if (storage != null && !storage.equalsIgnoreCase("SQLite")) {
            getLogger().warning("Storage '" + storage + "' is not supported by ChatGames Lite; using SQLite.");
        }
        String table = ConfigValue.getString(ConfigPaths.TABLE_NAME);
        if (table == null || !table.matches("[A-Za-z0-9_]+")) {
            getLogger().warning("table_name must only have letters, numbers and underscores; using '" + DEFAULT_TABLE + "'.");
            table = DEFAULT_TABLE;
        }
        String fileName = ConfigValue.getString(ConfigPaths.SQLITE_FILENAME);
        if (fileName == null || fileName.trim().isEmpty()) fileName = "chatgames-data";
        if (!fileName.endsWith(".db")) fileName += ".db";
        try {
            database = new SqliteConnection(new File(getDataFolder(), fileName));
            repository = new PlayerRepository(database, table);
            repository.createTables();
            ChatGamesPlayerManager.initialize(getLogger(), repository);
            getLogger().info("Connected to the SQLite database.");
            return true;
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Could not open the SQLite database.", e);
            return false;
        }
    }

    /** @return the newer version SpigotMC lists, or null if this one is current or nothing was found yet */
    public String getLatestVersion() {
        return latestVersion;
    }

    /** Asks SpigotMC for the latest version now and every 12 hours, off the main thread. */
    private void checkForUpdate() {
        if (!ConfigValue.getBoolean(ConfigPaths.CHECK_UPDATE)) return;

        updateChecker = new UpdateChecker(this, SPIGOT_RESOURCE_ID);
        scheduler.asyncTimer(() -> {
            String version = updateChecker.fetchVersion();
            if (version == null || !UpdateChecker.isNewer(version, getDescription().getVersion())) return;
            // Logged once per new version, not on every check
            if (!version.equals(latestVersion)) {
                getLogger().info("ChatGames Lite " + version + " is available on Spigot (this server runs "
                        + getDescription().getVersion() + "): " + updateChecker.getResourceUrl());
            }
            latestVersion = version;
        }, 1L, UPDATE_CHECK_TICKS);
    }

    public boolean isPlaceHolderAPIEnabled() {
        return placeHolderAPIEnabled;
    }
}
