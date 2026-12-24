---
title: "CTML screens"
summary: "Show PvP+ menus as floating windows with CraftyTML, and replace them with your own designs."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

With [CraftyTML](https://modrinth.com/mod/ctml) and [Tums](https://modrinth.com/mod/tums) 1.1.0 or newer in your `plugins` folder, most PvP+ menus open as floating windows instead of inventories. Players look to aim, click to press, scroll the hotbar to scroll and sneak to close. They install nothing.

To keep the inventory menus:

```text
/pvpsettings ctml_screens false
```

## Your own designs

1. Copy a file from `plugins/pvp-plus/ctml/examples/` into `plugins/pvp-plus/ctml/`. Don't edit the examples themselves, they are overwritten on every start.
2. Edit the copy. The [CraftyTML docs](https://wiki.tutla.net/ctml) explain the format.
3. Tell PvP+ to use it:

```text
/pvpsettings ctml_queue_file my-queue.ctml
/pvpsettings ctml_queue_file clear              Back to the built-in design
```

If a file is missing or broken, the console says why and the built-in design is used.

`.ctml` files are scripts that run on your server, so only use ones you trust.

The [CTML reference](../reference/ctml.md) lists the setting, ids, variables and callbacks of every screen.
