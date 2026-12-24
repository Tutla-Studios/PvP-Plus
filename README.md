# ⚔ PvP+

> **A fully featured PvP plugin for Paper 26.4.1+** - duels, parties, arenas, kits, matchmaking, statistics, and spectating. Built for competitive servers that want a complete out-of-the-box pvp plugin without bloat.

---

<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/R4OQ6nVXjHk" title="YouTube video player" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe>

## ✨ Features at a Glance

| System                   | What it does                                                           |
|--------------------------|------------------------------------------------------------------------|
| 🏟 **Arenas**            | Admin-defined cuboid arenas with full block snapshot & restore         |
| 🔄 **Arena Regeneration** | Regenerates the Arena after every fight                                 |
| 🎒 **Kits**              | NBT-accurate kit capture from inventory, with icons and round defaults |
| 👥 **Parties**           | Full party system with chat, invites, and party-vs-party duels         |
| ⚔ **Duels**              | 1v1 challenges with configurable kit, arena, and round count via GUI   |
| 🎯 **Queue**             | Kit-based matchmaking — join a queue and get matched automatically     |
| 👁 **Spectating**        | Watch live fights from inside the arena bounds                         |
| 📊 **Scoreboards**       | Live round/score sidebar during every fight                            |
| 📋 **Fight Summary**     | Post-fight chat recap with kills, score, and winner                    |
| 🏆 **Statistics**        | Optional `/stats` and `/leaderboard`, stored on your own server          |
| 🪧 **Holograms**         | Queue, leaderboard and personal statistics holograms (needs CraftyTML) |
| 🧰 **Custom Kits**       | Optional: players build their own kits and rearrange server kits       |

---

