# ⚔ PvP+

A PvP plugin for Paper 26.4.1: duels, parties, arenas, kits, matchmaking, statistics and spectating, ready to use out of the box.

📖 **Full documentation @ [Tutla Wiki](https://wiki.tutla.net/pvp-plus)**

<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/R4OQ6nVXjHk" title="YouTube video player" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe>

## Features

- **Arenas** set up by walking to positions, and restored after every fight
- **Kits** saved from your inventory, with all item data
- **Duels and queues** with rounds, a live scoreboard and spectating
- **Parties** with chat, party duels, split teams and free for all
- **Custom kits** that players build themselves, without creative mode *(optional)*
- **Statistics and leaderboards**, stored on your own server *(optional)*
- **Holograms and floating menus** with [CraftyTML](https://modrinth.com/mod/ctml) *(optional)*
- **Placeholders** for other plugins, and LuckPerms ranks in messages, with PlaceholderAPI *(optional)*

![PvP+](https://cdn.modrinth.com/data/jzrecYLz/images/b95d9de7eb29362cbf59eb925df4ea2f0922f4e3_350.webp)

## Quick start

1. Put the `.jar` from [Modrinth](https://modrinth.com/plugin/pvp-plus-plugin) in your `plugins` folder and restart. You need Paper 26.4.1 and Java 25 or newer.
2. Make an arena. Stand at each place and run:

```
/arena create <name>
/arena setpos1  and  /arena setpos2
/arena addspawn1  and  /arena addspawn2
/arena save
```

3. Make a kit from your inventory with `/kit create <name>` and `/kit save <name>`.
4. Fight with `/duel <player>` or `/queue`.

Next: [Getting started](https://wiki.tutla.net/pvp-plus/getting-started) · [Commands](https://wiki.tutla.net/pvp-plus/reference/commands) · [Settings](https://wiki.tutla.net/pvp-plus/reference/settings) · [Placeholders](https://wiki.tutla.net/pvp-plus/reference/placeholders)

The documentation is in [`docs/`](https://github.com/Tutla-Studios/PvP-Plus/tree/master/docs) and synced to the wiki from there.

## Planned

- [ ] Ranked matching per kit
- [ ] ELO based queue
- [ ] Custom site to show rankings

## License

MIT: free to use, modify and distribute.
