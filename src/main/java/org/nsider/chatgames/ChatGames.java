package org.nsider.chatgames;

import lombok.Getter;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.bukkit.plugin.PluginDescriptionFile;

import org.nsider.chatgames.commands.ChatGamesCommand;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;
import org.nsider.chatgames.database.SqliteConnection;
import org.nsider.chatgames.games.manager.GameConfigManager;
import org.nsider.chatgames.games.manager.GameManager;
import org.nsider.chatgames.games.utils.GameUtils;
import org.nsider.chatgames.listeners.ChatListener;
import org.nsider.chatgames.listeners.LoginListener;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.model.player.PlayerRepository;
import org.nsider.chatgames.reward.RewardManager;
import org.nsider.chatgames.tasks.MainTask;
import org.nsider.chatgames.utils.management.ChatGamesScheduler;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.io.File;
import java.sql.SQLException;
import java.util.Random;
import java.util.logging.Level;

public class ChatGames extends JavaPlugin {

    private static final long AUTOSAVE_TICKS = 5 * 60 * 20L;
    private static final String DEFAULT_TABLE = "chatgames";

    private boolean placeHolderAPIEnabled = false;
    @Getter private final Random random = new Random();
    @Getter private ChatGamesScheduler scheduler;
    private SqliteConnection database;
    @Getter private GameConfigManager gameConfigManager;
    @Getter private RewardManager rewardManager;
    @Getter private GameUtils gameUtils;
    @Getter private GameManager gameManager;
    @Getter private MainTask mainTask;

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
        ChatGamesPlayerManager.loadOnlinePlayers();
        scheduler.asyncTimer(ChatGamesPlayerManager::saveAll, AUTOSAVE_TICKS, AUTOSAVE_TICKS);

        gameConfigManager = new GameConfigManager();
        rewardManager = new RewardManager(this);
        gameUtils = new GameUtils(this);
        gameManager = new GameManager(this);
        mainTask = new MainTask(this);
        getServer().getPluginManager().registerEvents(new LoginListener(), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        PluginCommand command = getCommand("chatgames");
        if (command != null) {
            new ChatGamesCommand(this).bind(command);
        } else {
            getLogger().severe("The chatgames command is missing from plugin.yml; it can't be used.");
        }
        mainTask.enable();
    }

    @Override
    public void onDisable() {
        if (mainTask != null) mainTask.cancel();
        if (gameManager != null) gameManager.endGame();
        if (scheduler != null) scheduler.cancelAll();
        // Waits until every player is saved; closing the file first would lose the last wins
        ChatGamesPlayerManager.shutdown();
        if (database != null) database.close();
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
            PlayerRepository repository = new PlayerRepository(database, table);
            repository.createTables();
            ChatGamesPlayerManager.initialize(getLogger(), repository);
            getLogger().info("Connected to the SQLite database.");
            return true;
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Could not open the SQLite database.", e);
            return false;
        }
    }

    public boolean isPlaceHolderAPIEnabled() {
        return placeHolderAPIEnabled;
    }
}
