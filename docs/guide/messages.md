---
title: "Messages"
summary: "Change, restyle or turn off every message PvP+ sends to players."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Every message is in the `messages` section of `config.yml`, written in [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/). Run `/pvpsettings reload` after editing.

```yaml
messages:
  formats:
    error: "<red><message>"
  fight:
    kill: "<red>You killed <white><player></white>!"
```

- Words such as `<player>` and `<kit>` are filled in by PvP+.
- `messages.formats` is wrapped around all errors, successes and infos, so one line restyles all of them.
- Set a chat message to `""` to turn it off.
- Use a list to write a message on several lines.
- With PlaceholderAPI, you can add [ranks and other placeholders](placeholders.md#luckperms-and-other-plugins-in-pvp-messages).
