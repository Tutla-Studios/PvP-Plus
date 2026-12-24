---
title: "Tier tests"
summary: "Let tier testers fight players and give them a tier for each kit."
created: "2026-12-24"
updated: "2026-12-24"
isdoc: true
---

Tiers are off by default, and have nothing to do with [Elo](ranked.md):

```text
/pvpsettings tiers true
```

## Setting up testers

A tester can only give tiers below their own, so give them one first:

```text
/tier set <player> <kit> ht1
/tier tester add <player> [kit]         Without a kit, they test every kit
/tier tester remove <player> [kit]
/tier tester list
```

Only admins can give the best tier, with `/tier set`.

## A test

1. A player opens `/tiertest` and clicks a kit to wait. Testers of that kit who are online get a message.
2. A tester opens `/tiertest`, right clicks the kit and picks a player. The fight starts right away.
3. When the fight is over, the player gets a tier.

If someone leaves before the end, the test gives no tier. Players who already have the tester's tier or a better one can't be tested by them. Tests don't count in `/stats`. `/tier [player]` shows someone's tiers.

## Who decides

| `tier_mode` | |
| --- | --- |
| `tester` | A menu lets the tester choose the tier after the fight. If they close it, the test waits in `/tier pending` |
| `auto` | The share of rounds the player won decides |

In `auto` mode, every tier has a percentage in `config.yml`, and the player gets the best one they reach. This is still limited to tiers below the tester's own. If no tier fits, the tester chooses.

## Changing the tiers

Edit the list in `config.yml` and run `/pvpsettings reload`. It goes from the worst to the best:

```yaml
tier_list:
  - id: "lt5"
    name: "LT5"
    color: "<gray>"
    auto: 0          # percentage of rounds, leave it out to never give it automatically
```

Players keep a tier by its `id`, so you can change the name freely. If you remove a tier, its players show as untested until you add it back or they are tested again.
