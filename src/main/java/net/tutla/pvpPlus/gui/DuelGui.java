package net.tutla.pvpPlus.gui;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.duel.DuelManager;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.party.Party;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class DuelGui {

    // State held per-player while the GUI is open
    public record DuelConfig(
            Kit kit, Arena arena, int rounds,
            Player target, boolean enemyIsTeam,
            List<FightTeam> prebuiltTeams, FightType prebuiltType  // null for normal duels
    ) {}

    public static void openForTeams(Player player, DuelManager duelManager,
                                    KitManager kitManager,
                                    List<FightTeam> teams, FightType type) {
        Kit defaultKit = kitManager.getServerKits().stream().findFirst().orElse(null);
        DuelConfig config = new DuelConfig(
                defaultKit, null,
                defaultKit != null ? defaultKit.getDefaultRounds() : 3,
                null, false,
                teams, type
        );
        openWith(player, config, duelManager, kitManager);
    }

    public static void open(Player player, DuelManager duelManager,
                            KitManager kitManager, Player target, boolean enemyIsTeam) {
        Kit defaultKit = kitManager.getServerKits().stream().findFirst().orElse(null);
        DuelConfig config = new DuelConfig(
                defaultKit, null,
                defaultKit != null ? defaultKit.getDefaultRounds() : 3,
                target, enemyIsTeam,
                null, null  // no prebuilt teams
        );
        openWith(player, config, duelManager, kitManager);
    }

    private static void openWith(Player player, DuelConfig config,
                                 DuelManager duelManager, KitManager kitManager) {
        Inventory inv = Bukkit.createInventory(null, 27,
                Messages.get("gui.duel.title"));

        // Slot 11 — Kit selector
        inv.setItem(11, makeKitItem(config.kit()));

        // Slot 13 — Rounds
        inv.setItem(13, makeRoundsItem(config.rounds()));

        // Slot 15 — Arena selector
        inv.setItem(15, makeArenaItem(config.arena()));

        // Slot 22 — Send challenge
        inv.setItem(22, makeSendItem(config));

        player.openInventory(inv);
        GuiManager.register(player, new DuelGuiHandler(config, duelManager, kitManager));
    }

    private static ItemStack makeKitItem(Kit kit) {
        ItemStack item = kit != null && kit.hasIcon()
                ? kit.getIcon().clone() : new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get("gui.duel.kit",
                "kit", kit != null ? kit.getName() : Messages.get("gui.duel.kit-none")));
        meta.lore(Messages.getLines("gui.duel.kit-lore"));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeRoundsItem(int rounds) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get("gui.duel.rounds", "rounds", rounds));
        meta.lore(Messages.getLines("gui.duel.rounds-lore"));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeArenaItem(Arena arena) {
        ItemStack item = new ItemStack(arena != null ? Material.GRASS_BLOCK : Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get("gui.duel.arena",
                "arena", arena != null ? arena.getName() : Messages.get("gui.duel.arena-auto")));
        meta.lore(Messages.getLines("gui.duel.arena-lore"));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeSendItem(DuelConfig config) {
        boolean ready = config.kit() != null &&
                (config.target() != null || config.prebuiltTeams() != null);
        ItemStack item = new ItemStack(ready ? Material.LIME_CONCRETE : Material.RED_CONCRETE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get(ready ? "gui.duel.start" : "gui.duel.start-no-kit"));
        if (config.prebuiltTeams() != null) {
            meta.lore(Messages.getLines("gui.duel.start-lore-teams",
                    "count", config.prebuiltTeams().size(), "type", config.prebuiltType().name()));
        } else if (config.target() != null) {
            meta.lore(Messages.getLines("gui.duel.start-lore-player", "player", config.target().getName()));
        }
        item.setItemMeta(meta);
        return item;
    }

    public record DuelGuiHandler(
            DuelConfig config, DuelManager duelManager, KitManager kitManager
    ) implements GuiHandler {
        @Override
        public void onClick(InventoryClickEvent event) {
            event.setCancelled(true);
            Player player = (Player) event.getWhoClicked();
            int slot = event.getRawSlot();

            switch (slot) {
                case 11 ->
                        KitSelectGui.open(player, kitManager, 0, kit -> {
                            DuelConfig updated = new DuelConfig(kit, config.arena(),
                                    kit.getDefaultRounds(), config.target(), config.enemyIsTeam(),
                                    config.prebuiltTeams(), config.prebuiltType());
                            openWith(player, updated, duelManager, kitManager);
                        });
                case 13 -> {
                    int delta = event.getClick() == ClickType.RIGHT ? -1 : 1;
                    int newRounds = Math.max(1, Math.min(99, config.rounds() + delta));
                    DuelConfig updated = new DuelConfig(config.kit(), config.arena(),
                            newRounds, config.target(), config.enemyIsTeam(),
                            config.prebuiltTeams(), config.prebuiltType());
                    openWith(player, updated, duelManager, kitManager);
                }
                case 15 -> {
                    ArenaSelectGui.open(player, PvpPlus.getInstance().getArenaManager(), 0, arena -> {
                        DuelConfig updated = new DuelConfig(config.kit(), arena,
                                config.rounds(), config.target(), config.enemyIsTeam(),
                                config.prebuiltTeams(), config.prebuiltType());
                        openWith(player, updated, duelManager, kitManager);
                    });
                }
                case 22 -> {
                    if (config.kit() == null) return;
                    player.closeInventory();

                    if (config.prebuiltTeams() != null) {
                        Arena arena = config.arena() != null
                                ? config.arena()
                                : PvpPlus.getInstance().getArenaManager().getAvailableArena().orElse(null);

                        if (arena == null) {
                            Messages.send(player, "error.no-arena");
                            return;
                        }

                        boolean started = PvpPlus.getInstance().getFightManager().startFight(
                                config.prebuiltType(),
                                config.prebuiltTeams(),
                                arena, config.kit(), config.rounds());

                        if (started) {
                            Messages.send(player, "success.fight-started");
                        } else {
                            Messages.send(player, "error.fight-start-failed");
                        }
                        return;
                    }

                    if (config.enemyIsTeam()) {
                        Party myParty = PvpPlus.getInstance().getPartyManager().getParty(player);
                        if (myParty == null) {
                            Messages.send(player, "error.not-in-party");
                            return;
                        }

                        Arena arena = config.arena() != null
                                ? config.arena()
                                : PvpPlus.getInstance().getArenaManager().getAvailableArena().orElse(null);

                        if (arena == null) {
                            Messages.send(player, "error.no-arena");
                            return;
                        }

                        // config.target() is the enemy leader — send the challenge with full config
                        var result = PvpPlus.getInstance().getPartyManager().sendDuel(
                                player,
                                config.target().getName(),
                                config.kit(),
                                arena,
                                config.rounds()
                        );

                        switch (result) {
                            case SENT -> {
                                Party challenged = PvpPlus.getInstance().getPartyManager().getParty(config.target());
                                PvpPlus.getInstance().getPartyManager().broadcastToParty(challenged,
                                        "party.duel-received",
                                        "player", player.getName(),
                                        "kit", config.kit().getName(),
                                        "rounds", config.rounds());
                                Messages.send(player, "success.party-duel-sent");
                            }
                            case NOT_IN_PARTY ->
                                    Messages.send(player, "error.not-in-party");
                            case NOT_LEADER ->
                                    Messages.send(player, "error.leader-only");
                            case TARGET_NOT_FOUND ->
                                    Messages.send(player, "error.target-not-in-party");
                            case ALREADY_PENDING ->
                                    Messages.send(player, "error.already-pending", "type", Messages.get("words.party-duel"));
                        }
                        return;
                    } else {
                        Player target = config.target();
                        if (target == null) return;
                        var result = duelManager.sendDuel(player, target, config.kit(), config.arena(), config.rounds());
                        switch (result) {
                            case SENT -> {
                                Messages.send(player, "success.duel-sent", "player", target.getName());
                                Messages.send(target, "duel.received",
                                        "player", player.getName(),
                                        "kit", config.kit().getName(),
                                        "rounds", config.rounds());
                            }
                            case SELF_DUEL ->
                                    Messages.send(player, "error.self-target");
                            case TARGET_BUSY ->
                                    Messages.send(player, "error.target-in-fight");
                            case SENDER_BUSY ->
                                    Messages.send(player, "error.in-fight");
                            case REQUESTS_DISABLED ->
                                    Messages.send(player, "error.duels-disabled");
                            case ALREADY_PENDING ->
                                    Messages.send(player, "error.already-pending", "type", Messages.get("words.duel"));
                            case NO_ARENA ->
                                    Messages.send(player, "error.no-arena");
                        }
                    }
                }
            }
        }
    }
}