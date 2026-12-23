package net.tutla.pvpPlus.queue;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import net.tutla.pvpPlus.gui.GuiManager;
import net.tutla.pvpPlus.gui.menu.CustomQueueMenu;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Players waiting for someone to fight them with a kit they made. Nobody is matched automatically. */
public class CustomQueue {

    /** The kit is a copy from when it was proposed, so what others viewed is what they fight with. */
    public record Proposal(UUID player, String playerName, Kit kit) {}

    private final Map<UUID, Proposal> proposals = new LinkedHashMap<>();
    private final FightManager fightManager;
    private final ArenaManager arenaManager;

    public CustomQueue(FightManager fightManager, ArenaManager arenaManager) {
        this.fightManager = fightManager;
        this.arenaManager = arenaManager;
    }

    public List<Proposal> getProposals() {
        return List.copyOf(proposals.values());
    }

    public int size() {
        return proposals.size();
    }

    public boolean isWaiting(Player player) {
        return proposals.containsKey(player.getUniqueId());
    }

    public void propose(Player player, Kit kit) {
        if (!PlayerKits.checkAccess(player)) return;
        Kit copy = PlayerKits.prepare(player, kit);
        if (copy == null) return;
        PvpPlus.getInstance().getQueueManager().checkAndLeave(player);
        proposals.put(player.getUniqueId(), new Proposal(player.getUniqueId(), player.getName(), copy));
        changed();
        Messages.send(player, "success.proposal-added", "kit", copy.getName());
    }

    public void withdraw(Player player) {
        if (proposals.remove(player.getUniqueId()) == null) return;
        changed();
        if (player.isOnline()) Messages.send(player, "info.proposal-withdrawn");
    }

    /** Removes the player without telling them, because their fight is starting. */
    public void remove(UUID player) {
        if (proposals.remove(player) != null) changed();
    }

    public void clear() {
        if (proposals.isEmpty()) return;
        for (UUID uuid : proposals.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) Messages.send(player, "info.proposal-withdrawn");
        }
        proposals.clear();
        changed();
    }

    /** Starts the fight. Returns false, with a message to the player, if that isn't possible. */
    public boolean join(Player joiner, Proposal proposal) {
        if (!PlayerKits.checkAccess(joiner)) return false;
        Player host = Bukkit.getPlayer(proposal.player());
        if (host == null || proposals.get(proposal.player()) != proposal || fightManager.isInFight(host)) {
            Messages.send(joiner, "error.proposal-gone");
            return false;
        }
        if (host.equals(joiner)) {
            Messages.send(joiner, "error.self-target");
            return false;
        }
        Kit kit = PlayerKits.prepare(joiner, proposal.kit()); // the item rules may have changed since
        if (kit == null) return false;
        Arena arena = arenaManager.getAvailableArena().orElse(null);
        if (arena == null) {
            Messages.send(joiner, "error.no-arena");
            return false;
        }

        List<FightTeam> teams = List.of(
                new FightTeam(host.getName(), List.of(host.getUniqueId())),
                new FightTeam(joiner.getName(), List.of(joiner.getUniqueId()))
        );
        if (!fightManager.startFight(FightType.QUEUE, teams, arena, kit, kit.getDefaultRounds())) {
            Messages.send(joiner, "error.fight-start-failed");
            return false;
        }
        return true;
    }

    private void changed() {
        GuiManager.redraw(CustomQueueMenu.class);
    }
}
