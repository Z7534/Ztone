package de.Z7534.ztone.pvpmanager.commands;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.pvpmanager.permissions.Permissions;
import de.Z7534.ztone.pvpmanager.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class PvpOverrideCommand extends AbstractCommand {

    public PvpOverrideCommand(Pvpmanager plugin) {
        super(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!canExecuteCommand(sender)) {
            return true;
        }

        if (args.length >= 1) {
            if (!requirePermission(sender, Permissions.CMD_OVERRIDE_OTHERS)) {
                return true;
            }
            Player target = resolveTarget(args[0]);
            if (target == null) {
                notFound(sender, args[0]);
                return true;
            }
            boolean nowEnabled = plugin.getOverrideManager().toggle(target.getUniqueId());
            plugin.getMessageDispatcher().send(sender,
                    nowEnabled ? "pvpoverride_enabled_others" : "pvpoverride_disabled_others",
                    Map.of("target", target.getName()));
            return true;
        }

        if (!requirePermission(sender, Permissions.CMD_OVERRIDE)) {
            return true;
        }
        Player player = requirePlayer(sender);
        if (player == null) {
            return true;
        }
        boolean nowEnabled = plugin.getOverrideManager().toggle(player.getUniqueId());
        plugin.getMessageDispatcher().send(sender,
                nowEnabled ? "pvpoverride_enabled_self" : "pvpoverride_disabled_self");
        return true;
    }
}