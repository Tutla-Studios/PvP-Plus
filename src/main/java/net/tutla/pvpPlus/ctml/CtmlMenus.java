package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.render.CTMLWindow;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.duel.DuelManager;
import net.tutla.pvpPlus.gui.ArenaSelectGui;
import net.tutla.pvpPlus.gui.DuelGui;
import net.tutla.pvpPlus.gui.GuiManager;
import net.tutla.pvpPlus.gui.KitSelectGui;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.gui.menu.CustomQueueMenu;
import net.tutla.pvpPlus.gui.menu.KitSettingsMenu;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.gui.menu.MyKitsMenu;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.queue.CustomQueue;
import net.tutla.pvpPlus.queue.QueueManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * The menus as CTML windows. Only call these when CtmlFiles.isInstalled().
 * The open methods return false if there is nothing to show, so the inventory menu can be used instead.
 */
public final class CtmlMenus {
    // CraftyTML's own size, but 1.5 blocks away instead of 2.5
    private static final CTMLWindow.Frame FRAME = new CTMLWindow.Frame(
            CTMLWindow.Frame.DEFAULT.width(), CTMLWindow.Frame.DEFAULT.height(),
            CTMLWindow.Frame.DEFAULT.blocksPerPixel(), 1.5);

    private CtmlMenus() {}

    /** The queue is the normal or the ranked one. */
    public static boolean openQueue(Player player, QueueManager queueManager, KitManager kitManager) {
        CtmlPage page = CtmlPage.load(CtmlPageType.QUEUE, player);
        if (page == null) return false;
        PvpPlus plugin = PvpPlus.getInstance();
        boolean ranked = queueManager == plugin.getRankedQueue();
        page.put("title", Messages.getPlain(ranked ? "ctml.ranked-title" : "ctml.queue-title"));
        page.put("show-tabs", QueueGui.hasTabs() ? "" : "hidden");
        page.put("show-normal", ranked ? "hidden" : "");
        page.put("show-ranked", ranked ? "" : "hidden");
        page.on("tab-normal", () -> QueueGui.open(player, plugin.getQueueManager(), kitManager));
        page.on("tab-ranked", () -> QueueGui.open(player, plugin.getRankedQueue(), kitManager));
        List<KitRow> rows = new ArrayList<>();
        for (Kit kit : sortedKits(kitManager)) {
            rows.add(new KitRow(kit, queueManager.getQueueSize(kit.getName()), () -> {
                close(player);
                QueueGui.join(player, kit, queueManager);
            }, () -> new KitViewMenu(player, kit, () -> QueueGui.open(player, queueManager, kitManager)).open(),
                    rating(player, kit, queueManager)));
        }
        if (PlayerKits.isEnabled() && !ranked) rows.add(customRow(player));
        addKits(page, rows);
        open(player, CtmlPageType.QUEUE, page);
        return true;
    }

    public static boolean openKitSelect(Player player, List<Kit> kits, Consumer<Kit> onSelect) {
        CtmlPage page = CtmlPage.load(CtmlPageType.KIT_SELECT, player);
        if (page == null) return false;
        QueueManager queueManager = PvpPlus.getInstance().getQueueManager();
        addKits(page, kits.stream().map(kit -> new KitRow(kit,
                kit.isPlayerMade() ? 0 : queueManager.getQueueSize(kit.getName()),
                () -> onSelect.accept(kit),
                () -> new KitViewMenu(player, kit, () -> KitSelectGui.openFrom(player, kits, 0, onSelect)).open()
        )).toList());
        open(player, CtmlPageType.KIT_SELECT, page);
        return true;
    }

    public static boolean openMyKits(Player player) {
        CtmlPage page = CtmlPage.load(CtmlPageType.MY_KITS, player);
        if (page == null) return false;
        List<Kit> kits = List.copyOf(PvpPlus.getInstance().getPlayerKits().list(player));
        List<KitRow> rows = new ArrayList<>();
        for (int i = 0; i < kits.size(); i++) {
            Kit kit = kits.get(i);
            page.put("kit." + i + ".copy", "copy." + i);
            page.put("kit." + i + ".delete", "delete." + i);
            page.on("copy." + i, () -> MyKitsMenu.duplicate(player, kit));
            page.on("delete." + i, () -> MyKitsMenu.askDelete(player, kit));
            rows.add(new KitRow(kit, 0, () -> KitSettingsMenu.show(player, kit), () -> MyKitsMenu.view(player, kit)));
        }
        page.put("count", kits.size());
        page.put("max", MyKitsMenu.max());
        page.on("new", () -> MyKitsMenu.createEmpty(player));
        page.on("layouts", () -> MyKitsMenu.chooseLayout(player));
        page.on("copy-kit", () -> MyKitsMenu.chooseCopy(player));
        addKits(page, rows);
        open(player, CtmlPageType.MY_KITS, page);
        return true;
    }

