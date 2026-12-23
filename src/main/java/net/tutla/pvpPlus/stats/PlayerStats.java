package net.tutla.pvpPlus.stats;

import java.util.LinkedHashMap;
import java.util.Map;

/** A player's totals, for one kit or for all of them. Not changed anymore once it is loaded. */
public final class PlayerStats {
    public static final PlayerStats EMPTY = new PlayerStats(null);

    /** The kit, or null for the totals of all kits. */
    public final String kit;

    private int wins, losses, partyWins, partyLosses;
    private int roundsWon, kills, deaths, hits, bestCombo, totems;
    private int streak, bestStreak;
    private double dealt, taken;
    private long played;

    PlayerStats(String kit) {
        this.kit = kit;
    }

    /** Fights have to be added from the oldest to the newest, for the streaks. */
    void add(boolean ranked, FightRecord.Fighter fight) {
        if (ranked) {
            if (fight.won()) wins++;
            else losses++;
            streak = fight.won() ? streak + 1 : 0;
            bestStreak = Math.max(bestStreak, streak);
        } else if (fight.won()) {
            partyWins++;
        } else {
            partyLosses++;
        }
        roundsWon += fight.roundsWon();
        kills += fight.kills();
        deaths += fight.deaths();
        dealt += fight.dealt();
        taken += fight.taken();
        hits += fight.hits();
        bestCombo = Math.max(bestCombo, fight.bestCombo());
        totems += fight.totems();
        played += fight.played();
    }

    public int fights() {
        return wins + losses + partyWins + partyLosses;
    }

    /** Every value as text, under the name it has in messages and .ctml files. */
    public Map<String, Object> describe() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("fights", fights());
        values.put("wins", wins);
        values.put("losses", losses);
        values.put("winrate", StatType.percent(wins + losses == 0 ? 0 : 100.0 * wins / (wins + losses)));
        values.put("streak", streak);
        values.put("best-streak", bestStreak);
        values.put("party-wins", partyWins);
        values.put("party-losses", partyLosses);
        values.put("rounds-won", roundsWon);
        values.put("kills", kills);
        values.put("deaths", deaths);
        values.put("kdr", StatType.ratio((double) kills / Math.max(1, deaths)));
        values.put("dealt", StatType.hearts(dealt));
        values.put("taken", StatType.hearts(taken));
        values.put("hits", hits);
        values.put("combo", bestCombo);
        values.put("totems", totems);
        values.put("playtime", StatType.duration(played));
        return values;
    }

    /** The values as placeholders for Messages, followed by some more. */
    public Object[] placeholders(Object... more) {
        Map<String, Object> values = describe();
        Object[] result = new Object[values.size() * 2 + more.length];
        int i = 0;
        for (Map.Entry<String, Object> value : values.entrySet()) {
            result[i++] = value.getKey();
            result[i++] = value.getValue();
        }
        System.arraycopy(more, 0, result, i, more.length);
        return result;
    }
}
