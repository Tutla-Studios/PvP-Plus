package net.tutla.pvpPlus.queue;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.config.PluginConfig;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.RatingStore.Target;
import org.bukkit.entity.Player;

import java.util.List;

/** Matches players with a similar Elo. The longer someone waits, the bigger the difference may be. */
public class RankedQueue extends QueueManager {
    private static final double GROWTH_MILLIS = 10_000;

    private final RankedManager ranked;

    public RankedQueue(FightManager fightManager, ArenaManager arenaManager, RankedManager ranked) {
        super(fightManager, arenaManager);
        this.ranked = ranked;
    }

    @Override
    protected boolean checkAccess(Player player) {
        return RankedManager.checkAccess(player);
    }

    @Override
    public String joinedMessage() {
        return "success.ranked-queue-joined";
    }

    @Override
    protected List<Waiting> findPair(List<Waiting> candidates) {
        long now = System.currentTimeMillis();
        List<Waiting> best = null;
        int smallest = Integer.MAX_VALUE;
        for (int i = 0; i < candidates.size(); i++) {
            Waiting first = candidates.get(i); // has waited longer than everyone after them
            double allowed = allowedGap(now - first.since());
            int elo = ranked.eloOrStart(first.player(), first.kit());
            for (Waiting second : candidates.subList(i + 1, candidates.size())) {
                int gap = Math.abs(elo - ranked.eloOrStart(second.player(), second.kit()));
                if (gap > allowed || gap >= smallest) continue;
                smallest = gap;
                best = List.of(first, second);
            }
        }
        return best;
    }

    private static double allowedGap(long waited) {
        PluginConfig config = PvpPlus.getInstance().getPluginConfig();
        return config.getInt(ConfigSetting.RANKED_GAP)
                + config.getInt(ConfigSetting.RANKED_GAP_GROWTH) * Math.floor(waited / GROWTH_MILLIS);
    }

    @Override
    protected void start(Player first, Player second, Arena arena, Kit kit) {
        Target one = new Target(first.getUniqueId(), first.getName());
        Target two = new Target(second.getUniqueId(), second.getName());
        FightTeam teamOne = team(first);
        fightManager.startFight(FightType.RANKED, List.of(teamOne, team(second)), arena, kit, kit.getDefaultRounds(),
                (winner, decided) -> {
                    if (winner == teamOne) ranked.finish(one, two, kit.getName());
                    else ranked.finish(two, one, kit.getName());
                });
    }
}
