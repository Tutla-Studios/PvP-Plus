---
title: "Placeholders and LuckPerms"
summary: "Show PvP+ data in other plugins with PlaceholderAPI, and LuckPerms ranks in PvP+ messages."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Both directions need [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI).

## PvP+ data in other plugins

Scoreboard, tab list, chat and hologram plugins can use `%pvpplus_...%`. There is nothing to download from PlaceholderAPI's eCloud. Try it with:

```text
/papi parse me %pvpplus_stat_wins%
```

| Example | Shows |
| --- | --- |
| `%pvpplus_stat_wins%` | Your wins |
| `%pvpplus_top_kills_1_name%` | Who has the most kills |
| `%pvpplus_fight_scores%` | The score of the match you are in or watching |
| `%pvpplus_arena_players_<arena>%` | Who is fighting in an arena |
| `%pvpplus_queue_size%` | How many players are waiting |

See [all placeholders](../reference/placeholders.md).

## LuckPerms and other plugins in PvP+ messages

Every message in `config.yml` can use placeholders of other plugins. For LuckPerms, run this once:

```text
/papi ecloud download LuckPerms
/papi reload
```

Then edit the messages in `config.yml` and run `/pvpsettings reload`:

```yaml
messages:
  party:
    chat: "%luckperms_prefix%<white><player>: <text>"
  scoreboard:
    team: "%luckperms_prefix%<white><team> <gray>- <green><wins>"
```

- A placeholder is about the `<player>` in the message, or its `<team>` if that is one player. In all other messages it is about whoever reads it.
- Works in chat, party chat, titles and the fight sidebar. In menus, CTML text and team names, only placeholders that don't need a player work, or those next to a `<player>`.
- The sidebar only updates when the score or players change.
- `&` and `§` codes and MiniMessage colours in the values are used. Anything else, such as click actions, shows as text.
- Placeholders inside a tag, such as in the command of a `<click>`, aren't filled in.
