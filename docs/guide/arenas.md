---
title: "Arenas"
summary: "Set up PvP+ arenas by walking to positions, and how they are restored after every fight."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

An arena is a box in the world with spawn points for two teams. One fight at a time takes place in it, so make several if many people play at once.

## Set one up

Everything uses the place you are standing at.

```text
/arena create <name>     Start the setup
/arena setpos1           Set the first corner
/arena setpos2           Set the opposite corner
/arena addspawn1         Add a spawn point for team 1
/arena addspawn2         Add a spawn point for team 2
/arena save              Save the arena and its blocks
/arena cancel            Stop the setup
```

Each team needs at least one spawn point. Add more for party fights, so team members don't start in the same spot. In a free for all, the spawn points of both teams are used in random order.

## Restoring

`/arena save` remembers every block in the box, including states such as the direction of doors and stairs. The arena is put back to that before every round and after the fight, and leftover items and projectiles are removed.

## Manage arenas

```text
/arena list              All arenas and whether they are in use
/arena restore <name>    Put the blocks back by hand
/arena delete <name>     Delete an arena
```

To change an arena, delete it and set it up again.
