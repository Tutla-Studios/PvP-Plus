package net.tutla.pvpPlus.fight;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.message.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.potion.PotionEffect;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import java.time.Duration;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

public class FightManager {

    private final JavaPlugin plugin;
    private final ArenaManager arenaManager;
    private final KitManager kitManager;
    private final SnapshotManager snapshotManager;

    // All active fights
    private final Map<UUID, Fight> fights = new HashMap<>(); // fight id -> fight
    // Quick lookup: player UUID -> fight
    private final Map<UUID, Fight> playerFight = new HashMap<>();

    public FightManager(JavaPlugin plugin, ArenaManager arenaManager, KitManager kitManager,
                        SnapshotManager snapshotManager) {
        this.plugin = plugin;
        this.arenaManager = arenaManager;
        this.kitManager = kitManager;
        this.snapshotManager = snapshotManager;
    }

    // -------------------------------------------------------------------------
    // Start a fight
    // -------------------------------------------------------------------------

    /**
     * Main entry point. Called by DuelManager, PartyCommand, QueueManager.
     * teams: list of FightTeam — for a 1v1 duel this is 2 teams of 1.
     * For FFA each player is their own team.
     */
    public boolean startFight(FightType type, List<FightTeam> teams, Arena arena, Kit kit, int rounds) {
        return startFight(type, teams, arena, kit, rounds, null);
    }

    /**
     * onEnd is called once with the winner, and whether they won enough rounds rather than the others leaving.
     * It isn't called if the server stops in the middle of the fight.
     */
    public boolean startFight(FightType type, List<FightTeam> teams, Arena arena, Kit kit, int rounds,
                              BiConsumer<FightTeam, Boolean> onEnd) {
        if (arena.isInUse()) return false;
        // Validate no one is already in a fight
        for (FightTeam team : teams) {
            for (UUID uuid : team.getMembers()) {
                if (playerFight.containsKey(uuid)) return false;
            }
        }

        for (FightTeam team : teams) {
            for (UUID uuid : team.getMembers()) {
                PvpPlus.getInstance().getCustomQueue().remove(uuid);
                Player member = Bukkit.getPlayer(uuid);
                if (member != null) PvpPlus.getInstance().leaveKitQueues(member);
            }
        }

        arena.setInUse(true);
        Fight fight = new Fight(type, teams, arena, kit, rounds);
        fight.setOnEnd(onEnd);
        fight.setStats(PvpPlus.getInstance().getStatsManager().begin(type, teams, kit));
        fights.put(fight.getId(), fight);
        teams.forEach(team ->
                team.getMembers().forEach(uuid -> playerFight.put(uuid, fight)));

        startRound(fight);
        return true;
    }

    // -------------------------------------------------------------------------
    // Round lifecycle
    // -------------------------------------------------------------------------

