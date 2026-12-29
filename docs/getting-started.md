---
title: "Getting started"
summary: "Install PvP+ on a Paper server, then make an arena and a kit and start the first duel."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

## Install

1. Download PvP+ from [Modrinth](https://modrinth.com/plugin/pvp-plus-plugin).
2. Put the `.jar` in your server's `plugins` folder. The server needs Paper 1.21.11 and Java 21 or newer.
3. Restart the server.

For [CTML screens](guide/ctml-screens.md) and [holograms](guide/holograms.md), also add [CraftyTML](https://modrinth.com/mod/ctml) and [Tums](https://modrinth.com/mod/tums). For [placeholders](guide/placeholders.md), add PlaceholderAPI. All three are optional.

## Make an arena

Stand at each place and run the command. There are no coordinates to type.

```text
/arena create desert
/arena setpos1          at one corner of the arena
/arena setpos2          at the opposite corner
/arena addspawn1        where team 1 starts
/arena addspawn2        where team 2 starts
/arena save
```

## Make a kit

Put the items, armor and offhand item of the kit in your inventory, then:

```text
/kit create sword
/kit save sword
/kit icon sword         uses the item in your hand
```

## Set the hub

Players are sent here after a fight:

```text
/pvpsettings hub location here
```

## Fight

Run `/duel <player>`, pick the kit and send the request. The other player accepts it with `/duel accept`. Or let two players press the same kit in `/queue`.

## Next steps

- Turn on [statistics](guide/statistics.md) with `/pvpsettings stats true`.
- Let players make [their own kits](guide/custom-kits.md) with `/pvpsettings custom kits true`.
- See [all settings](reference/settings.md) and [all commands](reference/commands.md).
