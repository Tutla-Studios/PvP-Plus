package net.tutla.pvpPlus.queue;

import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.rating.TierManager;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/** Players waiting for a tier test. A tester chooses who to fight, so nobody is matched automatically. */
public class TierQueue extends QueueManager {

    public TierQueue(FightManager fightManager, ArenaManager arenaManager) {
        super(fightManager, arenaManager);
    }

    @Override
    protected boolean checkAccess(Player player) {
        return TierManager.checkAccess(player);
    }

    @Override
    public String joinedMessage() {
        return "success.tier-queue-joined";
    }

    @Override
    protected List<Waiting> findPair(List<Waiting> candidates) {
        return null;
    }

    /** In the order they joined. */
    public List<UUID> playersFor(String kit) {
        return waitingFor(kit).stream().map(Waiting::player).toList();
    }

    public boolean isWaitingFor(UUID player, String kit) {
        return playersFor(kit).contains(player);
    }
}
