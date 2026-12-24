---
title: "Statistics and leaderboards"
summary: "Record fights on your own server and show them with /stats, /leaderboard, holograms and placeholders."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Statistics are off by default. Only fights that start after you turn them on count:

```text
/pvpsettings stats true
```

```text
/stats [player] [kit]           Statistics of you or someone else, also if they are offline
/leaderboard [stat] [kit]       The ten best players and your own rank
```

Both open a window. In `/stats`, click a kit for its details and recent fights. In `/leaderboard`, use the buttons to change the stat, kit and period (all time, 30 days or 7 days).

- **Stats:** `wins`, `winrate`, `streak`, `best-streak`, `kills`, `kdr`, `damage` and `playtime`.
- **Kits:** any server kit, or `custom` for all kits made by players.

They can also be shown in [holograms](holograms.md) and [other plugins](placeholders.md).

## What counts

- Everything is stored in `plugins/pvp-plus/stats.db` on your server and sent nowhere. Turning `stats` off keeps the file.
- Wins, losses, win rate and streaks count 1v1 duels and queue fights. Party fights are listed separately, but their kills, damage and time count in the totals.
- `winrate` and `kdr` boards need at least 10 fights in the chosen period.
- Leaving a fight before it is decided is a loss. Fights cut off by a server stop aren't recorded.
- A kill needs a killer known to the game, so deaths by falling or by respawn anchors and beds only count as deaths.
- Boards refresh at most every 30 seconds. If a kit is deleted or recreated, its statistics stay under its name.
