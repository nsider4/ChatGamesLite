# ChatGames Lite

ChatGames Lite runs games in your server's chat: unscramble a word, solve a sum, answer a trivia
question, click or hover a text. Winners get points, rewards and a place on the top 10.

One jar runs on Spigot, Paper, Purpur and their forks from **1.8.8 to 26.x**, and on **Folia**.

## Start here

1. [Installation](Installation): requirements, first start, upgrading from 1.2.1.
2. [Commands and Permissions](Commands-and-Permissions): everything players and admins can type.
3. [Games](Games): the 10 games, and how to tune each one.
4. [Rewards](Rewards): what winners get.

## What's in it

| Feature | What it does | Page |
|---|---|---|
| **10 games** | Unscramble, Unreverse, Reaction, Fill Out, Random, Math, Variable, Trivia, Clickable, Hoverable | [Games](Games) |
| **Rotation** | Starts a random game every few minutes, never the same one twice in a row | [Games](Games) |
| **Smarter rounds** | One hint, a wrong-capitals message, accents ignored, action-bar countdown | [Games](Games) |
| **Rewards** | Commands, messages and broadcasts, with chances and permission checks | [Rewards](Rewards) |
| **Top 10 and points** | `/chatgames top`, `/chatgames points`, saved in SQLite | [Commands and Permissions](Commands-and-Permissions) |
| **Placeholders** | Points, leaderboard, current game for PlaceholderAPI | [Placeholders](Placeholders) |

## The files

Everything lives in `plugins/ChatGames/`. After editing a file, run `/chatgames reload`.

| File | What's in it |
|---|---|
| `config.yml` | Rotation timing, player counts, disabled worlds, prefix, sounds |
| `games.yml` | Each game's settings: on/off, time, case, hints, countdown, title |
| `words.yml` | The words and trivia questions the games use |
| `rewards.yml` | The rewards for every game |
| `messages.yml` | Every message players see |
| `chatgames-data.db` | Points and settings of each player (SQLite) |

## Want more?

[ChatGames-Premium](https://www.spigotmc.org/resources/107781/) adds more games, races, global
games, events, challenges, menus, Discord and MySQL. Your Lite settings and points carry over:
see [Upgrading to Premium](Upgrading-to-Premium).
