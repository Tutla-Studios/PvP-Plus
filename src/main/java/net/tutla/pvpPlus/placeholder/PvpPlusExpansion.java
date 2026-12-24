package net.tutla.pvpPlus.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.tutla.pvpPlus.PvpPlus;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/** Registers %pvpplus_...% with PlaceholderAPI. Must not be used if PlaceholderAPI is missing. */
public final class PvpPlusExpansion extends PlaceholderExpansion {
    private static PvpPlusExpansion registered;

    private final PvpPlus plugin;
    private final PlaceholderValues values;

    private PvpPlusExpansion(PvpPlus plugin) {
        this.plugin = plugin;
        this.values = new PlaceholderValues(plugin);
    }

    public static void enable(PvpPlus plugin) {
        PvpPlusExpansion expansion = new PvpPlusExpansion(plugin);
        if (expansion.register()) registered = expansion;
        else plugin.getLogger().warning("Could not register the placeholders with PlaceholderAPI");
    }

    public static void disable() {
        if (registered != null) registered.unregister();
        registered = null;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "pvpplus";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getPluginMeta().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    /** Stay registered after /papi reload. */
    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        return values.get(player, params);
    }
}
