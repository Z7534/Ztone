package de.Z7534.ztone.clansystem.managers;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class GlowPacketHook {

    private static final int FLAGS_METADATA_INDEX = 0;
    private static final byte GLOWING_BIT = 0x40;

    private final Ztone plugin;
    private final GlowManager glowManager;
    private PacketAdapter listener;

    public GlowPacketHook(Ztone plugin, GlowManager glowManager) {
        this.plugin = plugin;
        this.glowManager = glowManager;
        register();
    }

    private void register() {
        ProtocolManager manager = ProtocolLibrary.getProtocolManager();
        this.listener = new PacketAdapter(plugin, ListenerPriority.NORMAL,
                PacketType.Play.Server.ENTITY_METADATA) {
            @Override
            public void onPacketSending(PacketEvent event) {
                try {
                    handle(event);
                } catch (Throwable t) {
                    plugin.getLogger().fine("Fehler im Glow-Paket-Filter: " + t.getMessage());
                }
            }
        };
        manager.addPacketListener(listener);
    }

    public void unregister() {
        if (listener != null) {
            try {
                ProtocolLibrary.getProtocolManager().removePacketListener(listener);
            } catch (Throwable ignored) {}
            listener = null;
        }
    }

    private void handle(PacketEvent event) {
        PacketContainer packet = event.getPacket();
        if (packet == null) {
            return;
        }

        List<Integer> integers = packet.getIntegers().getValues();
        if (integers == null || integers.isEmpty()) {
            return;
        }
        int entityId = integers.get(0);

        Player target = glowManager.getPlayerByEntityId(entityId);
        if (target == null) {
            return;
        }

        Player viewer = event.getPlayer();
        if (viewer == null || target.getUniqueId().equals(viewer.getUniqueId())) {
            return;
        }

        if (glowManager.isExternalGlowActive(target)) {
            return;
        }

        if (!glowManager.isClanGlowActive(target)) {
            return;
        }

        Clan targetClan = plugin.getClanManager().getClanByPlayer(target);
        if (targetClan == null) {
            return;
        }

        Clan viewerClan = plugin.getClanManager().getClanByPlayer(viewer);
        boolean sameClan = viewerClan != null && viewerClan.getId() == targetClan.getId();
        if (sameClan) {
            return;
        }

        stripGlowBit(event);
    }

    private void stripGlowBit(PacketEvent event) {
        PacketContainer packet = event.getPacket();
        List<WrappedDataValue> values = packet.getDataValueCollectionModifier().read(0);
        if (values == null || values.isEmpty()) {
            return;
        }

        boolean changed = false;
        List<WrappedDataValue> newValues = new ArrayList<>(values.size());

        for (WrappedDataValue value : values) {
            if (value.getIndex() == FLAGS_METADATA_INDEX && value.getValue() instanceof Byte flagsValue) {
                byte flags = flagsValue;
                byte stripped = (byte) (flags & ~GLOWING_BIT);
                if (stripped != flags) {
                    newValues.add(new WrappedDataValue(value.getIndex(), value.getSerializer(), stripped));
                    changed = true;
                    continue;
                }
            }
            newValues.add(value);
        }

        if (changed) {
            PacketContainer cloned = packet.shallowClone();
            cloned.getDataValueCollectionModifier().write(0, newValues);
            event.setPacket(cloned);
        }
    }
}
