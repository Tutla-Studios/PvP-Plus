package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.config.PluginConfig;
import net.tutla.pvpPlus.config.SettingType;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.message.Messages;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PvpSettingsCommand extends TutlaCommand {

    public PvpSettingsCommand() {
        super("pvpsettings", "/pvpsettings <setting> <value> | /pvpsettings reload", "Configure plugin settings",
                CommandSection.SETTINGS,
                buildAutoComplete());
    }

    private static CommandTabAutoComplete buildAutoComplete() {
        CommandTabAutoComplete root = complete("pvpsettings", "", List.of(ConfigSetting.values()));
        root.childAutoCompletes.add(new CommandTabAutoComplete("reload", List.of(), ""));
        root.values.add("reload");
        return root;
    }

    /** Completes what can follow the typed words: the next word of longer settings, and values if they are a setting. */
    private static CommandTabAutoComplete complete(String name, String typed, List<ConfigSetting> settings) {
        ConfigSetting exact = null;
        Map<String, List<ConfigSetting>> byNextWord = new LinkedHashMap<>();
        for (ConfigSetting setting : settings) {
            String rest = setting.words().substring(typed.length()).trim();
            if (rest.isEmpty()) exact = setting;
            else byNextWord.computeIfAbsent(rest.split(" ")[0], word -> new ArrayList<>()).add(setting);
        }

        List<CommandTabAutoComplete> children = new ArrayList<>();
        byNextWord.forEach((word, matching) -> children.add(complete(word, (typed + " " + word).trim(), matching)));
        List<String> values = new ArrayList<>();
        if (exact != null) values.addAll(switch (exact.type) {
            case BOOLEAN -> List.of("true", "false");
            case LOCATION -> List.of("here", "clear");
            case NUMBER -> List.of(String.valueOf(exact.defaultValue));
            case CHOICE -> exact.choices;
            case CTML_FILE -> List.of(); // <ctml> lists the files
        });
        values.addAll(byNextWord.keySet());
        boolean file = exact != null && exact.type == SettingType.CTML_FILE;
        return new CommandTabAutoComplete(name, children, file ? "<ctml>" : "<values>").setValues(values);
    }

    @Override
    public String permission() {
        return "pvpplus.command.pvpsettings";
    }

    @Override
    public boolean run(CommandContext ctx) {
        PluginConfig config = PvpPlus.getInstance().getPluginConfig();

        if (ctx.args.length == 0) {
            list(ctx, config, List.of(ConfigSetting.values()));
            return true;
        }

        if (ctx.args[0].equalsIgnoreCase("reload")) {
            sendResult(ctx, config.load(), "success.config-reloaded");
            PvpPlus.getInstance().onSettingsChanged();
            return true;
        }

        // Without a value, show the setting and the ones that start with the same words
        String typed = String.join(" ", ctx.args);
        ConfigSetting named = ConfigSetting.fromWords(typed);
        String start = (named == null ? typed : named.words()).toLowerCase(Locale.ROOT) + " ";
        List<ConfigSetting> matching = Arrays.stream(ConfigSetting.values())
                .filter(setting -> (setting.words() + " ").startsWith(start))
                .toList();
        if (!matching.isEmpty()) {
            list(ctx, config, matching);
            return true;
        }

        // The most words that are a setting, so "ranked tab false" isn't read as "ranked" with the value "tab"
        ConfigSetting setting = null;
        int words = ctx.args.length;
        while (setting == null && --words > 0) {
            setting = ConfigSetting.fromWords(String.join(" ", Arrays.copyOf(ctx.args, words)));
        }
        if (setting == null) {
            ctx.send("error.not-found", "type", Messages.get("words.setting"), "name", typed);
            return true;
        }
        String input = ctx.args[words];

        switch (setting.type) {
            case LOCATION -> handleLocation(ctx, setting, config, input);
            case BOOLEAN -> handleBoolean(ctx, setting, config, input);
            case NUMBER -> handleNumber(ctx, setting, config, input);
            case CHOICE -> handleChoice(ctx, setting, config, input);
            case CTML_FILE -> handleCtmlFile(ctx, setting, config, input);
        }
        return true;
    }

    private void list(CommandContext ctx, PluginConfig config, List<ConfigSetting> settings) {
        ctx.send("settings.list-header");
        for (ConfigSetting setting : settings) {
            ctx.send("settings.list-entry",
                    "setting", setting.words(),
                    "type", setting.type.name().toLowerCase(),
                    "value", config.describe(setting),
                    "description", Messages.get("settings.descriptions." + setting.key));
        }
    }

    private void handleLocation(CommandContext ctx, ConfigSetting setting, PluginConfig config, String input) {
        switch (input.toLowerCase()) {
            case "here" -> {
                boolean saved = config.setLocation(setting, ctx.player.getLocation());
                sendResult(ctx, saved, "success.setting-set",
                        "setting", setting.words(), "value", config.describe(setting));
            }
            case "clear" -> {
                boolean saved = config.clearSetting(setting);
                sendResult(ctx, saved, "info.setting-cleared", "setting", setting.words());
            }
            default -> ctx.send("error.invalid-value", "value", input, "expected", "here, clear");
        }
    }

    private void handleBoolean(CommandContext ctx, ConfigSetting setting, PluginConfig config, String input) {
        String val = input.toLowerCase();
        if (!val.equals("true") && !val.equals("false")) {
            ctx.send("error.invalid-value", "value", input, "expected", "true, false");
            return;
        }
        boolean boolValue = val.equals("true");
        boolean saved = config.setBoolean(setting, boolValue);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.words(), "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void handleNumber(CommandContext ctx, ConfigSetting setting, PluginConfig config, String input) {
        int value;
        try {
            value = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            value = Integer.MIN_VALUE;
        }
        if (value < setting.min || value > setting.max) {
            ctx.send("error.invalid-value", "value", input, "expected", setting.min + "-" + setting.max);
            return;
        }
        boolean saved = config.setInt(setting, value);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.words(), "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void handleChoice(CommandContext ctx, ConfigSetting setting, PluginConfig config, String input) {
        String value = input.toLowerCase();
        if (!setting.choices.contains(value)) {
            ctx.send("error.invalid-value", "value", input, "expected", String.join(", ", setting.choices));
            return;
        }
        boolean saved = config.setString(setting, value);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.words(), "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void handleCtmlFile(CommandContext ctx, ConfigSetting setting, PluginConfig config, String input) {
        String file = input.equalsIgnoreCase("clear") ? "" : input;
        if (!file.isEmpty() && CtmlFiles.find(file) == null) {
            ctx.send("error.ctml-file-not-found", "file", file);
            return;
        }
        boolean saved = config.setString(setting, file);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.words(), "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void sendResult(CommandContext ctx, boolean saved, String path, Object... placeholders) {
        if (saved) ctx.send(path, placeholders);
        else ctx.send("error.config-failed");
    }
}
