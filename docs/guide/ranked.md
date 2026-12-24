---
title: "Ranked and leagues"
summary: "A second queue with Elo for every kit, matchmaking by skill, and leagues you can change."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Ranked is off by default:

```text
/pvpsettings ranked true
```

Players join with `/ranked`, the Ranked tab in `/queue` or a [hologram](holograms.md). `/pvpsettings ranked_tab false` hides the tab. Ranked uses the same server kits as the normal queue, and works while [statistics](statistics.md) are off.

## Elo

- Everyone starts with 1000 Elo, separately for each kit. The Elo shown without a kit is the average of the kits a player has played ranked.
- The winner takes Elo from the loser: 16 between equal players, up to 32 for beating someone much better.
- Leaving a ranked fight is a loss. If the server stops in the middle of one, nothing changes.
- Opponents are at most 100 Elo apart at first, and 50 more for every 10 seconds of waiting.

All of these numbers are [settings](../reference/settings.md).

```text
/ranked set <player> <kit> <elo>
/ranked reset <player> [kit]
/ranked reset all [kit] confirm
```

## Leagues

A player's league follows from their Elo. The built-in ones are Wood, Copper, Iron, Gold, Emerald, Diamond and Netherite. Each goes from III to I, and I is the best.

The levels are spread evenly between the starting Elo and the best player's Elo, for each kit. When the best player climbs, the others need more Elo for the same league. Every level is at least 50 Elo wide (`ranked_league_width`), so the first winner on a new server isn't Netherite right away.

To add, remove, reorder or rename leagues, edit the list in `config.yml` and run `/pvpsettings reload`:

```yaml
leagues:
  - name: "Wood"
    color: "<#a0784b>"
    icon: "oak_planks"
    levels: 3
```

List them from the worst to the best. `levels` can be 1 to 10. Nobody loses Elo when you change the list. `/pvpsettings ranked_leagues false` turns leagues off and keeps Elo.
