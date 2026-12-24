---
title: "Permissions"
summary: "The permission nodes of PvP+ and what they allow."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

| Node | Default | Allows |
| --- | --- | --- |
| `pvpplus.admin` | op | All admin commands below |
| `pvpplus.command.arena` | op | `/arena` |
| `pvpplus.command.kit` | op | `/kit` |
| `pvpplus.command.pvpsettings` | op | `/pvpsettings` |
| `pvpplus.command.pvpholograms` | op | `/pvpholograms` |
| `pvpplus.command.ranked` | op | `/ranked set` and `/ranked reset` |
| `pvpplus.command.tier` | op | `/tier set`, `clear` and `tester` |

All other commands need no permission. Tier testers are chosen with `/tier tester add`, not with a permission.

`permission.node`, from version 1.2 and older, still works and gives `pvpplus.admin`.