    private void startRound(Fight fight) {
        fight.incrementRound();
        fight.resetRound();
        if (fight.getStats() != null) fight.getStats().roundStarted();
        fight.setState(FightState.COUNTDOWN);

        fight.getArena().restoreSnapshot();
        removeLooseEntities(fight);

        List<FightTeam> teams = fight.getTeams();
        List<Location> allSpawns = new ArrayList<>(fight.getArena().getTeam1Spawns());
        allSpawns.addAll(fight.getArena().getTeam2Spawns());

        if (fight.getType() == FightType.FFA) {
            // Shuffle spawns and assign one per player
            Collections.shuffle(allSpawns);
            int spawnIndex = 0;
            for (FightTeam team : teams) {
                for (UUID uuid : team.getMembers()) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p == null) continue;
                    Location spawn = allSpawns.get(spawnIndex % allSpawns.size());
                    spawnIndex++;
                    setupPlayer(p, spawn, fight);
                }
            }
        } else {
            // Standard: team 0 -> spawns1, team 1 -> spawns2
            List<Location> spawns1 = fight.getArena().getTeam1Spawns();
            List<Location> spawns2 = fight.getArena().getTeam2Spawns();
            for (int t = 0; t < teams.size(); t++) {
                FightTeam team = teams.get(t);
                List<Location> spawns = (t == 0) ? spawns1 : spawns2;
                List<UUID> members = team.getMembers();
                for (int i = 0; i < members.size(); i++) {
                    Player p = Bukkit.getPlayer(members.get(i));
                    if (p == null) continue;
                    setupPlayer(p, spawns.get(i % spawns.size()), fight);
                }
            }
        }

        updateScoreboard(fight);
        runCountdown(fight);
    }

    private void setupPlayer(Player p, Location spawn, Fight fight) {
        // Also puts items on the cursor or in the crafting grid back, so they are saved too
        p.closeInventory();
        // Save the player's own items and state before the kit replaces them. This only saves
        // once per fight (later rounds keep the first save), and is given back when they leave.
        if (restoreEnabled()) snapshotManager.save(p);
        if (CtmlFiles.isInstalled()) CtmlMenus.close(p); // an open window would hold them in place

        p.teleport(spawn);
        p.setGameMode(GameMode.ADVENTURE);
        p.setHealth(20);
        p.setFoodLevel(20);
        p.setSaturation(20);
        clearEffects(p);
        kitManager.applyKit(p, PvpPlus.getInstance().getKitLayouts().arrange(p, fight.getKit())); // clears the inventory first
        p.updateInventory();
    }

    private void runCountdown(Fight fight) {
        fight.setActiveTask(new BukkitRunnable() {
            int count = 3;
            @Override
            public void run() {
                if (count > 0) {
                    broadcastTitle(fight,
                            "fight.countdown-title", "fight.countdown-subtitle",
                            0, 25, 5,
                            "seconds", count, "round", fight.getCurrentRound());
                    broadcastSound(fight, Sound.UI_BUTTON_CLICK);
                    count--;
                } else {
                    // Unfreeze
                    broadcastTitle(fight, "fight.start-title", "fight.start-subtitle", 0, 20, 10);
                    broadcastSound(fight, Sound.ENTITY_ENDER_DRAGON_GROWL);
                    for (UUID uuid : fight.getAllParticipants()) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p != null) unfreezePlayer(p);
                    }
                    fight.setState(FightState.ACTIVE);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 20L));
    }

    // Called from the event listener when a player takes lethal damage
    public void handleDeath(Player killed, Player killer) {
        Fight fight = playerFight.get(killed.getUniqueId());
        if (fight == null || fight.getState() != FightState.ACTIVE) return;

        // Cancel death
        killed.setHealth(20);
        freezePlayer(killed);

        FightTeam deadTeam = fight.getTeamOf(killed.getUniqueId());
        if (deadTeam == null) return;
        deadTeam.eliminatePlayer(killed.getUniqueId());
        if (fight.getStats() != null) {
            fight.getStats().death(killed.getUniqueId(), killer == null ? null : killer.getUniqueId());
        }

        if (killer != null) {
            fight.logKill(killer.getUniqueId(), killed.getUniqueId());
            Messages.send(killer, "fight.kill", "player", killed.getName());
        }

        Messages.send(killed, "fight.eliminated");
        killed.setGameMode(GameMode.SPECTATOR);
        updateScoreboard(fight);

        // Check if round is over
        checkRoundEnd(fight);
    }

    private void checkRoundEnd(Fight fight) {
        // FFA: last team standing
        if (fight.getType() == FightType.FFA) {
            FightTeam survivor = fight.getLastSurvivingTeam();
            if (survivor != null) roundWon(fight, survivor);
            return;
        }

        // Standard: check if any team is fully eliminated
        for (FightTeam team : fight.getTeams()) {
            if (team.isTeamEliminated()) {
                // The OTHER team won this round
                FightTeam winner = fight.getTeams().stream()
                        .filter(t -> !t.isTeamEliminated())
                        .findFirst().orElse(null);
                if (winner != null) roundWon(fight, winner);
                return;
            }
        }
    }

    private void roundWon(Fight fight, FightTeam winner) {
        fight.setState(FightState.BETWEEN_ROUNDS);
        fight.cancelActiveTask();

        winner.addRoundWin();
        updateScoreboard(fight);

        broadcastTitle(fight,
                "fight.round-won-title", "fight.round-won-subtitle",
                0, 40, 10,
                "team", winner.getName(), "scores", getScoreLine(fight));

        if (winner.getRoundWins() >= fight.getTotalRounds()) {
            fight.setDecidedWinner(winner);
            fight.setActiveTask(new BukkitRunnable() {
                @Override public void run() { endFight(fight, winner); }
            }.runTaskLater(plugin, 60L));
        } else {
            fight.setActiveTask(new BukkitRunnable() {
                @Override public void run() { startRound(fight); }
            }.runTaskLater(plugin, 60L));
        }
    }

    // -------------------------------------------------------------------------
    // End fight
    // -------------------------------------------------------------------------

    public void leaveFight(Player player) {
        Fight fight = playerFight.get(player.getUniqueId()); // don't remove yet
        if (fight == null) return;

        // Immediately give this player their own items and state back and send them out
        returnPlayer(player, getExitLocation(fight));
        removeScoreboard(player);
        playerFight.remove(player.getUniqueId());

        // Mark them eliminated and removed from their team
        FightTeam team = fight.getTeamOf(player.getUniqueId());
        if (team != null) {
            team.eliminatePlayer(player.getUniqueId());
            team.removeMember(player.getUniqueId());
        }

        // If fight is already ending/ended, don't interfere
        if (fight.getState() == FightState.ENDED) return;

        FightTeam decided = fight.getDecidedWinner();
        if (fight.getStats() != null) fight.getStats().leave(player.getUniqueId(), decided != null);

        // Find the winner — works for both FFA and standard fights
        FightTeam winner = findWinnerAfterLeave(fight);
        if (winner != null) {
            // Someone who already won the last round keeps the win if they leave before the fight ends
            endFight(fight, decided != null ? decided : winner);
        } else {
            // Fight continues, just update scoreboard
            updateScoreboard(fight);
        }
    }

    private FightTeam findWinnerAfterLeave(Fight fight) {
        // Get teams that still have members
        List<FightTeam> teamsWithMembers = fight.getTeams().stream()
                .filter(t -> !t.getMembers().isEmpty())
                .toList();

        // If only one team has members left, they win
        if (teamsWithMembers.size() == 1) return teamsWithMembers.get(0);

        // If no teams have members (shouldn't happen but guard it)
        if (teamsWithMembers.isEmpty()) return null;

        // Multiple teams still active — fight continues
        return null;
    }

    public void endFight(Fight fight, FightTeam winner) {
        fight.setState(FightState.ENDED);
        fight.cancelActiveTask();
        PvpPlus.getInstance().getStatsManager().save(fight.getStats(), winner);

        broadcastTitle(fight,
                "fight.won-title", "fight.won-subtitle",
                0, 60, 20,
                "team", winner.getName(), "scores", getScoreLine(fight));

        // Print fight summary to all participants
        sendFightSummary(fight, winner);
        if (fight.getOnEnd() != null) fight.getOnEnd().accept(winner, fight.getDecidedWinner() != null);

        // Restore arena, teleport everyone out, clean up
        fight.setActiveTask(new BukkitRunnable() {
            @Override public void run() {
                cleanupFight(fight);
            }
        }.runTaskLater(plugin, 80L));
    }

    private void cleanupFight(Fight fight) {
        Location exitLoc = getExitLocation(fight);

        for (UUID uuid : fight.getAllParticipants()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                returnPlayer(p, exitLoc);
                removeScoreboard(p);
            }
            // Offline players keep their backup on disk; it is given back when they join.
            playerFight.remove(uuid);
        }

        for (UUID uuid : fight.getSpectators()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                returnSpectator(p, exitLoc);
                removeScoreboard(p);
            }
        }

        fight.getArena().restoreSnapshot();
        removeLooseEntities(fight);
        fight.getArena().setInUse(false);
        fights.remove(fight.getId());
    }

    // -------------------------------------------------------------------------
    // Spectator
    // -------------------------------------------------------------------------

    public boolean addSpectator(Player spectator, Player target) {
        Fight fight = playerFight.get(target.getUniqueId());
        if (fight == null) return false;
        if (playerFight.containsKey(spectator.getUniqueId())) return false;

        if (restoreEnabled()) snapshotManager.save(spectator);
        fight.getSpectators().add(spectator.getUniqueId());
        spectator.setGameMode(GameMode.SPECTATOR);
        spectator.teleport(target.getLocation());
        showScoreboard(fight, spectator);
        Messages.send(spectator, "info.spectating");
        return true;
    }

    public boolean removeSpectator(Player spectator) {
        for (Fight fight : fights.values()) {
            if (fight.getSpectators().remove(spectator.getUniqueId())) {
                returnSpectator(spectator, getExitLocation(fight));
                removeScoreboard(spectator);
                return true;
            }
        }
        return false;
    }

    public boolean isSpectating(Player player) {
        return getSpectatedFight(player) != null;
    }

    /** The fight this player is watching, or null. */
    public Fight getSpectatedFight(Player player) {
        return fights.values().stream()
                .filter(f -> f.getSpectators().contains(player.getUniqueId()))
                .findFirst().orElse(null);
    }

    // -------------------------------------------------------------------------
    // Giving players back their own state
    // -------------------------------------------------------------------------

    private boolean restoreEnabled() {
        return PvpPlus.getInstance().getPluginConfig().getBoolean(ConfigSetting.RESTORE_INVENTORY);
    }

    private void clearEffects(Player p) {
        for (PotionEffect effect : p.getActivePotionEffects()) p.removePotionEffect(effect.getType());
    }

    /** Removes what fighters dropped, shot or placed, so kit items can't be collected afterwards. */
    private void removeLooseEntities(Fight fight) {
        for (UUID uuid : fight.getLooseEntities()) {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity != null) entity.remove();
        }
        fight.getLooseEntities().clear();

        Arena arena = fight.getArena();
        World world = arena.getPos1().getWorld();
        if (world == null) return;
        world.getNearbyEntities(arena.getBounds().expand(2), entity -> entity instanceof Item
                || entity instanceof Projectile
                || entity instanceof AreaEffectCloud
                || entity instanceof ExperienceOrb).forEach(Entity::remove);
    }

    /** The fight whose players dropped, shot or placed this entity, or null. */
    public Fight getFightOfLoose(Entity entity) {
        for (Fight fight : fights.values()) {
            if (fight.getLooseEntities().contains(entity.getUniqueId())) return fight;
        }
        return null;
    }

    /** Sends a fighter out of the arena with their pre-fight items and state. */
    private void returnPlayer(Player p, Location exit) {
        // Kit items on the cursor or in the crafting grid would otherwise come back after the restore
        p.closeInventory();
        p.setItemOnCursor(null);
        if (snapshotManager.restore(p) == null) {
            // restore_inventory is off (or nothing was saved): old kit-only behaviour
            p.setGameMode(GameMode.SURVIVAL);
            p.getInventory().clear();
            clearEffects(p);
        }
        p.teleport(exit);
    }

    /** Sends a spectator out of the arena with their game mode and flight back. */
    private void returnSpectator(Player p, Location exit) {
        if (snapshotManager.restore(p) == null) {
            p.setGameMode(GameMode.SURVIVAL);
        }
        p.teleport(exit);
    }

    /**
     * Gives a player who joins their pre-fight state back if a backup is still waiting, for
     * example after the server stopped or crashed in the middle of their fight.
     */
    public void restoreOnJoin(Player p) {
        if (isInFight(p) || !snapshotManager.has(p.getUniqueId())) return;
        PlayerSnapshot snapshot = snapshotManager.restore(p);
        if (snapshot == null) return;
        Location exit = PvpPlus.getInstance().getPluginConfig()
                .getLocation(ConfigSetting.HUB_LOCATION)
                .orElse(snapshot.getLocation());
        if (exit != null) p.teleport(exit);
        Messages.send(p, "success.items-restored");
    }

    /** Called when the plugin is disabled: everyone in a fight or spectating gets their state back. */
    public void shutdown() {
        for (Fight fight : new ArrayList<>(fights.values())) {
            fight.cancelActiveTask();
            Location exitLoc = getExitLocation(fight);
            for (UUID uuid : fight.getAllParticipants()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) {
                    returnPlayer(p, exitLoc);
                    removeScoreboard(p);
                }
            }
            for (UUID uuid : fight.getSpectators()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) {
                    returnSpectator(p, exitLoc);
                    removeScoreboard(p);
                }
            }
            fight.getArena().restoreSnapshot();
            removeLooseEntities(fight);
            fight.getArena().setInUse(false);
        }
        fights.clear();
        playerFight.clear();
    }

    // -------------------------------------------------------------------------
    // Scoreboard
    // -------------------------------------------------------------------------

    private void updateScoreboard(Fight fight) {
        for (UUID uuid : fight.getAllParticipants()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) showScoreboard(fight, p);
        }
        for (UUID uuid : fight.getSpectators()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) showScoreboard(fight, p);
        }
    }

    private void showScoreboard(Fight fight, Player player) {
        ScoreboardManager sm = Bukkit.getScoreboardManager();
        Scoreboard sb = sm.getNewScoreboard();

        Objective obj = sb.registerNewObjective(
                "fight", Criteria.DUMMY,
                Messages.getFor(player, "scoreboard.title"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        int line = fight.getTeams().size() + 2;
        setScore(obj, Component.empty(), line--);
        setScore(obj, Messages.getFor(player, "scoreboard.round",
                "round", fight.getCurrentRound(), "rounds", fight.getTotalRounds()), line--);
        setScore(obj, Component.empty(), line--);

        for (FightTeam team : fight.getTeams()) {
            setScore(obj, Messages.getFor(player, "scoreboard.team",
                    "team", team.getName(), "wins", team.getRoundWins()), line--);
        }

        player.setScoreboard(sb);
    }

    private void setScore(Objective obj, Component text, int score) {
        Score s = obj.getScore("line" + score); // entry name must be unique, customName is what's shown
        s.setScore(score);
        s.customName(text);
    }

    private void removeScoreboard(Player player) {
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    // -------------------------------------------------------------------------
    // Fight summary
    // -------------------------------------------------------------------------

    private void sendFightSummary(Fight fight, FightTeam winner) {
        broadcastToFight(fight, "fight.summary-header",
                "team", winner.getName(), "scores", getScoreLine(fight));

        fight.getKillLog().forEach((killerUuid, killed) -> {
            String killerName = getPlayerName(killerUuid);
            String kills = killed.stream()
                    .map(this::getPlayerName)
                    .collect(Collectors.joining(", "));
            broadcastToFight(fight, "fight.summary-kill", "player", killerName, "victims", kills);
        });
        broadcastToFight(fight, "fight.summary-footer");
    }

    private Component getScoreLine(Fight fight) {
        List<Component> scores = fight.getTeams().stream()
                .map(t -> Messages.get("fight.score-entry", "team", t.getName(), "wins", t.getRoundWins()))
                .toList();
        return Component.join(JoinConfiguration.separator(Messages.get("fight.score-separator")), scores);
    }

    private String getPlayerName(UUID uuid) {
        Player p = Bukkit.getPlayer(uuid);
        return p != null ? p.getName() : uuid.toString().substring(0, 8);
    }

    // -------------------------------------------------------------------------
    // Freeze / Unfreeze
    // -------------------------------------------------------------------------

    private void freezePlayer(Player player) {
        // nun here rn
    }

    private void unfreezePlayer(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
    }

    // -------------------------------------------------------------------------
    // Broadcast helpers
    // -------------------------------------------------------------------------

    private void broadcastTitle(Fight fight, String title, String subtitle, int in, int stay, int out,
                                Object... placeholders) {
        Title.Times times = Title.Times.times(
                Duration.ofMillis(in * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(out * 50L)
        );
        for (UUID uuid : fight.getAllParticipants()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.showTitle(Title.title(
                    Messages.getFor(p, title, placeholders), Messages.getFor(p, subtitle, placeholders), times));
        }
        for (UUID uuid : fight.getSpectators()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.showTitle(Title.title(
                    Messages.getFor(p, title, placeholders), Messages.getFor(p, subtitle, placeholders), times));
        }
    }

    private void broadcastSound(Fight fight, Sound sound) {
        for (UUID uuid : fight.getAllParticipants()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.playSound(p.getLocation(), sound, 1f, 1f);
        }
    }

    private void broadcastToFight(Fight fight, String path, Object... placeholders) {
        for (UUID uuid : fight.getAllParticipants()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) Messages.send(p, path, placeholders);
        }
        for (UUID uuid : fight.getSpectators()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) Messages.send(p, path, placeholders);
        }
    }

    // -------------------------------------------------------------------------
    // Lookups
    // -------------------------------------------------------------------------

    public Fight getFight(Player player) { return playerFight.get(player.getUniqueId()); }
    public boolean isInFight(Player player) { return playerFight.containsKey(player.getUniqueId()); }
    public Collection<Fight> getAllFights() { return fights.values(); }

    /** The fight in this arena, or null. */
    public Fight getFightIn(Arena arena) {
        return fights.values().stream()
                .filter(f -> f.getArena().getName().equals(arena.getName()))
                .findFirst().orElse(null);
    }

    private Location getExitLocation(Fight fight) {
        return PvpPlus.getInstance().getPluginConfig()
                .getLocation(ConfigSetting.HUB_LOCATION)
                .orElseGet(() -> fight.getArena().getPos1().clone().add(0, 2, 0));
    }
}