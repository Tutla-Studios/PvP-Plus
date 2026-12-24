package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.config.PluginConfig;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.message.Messages;

import java.util.ArrayList;
import java.util.List;

public class PvpSettingsCommand extends TutlaCommand {

    public PvpSettingsCommand() {
        super("pvpsettings", "/pvpsettings <setting> <value> | /pvpsettings reload", "Configure plugin settings",
                CommandSection.SETTINGS,
                buildAutoComplete());
    }

    private static CommandTabAutoComplete buildAutoComplete() {
        List<CommandTabAutoComplete> children = new ArrayList<>();
        List<String> settingKeys = new ArrayList<>();

        for (ConfigSetting setting : ConfigSetting.values()) {
            settingKeys.add(setting.key);
            children.add(switch (setting.type) {
                case BOOLEAN -> new CommandTabAutoComplete(setting.key, List.of(), "<values>")
                        .setValues(List.of("true", "false"));
                case LOCATION -> new CommandTabAutoComplete(setting.key, List.of(), "<values>")
                        .setValues(List.of("here", "clear"));
                case NUMBER -> new CommandTabAutoComplete(setting.key, List.of(), "<values>")
                        .setValues(List.of(String.valueOf(setting.defaultValue)));
                case CHOICE -> new CommandTabAutoComplete(setting.key, List.of(), "<values>")
                        .setValues(setting.choices);
                case CTML_FILE -> new CommandTabAutoComplete(setting.key, List.of(), "<ctml>");
            });
        }

        settingKeys.add("reload");
        children.add(new CommandTabAutoComplete("reload", List.of(), ""));

        return new CommandTabAutoComplete("pvpsettings", children, "<values>")
                .setValues(settingKeys);
    }

    @Override
    public String permission() {
        return "pvpplus.command.pvpsettings";
    }

    @Override
    public boolean run(CommandContext ctx) {
        PluginConfig config = PvpPlus.getInstance().getPluginConfig();

        if (ctx.args.length == 0) {
            ctx.send("settings.list-header");
            for (ConfigSetting setting : ConfigSetting.values()) {
                ctx.send("settings.list-entry",
                        "setting", setting.key,
                        "type", setting.type.name().toLowerCase(),
                        "value", config.describe(setting),
                        "description", Messages.get("settings.descriptions." + setting.key));
            }
            return true;
        }

        if (ctx.args[0].equalsIgnoreCase("reload")) {
            sendResult(ctx, config.load(), "success.config-reloaded");
            PvpPlus.getInstance().onSettingsChanged();
            return true;
        }

        if (ctx.args.length < 2) return false;

        ConfigSetting setting = ConfigSetting.fromKey(ctx.args[0]);
        if (setting == null) {
            ctx.send("error.not-found", "type", Messages.get("words.setting"), "name", ctx.args[0]);
            return true;
        }

        switch (setting.type) {
            case LOCATION -> handleLocation(ctx, setting, config);
            case BOOLEAN -> handleBoolean(ctx, setting, config);
            case NUMBER -> handleNumber(ctx, setting, config);
            case CHOICE -> handleChoice(ctx, setting, config);
            case CTML_FILE -> handleCtmlFile(ctx, setting, config);
        }
        return true;
    }

    private void handleLocation(CommandContext ctx, ConfigSetting setting, PluginConfig config) {
        switch (ctx.args[1].toLowerCase()) {
            case "here" -> {
                boolean saved = config.setLocation(setting, ctx.player.getLocation());
                sendResult(ctx, saved, "success.setting-set",
                        "setting", setting.key, "value", config.describe(setting));
            }
            case "clear" -> {
                boolean saved = config.clearSetting(setting);
                sendResult(ctx, saved, "info.setting-cleared", "setting", setting.key);
            }
            default -> ctx.send("error.invalid-value", "value", ctx.args[1], "expected", "here, clear");
        }
    }

    private void handleBoolean(CommandContext ctx, ConfigSetting setting, PluginConfig config) {
        String val = ctx.args[1].toLowerCase();
        if (!val.equals("true") && !val.equals("false")) {
            ctx.send("error.invalid-value", "value", ctx.args[1], "expected", "true, false");
            return;
        }
        boolean boolValue = val.equals("true");
        boolean saved = config.setBoolean(setting, boolValue);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.key, "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void handleNumber(CommandContext ctx, ConfigSetting setting, PluginConfig config) {
        int value;
        try {
            value = Integer.parseInt(ctx.args[1]);
        } catch (NumberFormatException e) {
            value = Integer.MIN_VALUE;
        }
        if (value < setting.min || value > setting.max) {
            ctx.send("error.invalid-value", "value", ctx.args[1], "expected", setting.min + "-" + setting.max);
            return;
        }
        boolean saved = config.setInt(setting, value);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.key, "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void handleChoice(CommandContext ctx, ConfigSetting setting, PluginConfig config) {
        String value = ctx.args[1].toLowerCase();
        if (!setting.choices.contains(value)) {
            ctx.send("error.invalid-value", "value", ctx.args[1], "expected", String.join(", ", setting.choices));
            return;
        }
        boolean saved = config.setString(setting, value);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.key, "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void handleCtmlFile(CommandContext ctx, ConfigSetting setting, PluginConfig config) {
        String file = ctx.args[1].equalsIgnoreCase("clear") ? "" : ctx.args[1];
        if (!file.isEmpty() && CtmlFiles.find(file) == null) {
            ctx.send("error.ctml-file-not-found", "file", file);
            return;
        }
        boolean saved = config.setString(setting, file);
        sendResult(ctx, saved, "success.setting-set",
                "setting", setting.key, "value", config.describe(setting));
        PvpPlus.getInstance().onSettingsChanged();
    }

    private void sendResult(CommandContext ctx, boolean saved, String path, Object... placeholders) {
        if (saved) ctx.send(path, placeholders);
        else ctx.send("error.config-failed");
    }
}
