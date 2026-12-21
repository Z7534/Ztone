package de.Z7534.ztone.pvpmanager.commands;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import de.Z7534.ztone.pvpmanager.permissions.Permissions;
import de.Z7534.ztone.pvpmanager.utils.ColorUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class UntagCommand extends AbstractCommand {

    public UntagCommand(Pvpmanager plugin) {
        super(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!canExecuteCommand(sender)) {
            return true;
        }

        if (!requirePermission(sender, Permissions.CMD_UNTAG)) {
            return true;
        }
        if (args.length < 1) {
            plugin.getMessageDispatcher().send(sender, "untag_usage");
            return true;
        }

        if (args[0].equals("*") || args[0].equalsIgnoreCase("all")) {
            plugin.getCombatManager().untagAll();
            plugin.getMessageDispatcher().send(sender, "untag_all");
            return true;
        }

        Player target = resolveTarget(args[0]);
        if (target == null) {
            notFound(sender, args[0]);
            return true;
        }
        plugin.getCombatManager().untag(target);
        plugin.getMessageDispatcher().send(sender, "untag_one", Map.of("target", target.getName()));
        return true;
    }
}