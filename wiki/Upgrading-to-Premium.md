# Upgrading to Premium

[ChatGames-Premium](https://www.spigotmc.org/resources/107781/) is the full version of the plugin.
Moving from Lite needs no manual work.

## What Premium adds

- more games, and races
- global games, where the whole server works toward one goal
- game events, daily and weekly challenges, and streaks
- menus, and a Discord integration
- MySQL storage
- several winners per game, and points and weights per game
- more hints, and translations
- a developer API

## How to upgrade

1. Stop the server.
2. Put the ChatGames-Premium jar (version 2.0.7 or newer) in `plugins/`.
3. **Remove the ChatGames-Lite jar.** Don't run both: they use the same command and placeholders.
   If Premium is installed, Lite turns itself off and logs a message.
4. Start the server.

## What happens on the first start

Premium finds `plugins/ChatGames/` and imports it into its own `plugins/ChatGames-Premium/` folder:

- **Your settings, messages, words, trivia and rewards** are carried over, key by key. Anything
  Lite doesn't have comes from Premium's defaults.
- **Premium-only games and races start switched on**, with Premium's default settings. Turn off the
  ones you don't want in `games.yml` and `races.yml`.
- **Your points and toggle settings** come along (`chatgames-data.db`), and so do points still
  waiting in `pending-points.yml`.
- If your Lite folder was still from 1.2.1, it is upgraded first, the same way as in Lite.
- The `plugins/ChatGames/` folder is left as it was, so you can go back. Delete it when you're sure.

Premium never overwrites an existing `plugins/ChatGames-Premium/` folder: the import runs once, only
when that folder doesn't exist.
