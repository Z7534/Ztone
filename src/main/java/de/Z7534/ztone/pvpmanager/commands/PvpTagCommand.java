package de.Z7534.ztone.pvpmanager.commands;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.pvpmanager.permissions.Permissions;
import de.Z7534.ztone.pvpmanager.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class PvpTagCommand extends AbstractCommand {

    public PvpTagCommand(Pvpmanager plugin) {
        super(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!canExecuteCommand(sender)) {
            return true;
        }

        if (args.length >= 1) {
            if (!requirePermission(sender, Permissions.CMD_TAG_OTHERS)) {
                return true;
            }
            Player target = resolveTarget(args[0]);
            if (target == null) {
                notFound(sender, args[0]);
                return true;
            }
            plugin.getCombatManager().tag(target, null);
            plugin.getMessageDispatcher().send(sender, "pvtg_tagged_manual", Map.of("target", target.getName()));
            return true;
        }

        if (!requirePermission(sender, Permissions.CMD_TAG)) {
            return true;
        }
        Player player = requirePlayer(sender);
        if (player == null) {
            return true;
        }

        if (!plugin.getCombatManager().isTagged(player.getUniqueId())) {
            plugin.getMessageDispatcher().send(player, "Tag_Not_In_Combat");
            return true;
        }

        long remaining = plugin.getCombatManager().remainingSeconds(player.getUniqueId());
        plugin.getMessageDispatcher().sendWithTime(player, "Tag_Timeleft", remaining);
        return true;
    }
}