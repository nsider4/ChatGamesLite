# Rewards

`rewards.yml` lists what the winner gets, for each game. Each game has the same shape:

```yaml
unscramble:
  rewards:
    1:
      reward_1:
        minimum-players: 2
        chance: 50
        data:
          - '10.0%~ [consolecmd] give %player% diamond_block 3 has:test.permission'
          - '[consolecmd] give %player% iron_block 5'
      reward_2:
        data:
          - '[consolecmd] give %player% iron_block 2'
```

The `1` is the winner's place. Lite has one winner per round, so only place 1 is used.

## How rewards are picked

When a player wins, ChatGames goes through the game's rewards (`reward_1`, `reward_2`...) and runs
the `data` lines of the ones that are chosen.

- `minimum-players`: the reward is skipped when fewer players than that are online.
- A reward **without** `chance` is always given.
- Rewards **with** `chance` compete: one of them is drawn, and `chance` is its percentage. If the
  chances add up to less than 100, sometimes none of them is given. Above 100, they are scaled down
  to fit.

## Actions

A line starts with an action. `%player%` is the winner's name.

| Action | What it does |
|---|---|
| `[consolecmd] <command>` | Runs the command from the console |
| `[playercmd] <command>` | Runs the command as the winner |
| `[player_as_op] <command>` | Runs the command as the winner, with operator rights for that command |
| `[playermsg] <text>` | Sends a message to the winner |
| `[broadcast] <text>` | Sends a message to every player who is in an enabled world |

## Chances and permissions on a line

- Put `<chance>%~ ` first to give the line its own chance: `'10.0%~ [consolecmd] give %player% diamond_block 3'`.
  Lines without it always run. Of the lines that have a chance, one is drawn.
- Put `has:<permission>` at the end to run the line only for winners who have that permission:
  `'[consolecmd] give %player% iron_block 5 has:test.permission'`.

A line that starts with an unknown action isn't run, and the console says so.
