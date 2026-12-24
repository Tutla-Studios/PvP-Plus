---
title: "Duels, queue and spectating"
summary: "How PvP+ fights work: duel requests, the queue, rounds, forfeiting and spectating."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

## Duels

```text
/duel <player>           Choose the kit, rounds and arena, and send a request
/duel accept             Accept a request
/duel deny               Deny a request
/duel view               Look at the kit of a request
/duel toggle             Turn duel requests to you on or off
```

A request expires after 30 seconds.

## Queue

`/queue` lists the kits and how many players wait for each. Two players in the same queue are matched automatically in a free arena. If all arenas are in use, they are matched when one becomes free. There can also be a [ranked queue](ranked.md). With [custom kits](custom-kits.md) on, there is also a custom queue where players propose a kit and others choose to join.

## How a fight goes

1. Both sides are teleported to their spawn points and get the kit.
2. A 3 second countdown runs, during which nobody can move away.
3. Whoever dies watches until the round is over. The last side standing wins the round.
4. The arena is restored and the next round starts.
5. The first side to win the chosen number of rounds wins the fight. With 3 rounds, that is the first to win 3.

A sidebar shows the round and score. At the end, everyone gets a summary in chat with the winner, score and kills.

## Leaving

`/leavefight` forfeits the fight, and so does disconnecting. When the last member of a side leaves, the other side wins.

## Spectating

```text
/spectate <player>       Watch the fight of a player
/leavefight              Stop watching
```

Spectators see the sidebar too, and can't fly out of the arena.

## Your own items

Players get their own items, armor, XP, effects and game mode back after a fight. They are saved in `plugins/pvp-plus/snapshots/` when the fight starts. If the server stops or crashes in the middle of one, players get them when they next join. Kit-only servers can turn this off with `/pvpsettings restore inventory false`.
