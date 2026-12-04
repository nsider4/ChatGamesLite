# Installation

## Requirements

- A Spigot, Paper, Purpur (or fork) server from **1.8.8 to 26.x**, or **Folia**.
- **Java 8** or newer, or whatever your server version needs (Java 25 for 26.x).
- Optional: [PlaceholderAPI](https://www.spigotmc.org/resources/6245/) for placeholders.

## Installing

1. Put `ChatGames-Lite-2.0.0.jar` in your `plugins/` folder.
2. Start (or restart) the server. Don't use `/reload` or PlugMan: restart.
3. The files appear in `plugins/ChatGames/`. A game starts by itself after `time_minutes` (25 by
   default) when at least `min_players_online` players are on.
4. Try it right away: `/chatgames unscramble` starts a game now.

Player data (points, toggle, sound) is saved in SQLite, in `chatgames-data.db` in the plugin folder.
It needs no setup. Lite has no MySQL: if `Storage` is anything but `SQLite`, a warning is logged
and SQLite is used.

## Updates

`check-update: true` (the default) checks Spigot for a new version and tells the console and players with `chatgames.reload`.

## Upgrading from 1.2.1

Drop the new jar in and restart. Nothing to change in your config files. On the first start:

- **Your old files are copied** to `plugins/ChatGames/backups/1.2.1-<date>/` first.
- **Every value you changed is carried over** to where it lives now: game settings, messages, words,
  trivia, rewards, prefix, disabled worlds, timing and the start sound. Everything you didn't change
  gets the 2.0.0 default. A changed `rewards.yml` is kept as it was.
- **Your points are carried over.** 1.2.1 saved points by player name; 2.0.0 saves them by player.
  - Players who joined this server before are matched by name and moved to the database, with their
    toggle setting.
  - Names the server doesn't know yet are kept in `pending-points.yml` and applied the first time a
    player with that name joins (capitals don't matter). Each entry is applied once, then removed.
  - The toggle setting of a player who has never joined this server since isn't kept; they start
    with games on.
- **If you used `use-permission-toplay: true`**, `chatgames.play` is now given to every player by
  default (1.2.1 left it to operators), so everyone can play. To keep games for the players you
  chose, take it from the default group (with LuckPerms:
  `lp group default permission set chatgames.play false`) and give it to the groups that should
  play. The console reminds you on the first start.
- The console shows a summary: values carried over, players moved, players waiting, backup path.
  If a file couldn't be read, the console says which one, and the rest is still upgraded. The
  original is always in the backup.

If something goes wrong, you can go back to 1.2.1: stop the server, delete everything in
`plugins/ChatGames` except the `backups` folder, copy the files from `backups/1.2.1-<date>/` back
into `plugins/ChatGames`, and put the 1.2.1 jar back in place of the 2.0.0 one. Points won since
the upgrade are lost. Don't leave any 2.0.0 file behind: a leftover `games.yml` tells the next
2.0.0 start that the folder is already upgraded.
