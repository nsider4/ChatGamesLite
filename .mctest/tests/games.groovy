// Every Lite game type, played by a bot with the autoplay solver (bots/play.js, from ChatGamesPremium/scripts/bot.js),
// plus stop, toggle, points/top and tab completion. On versions the bot library can't join yet (26.3), these skip.
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration

// What the solver can't read from chat: the word lists and trivia answers in the server's own words.yml.
// Read from the plugins folder: touching the plugin object makes Groovy load every class its methods name
// (PlaceholderAPI's too, which isn't installed).
Map<String, Object> solverData() {
    def plugins = Bukkit.getUpdateFolderFile().parentFile
    def words = YamlConfiguration.loadConfiguration(new File(plugins, "ChatGames/words.yml"))
    def trivia = [:]
    def data = words.getConfigurationSection("trivia.data")
    data?.getKeys(false)?.each { id -> trivia[data.getString(id + ".question")] = data.getStringList(id + ".answers") }
    [words: [unscramble: words.getStringList("unscramble.Words"), fillout: words.getStringList("fillout.Words")], trivia: trivia]
}

// Starts the game and waits for the broadcast naming the bot as the winner
void win(bot, String name, String type) {
    bot.custom("play", "start", solverData())
    kit.command("chatgames " + type)
    try {
        bot.awaitReceived("chat", name + " (has correctly|was the (fastest|first))", 500)
    } finally {
        def answered = bot.custom("play", "stop").answered
        kit.log(type + ": the bot answered " + answered)
    }
}

["unscramble", "unreverse", "reaction", "fillout", "random", "math", "variable", "trivia", "clickable", "hoverable"].each { type ->
    test(exclusive: true, ("a player wins " + type).toString()) {
        def bot = kit.bot("Solver").join()
        win(bot, "Solver", type)
    }
}

test(exclusive: true, "stop ends the running game with no winner") {
    // the bot stops it, so the replies are in its chat (and in the camera's clip)
    def bot = kit.bot("Watcher").join()
    kit.op(bot.player())
    kit.command("chatgames reaction")
    bot.awaitReceived("chat", "write out", 200)
    bot.command("chatgames stop")
    bot.awaitReceived("chat", "stopped with no winner", 100)
    kit.waitTicks(40)
    def ends = bot.received("chat").findAll { it.text =~ /fastest|correctly|have passed/ }
    assert ends.isEmpty(), "the stopped game still ended with: " + ends
    bot.command("chatgames stop")
    bot.awaitReceived("chat", "No chat game is running", 100)
}

// /chatgames toggle right after a join can find the player's data still loading; it says so and changes nothing
def toggle(bot, String to) {
    for (int i = 0; i < 10; i++) {
        int before = bot.received("chat").size()
        bot.command("chatgames toggle")
        kit.waitUntil(40) { bot.received("chat").drop(before).any { it.text =~ /toggled|still loading/ } }
        if (bot.received("chat").drop(before).any { it.text =~ "toggled " + to }) return
        kit.waitTicks(10)
    }
    assert false, "toggle never said toggled " + to + "; got: " + bot.received("chat")*.text
}

test(exclusive: true, "toggle hides the games from that player") {
    def bot = kit.bot("Quiet").join()
    toggle(bot, "OFF")
    try {
        kit.command("chatgames reaction")
        kit.waitTicks(40)
        def seen = bot.received("chat").findAll { it.text =~ /write out/ }
        assert seen.isEmpty(), "a player who toggled games off still saw: " + seen
    } finally {
        kit.command("chatgames stop")
        toggle(bot, "ON")
    }
}

test(exclusive: true, "points and top show the win") {
    def bot = kit.bot("Scorer").join()
    win(bot, "Scorer", "reaction")
    bot.command("chatgames points")
    bot.awaitReceived("chat", "You have [1-9][0-9]* points", 100)
    bot.command("chatgames top")
    bot.awaitReceived("chat", "Scorer \\| [1-9][0-9]* points", 100)
}

test(exclusive: true, "tab completion lists the game types and commands") {
    def bot = kit.bot("Typist").join()
    kit.op(bot.player())
    def all = bot.tabComplete("/chatgames ")
    def wanted = ["unscramble", "unreverse", "reaction", "fillout", "random", "math", "variable", "trivia", "clickable", "hoverable",
                  "stop", "toggle", "points", "top", "reload"]
    assert all.containsAll(wanted), "missing " + (wanted - all) + " in " + all
}
