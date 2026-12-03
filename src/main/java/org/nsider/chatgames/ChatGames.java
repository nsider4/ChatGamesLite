package org.nsider.chatgames;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.bukkit.plugin.PluginDescriptionFile;

import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.games.manager.GameConfigManager;
import org.nsider.chatgames.games.manager.GameManager;
import org.nsider.chatgames.games.utils.GameUtils;
import org.nsider.chatgames.listeners.ChatListener;
import org.nsider.chatgames.tasks.MainTask;
import org.nsider.chatgames.utils.management.ChatGamesScheduler;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.io.File;
import java.util.Random;

public class ChatGames extends JavaPlugin {

    private boolean placeHolderAPIEnabled = false;
    @Getter private final Random random = new Random();
    @Getter private ChatGamesScheduler scheduler;
    @Getter private GameConfigManager gameConfigManager;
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
        gameConfigManager = new GameConfigManager();
        gameUtils = new GameUtils(this);
        gameManager = new GameManager(this);
        mainTask = new MainTask(this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        mainTask.enable();
    }

    @Override
    public void onDisable() {
        if (mainTask != null) mainTask.cancel();
        if (gameManager != null) gameManager.endGame();
        if (scheduler != null) scheduler.cancelAll();
    }

    public boolean isPlaceHolderAPIEnabled() {
        return placeHolderAPIEnabled;
    }
}
