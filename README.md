# ⚔ PvP+

> **A PvP plugin for Paper 1.21.11**: duels, parties, arenas, kits, matchmaking, statistics and spectating. It works out of the box, and everything beyond the basics is optional.

📖 **[Documentation](https://wiki.tutla.net/pvp-plus)** · ⬇ **[Modrinth](https://modrinth.com/plugin/pvp-plus-plugin)** · 💬 **[Discord](https://discord.tutla.net)** · ▶ **[Video](https://www.youtube.com/watch?v=R4OQ6nVXjHk)**

<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/R4OQ6nVXjHk" title="YouTube video player" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe>

---

## ✨ Features at a glance

| System | What it does |
| --- | --- |
| 🏟 **Arenas** | Set up by walking to positions, and restored block by block after every fight |
| 🎒 **Kits** | Saved from your inventory with all item data, with an icon and a usual number of rounds |
| ⚔ **Duels** | 1v1 challenges where you pick the kit, rounds and arena in a menu |
| 🎯 **Queue** | Join the queue of a kit and get matched automatically |
| 👥 **Parties** | Party chat, party against party, split teams and free for all |
| 👁 **Spectating** | Watch live fights from inside the arena |
| 📊 **Scoreboard and summary** | Round and score in the sidebar, and a recap in chat after the fight |
| 📈 **Ranked** *(optional)* | A queue with Elo per kit, matchmaking by skill and leagues from Wood to Netherite |
| 🎖 **Tier tests** *(optional)* | Testers fight players and give them a tier |
| 🧰 **Custom kits** *(optional)* | Players build their own kits and rearrange server kits |
| 🏆 **Statistics** *(optional)* | `/stats` and `/leaderboard`, stored on your own server |
| 🪧 **Holograms** *(optional)* | Queue, leaderboard and personal statistics in the world |
| 🔗 **Placeholders** *(optional)* | PvP+ data in other plugins, and LuckPerms ranks in PvP+ messages |

---

## 🚀 Quick start

1. Put the `.jar` from [Modrinth](https://modrinth.com/plugin/pvp-plus-plugin) in your `plugins` folder and restart the server.
2. Make an arena. Stand at each place and run the command, there are no coordinates to type:

```
/arena create desert
/arena setpos1           at one corner
/arena setpos2           at the opposite corner
/arena addspawn1         where team 1 starts
/arena addspawn2         where team 2 starts
/arena save
```

3. Make a kit from the items in your inventory:

```
/kit create sword
/kit save sword
```

4. Fight with `/duel <player>`, or let two players join the same kit in `/queue`.

The [Getting started](https://wiki.tutla.net/pvp-plus/getting-started) page has the rest, such as setting the hub players return to.

---

## ⚔ Fights

![The duel menu, with the kit, rounds and arena](https://cdn.modrinth.com/data/jzrecYLz/images/b95d9de7eb29362cbf59eb925df4ea2f0922f4e3.png)

*The duel menu as a floating window, with CraftyTML and Tums. Without them it's a normal inventory menu.*

Duels, party fights and queue matches all work the same way:

1. Both sides are teleported into the arena with the kit, and a 3 second countdown runs.
2. Whoever dies watches until the round is over. The last side standing wins the round.
3. The arena is restored and the next round starts.
4. The first side to win the chosen number of rounds wins the fight.

Players get their own items, XP, effects and game mode back afterwards, even if the server stops in the middle of a fight.

| Command | What it does |
| --- | --- |
| `/duel <player>` | Challenge a player |
| `/queue` | Queue for a kit |
| `/ranked` | The ranked queue |
| `/tiertest`, `/tier [player]` | Wait for a tier test, or see tiers |
| `/party create`, `/party invite <player>` | Start a party |
| `/party duel <leader>`, `/party split`, `/party ffa` | Fight another party, or inside your own |
| `/spectate <player>` | Watch a fight |
| `/leavefight` | Forfeit, or stop watching |
| `/kits` | Your custom kits |
| `/stats [player] [kit]`, `/leaderboard [stat] [kit] [period]` | Statistics and the best players |

See [all commands](https://wiki.tutla.net/pvp-plus/reference/commands), including the ones for admins.

---

## 🧩 Optional features

![The queue hologram, with a list of kits and a button to join or leave](https://cdn.modrinth.com/data/jzrecYLz/images/666740b1b8fb4ca0afe7aaedcc6f86f8bb4be19a.png)

*The queue hologram: pick a kit and press the button to join its queue.*

- **[Holograms](https://wiki.tutla.net/pvp-plus/guide/holograms):** place one with `/pvpholograms create <queue|ranked|leaderboard|stats>`. Needs CraftyTML and Tums.
- **[Floating menus](https://wiki.tutla.net/pvp-plus/guide/ctml-screens):** with CraftyTML and Tums, menus open as windows in the world, and you can design your own. Players install nothing.
- **[Statistics](https://wiki.tutla.net/pvp-plus/guide/statistics):** turn them on with `/pvpsettings stats true`. Wins, streaks, kills, damage and more, per kit and for all time, 30 days or 7 days. They are sent nowhere.
- **[Ranked](https://wiki.tutla.net/pvp-plus/guide/ranked):** turn it on with `/pvpsettings ranked true`. Every kit has its own Elo, and you can add, remove and rename the leagues.
- **[Tier tests](https://wiki.tutla.net/pvp-plus/guide/tiers):** turn them on with `/pvpsettings tiers true`. The tester or the score decides the tier.
- **[Custom kits](https://wiki.tutla.net/pvp-plus/guide/custom-kits):** turn them on with `/pvpsettings custom kits true`. Players use an editor with enchantments, potions, fireworks and armor trims.
- **[Placeholders and LuckPerms](https://wiki.tutla.net/pvp-plus/guide/placeholders):** with PlaceholderAPI, use `%pvpplus_stat_wins%` in other plugins, or `%luckperms_prefix%` in PvP+ messages.
- **[Messages](https://wiki.tutla.net/pvp-plus/guide/messages):** every message can be changed or turned off in `config.yml`.

---

## 🔧 Requirements

| Requirement | Version |
| --- | --- |
| Server | Paper 1.21.11 |
| Java | 21 or newer |
| [CraftyTML](https://modrinth.com/mod/ctml) and [Tums](https://modrinth.com/mod/tums) | Optional, the builds for Minecraft 1.21.11: for floating menus and holograms |
| PlaceholderAPI | Optional: for placeholders |

Admins change settings in-game with `/pvpsettings`. See [all settings](https://wiki.tutla.net/pvp-plus/reference/settings) and [permissions](https://wiki.tutla.net/pvp-plus/reference/permissions).

---

## 🚧 Planned / In Progress

- [ ] Custom site to show rankings

---

## 💬 Help and links

- Questions: [Discord](https://discord.tutla.net)
- Bugs and ideas: [GitHub issues](https://github.com/Tutla-Studios/PvP-Plus/issues)
- Documentation: [Tutla Wiki](https://wiki.tutla.net/pvp-plus)

---

## 📄 License

MIT — free to use, modify, and distribute.
