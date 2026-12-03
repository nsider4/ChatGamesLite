# Commands and Permissions

The command is `/chatgames`. The alias is `/chatgame`. Game names tab-complete.

## Commands

| Command | What it does | Permission |
|---|---|---|
| `/chatgames` or `/chatgames help` | Lists the commands you can use | `chatgames.help` |
| `/chatgames top` | Shows the top 10 players by points, and your own points | `chatgames.top` |
| `/chatgames points` | Shows your points | `chatgames.points` |
| `/chatgames points <player>` | Shows another player's points | `chatgames.points.others` |
| `/chatgames toggle` | Turns chat games on or off for you | `chatgames.toggle` |
| `/chatgames <game>` | Starts that game now | `chatgames.start.<game>` |
| `/chatgames stop` | Ends the running game with no winner | `chatgames.stop` |
| `/chatgames reload` | Reloads every config file | `chatgames.reload` |

`<game>` is one of `unscramble`, `unreverse`, `reaction`, `fillout`, `random`, `math`, `variable`,
`trivia`, `clickable`, `hoverable`. Only one game runs at a time: starting one while another runs
asks you to `/chatgames stop` first. A game can be started this way even when it is switched off in
`games.yml`.

You can give a game its own value: `/chatgames unscramble creeper`, `/chatgames math 12 x 3`,
`/chatgames random 10` (length), `/chatgames trivia 2` (question number in words.yml). The word
games (`unscramble`, `unreverse`, `reaction`, `fillout`, `hoverable`) take a word.

If a file has a typo, `/chatgames reload` names the file, line and column. That file keeps its
previous values and the rest reloads.

## Permissions

| Permission | Default | What it allows |
|---|---|---|
| `chatgames.help` | everyone | `/chatgames help` |
| `chatgames.top` | everyone | `/chatgames top` |
| `chatgames.points` | everyone | `/chatgames points` |
| `chatgames.points.others` | op | `/chatgames points <player>` |
| `chatgames.toggle` | everyone | `/chatgames toggle` |
| `chatgames.play` | everyone | Playing games. Only checked when `use-permission-toplay` is `true` |
| `chatgames.start.<game>` | op | Starting that game by command |
| `chatgames.start.*` | op | Starting any game, and starting games in disabled worlds |
| `chatgames.stop` | op | `/chatgames stop` |
| `chatgames.reload` | op | `/chatgames reload` |

`use-permission-toplay` is `false` by default: everyone plays, and only players who turned games
off with `/chatgames toggle` don't see them.
