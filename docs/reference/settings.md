---
title: "Settings"
summary: "Every PvP+ setting, its default and how config.yml is updated between versions."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Settings can be changed in game and are saved in `config.yml`:

```text
/pvpsettings                          List all settings
/pvpsettings ranked                   List the settings that start with "ranked"
/pvpsettings <setting> <value>        Change one
/pvpsettings reload                   Read config.yml again after editing it by hand
```

The tables below use the names in `config.yml`. In the command, type a space for every `_`. For your own CTML designs, `ctml file` comes first:

```text
/pvpsettings ranked tab false                    ranked_tab
/pvpsettings custom kits max 10                  custom_kits_max
/pvpsettings ctml file queue my-queue.ctml       ctml_queue_file
/pvpsettings ctml file kit select clear          ctml_kit_select_file
```

Names with `_` work too.

| Setting | Default | |
| --- | --- | --- |
| `hub_location` | not set | Where players go after a fight or spectating. `here` uses your position, `clear` removes it. Without one, they go to just above a corner of the arena |
| `restore_inventory` | `true` | Give players [their own items](../guide/fights.md#your-own-items) back after a fight |
| `stats` | `false` | Record fights for [statistics](../guide/statistics.md) |
| `leaderboard_default_stat`, `leaderboard_default_period` | `wins`, `all` | The [leaderboard](../guide/statistics.md#choosing-what-is-shown) that opens first |
| `leaderboard_places` | `10` | Places shown, 1 to 27 |
| `leaderboard_min_fights` | `10` | Fights needed for the `winrate` and `kdr` boards |
| `leaderboard_refresh_seconds` | `30` | How old a board can get, 5 to 600 |
| `ranked` | `false` | The [ranked queue](../guide/ranked.md) with Elo |
| `ranked_tab` | `true` | Normal and Ranked tabs in `/queue` |
| `ranked_start_elo` | `1000` | Elo everyone starts with |
| `ranked_k_factor` | `32` | The most Elo one fight can win or lose |
| `ranked_gap`, `ranked_gap_growth` | `100`, `50` | Biggest Elo difference between opponents, and how much it grows every 10 seconds |
| `ranked_leagues` | `true` | Leagues based on Elo |
| `ranked_league_width` | `50` | Least Elo between two levels |
| `tiers` | `false` | [Tier tests](../guide/tiers.md) |
| `tier_mode` | `tester` | Who decides a tier: `tester`, or `auto` for the score |
| `ctml_screens` | `true` | Show menus as [CTML screens](../guide/ctml-screens.md). Needs CraftyTML |
| `custom_kits` | `false` | Let players make [their own kits](../guide/custom-kits.md) |
| `custom_kits_max` | `5` | Kits per player, 1 to 100 |
| `custom_kits_potion_level` | `2` | Highest level of added potion effects, 1 to 10 |
| `custom_kits_potion_minutes` | `8` | Longest duration of added potion effects, 1 to 60 |

`custom_kits_blocked_items`, `leagues`, `tier_list`, `leaderboard_stats`, `leaderboard_kits`, `leaderboard_periods`, `leaderboard_default_kit` and all [messages](../guide/messages.md) can only be changed in the file.

## CTML files

These use [your own designs](../guide/ctml-screens.md). `clear` goes back to the built-in one.

| Setting | Design of |
| --- | --- |
| `ctml_queue_file` | Queue |
| `ctml_duel_file` | Duel setup |
| `ctml_kit_select_file` | Kit selection |
| `ctml_arena_select_file` | Arena selection |
| `ctml_hologram_file` | Queue hologram |
| `ctml_ranked_hologram_file` | Ranked queue hologram |
| `ctml_custom_queue_file` | Custom queue |
| `ctml_my_kits_file` | A player's kits |
| `ctml_kit_settings_file` | Kit settings |
| `ctml_leaderboard_hologram_file` | Leaderboard hologram |
| `ctml_stats_hologram_file` | Statistics hologram |
| `ctml_stats_file` | Statistics |
| `ctml_stats_kit_file` | Statistics of one kit |
| `ctml_leaderboard_file` | Leaderboard |

## Updates

When PvP+ starts, new lines are added to your `config.yml`, unused ones are removed and your values are kept. The old file is copied to `config-backups/` first. Comments you added yourself are lost.

If you work on PvP+ itself, add or delete lines in `src/main/resources/config.yml`. Renaming a line or resetting it to a new default needs a step in `ConfigMigrations`.
