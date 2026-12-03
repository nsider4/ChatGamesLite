# Games

Lite has 10 games. Every `time_minutes` (25 by default) a random enabled game starts, never the same
game twice in a row, and only when at least `min_players_online` players are online. Only one game
runs at a time. A round has one winner: the first right answer.

| Game | What players do |
|---|---|
| `unscramble` | Put the letters of a word back in order |
| `unreverse` | Write a word that is shown backwards |
| `reaction` | Write the word shown, as fast as possible |
| `fillout` | Complete a word that has letters hidden |
| `random` | Write a random string of letters, numbers or symbols |
| `math` | Solve a sum |
| `variable` | Work out what one symbol is worth from the sums shown |
| `trivia` | Answer a question |
| `clickable` | Click the text in chat |
| `hoverable` | Hover the text to see the word, then type it |

Players can answer without a command: they just type the answer in chat. A player who wins gets
1 point and the rewards of the game (see [Rewards](Rewards)).

## games.yml

Each game has a section named after it. After editing, run `/chatgames reload`. A round that is
already running finishes normally.

Keys every game has:

| Key | What it does |
|---|---|
| `enable` | `true` to include the game in the rotation. A switched-off game can still be started by command |
| `timeToGuess_seconds` | How long players have, in seconds (20 by default) |
| `case-sensitive` | `true`: capitals must match. A player who is right except for capitals gets the `wrong_case` message and doesn't win, so others can't copy the answer. Not in `clickable` |
| `hints.enable` | `true` to show one hint during the round (`unscramble`, `unreverse`, `fillout`, `math`, `trivia`) |
| `hints.after-percent` | The hint appears when this much of the time has passed (50 means halfway). The text is `hint_message` in messages.yml |
| `countdown.enable` | `true` to show the time left on the action bar |
| `countdown.last-seconds` | Only during the last N seconds. 0 shows it for the whole round. The text is `countdown_actionbar` in messages.yml |
| `titleMessage`, `subtitleMessage` | The title shown when the game starts. Leave both empty for no title |

Answers ignore accents (`Pokemon` wins for `Pokémon`), spaces around the answer, and one trailing
full stop.

Keys for single games:

| Game | Key | What it does |
|---|---|---|
| `fillout` | `difficulty` | Percentage of letters hidden, 1 to 100 (30 by default) |
| `random` | `lengthRange` | Length of the string as `<lower>-<higher>`, e.g. `6-8`. Use one number twice for a fixed length |
| `random` | `character_type` | `ALPHA`, `ALPHANUMERIC`, `NUMERIC`, `SYMBOLIC`, `LOWERCASE_ALPHA`, `UPPERCASE_ALPHA`, `HEXADECIMAL` or `CUSTOM` |
| `random` | `custom_characters` | The characters to use when `character_type` is `CUSTOM` |
| `math` | `difficulty` | Size of the numbers: 1 (1-9), 2 (1-99), 3 (1-999), 4 (1-9999), 5 (1-99999) |
| `math` | `operators` | Any of `+`, `-`, `x`, `/`. Keep at least one. Divisions come out whole |
| `variable` | `result-min`, `result-max` | The range of the number players work out |
| `variable` | `toGet` | The symbol players must find |
| `variable` | `data` | The symbols, each as `symbol;value` |

Words and trivia go in `words.yml`: each of `unscramble`, `unreverse`, `reaction`, `fillout` and
`hoverable` has a `Words` list, and `trivia` has numbered questions:

```yaml
trivia:
  data:
    1:
      question: 'What year did Minecraft release?'
      answers:
        - '2011'
        - '2009'
```

Every answer in the list wins. Every message of a game (start, winner, time expired) is in
`messages.yml` under the game's name. `%selection%` is the word, text, sum or question,
`%correct_answer%` the answer, `%timeToGuess%` the seconds, `%winner_1%` the winner's name,
`%winner_displayname_1%` their display name and `%time_1%` their time in seconds. Use `<center>` at
the start of a line to centre it.

## config.yml

| Key | What it does |
|---|---|
| `time_minutes` | Minutes between games. `-1` turns the rotation off (games can still be started by command) |
| `min_players_online` | Players needed online for a game to start |
| `disabled-worlds` | Worlds where players don't get games or results |
| `allow_starting_from_disabled` | `false` stops players starting games from a disabled world, unless they have `chatgames.start.*` |
| `use-permission-toplay` | `true` makes `chatgames.play` necessary to take part |
| `prefix` | The text shown as `%prefix%` in messages |
| `GameSounds` | `volume`, `pitch` and four sounds: `win`, `game-start`, `time-expired`, `wrong-case`. Leave a sound empty to turn it off. Resource pack sounds work as `namespace:sound` |
