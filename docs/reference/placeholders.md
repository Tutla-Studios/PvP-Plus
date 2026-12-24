---
title: "Placeholder reference"
summary: "Every %pvpplus_...% placeholder for PlaceholderAPI: statistics, leaderboards, live matches, queues and parties."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

These need PlaceholderAPI. See [Placeholders and LuckPerms](../guide/placeholders.md) for an introduction.

| Placeholder | Shows |
|---|---|
| `%pvpplus_stat_<stat>%`, `%pvpplus_stat_<stat>_<kit>%` | The player's statistics, for all kits or one |
| `%pvpplus_top_<stat>_<rank>_name%`, `%pvpplus_top_<stat>_<rank>_value%` | Rank 1 to 27 of a leaderboard. Add `_<kit>` for one kit, and use `top-month` or `top-week` for the last 30 or 7 days |
| `%pvpplus_rank_<stat>%`, `%pvpplus_rank_<stat>_<kit>%` | The player's own rank |
| `%pvpplus_elo%`, `%pvpplus_elo_<kit>%` | The player's [Elo](../guide/ranked.md), as the average of their kits or for one |
| `%pvpplus_league%`, `%pvpplus_league_<kit>%` | The league for that Elo, such as `Iron II` |
| `%pvpplus_tier_<kit>%` | The player's [tier](../guide/tiers.md) |
| `%pvpplus_fight_<value>%` | The match the player is in or spectating |
| `%pvpplus_arena_<value>_<arena>%` | The match in an arena |
| `%pvpplus_queue_kit%` | The kit the player is queued for |
| `%pvpplus_queue_size%`, `%pvpplus_queue_size_<kit>%` | Players waiting in all queues or one, without ranked |
| `%pvpplus_queue_ranked-size%`, `%pvpplus_queue_ranked-size_<kit>%` | Players waiting in the ranked queue |
| `%pvpplus_party_size%`, `%pvpplus_party_leader%` | The player's party |
| `%pvpplus_fights%`, `%pvpplus_fighters%` | Running matches, and players in them |

## Stats

- **`stat`** takes `fights`, `wins`, `losses`, `winrate`, `streak`, `best-streak`, `party-wins`, `party-losses`, `rounds-won`, `kills`, `deaths`, `kdr`, `dealt`, `taken`, `hits`, `combo` (the longest one), `totems` and `playtime`.
- **`top` and `rank`** take the leaderboard stats: `wins`, `winrate`, `streak`, `best-streak`, `kills`, `kdr`, `damage`, `playtime`, `losses`, `fights`, `rounds-won`, `deaths`, `hits`, `combo`, `totems`, `elo` and `tier`.
- The kit `custom` stands for all kits made by players.

## Match values

For `%pvpplus_fight_<value>%` and `%pvpplus_arena_<value>_<arena>%`:

| Values | Shows |
|---|---|
| `active`, `state`, `type`, `kit`, `arena`, `time`, `spectators` | Whether there is a match (`yes` or `no`), and its details |
| `players`, `player-count`, `alive`, `alive-count` | Who is playing, and who is still in this round |
| `teams`, `scores`, `leader` | Such as `Steve vs Alex` and `Steve 2 - 1 Alex` |
| `round`, `rounds` | The current round, and the round wins needed |
| `team-1-name`, `team-1-players`, `team-1-alive`, `team-1-score` | One side, also `team-2` and up. In a free for all every player is a side |
| `score`, `opponent`, `opponent-score`, `kills` | The player's own match, only with `fight`. Opponents need exactly two sides |
| `deaths`, `hits`, `combo` (the current one), `best-combo`, `dealt`, `taken`, `totems` | The same, but only counted if `stats` was on when the match started |

## Good to know

- `-` means there is nothing to show, for example without a match or while `stats` is off. Counts show `0` instead. These texts are under `messages.placeholders` in `config.yml`.
- Statistics load in the background, so the first request may show `-`. Plugins that ask from another thread get values that are about a second old.
- Players who leave a match disappear from the names and counts, but their side stays in `teams` and `scores`.
- A placeholder that stays visible as typed has a typo, or names a kit or arena that doesn't exist.
