package net.tutla.pvpPlus.listener;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.fight.Fight;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.FightState;
import net.tutla.pvpPlus.stats.FightStats;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.*;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.BlockInventoryHolder;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class FightListener implements Listener {

    private final FightManager fightManager;

    public FightListener(FightManager fightManager) {
        this.fightManager = fightManager;
    }

    // Nobody can be hurt during the countdown or after a round is won. A death there would be a
    // normal one, with a respawn screen, because rounds only handle deaths while they are active.
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamageOutsideRound(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Fight fight = fightManager.getFight(player);
        if (fight != null && fight.getState() != FightState.ACTIVE) event.setCancelled(true);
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
            if (fight.getStats() != null) {
                fight.getStats().damage(killed.getUniqueId(), null, killed.getHealth(), false);
            }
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

    // -------------------------------------------------------------------------
    // Statistics
    // -------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void countDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player damaged)) return;
        FightStats stats = activeStats(damaged);
        if (stats == null) return;
        // Hearts from golden apples count too. The rest of a lethal hit doesn't.
        double amount = Math.min(event.getFinalDamage() + absorbed(event),
                damaged.getHealth() + damaged.getAbsorptionAmount());
        if (amount <= 0) return; // blocked with a shield
        Entity direct = event.getDamageSource().getDirectEntity();
        boolean hit = (direct instanceof Player || direct instanceof Projectile)
                && event.getCause() != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK;
        Entity attacker = event.getDamageSource().getCausingEntity(); // who shot the arrow or blew up the crystal
        stats.damage(damaged.getUniqueId(), attacker == null ? null : attacker.getUniqueId(), amount, hit);
    }

    @SuppressWarnings("deprecation") // there is no other way to get this
    private static double absorbed(EntityDamageEvent event) {
        EntityDamageEvent.DamageModifier absorption = EntityDamageEvent.DamageModifier.ABSORPTION;
        return event.isApplicable(absorption) ? -event.getDamage(absorption) : 0;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void countTotem(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        FightStats stats = activeStats(player);
        if (stats != null) stats.totem(player.getUniqueId());
    }

    private FightStats activeStats(Player player) {
        Fight fight = fightManager.getFight(player);
        return fight == null || fight.getState() != FightState.ACTIVE ? null : fight.getStats();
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

    // -------------------------------------------------------------------------
    // Keeping kit items inside the fight
    // -------------------------------------------------------------------------

    private void track(Player player, Entity entity) {
        Fight fight = player == null ? null : fightManager.getFight(player);
        if (fight != null) fight.getLooseEntities().add(entity.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        track(event.getPlayer(), event.getItemDrop());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockDrop(BlockDropItemEvent event) {
        for (Item item : event.getItems()) track(event.getPlayer(), item);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Player player) track(player, event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityPlace(EntityPlaceEvent event) {
        track(event.getPlayer(), event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        track(event.getPlayer(), event.getEntity());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        Fight fight = fightManager.getFightOfLoose(event.getItem());
        if (fight != null && !isIn(fight, event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArrowPickup(PlayerPickupArrowEvent event) {
        Fight fight = fightManager.getFightOfLoose(event.getArrow());
        if (fight != null && !isIn(fight, event.getPlayer())) event.setCancelled(true);
    }

    private boolean isIn(Fight fight, Entity entity) {
        return entity instanceof Player player && fightManager.getFight(player) == fight;
    }

    // Ender chests keep their items after any fight. With a custom kit, other containers are closed
    // too, except shulker boxes, which are part of kits and removed with the arena's blocks.
    @EventHandler(ignoreCancelled = true)
    public void onOpenContainer(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        Fight fight = fightManager.getFight(player);
        if (fight == null) return;
        if (event.getInventory().getType() == InventoryType.ENDER_CHEST) {
            event.setCancelled(true);
            return;
        }
        if (!fight.getKit().isPlayerMade() || event.getInventory().getType() == InventoryType.SHULKER_BOX) return;
        InventoryHolder holder = event.getInventory().getHolder(false);
        if (holder instanceof BlockInventoryHolder || holder instanceof DoubleChest
                || holder instanceof Entity && !(holder instanceof Player)) {
            event.setCancelled(true);
        }
    }

    // Blocks outside the arena aren't restored, so custom kit items can't be placed or put in them
    @EventHandler(ignoreCancelled = true)
    public void onUseBlock(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || !event.getAction().isRightClick()) return;
        Fight fight = customKitFight(event.getPlayer());
        if (fight != null && !fight.getArena().contains(event.getClickedBlock().getLocation().add(0.5, 0.5, 0.5))) {
            event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlaceOutside(BlockPlaceEvent event) {
        Fight fight = customKitFight(event.getPlayer());
        if (fight != null && !fight.getArena().contains(event.getBlock().getLocation().add(0.5, 0.5, 0.5))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onUseItemFrame(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof ItemFrame) && !(event.getRightClicked() instanceof Allay)) return;
        if (customKitFight(event.getPlayer()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onUseArmorStand(PlayerArmorStandManipulateEvent event) {
        if (customKitFight(event.getPlayer()) != null) event.setCancelled(true);
    }

    private Fight customKitFight(Player player) {
        Fight fight = fightManager.getFight(player);
        return fight != null && fight.getKit().isPlayerMade() ? fight : null;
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
        PvpPlus.getInstance().leaveKitQueues(player);
        PvpPlus.getInstance().getCustomQueue().withdraw(player);
        PvpPlus.getInstance().getPlayerKits().unload(player);
        PvpPlus.getInstance().getKitLayouts().unload(player);
        PvpPlus.getInstance().getStatsManager().forget(player);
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