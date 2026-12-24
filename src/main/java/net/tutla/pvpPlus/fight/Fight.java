package net.tutla.pvpPlus.fight;

import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.stats.FightStats;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.function.BiConsumer;

public class Fight {

    private final UUID id = UUID.randomUUID();
    private final long started = System.currentTimeMillis();
    private final FightType type;
    private final List<FightTeam> teams;
    private final Arena arena;
    private final Kit kit;
    private final int totalRounds;
    private int currentRound = 0;
    private FightState state = FightState.COUNTDOWN;

    // Kill log: killer UUID -> list of killed UUIDs this fight
    private final Map<UUID, List<UUID>> killLog = new HashMap<>();

    // Spectators
    private final Set<UUID> spectators = new HashSet<>();

    // Items, projectiles and entities the fighters dropped, shot or placed
    private final Set<UUID> looseEntities = new HashSet<>();

    // Null while statistics are turned off
    private FightStats stats = null;

    // The team that won the last round, set a moment before the fight ends
    private FightTeam decidedWinner = null;

    // Called with the winner, and whether they won enough rounds rather than the others leaving. May be null
    private BiConsumer<FightTeam, Boolean> onEnd = null;

    // Bukkit task handle so we can cancel countdowns/timers
    private BukkitTask activeTask = null;

    public Fight(FightType type, List<FightTeam> teams, Arena arena, Kit kit, int totalRounds) {
        this.type = type;
        this.teams = teams;
        this.arena = arena;
        this.kit = kit;
        this.totalRounds = totalRounds;
    }

    // --- Getters ---
    public UUID getId() { return id; }
    public long getStarted() { return started; }
    public FightType getType() { return type; }
    public List<FightTeam> getTeams() { return teams; }
    public Arena getArena() { return arena; }
    public Kit getKit() { return kit; }
    public int getTotalRounds() { return totalRounds; }
    public int getCurrentRound() { return currentRound; }
    public FightState getState() { return state; }
    public Map<UUID, List<UUID>> getKillLog() { return killLog; }
    public Set<UUID> getSpectators() { return spectators; }
    public Set<UUID> getLooseEntities() { return looseEntities; }

    public FightStats getStats() { return stats; }
    public FightTeam getDecidedWinner() { return decidedWinner; }

    public BiConsumer<FightTeam, Boolean> getOnEnd() { return onEnd; }

    public void setOnEnd(BiConsumer<FightTeam, Boolean> onEnd) { this.onEnd = onEnd; }
    public void setStats(FightStats stats) { this.stats = stats; }
    public void setDecidedWinner(FightTeam winner) { this.decidedWinner = winner; }
    public void setState(FightState state) { this.state = state; }
    public void incrementRound() { currentRound++; }

    public void setActiveTask(BukkitTask task) {
        if (activeTask != null) activeTask.cancel();
        activeTask = task;
    }

    public void cancelActiveTask() {
        if (activeTask != null) { activeTask.cancel(); activeTask = null; }
    }

    /** Returns which team this player belongs to, or null. */
    public FightTeam getTeamOf(UUID uuid) {
        return teams.stream().filter(t -> t.hasMember(uuid)).findFirst().orElse(null);
    }

    /** Returns all participant UUIDs across all teams. */
    public List<UUID> getAllParticipants() {
        List<UUID> all = new ArrayList<>();
        teams.forEach(t -> all.addAll(t.getMembers()));
        return all;
    }

    public void logKill(UUID killer, UUID killed) {
        killLog.computeIfAbsent(killer, k -> new ArrayList<>()).add(killed);
    }

    /** Find winning team — the one with most round wins when fight ends. */
    public FightTeam getWinner() {
        return teams.stream()
                .max(Comparator.comparingInt(FightTeam::getRoundWins))
                .orElse(null);
    }

    /** For FFA — returns the last non-eliminated team. */
    public FightTeam getLastSurvivingTeam() {
        List<FightTeam> alive = teams.stream()
                .filter(t -> !t.isTeamEliminated())
                .toList();
        return alive.size() == 1 ? alive.get(0) : null;
    }

    public void resetRound() {
        teams.forEach(FightTeam::resetEliminated);
    }
}