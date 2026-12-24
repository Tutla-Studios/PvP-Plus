---
title: "Custom kits"
summary: "Let players build their own kits and rearrange server kits, and limit what they can use."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Custom kits are off by default:

```text
/pvpsettings custom kits true
```

## For players

```text
/kits                        Your kits
/kits create <name>          Make an empty kit
/kits rename <kit> <name>    Rename a kit
/kits layout [kit]           Move the items of a server kit around
```

**The editor** is an inventory with every item sorted into tabs, including ready-enchanted gear. It has vanilla enchantments, custom potions, fireworks, armor trims and filled shulker boxes. The items in it are pictures, so nothing can be taken out.

**Layouts** let players move the items of a server kit to other slots. The items themselves stay the same. A layout is dropped when an admin changes the kit.

Custom kits work in duels, party fights and the **Custom** queue. There, players propose a kit and wait, and others look at it and join.

## Limits for admins

| Setting | Default | |
| --- | --- | --- |
| `custom_kits_max` | `5` | Kits per player |
| `custom_kits_potion_level` | `2` | Highest level of added potion effects |
| `custom_kits_potion_minutes` | `8` | Longest duration of added potion effects |

`custom_kits_blocked_items` in `config.yml` lists items that can't be used. By default those are operator items, spawn eggs and containers other than shulker boxes.

In fights with a custom kit, players can't open containers other than shulker boxes or place blocks outside the arena.

Kits are stored in `plugins/pvp-plus/player-kits/`, and layouts in `plugins/pvp-plus/kit-layouts/`. Turning custom kits off keeps them.
