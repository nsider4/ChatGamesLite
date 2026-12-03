package org.nsider.chatgames;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.bukkit.plugin.PluginDescriptionFile;

import java.io.File;

public class ChatGames extends JavaPlugin {

    private boolean placeHolderAPIEnabled = false;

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
    }

    public boolean isPlaceHolderAPIEnabled() {
        return placeHolderAPIEnabled;
    }
}
