// Port of cgtest's bot round: a player wins a reaction ("write out") game.
// On versions the bot library can't join yet (26.3), this is skipped automatically.
test(exclusive: true, "a player wins a reaction game") {
    def bot = kit.bot("Player").join()
    kit.command("chatgames reaction")
    def line = bot.awaitReceived("chat", "write out.*`", 200)
    def word = (line.text =~ /`([^`]*)`/)[0][1]
    kit.waitTicks(20) // answer like a person, after the anti-macro limit
    bot.chat(word)
    bot.awaitReceived("chat", "fastest to write out", 200)
}
