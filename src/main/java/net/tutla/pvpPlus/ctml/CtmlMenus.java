package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.duel.DuelManager;
import net.tutla.pvpPlus.gui.ArenaSelectGui;
import net.tutla.pvpPlus.gui.DuelGui;
import net.tutla.pvpPlus.gui.KitSelectGui;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.queue.QueueManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * The menus as CTML windows. Only call these when CtmlFiles.isInstalled().
 * The open methods return false if there is nothing to show, so the inventory menu can be used instead.
 */
public final class CtmlMenus {
    private CtmlMenus() {}

    public static boolean openQueue(Player player, QueueManager queueManager, KitManager kitManager) {
        CtmlPage page = CtmlPage.load(CtmlPageType.QUEUE, player);
        if (page == null) return false;
        addKits(page, sortedKits(kitManager), queueManager, kit -> {
            close(player);
            QueueGui.join(player, kit, queueManager);
        });
        open(player, CtmlPageType.QUEUE, page);
        return true;
    }

    public static boolean openKitSelect(Player player, KitManager kitManager, Consumer<Kit> onSelect) {
        CtmlPage page = CtmlPage.load(CtmlPageType.KIT_SELECT, player);
        if (page == null) return false;
        addKits(page, sortedKits(kitManager), PvpPlus.getInstance().getQueueManager(), onSelect);
        open(player, CtmlPageType.KIT_SELECT, page);
        return true;
    }

    public static boolean openArenaSelect(Player player, ArenaManager arenaManager, Consumer<Arena> onSelect) {
        CtmlPage page = CtmlPage.load(CtmlPageType.ARENA_SELECT, player);
        if (page == null) return false;
        List<Arena> arenas = arenaManager.getAllArenas().stream()
                .sorted(Comparator.comparing(Arena::getName))
                .toList();
        for (int i = 0; i < arenas.size(); i++) {
            Arena arena = arenas.get(i);
            String row = "arena." + i + ".";
            page.put(row + "name", arena.getName());
            page.put(row + "icon", arena.isInUse() ? "minecraft:bedrock" : "minecraft:grass_block");
            page.put(row + "status", Messages.getPlain(arena.isInUse() ? "ctml.in-use" : "ctml.available"));
            page.put(row + "spawns1", arena.getTeam1Spawns().size());
            page.put(row + "spawns2", arena.getTeam2Spawns().size());
            page.put(row + "select", "select." + i);
            page.on("select." + i, () -> {
                if (!arena.isInUse()) onSelect.accept(arena);
            });
        }
        page.addRows(arenas.size());
        open(player, CtmlPageType.ARENA_SELECT, page);
        return true;
    }

    public static boolean openDuel(Player player, DuelGui.DuelConfig config,
                                   DuelManager duelManager, KitManager kitManager) {
        CtmlPage page = CtmlPage.load(CtmlPageType.DUEL, player);
        if (page == null) return false;

        DuelGui.DuelConfig[] current = {config};
        showDuel(page, config);
        page.on("rounds-up", () -> {
            current[0] = current[0].addRounds(1);
            showDuel(page, current[0]);
        });
        page.on("rounds-down", () -> {
            current[0] = current[0].addRounds(-1);
            showDuel(page, current[0]);
        });
        page.on("change-kit", () -> KitSelectGui.open(player, kitManager, 0,
                kit -> DuelGui.openWith(player, current[0].withKit(kit), duelManager, kitManager)));
        page.on("change-arena", () -> ArenaSelectGui.open(player, PvpPlus.getInstance().getArenaManager(), 0,
                arena -> DuelGui.openWith(player, current[0].withArena(arena), duelManager, kitManager)));
        page.on("start", () -> {
            if (current[0].kit() == null) return;
            close(player);
            DuelGui.start(player, current[0], duelManager);
        });
        open(player, CtmlPageType.DUEL, page);
        return true;
    }

    private static void showDuel(CtmlPage page, DuelGui.DuelConfig config) {
        page.put("duel.kit", config.kit() != null ? config.kit().getName() : Messages.getPlain("ctml.no-kit"));
        page.put("duel.icon", icon(config.kit()));
        page.put("duel.rounds", config.rounds());
        page.put("duel.arena", config.arena() != null ? config.arena().getName() : Messages.getPlain("ctml.any-arena"));
        page.put("duel.opponent", config.target() != null
                ? config.target().getName()
                : config.prebuiltType().name());
    }

    public static void close(Player player) {
        CraftytmlPaper.windows().close(player);
    }

    private static void open(Player player, CtmlPageType type, CtmlPage page) {
        page.on("close", () -> close(player));
        CraftytmlPaper.windows().open(player, "pvpplus-" + type.fileName, page.tree(), page.ctx());
    }

    // -------------------------------------------------------------------------
    // Kit rows, shared with the hologram
    // -------------------------------------------------------------------------

    static List<Kit> sortedKits(KitManager kitManager) {
        return kitManager.getServerKits().stream()
                .sorted(Comparator.comparing(Kit::getName))
                .toList();
    }

    static void addKits(CtmlPage page, List<Kit> kits, QueueManager queueManager, Consumer<Kit> onSelect) {
        for (int i = 0; i < kits.size(); i++) {
            Kit kit = kits.get(i);
            String row = "kit." + i + ".";
            page.put(row + "name", kit.getName());
            page.put(row + "icon", icon(kit));
            page.put(row + "rounds", kit.getDefaultRounds());
            page.put(row + "waiting", queueManager.getQueueSize(kit.getName()));
            page.put(row + "select", "select." + i);
            page.on("select." + i, () -> onSelect.accept(kit));
        }
        page.addRows(kits.size());
    }

    /** What an img needs as its src to show the kit's icon. */
    static String icon(Kit kit) {
        if (kit == null || !kit.hasIcon()) return Material.IRON_SWORD.getKey().toString();
        ItemMeta meta = kit.getIcon().getItemMeta();
        return meta != null && meta.hasItemModel()
                ? String.valueOf(meta.getItemModel())
                : kit.getIcon().getType().getKey().toString();
    }
}
