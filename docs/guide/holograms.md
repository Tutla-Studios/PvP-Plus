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
/pvpholograms create leaderboard [name] [stat] [kit]
/pvpholograms create stats [name]
/pvpholograms move <name>        Move it in front of you
/pvpholograms remove <name>
/pvpholograms list
```

For example, `/pvpholograms create leaderboard kills` shows who has the most kills. Without a name, one like `leaderboard-1` is used.

| Template | Shows |
| --- | --- |
| `queue` | The kits to queue for. Scroll with the hotbar, click a kit, and press the button to join or leave |
| `leaderboard` | The best players, with a button that opens the full leaderboard |
| `stats` | Everyone's own statistics, with a button that opens the full window |

`leaderboard` and `stats` are only shown while [statistics](statistics.md) are on.

Holograms are saved in `holograms.yml`, and work whether or not `ctml_screens` is on. To change how they look, see [CTML screens](ctml-screens.md).
