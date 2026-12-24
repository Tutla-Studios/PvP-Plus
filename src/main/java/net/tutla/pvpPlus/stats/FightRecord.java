package net.tutla.pvpPlus.stats;

import java.util.List;
import java.util.UUID;

/** A finished fight, the way it is stored. Ranked fights are the 1v1 duels, queue fights and ranked queue fights. */
record FightRecord(String kit, String type, boolean ranked, long started, long duration, List<Fighter> fighters) {

    record Fighter(UUID uuid, String name, int team, boolean won, int roundsWon, int kills, int deaths,
                   double dealt, double taken, int hits, int bestCombo, int totems, long played) {}
}
