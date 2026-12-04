# ChatGames Lite 2.0.0

A full recode. ChatGames Lite now runs on the same engine as ChatGames-Premium: faster, and one jar runs on Spigot, Paper, Purpur and their forks from 1.8.8 to 26.x, and on Folia.

Nothing to change in your config files: your 1.2.1 folder is upgraded on first start.

## Upgrading from 1.2.1

Drop the new jar in and restart. On the first start:
- **Your configs are upgraded.** The old files are copied to `plugins/ChatGames/backups/1.2.1-<date>/` first. Every value you changed is carried over to where it lives now: game settings move to `games.yml`, trivia moves to `words.yml`, the start sound becomes `GameSounds.game-start`. Everything you didn't change gets the 2.0.0 default. An edited `rewards.yml` is kept.
- **Your points are upgraded.** Points were saved by player name; now they are saved by player, in `chatgames-data.db`. Players the server knows are moved now, with their toggle setting. Names it doesn't know yet wait in `pending-points.yml` and are applied the first time that name joins. Bedrock players joining through Geyser/Floodgate are matched too, with or without their name prefix. The toggle setting of a player who hasn't joined since isn't kept.
- **If you used `use-permission-toplay: true`:** `chatgames.play` is now given to every player by default (1.2.1 left it to operators), so everyone can play. To keep games for the players you chose, take it from the default group (with LuckPerms: `lp group default permission set chatgames.play false`) and give it to the groups that should play. The console reminds you on the first start.

## New

- **Recode on Premium's engine:** the same structure, scheduler and config handling as ChatGames-Premium. Nothing writes files or the database on the main thread or the chat thread, and the points file is no longer rewritten on every win.
- **Folia support**, in the same jar.
- **New games:** **Clickable** (click the text in chat) and **Hoverable** (hover the text to see the word, then type it).
- **Smarter rounds:**
  - **A hint:** one hint appears during the round, at the time you set with `hints.after-percent`, in Unscramble, Unreverse, Fill Out, Math and Trivia.
  - **Wrong capitals:** in a case-sensitive game, a player who is right except for the capitals gets a message and doesn't win.
  - **Accents don't matter:** `Pokemon` wins for `Pokémon`.
  - **Countdown:** the time left on the action bar, for the last seconds of a round (1.8 to 26.x).
  - **Fill Out difficulty:** `difficulty` is the percentage of letters hidden.
  - **Four sounds:** `GameSounds` has win, game start, time expired and wrong case, each one optional. Sounds from a resource pack work.
- **Reload tells you what broke:** when `/chatgames reload` fails, the reply names each broken file with its line and column, and that file keeps its previous values.
- **Premium made easy:** your files use the same keys as Premium, so ChatGames-Premium imports your settings, words, rewards and points on its first start.

## Fixed

- The points file was rewritten on every win, from the chat thread. Points are now saved in SQLite, off the main thread.
- Points were saved by name, so a name change lost them. They are saved by player now.
- Math never used the last operator in your list, and Variable never used the last symbol. Math difficulty ranges didn't include their top number.
- Fill Out read the Reaction word list instead of its own, and crashed when that list was empty. It also hid repeated letters inconsistently.
- Reloading piled up Fill Out and Variable entries, and didn't reload some messages.
- A `[broadcast]` reward checked the winner's world instead of each receiver's.
- The sound setting was overwritten in config.yml on 1.8, and the config was saved on every start.
- The message shown to the console when it started a game had a hard-coded prefix.
- Starting a game by command while one was running left the old round's state behind. You now get a message to stop it first.
- Two players answering at the same moment can no longer both win.

## Requirements

- Java 8 or newer, or whatever your server version needs (Java 25 for 26.x).
- Optional: PlaceholderAPI.
