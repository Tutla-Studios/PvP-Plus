package net.tutla.pvpPlus.placeholder;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.Map.entry;

/** Fills placeholders of other plugins, such as %luckperms_prefix%, into PvP+'s own messages. */
public final class ExternalPlaceholders {
    private static final Pattern PLACEHOLDER = Pattern.compile("%[A-Za-z0-9-]+_[^%<>\n]+%");

    // Values may contain what a player typed (a nickname, for example), so they can only change how
    // text looks. Tags such as <click> stay visible as text.
    private static final MiniMessage COLOURS = MiniMessage.builder().tags(TagResolver.resolver(
            StandardTags.color(), StandardTags.decorations(), StandardTags.gradient(),
            StandardTags.rainbow(), StandardTags.reset())).build();

    private static final Pattern LEGACY = Pattern.compile(
            "[&§]x((?:[&§][0-9a-f]){6})|[&§]#([0-9a-f]{6})|[&§]([0-9a-fk-or])", Pattern.CASE_INSENSITIVE);
    private static final Map<Character, String> LEGACY_NAMES = Map.ofEntries(
            entry('0', "black"), entry('1', "dark_blue"), entry('2', "dark_green"), entry('3', "dark_aqua"),
            entry('4', "dark_red"), entry('5', "dark_purple"), entry('6', "gold"), entry('7', "gray"),
            entry('8', "dark_gray"), entry('9', "blue"), entry('a', "green"), entry('b', "aqua"),
            entry('c', "red"), entry('d', "light_purple"), entry('e', "yellow"), entry('f', "white"),
            entry('k', "obfuscated"), entry('l', "bold"), entry('m', "strikethrough"),
            entry('n', "underlined"), entry('o', "italic"));

    // Set while a value is worked out. PvP+'s own placeholders use messages too, which could go on forever.
    private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

    /** The text with a tag in place of each placeholder, and what those tags stand for. */
    public record Result(String text, TagResolver tags) {}

    private ExternalPlaceholders() {}

    /** The player the values are about may be null. */
    public static Result fill(OfflinePlayer player, String text) {
        if (text.indexOf('%') < 0 || BUSY.get() || !Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return new Result(text, TagResolver.empty());
        }
        TagResolver.Builder tags = TagResolver.builder();
        StringBuilder result = new StringBuilder();
        Matcher matcher = PLACEHOLDER.matcher(text);
        int count = 0;
        BUSY.set(true);
        try {
            while (matcher.find()) {
                String placeholder = matcher.group();
                String value = isInsideTag(text, matcher.start())
                        ? placeholder : PlaceholderAPI.setPlaceholders(player, placeholder);
                if (value == null || value.equals(placeholder)) { // unknown, so it stays as typed
                    matcher.appendReplacement(result, Matcher.quoteReplacement(placeholder));
                    continue;
                }
                String tag = "external_" + count++;
                matcher.appendReplacement(result, "<" + tag + ">");
                tags.resolver(Placeholder.component(tag, format(value)));
            }
        } finally {
            BUSY.set(false);
        }
        return new Result(matcher.appendTail(result).toString(), tags.build());
    }

    /** For example in the command of a <click>, where another tag wouldn't work. */
    private static boolean isInsideTag(String text, int index) {
        return text.lastIndexOf('<', index) > text.lastIndexOf('>', index);
    }

    /** Understands MiniMessage colours as well as the older & and § codes. */
    private static Component format(String value) {
        String text = LEGACY.matcher(value).replaceAll(ExternalPlaceholders::legacyTag);
        try {
            return COLOURS.deserialize(text);
        } catch (ParsingException e) {
            return Component.text(value);
        }
    }

    private static String legacyTag(MatchResult match) {
        String hex = match.group(1) != null ? match.group(1).replaceAll("[&§]", "") : match.group(2);
        if (hex != null) return "<reset><#" + hex + ">";
        char code = Character.toLowerCase(match.group(3).charAt(0));
        if (code == 'r') return "<reset>";
        String tag = "<" + LEGACY_NAMES.get(code) + ">";
        return code >= 'k' ? tag : "<reset>" + tag; // colours also end bold, italic and so on
    }
}
