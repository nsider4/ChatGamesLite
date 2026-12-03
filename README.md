# ChatGames Lite

Games in your server's chat: unscramble a word, solve a sum, answer a trivia question, click or hover
a text. Winners get points, rewards and a place on the top 10.

One jar runs on Spigot, Paper, Purpur and their forks from **1.8.8 to 26.x**, and on **Folia**.

- **[Wiki](https://github.com/nsider4/ChatGamesLite/wiki)**: installation, commands, games, rewards, placeholders.
- [Release notes](RELEASE_NOTES.md)

## Building

```
mvn clean package
```

The plugin jar is `target/ChatGames-Lite-<version>.jar`. The `wiki/` folder is the source of the GitHub wiki.

## License

Source-available: you can copy, build and modify it for your own servers, but you can't share it
without my written approval or a paid agreement. See [LICENSE](LICENSE).

## Want more? ChatGames-Premium

[ChatGames-Premium](https://www.spigotmc.org/resources/107781/) is the full version. On top of what
Lite does, it adds:

- more games, and races (hunt, mine, place, fish and more)
- global games, where the whole server works toward one goal
- game events, daily and weekly challenges, and streaks
- menus, and a Discord integration
- MySQL storage
- several winners per game, and points and weights per game
- more hints, and translations
- a developer API

Upgrading is automatic: Premium imports your Lite settings, words, rewards and points on its first
start. See [Upgrading to Premium](https://github.com/nsider4/ChatGamesLite/wiki/Upgrading-to-Premium).
