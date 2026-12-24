---
title: "CTML reference"
summary: "The element ids, variables and callbacks PvP+ gives to your own .ctml screens and holograms."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

What PvP+ needs and provides in [your own designs](../guide/ctml-screens.md).

## Screens

| Setting | Element ids needed | Variables | Callbacks |
|---|---|---|---|
| `ctml_queue_file` | `kits` | `title`, `show-tabs`, `show-normal`, `show-ranked` | `tab-normal`, `tab-ranked`, `close` |
| `ctml_kit_select_file` | `kits` | | `close` |
| `ctml_arena_select_file` | `arenas` | | `close` |
| `ctml_duel_file` | | `duel.kit`, `duel.icon`, `duel.rounds`, `duel.arena`, `duel.opponent` | `change-kit`, `change-arena`, `rounds-up`, `rounds-down`, `start`, `close` |
| `ctml_hologram_file`, `ctml_ranked_hologram_file` | `kits` | `selected.name`, `selected.icon`, `selected.rating`, `join-label` | `join` |
| `ctml_custom_queue_file` | `proposals` | `propose-label` | `propose`, `refresh`, `close` |
| `ctml_my_kits_file` | `kits` | `count`, `max` | `new`, `copy-kit`, `layouts`, `close` |
| `ctml_kit_settings_file` | | `kit.name`, `kit.icon`, `kit.rounds` | `rounds-up`, `rounds-down`, `change-icon`, `contents`, `view`, `back`, `close` |
| `ctml_stats_file` | `kits` | `target`, `stats.*` | `recent`, `leaderboard`, `close` |
| `ctml_stats_kit_file` | `fights` | `target`, `kit`, `stats.*` | `back`, `close` |
| `ctml_leaderboard_file` | `places` | `stat`, `kit`, `period`, `status`, `show-status`, `own-rank`, `own-value` | `stat-next`, `stat-previous`, `kit-next`, `kit-previous`, `period`, `my-stats`, `close` |
| `ctml_leaderboard_hologram_file` | `places` | `stat`, `kit`, `period`, `status`, `show-status`, `own-rank`, `own-value` | `open` |
| `ctml_stats_hologram_file` | | `target`, `stats.*` | `open` |

## Statistics

`stats.*` is `fights`, `wins`, `losses`, `winrate`, `streak`, `best-streak`, `party-wins`, `party-losses`, `rounds-won`, `kills`, `deaths`, `kdr`, `dealt`, `taken`, `hits`, `combo`, `totems` and `playtime`, for example `${stats.wins}`.

Outside of rows there are also `stats.elo`, `stats.league` and `stats.tier`. Put `show-elo` and `show-tier` in the class of an element to hide it while ranked or tiers are off.

`show-tabs`, `show-normal` and `show-ranked` in the queue screen work the same way: they hide an element unless there are tabs, or unless that queue is open.

## Rows

PvP+ fills the `kits`, `arenas`, `proposals`, `fights` or `places` element with one row each. To change the rows of `my-queue.ctml`, add `my-queue.row.ctml` next to it. Rows can use:

- **Kits:** `kit.name`, `kit.icon`, `kit.rounds`, `kit.waiting`, `kit.rating` (Elo and league, empty if the queue is not ranked), `kit.owner`, `kit.show-view` (hides the view button on the custom queue row), and in the hologram `kit.show-selected`, a class that hides the element unless the kit is selected
- **Arenas:** `arena.name`, `arena.icon`, `arena.status`, `arena.spawns1`, `arena.spawns2`
- **Proposals:** `proposal.player`, `proposal.kit`, `proposal.icon`, `proposal.rounds`, `proposal.show-join` (hides the join button on your own row)
- **Kits in the statistics screen:** `kit.name`, `kit.icon` and everything in `stats.*`, for example `kit.wins`, `kit.winrate` and `kit.kdr`
- **Fights:** `fight.kit`, `fight.icon`, `fight.result`, `fight.score`, `fight.opponents`, `fight.age`, `fight.show-won`, `fight.show-lost`
- **Places:** `place.rank`, `place.name`, `place.value`, `place.show` (put it in the row's class, it hides unused rows), `place.show-own`
- **Callbacks in rows:** `${kit.select}`, `${kit.view}`, `${arena.select}`, `${proposal.join}`, `${proposal.view}`, `${place.select}` in the leaderboard screen, and in My kits `${kit.copy}` and `${kit.delete}`

## Text

Write variables as `${kit.name}`. Everything under `messages.ctml` in `config.yml` is available too, as `${text.rounds}` and so on.
