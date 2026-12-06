package de.Z7534.ztone.stonevoice.session;

import de.Z7534.ztone.stonevoice.StoneVoice;
import de.Z7534.ztone.util.SmallCapsUtil;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AdminVoiceManager {

    private final StoneVoice plugin;
    private final Map<UUID, AdminVoiceSession> activeSessions = new ConcurrentHashMap<>();

    public AdminVoiceManager(StoneVoice plugin) {
        this.plugin = plugin;
    }

    private void send(Player player, Component component) {
        if (player != null && player.isOnline()) {
            player.sendMessage(SmallCapsUtil.apply(component));
        }
    }

    public void joinGroup(Player player, VoicechatConnection connection, Group group, boolean muted, boolean hidden, boolean fullMuted) {
        UUID uuid = player.getUniqueId();

        stopSessionSilently(uuid, connection);

        AdminVoiceSession session = new AdminVoiceSession(uuid, group.getId(), group.getName(), muted, hidden, fullMuted);
        activeSessions.put(uuid, session);

        if (hidden) {
            if (connection.isInGroup()) {
                connection.setGroup(null);
            }
        } else {
            connection.setGroup(group);
        }

        List<Component> modeBadges = new ArrayList<>();
        if (hidden) {
            modeBadges.add(Component.text("Hidden", NamedTextColor.LIGHT_PURPLE));
        }
        if (fullMuted) {
            modeBadges.add(Component.text("FullMuted", NamedTextColor.RED));
        } else if (muted) {
            modeBadges.add(Component.text("Muted", NamedTextColor.GOLD));
        }

        if (modeBadges.isEmpty()) {
            modeBadges.add(Component.text("Normal", NamedTextColor.AQUA));
        }

        Component modesJoined = Component.join(net.kyori.adventure.text.JoinConfiguration.separator(Component.text(", ", NamedTextColor.GRAY)), modeBadges);

        send(player, Component.text("[StoneVoice] ", NamedTextColor.BLUE)
                .append(Component.text("Voice-Gruppe beigetreten: ", NamedTextColor.GREEN))
                .append(Component.text(group.getName(), NamedTextColor.GOLD))
                .append(Component.text(" (", NamedTextColor.GRAY))
                .append(modesJoined)
                .append(Component.text(")", NamedTextColor.GRAY)));

        alertChannelMembers(player, group, modesJoined);
    }

    private void alertChannelMembers(Player admin, Group group, Component modesJoined) {
        if (plugin.getVoicechatPlugin() == null || plugin.getVoicechatPlugin().getServerApi() == null) {
            return;
        }
        var api = plugin.getVoicechatPlugin().getServerApi();
        Component alertMessage = Component.text("[StoneVoice] ", NamedTextColor.BLUE)
                .append(Component.text(admin.getName(), NamedTextColor.GOLD))
                .append(Component.text(" ist per AdminJoinVoice deinem VC beigetreten! (Modus: ", NamedTextColor.YELLOW))
                .append(modesJoined)
                .append(Component.text(")", NamedTextColor.YELLOW));

        for (Player member : Bukkit.getOnlinePlayers()) {
            if (member.equals(admin)) {
                continue;
            }
            if (!member.hasPermission("adminjoinvoice.alert")) {
                continue;
            }
            VoicechatConnection conn = api.getConnectionOf(member.getUniqueId());
            if (conn != null && conn.isInGroup() && conn.getGroup() != null
                    && conn.getGroup().getId().equals(group.getId())) {
                send(member, alertMessage);
            }
        }
    }

    public boolean leave(Player player, VoicechatConnection connection) {
        UUID uuid = player.getUniqueId();
        AdminVoiceSession session = activeSessions.remove(uuid);
        boolean wasInGroup = false;

        if (connection != null && connection.isInGroup()) {
            connection.setGroup(null);
            wasInGroup = true;
        }

        if (session != null || wasInGroup) {
            send(player, Component.text("[StoneVoice] ", NamedTextColor.BLUE)
                    .append(Component.text("Du hast die Voice-Gruppe / Admin-Session verlassen.", NamedTextColor.GREEN)));
            return true;
        } else {
            send(player, Component.text("[StoneVoice] ", NamedTextColor.BLUE)
                    .append(Component.text("Du bist aktuell in keiner Admin-Voice-Session oder Gruppe.", NamedTextColor.YELLOW)));
            return false;
        }
    }

    public void stopSessionSilently(UUID playerUuid, VoicechatConnection connection) {
        AdminVoiceSession session = activeSessions.remove(playerUuid);
        if (session != null && !session.isHidden() && connection != null && connection.isInGroup()) {
            connection.setGroup(null);
        }
    }

    public AdminVoiceSession getSession(UUID playerUuid) {
        return activeSessions.get(playerUuid);
    }

    public boolean isSessionActive(UUID playerUuid) {
        return activeSessions.containsKey(playerUuid);
    }

    public Collection<AdminVoiceSession> getHiddenListenersForGroup(UUID groupId) {
        List<AdminVoiceSession> result = new ArrayList<>();
        for (AdminVoiceSession session : activeSessions.values()) {
            if (session.isHidden() && session.getTargetGroupId().equals(groupId)) {
                result.add(session);
            }
        }
        return result;
    }

    public void onGroupRemoved(UUID groupId) {
        for (AdminVoiceSession session : activeSessions.values()) {
            if (session.getTargetGroupId().equals(groupId)) {
                activeSessions.remove(session.getPlayerUuid());
                Player player = Bukkit.getPlayer(session.getPlayerUuid());
                if (player != null && player.isOnline()) {
                    send(player, Component.text("[StoneVoice] ", NamedTextColor.BLUE)
                            .append(Component.text("Die Voice-Gruppe ", NamedTextColor.RED))
                            .append(Component.text(session.getTargetGroupName(), NamedTextColor.GOLD))
                            .append(Component.text(" wurde gelöscht.", NamedTextColor.RED)));
                }
            }
        }
    }

    public void onPlayerQuit(UUID playerUuid) {
        activeSessions.remove(playerUuid);
    }

    public void clearAll() {
        activeSessions.clear();
    }
}
