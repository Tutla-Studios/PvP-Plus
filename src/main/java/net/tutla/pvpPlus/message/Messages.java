package net.tutla.pvpPlus.message;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.placeholder.ExternalPlaceholders;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;


public final class Messages {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Set<String> FORMATTED_SECTIONS = Set.of("error", "success", "info");

    private Messages() {}

    public static void send(Audience target, String path, Object... placeholders) {
        if (isDisabled(path)) return;
        target.sendMessage(getFor(target instanceof Player player ? player : null, path, placeholders));
    }

    public static boolean isDisabled(String path) {
        return raw(path).isEmpty();
    }

    public static Component get(String path, Object... placeholders) {
        return getFor(null, path, placeholders);
    }

    /** The viewer is who %placeholders% of other plugins are about, unless the message names another player. */
    public static Component getFor(Player viewer, String path, Object... placeholders) {
        OfflinePlayer subject = subject(viewer, placeholders);
        return format(path, subject, parse(raw(path), subject, resolver(placeholders)));
    }

    public static List<Component> getLines(String path, Object... placeholders) {
        if (isDisabled(path)) return List.of();
        TagResolver resolver = resolver(placeholders);
        OfflinePlayer subject = subject(null, placeholders);
        List<Component> lines = new ArrayList<>();
        for (String line : raw(path).split("\n", -1)) {
            lines.add(format(path, subject, parse(line, subject, resolver)));
        }
        return lines;
    }

    public static String getPlain(String path, Object... placeholders) {
        return PlainTextComponentSerializer.plainText().serialize(get(path, placeholders));
    }

    public static String formatLocation(Location l) {
        return String.format("%.1f, %.1f, %.1f", l.getX(), l.getY(), l.getZ());
    }

    public static String findProblem(String text) {
        try {
            MM.deserialize(text);
            return null;
        } catch (ParsingException e) {
            return e.getMessage();
        }
    }

    /** Plain text in a colour from the config, such as <red> or <#8b5a2b>. */
    public static Component styled(String color, String text) {
        return MM.deserialize(color + "<text>", Placeholder.unparsed("text", text));
    }

    private static String raw(String path) {
        return PvpPlus.getInstance().getPluginConfig().getMessage(path);
    }

    private static Component parse(String text, OfflinePlayer subject, TagResolver resolver) {
        ExternalPlaceholders.Result filled = ExternalPlaceholders.fill(subject, text);
        return MM.deserialize(filled.text(), resolver, filled.tags());
    }

    /**
     * Who the message is about: its <player>, so that a rank stands next to the right name, or its <team>
     * if that is a single player. Otherwise the viewer. Null if that player isn't known.
     */
    private static OfflinePlayer subject(Player viewer, Object... placeholders) {
        OfflinePlayer subject = viewer;
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            if (!(placeholders[i + 1] instanceof String name)) continue;
            if (placeholders[i].equals("player")) {
                Player online = Bukkit.getPlayerExact(name);
                return online != null ? online : Bukkit.getOfflinePlayerIfCached(name);
            }
            if (placeholders[i].equals("team")) {
                Player online = Bukkit.getPlayerExact(name);
                if (online != null) subject = online;
            }
        }
        return subject;
    }

    private static Component format(String path, OfflinePlayer subject, Component message) {
        String section = path.substring(0, Math.max(0, path.indexOf('.')));
        if (!FORMATTED_SECTIONS.contains(section)) return message;
        String format = raw("formats." + section);
        return format.isEmpty() ? message : parse(format, subject, Placeholder.component("message", message));
    }

    private static TagResolver resolver(Object... placeholders) {
        if (placeholders.length % 2 != 0) {
            throw new IllegalArgumentException("Placeholders must be pairs of name and value");
        }
        TagResolver.Builder builder = TagResolver.builder();
        for (int i = 0; i < placeholders.length; i += 2) {
            String name = (String) placeholders[i];
            Object value = placeholders[i + 1];
            builder.resolver(value instanceof Component component
                    ? Placeholder.component(name, component)
                    : Placeholder.unparsed(name, String.valueOf(value)));
        }
        return builder.build();
    }
}
