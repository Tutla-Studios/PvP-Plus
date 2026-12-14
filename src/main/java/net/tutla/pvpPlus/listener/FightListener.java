package net.tutla.pvpPlus.listener;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.fight.Fight;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.FightState;
import net.tutla.pvpPlus.queue.QueueManager;
import net.tutla.pvpPlus.util.TextUtil;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

public class FightListener implements Listener {

    private final FightManager fightManager;
    private final QueueManager queueManager;

    public FightListener(FightManager fightManager) {
        this.fightManager = fightManager;
        this.queueManager = PvpPlus.getInstance().getQueueManager();
    }

    // Cancel lethal damage and hand to FightManager instead of death screen
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player killed = event.getEntity();
        Fight fight = fightManager.getFight(killed);
        if (fight == null || fight.getState() != FightState.ACTIVE) return;

        event.setCancelled(true); // Prevents respawn screen, keeps inventory, etc.
        Player killer = killed.getKiller();
        fightManager.handleDeath(killed, killer);
    }

    // Also catch non-player lethal damage (fall, fire, lava, respawn anchors, beds, etc.)
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnvironmentDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player killed)) return;
        if (event instanceof EntityDamageByEntityEvent) return; // handled above
        Fight fight = fightManager.getFight(killed);
        if (fight == null || fight.getState() != FightState.ACTIVE) return;

        double newHealth = killed.getHealth() - event.getFinalDamage();
        if (newHealth <= 0) {
            // This event fires before the game checks for a totem. If the player holds one, let
            // the damage through so the totem can pop; if it can't save them (void, /kill),
            // the game fires PlayerDeathEvent and onDeath above ends the round instead.
            if (holdsTotem(killed)) return;
            event.setCancelled(true);
            fightManager.handleDeath(killed, null);
        }
    }

    private static boolean holdsTotem(Player player) {
        return isTotem(player.getInventory().getItemInMainHand())
                || isTotem(player.getInventory().getItemInOffHand());
    }

    @SuppressWarnings("UnstableApiUsage")
    private static boolean isTotem(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        // Any item with the death_protection component works like a totem, not only the vanilla one
        return item.getType() == Material.TOTEM_OF_UNDYING
                || item.hasData(DataComponentTypes.DEATH_PROTECTION);
    }

    // Block movement during countdown
    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Fight fight = fightManager.getFight(event.getPlayer());
        if (fight == null || fight.getState() != FightState.COUNTDOWN) return;
        // Cancel any XZ movement, allow looking around
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getBlockX() != to.getBlockX() || from.getBlockZ() != to.getBlockZ()
                || from.getBlockY() != to.getBlockY()) {
            event.setTo(from.clone().setDirection(to.getDirection()));
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Fight fight = fightManager.getFight(event.getPlayer());
        if (fight != null && fight.getState() == FightState.COUNTDOWN) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Fight fight = fightManager.getFight(event.getPlayer());
        if (fight != null && fight.getState() == FightState.COUNTDOWN) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        Fight fight = fightManager.getFight(p);
        if (fight != null && fight.getState() == FightState.COUNTDOWN) {
            event.setCancelled(true);
        }
    }

    // Spectator arena boundary enforcement
    @EventHandler
    public void onSpectatorMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!fightManager.isSpectating(player)) return;

        Fight fight = null;
        for (var f : fightManager.getAllFights()) {
            if (f.getSpectators().contains(player.getUniqueId())) { fight = f; break; }
        }
        if (fight == null) return;

        Arena arena = fight.getArena();
        Location to = event.getTo();
        if (to == null) return;

        // Keep spectator inside the arena cuboid
        double minX = Math.min(arena.getPos1().getX(), arena.getPos2().getX()) - 1;
        double minY = Math.min(arena.getPos1().getY(), arena.getPos2().getY()) - 1;
        double minZ = Math.min(arena.getPos1().getZ(), arena.getPos2().getZ()) - 1;
        double maxX = Math.max(arena.getPos1().getX(), arena.getPos2().getX()) + 1;
        double maxY = Math.max(arena.getPos1().getY(), arena.getPos2().getY()) + 5;
        double maxZ = Math.max(arena.getPos1().getZ(), arena.getPos2().getZ()) + 1;

        if (to.getX() < minX || to.getX() > maxX ||
                to.getY() < minY || to.getY() > maxY ||
                to.getZ() < minZ || to.getZ() > maxZ) {
            event.setCancelled(true);
        }
    }

    // Handle player disconnecting mid-fight: they forfeit and get their own items back.
    // (Treating it as a round death left them stuck in the fight and in spectator mode,
    // with the kit in their inventory, when they rejoined.)
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Fight fight = fightManager.getFight(player);
        if (fight != null) {
            fightManager.leaveFight(player);
        }
        if (fightManager.isSpectating(player)) {
            fightManager.removeSpectator(player);
        }
        queueManager.checkAndLeave(player);
    }

    // Give back items saved before a fight that never finished (e.g. the server stopped or crashed)
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(PvpPlus.getInstance(), () -> {
            if (player.isOnline()) fightManager.restoreOnJoin(player);
        });
    }
}