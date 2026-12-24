---
title: "Commands"
summary: "Every PvP+ command for players and admins."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

`<...>` is required and `[...]` is optional.

## For everyone

| Command | What it does |
| --- | --- |
| `/duel <player>` | Challenge a player |
| `/duel accept`, `deny`, `view` | Answer a request, or look at its kit |
| `/duel toggle` | Turn duel requests to you on or off |
| `/queue` | Queue for a kit |
| `/ranked` | The [ranked queue](../guide/ranked.md) |
| `/tiertest` | Wait for a [tier test](../guide/tiers.md), or start one as a tester |
| `/tier [player]` | The tiers of a player |
| `/tier pending` | Tests you still have to choose a tier for |
| `/spectate <player>` | Watch a fight |
| `/leavefight` | Forfeit, or stop watching |
| `/party create`, `leave`, `list`, `chat` | Make, leave or list your party, or switch party chat |
| `/party invite <player>`, `accept`, `deny` | Invite someone, or answer an invite |
| `/party kick <player>`, `disband` | Remove a member, or end the party |
| `/party duel <leader>` | Challenge another party |
| `/party duel accept`, `deny`, `view` | Answer a challenge, or look at its kit |
| `/party split`, `/party ffa` | Fight inside the party |
| `/kits` | Your [custom kits](../guide/custom-kits.md) |
| `/kits create <name>`, `rename <kit> <name>` | Make or rename a kit |
| `/kits layout [kit]` | Rearrange a server kit |
| `/stats [player] [kit]` | [Statistics](../guide/statistics.md) of a player |
| `/leaderboard [stat] [kit] [period]` | The best players |

## For admins

| Command | What it does |
| --- | --- |
| `/arena create <name>`, `cancel` | Start or stop the setup of an [arena](../guide/arenas.md) |
| `/arena setpos1`, `setpos2` | Set the corners |
| `/arena addspawn1`, `addspawn2` | Add spawn points |
| `/arena save` | Finish the setup |
| `/arena list`, `restore <name>`, `delete <name>` | Manage arenas |
| `/kit create <name>`, `save <name>`, `load <name>` | Make a [kit](../guide/kits.md), fill it from your inventory, or try it |
| `/kit icon <name>`, `rounds <name> <n>` | Set its icon and usual number of rounds |
| `/kit list`, `delete <name>` | Manage kits |
| `/pvpholograms create <queue\|ranked\|leaderboard\|stats> [name]` | Place a [hologram](../guide/holograms.md) |
| `/pvpholograms edit <name> <stat\|kit\|period\|places> <value>` | Change what a leaderboard shows |
| `/pvpholograms move <name>`, `remove <name>`, `list` | Manage holograms |
| `/ranked set <player> <kit> <elo>` | Set someone's Elo |
| `/ranked reset <player\|all> [kit]` | Reset Elo. For `all`, add `confirm` at the end |
| `/tier tester add <player> [kit]`, `remove <player> [kit]`, `list` | Manage [tier testers](../guide/tiers.md) |
| `/tier set <player> <kit> <tier>`, `clear <player> <kit>` | Set or remove a tier |
| `/pvpsettings` | List all [settings](settings.md) |
| `/pvpsettings <setting> <value>` | Change a setting, such as `/pvpsettings ranked tab false` |
| `/pvpsettings ctml file <screen> <file\|clear>` | Use [your own design](../guide/ctml-screens.md) for a screen or hologram |
| `/pvpsettings reload` | Read `config.yml` again |
