package de.Z7534.ztone.pvpmanager.utils;

import de.Z7534.ztone.util.SmallCapsUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class MessageUtils {

    private MessageUtils() {
    }

    public static void send(CommandSender sender, String rawMessage, Map<String, String> placeholders) {
        if (sender == null || rawMessage == null || rawMessage.isEmpty()) {
            return;
        }

        boolean forceActionBar = rawMessage.startsWith("!actionbar");
        boolean forceChat = rawMessage.startsWith("!chat");
        String message = rawMessage;
        if (forceActionBar) {
            message = message.substring("!actionbar".length()).trim();
        } else if (forceChat) {
            message = message.substring("!chat".length()).trim();
        }

        message = SmallCapsUtil.toSmallCaps(message);

        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                String value = entry.getValue() != null ? entry.getValue() : "";
                message = message.replace("{" + entry.getKey() + "}", value);
            }
        }

        String colored = ColorUtils.colorize(message);

        if (forceActionBar && sender instanceof Player player) {
            player.sendActionBar(colored);
        } else {
            sender.sendMessage(colored);
        }
    }

    public static void send(CommandSender sender, String rawMessage) {
        send(sender, rawMessage, null);
    }
}
