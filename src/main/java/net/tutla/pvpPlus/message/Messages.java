package net.tutla.pvpPlus.message;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.tutla.pvpPlus.PvpPlus;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;


public final class Messages {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Set<String> FORMATTED_SECTIONS = Set.of("error", "success", "info");

    private Messages() {}

    public static void send(Audience target, String path, Object... placeholders) {
        if (isDisabled(path)) return;
        target.sendMessage(get(path, placeholders));
    }

    public static boolean isDisabled(String path) {
        return raw(path).isEmpty();
    }

    public static Component get(String path, Object... placeholders) {
        return format(path, MM.deserialize(raw(path), resolver(placeholders)));
    }

    public static List<Component> getLines(String path, Object... placeholders) {
        if (isDisabled(path)) return List.of();
        TagResolver resolver = resolver(placeholders);
        List<Component> lines = new ArrayList<>();
        for (String line : raw(path).split("\n", -1)) {
            lines.add(format(path, MM.deserialize(line, resolver)));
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

    private static String raw(String path) {
        return PvpPlus.getInstance().getPluginConfig().getMessage(path);
    }

    private static Component format(String path, Component message) {
        String section = path.substring(0, Math.max(0, path.indexOf('.')));
        if (!FORMATTED_SECTIONS.contains(section)) return message;
        String format = raw("formats." + section);
        return format.isEmpty() ? message : MM.deserialize(format, Placeholder.component("message", message));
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
