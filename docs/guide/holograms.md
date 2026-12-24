---
title: "Holograms"
summary: "Place queue, leaderboard and personal statistics holograms with /pvpholograms."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Holograms need [CraftyTML](https://modrinth.com/mod/ctml) and [Tums](https://modrinth.com/mod/tums) on the server. Players install nothing.

```text
/pvpholograms create queue [name]
/pvpholograms create ranked [name]
/pvpholograms create leaderboard [name] [stat] [kit]
/pvpholograms create stats [name]
/pvpholograms edit <name> <stat|kit|period|places> <value>
/pvpholograms move <name>        Move it in front of you
/pvpholograms remove <name>
/pvpholograms list
```

For example, `/pvpholograms create leaderboard kills` shows who has the most kills. Without a name, one like `leaderboard-1` is used.

| Template | Shows |
| --- | --- |
| `queue` | The kits to queue for. Scroll with the hotbar, click a kit, and press the button to join or leave |
| `ranked` | The same for the [ranked queue](ranked.md), with your Elo |
| `leaderboard` | The best players, with a button that opens the full leaderboard |
| `stats` | Everyone's own statistics, with a button that opens the full window |

## Editing leaderboards

Every leaderboard hologram has its own stat, kit, period and number of places:

```text
/pvpholograms edit leaderboard-1 stat elo
/pvpholograms edit leaderboard-1 kit sword          Or all, or custom
/pvpholograms edit leaderboard-1 period week        all, month or week
/pvpholograms edit leaderboard-1 places 5           1 to 27, or default
```

Holograms are hidden while their feature is off: `stats` and most leaderboards need [statistics](statistics.md), `ranked` and the `elo` leaderboard need [ranked](ranked.md), and the `tier` leaderboard needs [tiers](tiers.md).

Holograms are saved in `holograms.yml`, and work whether or not `ctml_screens` is on. To change how they look, see [CTML screens](ctml-screens.md).
