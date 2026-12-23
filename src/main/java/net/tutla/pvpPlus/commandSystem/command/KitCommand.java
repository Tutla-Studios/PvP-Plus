package net.tutla.pvpPlus.commandSystem.command;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class KitCommand extends TutlaCommand {

    private final KitManager kitManager;

    public KitCommand(KitManager kitManager) {
        super("kit", "/kit <subcommand>", "Manage PvP kits",
                CommandSection.SETUP,
                new CommandTabAutoComplete("kit",
                        List.of(
                                new CommandTabAutoComplete("create",  List.of(), "<name>"),
                                new CommandTabAutoComplete("save", List.of(), "<kit>"),
                                new CommandTabAutoComplete("load",    List.of(), "<kit>"),
                                new CommandTabAutoComplete("delete",  List.of(), "<kit>"),
                                new CommandTabAutoComplete("list",    List.of(), ""),
                                new CommandTabAutoComplete("config",  List.of(), "<kit>"),
                                new CommandTabAutoComplete("icon",  List.of(), "<kit>"),
                                new CommandTabAutoComplete("rounds", List.of(), "<kit>")
                        ),
                        "<values>"
                ).setValues(List.of("create", "save", "load", "delete", "list", "config", "icon", "rounds"))
        );
        this.kitManager = kitManager;
    }

    @Override
    public String permission() {
        return "pvpplus.command.kit";
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length == 0) return false;
        switch (ctx.args[0].toLowerCase()) {
            case "create"  -> runCreate(ctx);
            case "save"    -> runSave(ctx);
            case "load"    -> runLoad(ctx);
            case "delete"  -> runDelete(ctx);
            case "list"    -> runList(ctx);
            case "config"  -> runConfig(ctx);
            case "icon" -> runIcon(ctx);
            case "rounds" -> runRounds(ctx);
            default        -> { return false; }
        }
        return true;
    }


    // /kit create <name>
    // Puts the admin into a session and switches them to creative
    private void runCreate(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/kit create <name>");
            return;
        }
        if (!kitManager.createKit(ctx.args[1])) {
            ctx.send("error.already-exists", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return;
        }
        ctx.send("success.kit-created", "kit", ctx.args[1]);
    }

    private void runSave(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/kit save <name>");
            return;
        }
        if (!kitManager.saveKit(ctx.player, ctx.args[1])) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return;
        }
        ctx.send("success.kit-saved", "kit", ctx.args[1]);
    }

    // /kit load <name>
    // Shows the admin the kit's contents in chat and optionally applies it
    private void runLoad(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/kit load <name>");
            return;
        }
        Kit kit = kitManager.getKit(ctx.args[1]);
        if (kit == null) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return;
        }
        // Apply the kit directly to the admin so they can inspect it
        kitManager.applyKit(ctx.player, kit);
        ctx.send("success.kit-loaded", "kit", kit.getName(), "owner", ownerLabel(kit));
    }

    // /kit delete <name>
    private void runDelete(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/kit delete <name>");
            return;
        }
        String name = ctx.args[1];
        // Try admin kit first, then player kit
        if (!kitManager.deleteKit(name, false) && !kitManager.deleteKit(name, true)) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", name);
            return;
        }
        ctx.send("success.deleted", "type", Messages.get("words.kit"), "name", name);
    }

    // /kit list
    private void runList(CommandContext ctx) {
        var kits = kitManager.getAllKits();
        if (kits.isEmpty()) {
            ctx.send("info.no-kits-configured");
            return;
        }
        ctx.send("kit.list-header");
        for (Kit k : kits) {
            ctx.send("kit.list-entry",
                    "owner", ownerLabel(k), "kit", k.getName(), "stacks", countItems(k));
        }
    }

    // /kit config <name>
    // Stub — you'll fill this in with custom configuration later
    private void runConfig(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/kit config <name>");
            return;
        }
        Kit kit = kitManager.getKit(ctx.args[1]);
        if (kit == null) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return;
        }
        // TODO: open config UI / display config options
        ctx.send("info.kit-config-unavailable", "kit", kit.getName());
    }

    // /kit icon <kit>
    private void runIcon(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/kit icon <name>");
            return;
        }
        ItemStack held = ctx.player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            ctx.send("error.hold-item");
            return;
        }
        if (!kitManager.setIcon(ctx.player, ctx.args[1])) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return;
        }
        ctx.send("success.kit-icon-set",
                "kit", ctx.args[1], "item", held.getType().name().toLowerCase());
    }

    private void runRounds(CommandContext ctx) {
        if (ctx.args.length < 3) {
            ctx.send("error.usage", "usage", "/kit rounds <name> <number>");
            return;
        }
        int rounds;
        try { rounds = Integer.parseInt(ctx.args[2]); }
        catch (NumberFormatException e) {
            ctx.send("error.invalid-value", "value", ctx.args[2], "expected", "1-99");
            return;
        }
        if (rounds < 1 || rounds > 99) {
            ctx.send("error.invalid-value", "value", ctx.args[2], "expected", "1-99");
            return;
        }
        if (!kitManager.setRounds(ctx.args[1], rounds)) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return;
        }
        ctx.send("success.kit-rounds-set", "kit", ctx.args[1], "rounds", rounds);
    }

    private Component ownerLabel(Kit kit) {
        return Messages.get(kit.isPlayerMade() ? "kit.owner-player" : "kit.owner-admin");
    }

    private int countItems(Kit kit) {
        int count = 0;
        if (kit.getContents() != null)
            for (var i : kit.getContents()) if (i != null && !i.getType().isAir()) count++;
        if (kit.getArmor() != null)
            for (var i : kit.getArmor()) if (i != null && !i.getType().isAir()) count++;
        if (kit.getOffhand() != null && !kit.getOffhand().getType().isAir()) count++;
        return count;
    }
}