    public static boolean openKitSettings(Player player, Kit kit) {
        CtmlPage page = CtmlPage.load(CtmlPageType.KIT_SETTINGS, player);
        if (page == null) return false;
        page.put("kit.name", kit.getName());
        page.put("kit.icon", icon(kit));
        page.put("kit.rounds", kit.getDefaultRounds());
        page.on("rounds-up", () -> {
            KitSettingsMenu.addRounds(player, kit, 1);
            page.put("kit.rounds", kit.getDefaultRounds());
        });
        page.on("rounds-down", () -> {
            KitSettingsMenu.addRounds(player, kit, -1);
            page.put("kit.rounds", kit.getDefaultRounds());
        });
        page.on("contents", () -> KitSettingsMenu.editContents(player, kit));
        page.on("change-icon", () -> KitSettingsMenu.chooseIcon(player, kit));
        page.on("view", () -> KitSettingsMenu.view(player, kit));
        page.on("back", () -> MyKitsMenu.show(player));
        open(player, CtmlPageType.KIT_SETTINGS, page);
        return true;
    }

    public static boolean openCustomQueue(Player player) {
        CtmlPage page = CtmlPage.load(CtmlPageType.CUSTOM_QUEUE, player);
        if (page == null) return false;
        CustomQueue queue = PvpPlus.getInstance().getCustomQueue();
        List<CustomQueue.Proposal> proposals = queue.getProposals();
        for (int i = 0; i < proposals.size(); i++) {
            CustomQueue.Proposal proposal = proposals.get(i);
            String row = "proposal." + i + ".";
            page.put(row + "player", proposal.playerName());
            page.put(row + "kit", proposal.kit().getName());
            page.put(row + "icon", icon(proposal.kit()));
            page.put(row + "rounds", proposal.kit().getDefaultRounds());
            page.put(row + "show-join", proposal.player().equals(player.getUniqueId()) ? "hidden" : "");
            page.put(row + "join", "join." + i);
            page.put(row + "view", "view." + i);
            page.on("join." + i, () -> {
                if (!queue.join(player, proposal)) CustomQueueMenu.show(player); // shows who is still waiting
            });
            page.on("view." + i, () -> CustomQueueMenu.view(player, proposal));
        }
        page.addRows(proposals.size());
        page.put("propose-label", Messages.getPlain(queue.isWaiting(player) ? "ctml.withdraw" : "ctml.propose"));
        page.on("propose", () -> {
            if (queue.isWaiting(player)) {
                queue.withdraw(player);
                CustomQueueMenu.show(player);
            } else {
                CustomQueueMenu.choosePropose(player);
            }
        });
        page.on("refresh", () -> CustomQueueMenu.show(player));
        open(player, CtmlPageType.CUSTOM_QUEUE, page);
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

    static void open(Player player, CtmlPageType type, CtmlPage page) {
        page.on("close", () -> close(player));
        if (GuiManager.hasMenu(player)) player.closeInventory();
        CraftytmlPaper.windows().open(player, "pvpplus-" + type.fileName, page.tree(), page.ctx(), FRAME);
    }

    // -------------------------------------------------------------------------
    // Kit rows, shared with the hologram
    // -------------------------------------------------------------------------

    static List<Kit> sortedKits(KitManager kitManager) {
        return kitManager.getServerKits().stream()
                .sorted(Comparator.comparing(Kit::getName))
                .toList();
    }

    /** One row in a list of kits. The kit is null for the row that leads to the custom queue. */
    record KitRow(Kit kit, int waiting, Runnable select, Runnable view, String rating) {
        KitRow(Kit kit, int waiting, Runnable select, Runnable view) {
            this(kit, waiting, select, view, "");
        }
    }

    /** The player's Elo and league with a kit, or nothing if the queue isn't ranked. */
    static String rating(Player player, Kit kit, QueueManager queueManager) {
        PvpPlus plugin = PvpPlus.getInstance();
        if (queueManager != plugin.getRankedQueue()) return "";
        int elo = plugin.getRankedManager().eloOrStart(player.getUniqueId(), kit.getName());
        return plugin.getRankedManager().describe(elo, kit.getName());
    }

    static KitRow customRow(Player player) {
        return new KitRow(null, PvpPlus.getInstance().getCustomQueue().size(),
                () -> CustomQueueMenu.show(player), () -> {});
    }

    static void addKits(CtmlPage page, List<KitRow> rows) {
        for (int i = 0; i < rows.size(); i++) {
            KitRow row = rows.get(i);
            Kit kit = row.kit();
            String prefix = "kit." + i + ".";
            page.put(prefix + "name", kit != null ? kit.getName() : Messages.getPlain("ctml.custom"));
            page.put(prefix + "icon", kit != null ? icon(kit) : "minecraft:crafting_table");
            page.put(prefix + "rounds", kit != null ? kit.getDefaultRounds() : "-");
            page.put(prefix + "waiting", row.waiting());
            page.put(prefix + "rating", row.rating());
            page.put(prefix + "owner", kit != null && kit.isPlayerMade() ? Messages.getPlain("ctml.yours") : "");
            page.put(prefix + "show-view", kit != null ? "" : "hidden");
            page.put(prefix + "select", "select." + i);
            page.put(prefix + "view", "view." + i);
            page.on("select." + i, row.select());
            page.on("view." + i, row.view());
        }
        page.addRows(rows.size());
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
