package org.nsider.chatgames.config;

import lombok.Getter;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.nsider.chatgames.ChatGames;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/**
 * Manages all configuration files and messages for the ChatGames plugin.
 * This class is responsible for initializing and reloading configuration files,
 * as well as providing access to various configuration data used throughout the plugin.
 */
public class ConfigManager {

    private static ChatGames plugin;

    @Getter private static Messages messages;
    @Getter private static FileConfiguration config;
    @Getter private static MessagesConfig messagesConfig;
    @Getter private static Words words;
    @Getter private static Rewards rewards;
    @Getter private static Games games;

    private ConfigManager() {}

    /**
     * Loads every configuration file, then the messages built from them.
     * Must run before anything reads {@link org.nsider.chatgames.config.settings.ConfigPaths}.
     *
     * @param plugin The instance of the ChatGames plugin to be used for loading configurations.
     */
    public static void initialize(ChatGames plugin) {
        ConfigManager.plugin = plugin;
        plugin.saveDefaultConfig();

        config = plugin.getConfig();
        messagesConfig = new MessagesConfig();
        words = new Words();
        rewards = new Rewards();
        games = new Games();

        // Messages read messages.yml, so they are built last
        messages = new Messages();
    }

    /**
     * Reloads all configuration files and the messages built from them.
     *
     * @return the files that failed to load (they keep their previous values); empty if all loaded
     */
    public static List<ConfigLoadError> reload() {
        List<ConfigLoadError> errors = new ArrayList<>();
        ConfigLoadError configError = checkConfigYml();
        if (configError == null) {
            plugin.reloadConfig();
            // reloadConfig() replaces the FileConfiguration instance
            config = plugin.getConfig();
        } else {
            errors.add(configError);
        }

        // Every file is tried, so one broken file doesn't stop the others reloading
        for (YamlConfig file : new YamlConfig[]{messagesConfig, games, words, rewards}) {
            if (!file.reload()) errors.add(file.getLastError());
        }

        messages = new Messages();
        return errors;
    }

    /**
     * Bukkit's reloadConfig() swallows a broken config.yml and carries on with every setting at its
     * default, so it is parsed here first and only reloaded if it is valid.
     *
     * @return why config.yml can't be loaded, or null if it can
     */
    private static ConfigLoadError checkConfigYml() {
        File file = new File(plugin.getDataFolder(), "config.yml");
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            new YamlConfiguration().load(reader);
            return null;
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load configuration file config.yml! " + e.getMessage());
            return ConfigLoadError.of("config.yml", e);
        }
    }


    //Nested static classes for each configuration file

    /**
     * Configuration file for words used in each word game
     */
    public static class Words extends YamlConfig {
        public Words() {
            super(plugin, "words");
        }
    }

    /**
     * Configuration file for game settings
     */
    public static class Games extends YamlConfig {
        public Games() {
            super(plugin, "games");
        }
    }

    /**
     * Configuration file for rewards
     */
    public static class Rewards extends YamlConfig {
        public Rewards() {
            super(plugin, "rewards");
        }
    }

    /**
     * Configuration file for plugin messages
     */
    public static class MessagesConfig extends YamlConfig {
        public MessagesConfig() {
            super(plugin, "messages");
        }
    }
}
