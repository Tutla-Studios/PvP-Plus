package net.tutla.pvpPlus;

import net.tutla.pvpPlus.arena.ArenaSerializer;
import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSystem;
import net.tutla.pvpPlus.config.PluginConfig;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.duel.DuelManager;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.SnapshotManager;
import net.tutla.pvpPlus.gui.GuiManager;
import net.tutla.pvpPlus.hologram.HologramManager;
import net.tutla.pvpPlus.kit.KitLayouts;
import net.tutla.pvpPlus.kit.KitSerializer;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.queue.CustomQueue;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.listener.EventListeners;
import net.tutla.pvpPlus.listener.FightListener;
import net.tutla.pvpPlus.listener.PartyChatListener;
import net.tutla.pvpPlus.party.PartyManager;
import net.tutla.pvpPlus.placeholder.PvpPlusExpansion;
import net.tutla.pvpPlus.queue.QueueManager;
import net.tutla.pvpPlus.queue.RankedQueue;
import net.tutla.pvpPlus.queue.TierQueue;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.RatingStore;
import net.tutla.pvpPlus.rating.TierManager;
import net.tutla.pvpPlus.stats.StatsManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class PvpPlus extends JavaPlugin {
    private static PvpPlus instance;
    private final CommandSystem commandSystem = new CommandSystem();
    private PluginConfig pluginConfig;

    private final ArenaSerializer serializer = new ArenaSerializer(getDataFolder(), getLogger());
    private final ArenaManager arenaManager = new ArenaManager(serializer);
    private final PartyManager partyManager = new PartyManager();
    private final KitSerializer kitSerializer = new KitSerializer(getDataFolder(), getLogger());
    private final KitManager kitManager = new KitManager(kitSerializer);
    private final SnapshotManager snapshotManager = new SnapshotManager(getDataFolder(), getLogger());
    private final FightManager fightManager = new FightManager(this, arenaManager, kitManager, snapshotManager);
    private final QueueManager queueManager = new QueueManager(fightManager, arenaManager);
    private final DuelManager duelManager = new DuelManager(this, fightManager, arenaManager);
    private final CustomQueue customQueue = new CustomQueue(fightManager, arenaManager);
    private final PlayerKits playerKits = new PlayerKits(getDataFolder(), kitSerializer, getLogger());
    private final KitLayouts kitLayouts = new KitLayouts(getDataFolder(), getLogger());
    private final StatsManager statsManager = new StatsManager(this);
    private final RatingStore ratingStore = new RatingStore(statsManager);
    private final RankedManager rankedManager = new RankedManager(ratingStore);
    private final TierManager tierManager = new TierManager(ratingStore, fightManager, arenaManager);
    private final RankedQueue rankedQueue = new RankedQueue(fightManager, arenaManager, rankedManager);
    private final TierQueue tierQueue = new TierQueue(fightManager, arenaManager);
    private final HologramManager hologramManager = new HologramManager(this);

    // access functions
    public static PvpPlus getInstance() {
        return instance;
    }

    public ArenaManager getArenaManager(){
        return arenaManager;
    }
    public KitManager getKitManager() {
        return kitManager;
    }
    public PartyManager getPartyManager(){
        return partyManager;
    }
    public FightManager getFightManager(){
        return fightManager;
    }
    public QueueManager getQueueManager(){
        return queueManager;
    }
    public DuelManager getDuelManager(){
        return duelManager;
    }
    public CustomQueue getCustomQueue(){
        return customQueue;
    }
    public KitLayouts getKitLayouts(){
        return kitLayouts;
    }
    public PlayerKits getPlayerKits(){
        return playerKits;
    }
    public HologramManager getHologramManager(){
        return hologramManager;
    }
    public StatsManager getStatsManager(){
        return statsManager;
    }
    public RatingStore getRatingStore(){
        return ratingStore;
    }
    public RankedManager getRankedManager(){
        return rankedManager;
    }
    public TierManager getTierManager(){
        return tierManager;
    }
    public RankedQueue getRankedQueue(){
        return rankedQueue;
    }
    public TierQueue getTierQueue(){
        return tierQueue;
    }
    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    /** Leaves the normal, ranked and tier test queue, but not the custom queue. */
    public void leaveKitQueues(Player player) {
        queueManager.checkAndLeave(player);
        rankedQueue.checkAndLeave(player);
        tierQueue.checkAndLeave(player);
    }

    public void onSettingsChanged() {
        if (!PlayerKits.isEnabled()) customQueue.clear();
        if (!RankedManager.isEnabled()) rankedQueue.clear();
        if (!TierManager.isEnabled()) tierQueue.clear();
        statsManager.clearBoards();
        loadRatings();
        hologramManager.respawnAll();
    }

    /** Reads the leagues and tiers from the config, and the ratings from stats.db if they are needed. */
    private void loadRatings() {
        rankedManager.reload();
        tierManager.reload();
        if (RankedManager.isEnabled() || TierManager.isEnabled()) ratingStore.load();
    }

    private boolean hasPlaceholderApi() {
        return getServer().getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    // actual shi
    @Override
    public void onEnable() {
        instance = this;
        pluginConfig = new PluginConfig(this);

        kitManager.loadAll();
        arenaManager.loadAll();
        loadRatings();
        commandSystem.initialise();
        if (CtmlFiles.isInstalled()) CtmlFiles.copyExamples();
        hologramManager.enable();
        if (hasPlaceholderApi()) PvpPlusExpansion.enable(this);


        getServer().getPluginManager().registerEvents(new EventListeners(), this);
        getServer().getPluginManager().registerEvents(new PartyChatListener(partyManager), this);
        getServer().getPluginManager().registerEvents(new FightListener(fightManager), this);
        getServer().getPluginManager().registerEvents(new GuiManager(), this);

        getServer().getScheduler().runTaskTimer(this, () -> {
            queueManager.tick();
            rankedQueue.tick();
        }, 20L, 20L);

        getLogger().info("PvP Plugin Loaded!");

        new BukkitRunnable() {
            public void run() {
                // in case needed

            }
        }.runTaskTimer(this, 0L, 60*20); // every minute
    }

    @Override
    public void onDisable() {
        // Give everyone still in a fight their own items back before the server stops
        if (pluginConfig != null) fightManager.shutdown();
        if (hasPlaceholderApi()) PvpPlusExpansion.disable();
        hologramManager.disable();
        statsManager.shutdown();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) return false;
        CommandContext cmdCtx = new CommandContext(player, cmd, label, args);
        return commandSystem.execute(cmdCtx);
    }
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, Command cmd, @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) return new ArrayList<>();
        return commandSystem.tabComplete(new CommandContext(player, cmd, label, args));
    }
}
