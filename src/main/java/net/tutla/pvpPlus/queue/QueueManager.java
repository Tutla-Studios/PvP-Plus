package net.tutla.pvpPlus.queue;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.fight.*;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

/** The normal queue: whoever waits longest for a kit is matched first. The other queues change how that works. */
public class QueueManager {

    protected record Waiting(UUID player, String kit, long since) {}

    // In the order they joined
    private final Map<UUID, Waiting> waiting = new LinkedHashMap<>();

    protected final FightManager fightManager;
    protected final ArenaManager arenaManager;

    public QueueManager(FightManager fightManager, ArenaManager arenaManager) {
        this.fightManager = fightManager;
        this.arenaManager = arenaManager;
    }

    /** The player was already told why if it is UNAVAILABLE. */
    public enum JoinResult { JOINED, ALREADY_IN_QUEUE, IN_FIGHT, NO_KIT, UNAVAILABLE }

    public JoinResult joinQueue(Player player, Kit kit) {
        if (!checkAccess(player)) return JoinResult.UNAVAILABLE;
        if (fightManager.isInFight(player)) return JoinResult.IN_FIGHT;
        if (isInQueue(player)) return JoinResult.ALREADY_IN_QUEUE;
        if (kit == null) return JoinResult.NO_KIT;

        PvpPlus.getInstance().leaveKitQueues(player); // only one queue at a time
        PvpPlus.getInstance().getCustomQueue().withdraw(player);
        waiting.put(player.getUniqueId(), new Waiting(player.getUniqueId(), kit.getName(), System.currentTimeMillis()));
        // The match starts on the next tick(), so "you joined" is always shown before the fight
        return JoinResult.JOINED;
    }

    public boolean leaveQueue(Player player) {
        Waiting left = waiting.remove(player.getUniqueId());
        if (left == null) return false;
        if (player.isOnline()) Messages.send(player, "info.queue-left", "kit", left.kit());
        return true;
    }

    public void checkAndLeave(Player player) {
        leaveQueue(player);
    }

    public void clear() {
        for (UUID uuid : List.copyOf(waiting.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) leaveQueue(player);
        }
        waiting.clear();
    }

    // -------------------------------------------------------------------------
    // Matching
    // -------------------------------------------------------------------------

    /** Runs every second, so players are also matched when an arena becomes free. */
    public final void tick() {
        Set<String> kits = new LinkedHashSet<>();
        waiting.values().forEach(entry -> kits.add(entry.kit()));
        for (String name : kits) {
            Kit kit = PvpPlus.getInstance().getKitManager().getKit(name, false);
            if (kit == null) dropDeletedKit(name);
            else match(kit);
        }
    }

    private void dropDeletedKit(String kit) {
        for (Waiting entry : waitingFor(kit)) {
            Player player = Bukkit.getPlayer(entry.player());
            if (player != null) leaveQueue(player);
            waiting.remove(entry.player());
        }
    }

    private void match(Kit kit) {
        while (true) {
            List<Waiting> pair = findPair(waitingFor(kit.getName()));
            if (pair == null) return;
            Arena arena = arenaManager.getAvailableArena().orElse(null);
            if (arena == null) return; // they keep waiting

            pair.forEach(entry -> waiting.remove(entry.player()));
            Player first = Bukkit.getPlayer(pair.get(0).player());
            Player second = Bukkit.getPlayer(pair.get(1).player());
            if (first == null || second == null) { // whoever is online keeps their place
                pair.stream().filter(entry -> Bukkit.getPlayer(entry.player()) != null)
                        .forEach(entry -> waiting.put(entry.player(), entry));
                continue;
            }
            start(first, second, arena, kit);
        }
    }

    /** The two players to match next, or null to wait. The list is in the order they joined. */
    protected List<Waiting> findPair(List<Waiting> candidates) {
        return candidates.size() < 2 ? null : candidates.subList(0, 2);
    }

    protected void start(Player first, Player second, Arena arena, Kit kit) {
        fightManager.startFight(FightType.QUEUE, List.of(team(first), team(second)), arena, kit, kit.getDefaultRounds());
    }

    protected static FightTeam team(Player player) {
        return new FightTeam(player.getName(), List.of(player.getUniqueId()));
    }

    // -------------------------------------------------------------------------
    // What the queue is like
    // -------------------------------------------------------------------------

    /** Tells the player if they can't use this queue. */
    protected boolean checkAccess(Player player) {
        return true;
    }

    /** The message sent to someone who joined. */
    public String joinedMessage() {
        return "success.queue-joined";
    }

    // -------------------------------------------------------------------------
    // Lookups
    // -------------------------------------------------------------------------

    protected final List<Waiting> waitingFor(String kit) {
        return waiting.values().stream().filter(entry -> entry.kit().equalsIgnoreCase(kit)).toList();
    }

    public boolean isInQueue(Player player) {
        return waiting.containsKey(player.getUniqueId());
    }

    public String getQueuedKit(Player player) {
        Waiting entry = waiting.get(player.getUniqueId());
        return entry == null ? null : entry.kit();
    }

    public int getQueueSize(String kitName) {
        return waitingFor(kitName).size();
    }

    /** Everyone who is waiting, for any kit. */
    public int getTotalQueueSize() {
        return waiting.size();
    }
}
