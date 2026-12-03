# Placeholders

With [PlaceholderAPI](https://www.spigotmc.org/resources/6245/) installed, these work in any plugin
(scoreboards, holograms, tab lists). `<n>` is a place on the points leaderboard (1, 2, 3...).

| Placeholder | Value |
|---|---|
| `%chatgames_points%` | your points |
| `%chatgames_toggle%` | `true` if you have games on, `false` if off |
| `%chatgames_top_<n>%` | name of the n-th player by points |
| `%chatgames_points_top_<n>%` | points of the n-th player |
| `%chatgames_game_running%` | `true` if a game is running |
| `%chatgames_current_game%` | the game running (`unscramble`, `math`...) |
| `%chatgames_next_game_in%` | seconds until the next game starts |

Leaderboard values come from a copy that is refreshed in the background, so they can be a few
seconds behind. They never slow the server down.

The value shown when there is nothing to show (an empty place, no game running, no game scheduled)
is `no_winner_placeholder` in messages.yml (`---` by default).
