package org.nsider.chatgames;

import org.bukkit.plugin.java.JavaPlugin;

public class ChatGames extends JavaPlugin {

    @Override
    public void onEnable() {
        if (getServer().getPluginManager().getPlugin("ChatGames-Premium") != null) {
            getLogger().severe("ChatGames-Premium is installed; Lite turns itself off. Remove the Lite jar.");
            setEnabled(false);
            return;
        }
    }
}