![e](https://cdn.modrinth.com/data/jzrecYLz/images/b95d9de7eb29362cbf59eb925df4ea2f0922f4e3_350.webp)

## 🏟 Arena System

Admins define arenas by walking to positions in-world with ABSOLUTELY __NO coordinate typing required.__

```
/arena create <name>     Start setup
/arena setpos1           Set corner 1 (stand at position)
/arena setpos2           Set corner 2 (stand at position)
/arena addspawn1         Add a Team 1 spawn point
/arena addspawn2         Add a Team 2 spawn point
/arena save              Capture blocks and save
/arena restore <name>    Manually restore arena blocks
/arena delete <name>     Delete an arena
/arena list              List all arenas and their status
```

Every arena saves a **full block snapshot** on creation. When a fight ends, every block — including block states like door orientation, slab type, and stair facing: is restored exactly as it was. Arenas persist across restarts.

---

## 🎒 Kit System

Kits capture your entire inventory. This means shulker box contents, bundle contents, enchantments, and custom item data are all preserved.

```
/kit create <name>       Create a new empty kit
/kit save <name>         Snapshot your current inventory into the kit
/kit load <name>         Apply a kit to your inventory to preview it
/kit icon <name>         Set the kit's GUI icon to your held item
/kit rounds <name> <n>   Set the default number of rounds for this kit
/kit delete <name>       Delete a kit
/kit list                List all kits
/kit config <name>       (Extensible) Open kit configuration
```

Kits are stored in `plugins/pvp-plus/kits/admin/` and `kits/player/` as `.kit` files.

---

## ⚔ Duel System

Challenge any player to a configurable duel. Duels go through a **GUI configuration screen** where the challenger picks:

- **Kit** — kit browser with icons
- **Rounds** — left/right click to adjust (defaults to kit's setting)
- **Arena** — arena browse

```
/duel <player>           Open duel config GUI targeting that player
/duel accept             Accept a pending duel request
/duel deny               Deny a pending duel request
/duel view               Look at the kit of a pending duel request
/duel toggle             Toggle whether you receive duel requests
```

Requests expire after **30 seconds** automatically.

---

## 👥 Party System

Full party support with leader controls, party chat, and more.

```
/party create            Create a new party (you become leader)
/party invite <player>   Invite a player
/party accept            Accept a party invite
/party deny              Deny a party invite
/party kick <player>     Kick a member (leader only)
/party leave             Leave the party
/party disband           Disband the party (leader only)
/party list              Show all members and their online status
/party chat              Toggle party chat mode for yourself
```

### Party Combat

```
/party duel <leader>     Challenge another party — opens config GUI
/party duel accept       Accept an incoming party duel challenge
/party duel deny         Deny a party duel challenge
/party duel view         Look at the kit of a party duel challenge
/party split             Split party into two random teams — opens config GUI
/party ffa               Every member fights solo — opens config GUI
```

**Split** randomly divides the party into two even teams. **FFA** makes every member their own team - last one standing wins.

---

## 🎯 Queue System

Kit-based matchmaking. Players join a queue for a specific kit and are automatically matched when another player joins the same queue.

```
/queue                   Open the queue GUI
```

The **Queue GUI** shows all available kits with:
- Player count as the item stack size
- Enchanted glow when someone is already waiting
- Live queue size in the item lore

---

## 🎮 Fight System

Every fight — whether a duel, party duel, split, FFA, or queue match — goes through the same engine:

### Flow
1. Both teams are teleported to their spawn points in the arena
2. A **3-second countdown** plays as a title — players are **frozen**
3. On **FIGHT!**, players are unfrozen and combat begins
4. On death, the player enters spectator mode for that round
5. When all members of a team are eliminated, the **round winner** is announced
6. After all rounds, the **fight winner** is announced with a full summary

### Rounds
Fights use a **best-of** system - the first team to win the majority of rounds wins the fight. Round scores are displayed on a **live sidebar scoreboard**.


### Forfeit
```
/leavefight              Forfeit the current fight or leave spectator mode
```

Forfeiting removes you from the fight immediately, notifies all participants, and if you were the last member of your team the other team wins.

---

## 👁 Spectating

```
/spectate <player>       Spectate a player's current fight
/leavefight              Stop spectating
```

Spectators are placed in Spectator mode inside the arena. Movement is **bounded to the arena box** — spectators cannot fly outside the fight area. The live scoreboard is shown to spectators as well.

---

## 🔧 Requirements

| Requirement | Version |
|---|---|
| Server | Paper |
| Minecraft version | 26.4.1 |
| Java | 25+ |
| CraftyTML and Tums | 1.1.0+, optional: for [CTML screens](#ctml-screens) and [holograms](#holograms) |

---

## ⚙ Settings System

Admins can configure the plugin in-game without editing files. All settings are persisted to `config.yml`.

```
/pvpsettings                          List all settings and their current values
/pvpsettings <setting> <value>        Change a setting
/pvpsettings reload                   Reload config.yml after editing it by hand
```

Autocomplete is context-aware per setting type:
- **Location** settings suggest `here` (captures your current position) and `clear` (unsets)
- **Boolean** settings suggest `true` and `false`

### Available Settings

| Setting        | Type     | Description                                           |
|----------------|----------|-------------------------------------------------------|
| `hub_location` | location | Where players are sent after a fight, forfeit, or leaving spectator mode |
| `restore_inventory` | boolean | Give players their own items, armor, XP, effects and game mode back after a fight, forfeit or disconnect (default `true`; set `false` for kit-only servers) |
| `ctml_screens` | boolean | Show menus as CTML screens instead of inventories (default `true`, needs CraftyTML) |
| `stats` | boolean | Record fights for `/stats` and `/leaderboard`, see [Statistics](#statistics-and-leaderboards) (default `false`) |
| `custom_kits` | boolean | Let players make their own kits, see [Custom kits](#custom-kits) (default `false`) |
| `custom_kits_max` | number | Custom kits per player (default `5`) |
| `custom_kits_potion_level`, `custom_kits_potion_minutes` | number | Limits for effects players add to potions (default `2` and `8`) |
| `ctml_queue_file`, `ctml_duel_file`, `ctml_kit_select_file`, `ctml_arena_select_file`, `ctml_hologram_file`, `ctml_custom_queue_file`, `ctml_my_kits_file`, `ctml_kit_settings_file`, `ctml_leaderboard_hologram_file`, `ctml_stats_hologram_file`, `ctml_stats_file`, `ctml_stats_kit_file`, `ctml_leaderboard_file` | file | Your own `.ctml` designs, see [CTML screens](#ctml-screens) |

Backups are written to `plugins/pvp-plus/snapshots/` when a player enters a fight, so a server stop or crash mid-fight doesn't lose their items: they're given back the next time the player joins.

### Permissions

| Node | Default | Grants |
|------|---------|--------|
| `pvpplus.admin` | op | All admin commands below |
| `pvpplus.command.arena` | op | `/arena` |
| `pvpplus.command.kit` | op | `/kit` |
| `pvpplus.command.pvpsettings` | op | `/pvpsettings` |
| `pvpplus.command.pvpholograms` | op | `/pvpholograms` |

`/duel`, `/queue`, `/kits`, `/stats`, `/leaderboard`, `/party`, `/leavefight` and `/spectate` need no permission. The old `permission.node` still works and grants `pvpplus.admin`.

#### Hub Location

```
/pvpsettings hub_location here      Set hub to your current position
/pvpsettings hub_location clear     Unset — players fall back to above the arena corner
```

### CTML screens

With [CraftyTML](https://modrinth.com/mod/ctml) and [Tums](https://modrinth.com/mod/tums) in your `plugins` folder, the queue, duel, kit, arena, statistics and leaderboard menus open as floating windows instead of inventories. Players look to aim, click to press, scroll the hotbar to scroll, and sneak to close. Nothing is needed on the client. Use version 1.1.0 or newer of both, on Minecraft 26.4.1.

```
/pvpsettings ctml_screens false                   Use the inventory menus instead
/pvpsettings ctml_queue_file my-queue.ctml        Use your own design
/pvpsettings ctml_queue_file clear                Back to the built-in design
```

To make your own, copy a file from `plugins/pvp-plus/ctml/examples/` into `plugins/pvp-plus/ctml/` and edit the copy. The examples folder is overwritten on every start. If a file is missing or broken, the console says why and the built-in design is used. `.ctml` files are scripts that run on your server, so only use ones you trust.

| Setting | Element ids needed | Variables | Callbacks |
|---|---|---|---|
| `ctml_queue_file`, `ctml_kit_select_file` | `kits` | | `close` |
| `ctml_arena_select_file` | `arenas` | | `close` |
| `ctml_duel_file` | | `duel.kit`, `duel.icon`, `duel.rounds`, `duel.arena`, `duel.opponent` | `change-kit`, `change-arena`, `rounds-up`, `rounds-down`, `start`, `close` |
| `ctml_hologram_file` | `kits` | `selected.name`, `selected.icon`, `join-label` | `join` |
| `ctml_custom_queue_file` | `proposals` | `propose-label` | `propose`, `refresh`, `close` |
| `ctml_my_kits_file` | `kits` | `count`, `max` | `new`, `copy-kit`, `layouts`, `close` |
| `ctml_kit_settings_file` | | `kit.name`, `kit.icon`, `kit.rounds` | `rounds-up`, `rounds-down`, `change-icon`, `contents`, `view`, `back`, `close` |
| `ctml_stats_file` | `kits` | `target`, `stats.*` | `recent`, `leaderboard`, `close` |
| `ctml_stats_kit_file` | `fights` | `target`, `kit`, `stats.*` | `back`, `close` |
| `ctml_leaderboard_file` | `places` | `stat`, `kit`, `period`, `status`, `show-status`, `own-rank`, `own-value` | `stat-next`, `stat-previous`, `kit-next`, `kit-previous`, `period`, `my-stats`, `close` |
| `ctml_leaderboard_hologram_file` | `places` | `stat`, `kit`, `period`, `status`, `show-status`, `own-rank`, `own-value` | `open` |
| `ctml_stats_hologram_file` | | `target`, `stats.*` | `open` |

`stats.*` is `fights`, `wins`, `losses`, `winrate`, `streak`, `best-streak`, `party-wins`, `party-losses`, `rounds-won`, `kills`, `deaths`, `kdr`, `dealt`, `taken`, `hits`, `combo`, `totems` and `playtime`, for example `${stats.wins}`.

PvP+ fills the `kits`, `arenas`, `proposals`, `fights` or `places` element with one row each. To change the rows of `my-queue.ctml`, add `my-queue.row.ctml` next to it. Rows can use:

- **Kits:** `kit.name`, `kit.icon`, `kit.rounds`, `kit.waiting`, `kit.owner`, `kit.show-view` (hides the view button on the custom queue row), and in the hologram `kit.show-selected`, a class that hides the element unless the kit is selected
- **Arenas:** `arena.name`, `arena.icon`, `arena.status`, `arena.spawns1`, `arena.spawns2`
- **Proposals:** `proposal.player`, `proposal.kit`, `proposal.icon`, `proposal.rounds`, `proposal.show-join` (hides the join button on your own row)
- **Kits in the statistics screen:** `kit.name`, `kit.icon` and everything in `stats.*`, for example `kit.wins`, `kit.winrate` and `kit.kdr`
- **Fights:** `fight.kit`, `fight.icon`, `fight.result`, `fight.score`, `fight.opponents`, `fight.age`, `fight.show-won`, `fight.show-lost`
- **Places:** `place.rank`, `place.name`, `place.value`, `place.show` (put it in the row's class, it hides unused rows), `place.show-own`
- **Callbacks in rows:** `${kit.select}`, `${kit.view}`, `${arena.select}`, `${proposal.join}`, `${proposal.view}`, `${place.select}` in the leaderboard screen, and in My kits `${kit.copy}` and `${kit.delete}`

Write variables as `${kit.name}`. Everything under `messages.ctml` in `config.yml` is available too, as `${text.rounds}` and so on.

### Custom kits

```
/pvpsettings custom_kits true        Let players make kits
/kits                                Open your kits
/kits create <name>                  Make an empty kit
/kits rename <kit> <name>            Rename a kit
/kits layout [kit]                   Move the items of a server kit around
```

Players build kits in an inventory editor, without creative mode: every item in it is a picture, so nothing can be taken out. It has all items sorted into 18 tabs (with ready-enchanted gear from the popular PvP kits in the first one), vanilla enchantments, stronger, longer and custom-mixed potions, fireworks, armor trims, and shulker boxes with their contents.

Players can also change the layout of server kits: they swap slots, but the items and armor stay the same. Each player has their own layouts, saved in `plugins/pvp-plus/kit-layouts/`. A layout is dropped when an admin changes which items are in the kit or where they are.

Custom kits can be used in duels, party fights and the **Custom** queue. There, players propose a kit and wait, and others view it and join the fight. Nobody is matched automatically.

- Items in `custom_kits_blocked_items` in `config.yml` can't be used. The default list has operator items, spawn eggs and containers other than shulker boxes.
- Kits are stored in `plugins/pvp-plus/player-kits/<uuid>/`. Turning custom kits off keeps them.
- In fights with a custom kit, players can't use containers other than shulker boxes, or place blocks outside the arena. Ender chests are closed in every fight, and dropped items are removed after each round.

Every kit can be viewed: right click it in an inventory menu, press **View** in a CTML screen, or use the buttons under a duel request (`/duel view`, `/party duel view`).

### Statistics and leaderboards

```
/pvpsettings stats true            Start recording (off by default)
/stats [player] [kit]              Statistics of you or someone else, also if they're offline
/leaderboard [stat] [kit]          The ten best players and your own rank
```

Both open a window. In `/stats`, click a kit for its details and recent fights. In `/leaderboard`, use the buttons to switch the stat, kit and period (all time, 30 days, 7 days). The kit `custom` stands for all kits made by players. Stats are `wins`, `winrate`, `streak`, `best-streak`, `kills`, `kdr`, `damage` and `playtime`.

- Everything is stored in `plugins/pvp-plus/stats.db` on your server and sent nowhere. Turning `stats` off keeps the file.
- Wins, losses, win rate and streaks count 1v1 duels and queue fights. Party fights are listed separately, but their kills, damage and time count in the totals.
- `winrate` and `kdr` boards need at least 10 fights in the chosen period.
- Leaving a fight before it is decided is a loss. Fights cut off by a server stop aren't recorded.
- A kill needs a killer known to the game, so deaths by falling or by respawn anchors and beds only count as deaths.
- Boards refresh at most every 30 seconds. If a kit is deleted or recreated, its statistics stay under its name.

### Holograms

```
/pvpholograms create queue [name]                        Kits to queue for
/pvpholograms create leaderboard [name] [stat] [kit]     The best players, for example: create leaderboard kills
/pvpholograms create stats [name]                        Shows every player their own statistics
/pvpholograms move <name>                                Move it in front of you
/pvpholograms remove <name>                              Remove it
/pvpholograms list                                       List all holograms
```

Without a name, one like `leaderboard-1` is used. In the queue hologram, players scroll through the kits with the hotbar, click one to select it, and press the button to join its queue or leave the queue they're in. The button on the other two opens the full window. The `leaderboard` and `stats` holograms are only shown while `stats` is on.

Holograms need CraftyTML, are saved in `holograms.yml`, and work whether or not `ctml_screens` is on.

### Messages

Every message players see is in the `messages` section of `config.yml`, written in [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/).

- Commands share general errors such as `not-found`, `usage` and `leader-only`, with the details filled in through placeholders like `<type>` and `<name>`.
- `messages.formats` wraps all errors, successes and infos, so one line restyles all of them.
- Set a chat message to `""` to turn it off, or use a list for several lines.

### Config updates

On startup, `config.yml` is compared with the one in the jar. New lines are added, unused ones are removed, and your values are kept. The old file is copied to `config-backups/` first. Comments you added yourself are not carried over.

For developers: add or delete a line by editing `src/main/resources/config.yml`. Renaming a line or resetting it to a new default needs a step in `ConfigMigrations`.

---

## 🚧 Planned / In Progress

- [ ] Per-kit queue ranked matching
- [ ] ELO based queue
- [ ] Custom site to show rankings
- [ ] PlaceholderAPI Support

---

## 📄 License

MIT — free to use, modify, and distribute.