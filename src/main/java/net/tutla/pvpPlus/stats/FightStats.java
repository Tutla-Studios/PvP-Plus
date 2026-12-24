package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Counts what happens in one running fight. Players who leave stay in here. */
public final class FightStats {

    private static final class Counter {
        final String name;
        final int team;
        int kills, deaths, hits, combo, bestCombo, totems;
        double dealt, taken;
        long leftAt; // 0 while they are in the fight
        boolean forfeited;

        Counter(String name, int team) {
            this.name = name;
            this.team = team;
        }
    }

    private final String kit;
    private final FightType type;
    private final List<FightTeam> teams;
    private final boolean ranked;
    private final long started = System.currentTimeMillis();
    private final Map<UUID, Counter> counters = new LinkedHashMap<>();

    FightStats(String kit, FightType type, List<FightTeam> teams) {
        this.kit = kit;
        this.type = type;
        this.teams = teams;
        for (int i = 0; i < teams.size(); i++) {
            for (UUID uuid : teams.get(i).getMembers()) {
                Player player = Bukkit.getPlayer(uuid);
                counters.put(uuid, new Counter(player != null ? player.getName() : uuid.toString().substring(0, 8), i));
            }
        }
        this.ranked = (type == FightType.DUEL || type == FightType.QUEUE || type == FightType.RANKED)
                && teams.size() == 2 && counters.size() == 2;
    }

    public void roundStarted() {
        counters.values().forEach(counter -> counter.combo = 0);
    }

    /** The killer may be null, or someone who isn't in the fight. */
    public void death(UUID killed, UUID killer) {
        Counter victim = counters.get(killed);
        if (victim == null) return;
        victim.deaths++;
        Counter other = opponent(victim, killer);
        if (other != null) other.kills++;
    }

    /** The attacker may be null. Not every damage is a hit, for example fire isn't. */
    public void damage(UUID damaged, UUID attacker, double amount, boolean hit) {
        Counter victim = counters.get(damaged);
        if (victim == null) return;
        victim.taken += amount;
        Counter other = opponent(victim, attacker);
        if (other == null) return;
        other.dealt += amount;
        if (!hit) return;
        other.hits++;
        other.combo++;
        other.bestCombo = Math.max(other.bestCombo, other.combo);
        victim.combo = 0;
    }

    public void totem(UUID player) {
        Counter counter = counters.get(player);
        if (counter != null) counter.totems++;
    }

    /** Leaving before the winner is known is a loss, even if the rest of the team wins. */
    public void leave(UUID player, boolean decided) {
        Counter counter = counters.get(player);
        if (counter == null || counter.leftAt != 0) return;
        counter.leftAt = System.currentTimeMillis();
        counter.forfeited = !decided;
    }

    /** What was counted for a player so far, as text. Empty if they aren't in this fight. */
    public Map<String, Object> describe(UUID player) {
        Counter counter = counters.get(player);
        if (counter == null) return Map.of();
        return Map.of(
                "deaths", counter.deaths,
                "hits", counter.hits,
                "combo", counter.combo,
                "best-combo", counter.bestCombo,
                "dealt", StatType.hearts(counter.dealt),
                "taken", StatType.hearts(counter.taken),
                "totems", counter.totems);
    }

    private Counter opponent(Counter victim, UUID uuid) {
        Counter other = uuid == null ? null : counters.get(uuid);
        return other == null || other.team == victim.team ? null : other;
    }

    FightRecord finish(FightTeam winner) {
        long now = System.currentTimeMillis();
        List<FightRecord.Fighter> fighters = new ArrayList<>();
        counters.forEach((uuid, c) -> {
            FightTeam team = teams.get(c.team);
            fighters.add(new FightRecord.Fighter(uuid, c.name, c.team, team == winner && !c.forfeited,
                    team.getRoundWins(), c.kills, c.deaths, c.dealt, c.taken, c.hits, c.bestCombo, c.totems,
                    (c.leftAt == 0 ? now : c.leftAt) - started));
        });
        return new FightRecord(kit, type.name(), ranked, started, now - started, fighters);
    }
}
