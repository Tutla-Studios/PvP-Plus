package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.gui.menu.TierTestMenu;
import net.tutla.pvpPlus.rating.TierManager;

import java.util.List;

public class TierTestCommand extends TutlaCommand {

    public TierTestCommand() {
        super("tiertest", "/tiertest", "Wait for a tier test", CommandSection.CONTROLS,
                new CommandTabAutoComplete("tiertest", List.of(), ""));
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (TierManager.checkAccess(ctx.player)) new TierTestMenu(ctx.player).open();
        return true;
    }
}
