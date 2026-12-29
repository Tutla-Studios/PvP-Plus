---
title: "PvP+"
summary: "A PvP plugin for Paper servers: duels, parties, arenas, kits, queues, statistics, holograms and spectating."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

PvP+ is a PvP plugin for Paper. Players duel each other, queue for a kit or fight as a party, in arenas that repair themselves after every fight. It works out of the box, and everything beyond that is optional.

[![Watch the PvP+ video on YouTube](https://i.ytimg.com/vi/R4OQ6nVXjHk/maxresdefault.jpg)](https://www.youtube.com/watch?v=R4OQ6nVXjHk)

*Click the picture to watch the video on YouTube.*

New here? [Getting started](getting-started.md) takes you from the download to your first duel.

## What it does

| Feature | |
| --- | --- |
| [Arenas](guide/arenas.md) | Set up by walking to positions, restored block by block after every fight |
| [Kits](guide/kits.md) | Saved from your inventory, with all item data |
| [Duels, queue and spectating](guide/fights.md) | 1v1 challenges and automatic matchmaking, with rounds and a live scoreboard |
| [Parties](guide/parties.md) | Party chat, party against party, split teams and free for all |
| [Ranked](guide/ranked.md) | A queue with Elo, matchmaking by skill and leagues you can change |
| [Tier tests](guide/tiers.md) | Testers fight players and give them a tier |
| [Custom kits](guide/custom-kits.md) | Players build their own kits without creative mode |
| [Statistics](guide/statistics.md) | `/stats` and `/leaderboard`, stored on your own server |
| [Holograms](guide/holograms.md) | Queue, leaderboard and personal statistics in the world |
| [Placeholders](guide/placeholders.md) | PvP+ data in other plugins, and LuckPerms ranks in PvP+ messages |
| [CTML screens](guide/ctml-screens.md) | Menus as floating windows, with your own designs |

## How a fight goes

![The duel menu, with the kit, rounds and arena](https://cdn.modrinth.com/data/jzrecYLz/images/b95d9de7eb29362cbf59eb925df4ea2f0922f4e3.png)

1. A player sends a duel with a kit, a number of rounds and an arena, or two players join the same [queue](guide/fights.md).
2. Both sides are teleported into the arena with the kit, and a 3 second countdown runs.
3. The last side standing wins the round. The arena is restored and the next round starts.
4. The first side to win the chosen number of rounds wins the fight.

Players get their own items, XP, effects and game mode back afterwards, even if the server stops in the middle of a fight.

## Optional features

![The queue hologram, with a list of kits and a button to join or leave](https://cdn.modrinth.com/data/jzrecYLz/images/666740b1b8fb4ca0afe7aaedcc6f86f8bb4be19a.png)

| To get | Do this |
| --- | --- |
| [Statistics and leaderboards](guide/statistics.md) | `/pvpsettings stats true` |
| [Ranked queue](guide/ranked.md) | `/pvpsettings ranked true` |
| [Tier tests](guide/tiers.md) | `/pvpsettings tiers true` |
| [Custom kits](guide/custom-kits.md) | `/pvpsettings custom kits true` |
| [Floating menus](guide/ctml-screens.md) and [holograms](guide/holograms.md) | Install CraftyTML and Tums |
| [Placeholders and LuckPerms ranks](guide/placeholders.md) | Install PlaceholderAPI |

## Requirements

| | |
| --- | --- |
| Server | Paper 1.21.11 |
| Java | 21 or newer |
| [CraftyTML](https://wiki.tutla.net/ctml) and [Tums](https://wiki.tutla.net/tums) | Optional, the builds for Minecraft 1.21.11: for CTML screens and holograms |
| PlaceholderAPI | Optional: for placeholders |

## Planned

- Custom site to show rankings

## Help and links

- Questions: [Discord](https://discord.tutla.net)
- Bugs and ideas: [GitHub issues](https://github.com/Tutla-Studios/PvP-Plus/issues)
- Download: [Modrinth](https://modrinth.com/plugin/pvp-plus-plugin)

PvP+ is MIT licensed: free to use, modify and distribute.
