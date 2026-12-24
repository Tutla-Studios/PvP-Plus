---
title: "Kits"
summary: "Create server kits from your inventory, give them an icon and set their number of rounds."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

A kit is a copy of an inventory: items, armor and offhand, with enchantments, custom item data and the contents of shulker boxes and bundles.

```text
/kit create <name>          Make an empty kit
/kit save <name>            Copy your current inventory into it
/kit load <name>            Put the kit in your inventory to check it
/kit icon <name>            Use the item in your hand as its icon
/kit rounds <name> <n>      Set the usual number of rounds, 1 to 99
/kit list                   List all kits
/kit delete <name>          Delete a kit
```

`/kit load` replaces what you are carrying. To change a kit, load it, change your inventory and save it again.

Kits are stored in `plugins/pvp-plus/kits/server/`.

Players can view a kit before they fight with it: right click it in an inventory menu, press **View** in a CTML screen, or use the button under a duel request. They can also [rearrange it, or make their own](custom-kits.md).
