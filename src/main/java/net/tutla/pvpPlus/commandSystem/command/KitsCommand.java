package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.gui.menu.MyKitsMenu;
import net.tutla.pvpPlus.gui.editor.LayoutEditor;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;

import java.util.List;

public class KitsCommand extends TutlaCommand {

    private final PlayerKits playerKits;
    private final KitManager kitManager;

    public KitsCommand(PlayerKits playerKits, KitManager kitManager) {
        super("kits", "/kits [create <name> | rename <kit> <name> | layout <kit>]", "Make your own kits",
                CommandSection.CONTROLS,
                new CommandTabAutoComplete("kits",
                        List.of(
                                new CommandTabAutoComplete("create", List.of(), ""),
                                new CommandTabAutoComplete("rename", List.of(), "<ownkit>"),
                                new CommandTabAutoComplete("layout", List.of(), "<kit>")
                        ),
                        "<values>"
                ).setValues(List.of("create", "rename", "layout")));
        this.playerKits = playerKits;
        this.kitManager = kitManager;
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length == 0) {
            MyKitsMenu.show(ctx.player);
            return true;
        }
        if (!PlayerKits.checkAccess(ctx.player)) return true;

        switch (ctx.args[0].toLowerCase()) {
            case "create" -> {
                if (ctx.args.length < 2) return false;
                MyKitsMenu.create(ctx.player, ctx.args[1], null);
            }
            case "rename" -> {
                if (ctx.args.length < 3) return false;
                PlayerKits.Result result = playerKits.rename(ctx.player, ctx.args[1], ctx.args[2]);
                MyKitsMenu.report(ctx.player, result,
                        result == PlayerKits.Result.NOT_FOUND ? ctx.args[1] : ctx.args[2]);
                if (result == PlayerKits.Result.DONE) {
                    ctx.send("success.custom-kit-renamed", "kit", ctx.args[1], "name", ctx.args[2]);
                }
            }
            case "layout" -> {
                if (ctx.args.length < 2) {
                    MyKitsMenu.chooseLayout(ctx.player);
                    return true;
                }
                Kit kit = kitManager.getKit(ctx.args[1], false);
                if (kit == null) {
                    ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
                    return true;
                }
                new LayoutEditor(ctx.player, kit).open();
            }
            default -> { return false; }
        }
        return true;
    }
}
