package de.Z7534.ztone.clearlag.manager;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clearlag.config.ClearLagConfig;
import de.Z7534.ztone.util.SmallCapsUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;

public class ClearLagManager {

    private final Ztone plugin;
    private final ClearLagConfig config;

    private int remainingSeconds;
    private BukkitTask task;

    public ClearLagManager(Ztone plugin, ClearLagConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.remainingSeconds = Math.max(1, config.getIntervalSeconds());
    }

    public void start() {
        stop();
        this.remainingSeconds = Math.max(1, config.getIntervalSeconds());
        if (!config.isAutoClearEnabled()) {
            return;
        }
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        if (!config.isAutoClearEnabled()) {
            stop();
            return;
        }
        remainingSeconds--;

        if (remainingSeconds == config.getWarning5mSeconds()) {
            Bukkit.broadcast(config.getMessage("warning-5m"));
        } else if (remainingSeconds == config.getWarning1mSeconds()) {
            Bukkit.broadcast(config.getMessage("warning-1m"));
        } else if (remainingSeconds <= 0) {
            int cleared = clearGroundItems();
            Bukkit.broadcast(config.getMessage("cleared", Map.of("count", String.valueOf(cleared))));
            remainingSeconds = Math.max(1, config.getIntervalSeconds());
        }
    }

    public int clearGroundItems() {
        int count = 0;
        int minAge = config.getMinItemAgeTicks();

        for (World world : Bukkit.getWorlds()) {
            for (Item item : world.getEntitiesByClass(Item.class)) {
                if (item.getTicksLived() < minAge) {
                    continue;
                }
                if (isProtectedItem(item)) {
                    continue;
                }
                item.remove();
                count++;
            }
        }
        return count;
    }

    public static boolean isProtectedItem(Item item) {
        if (item == null || !item.isValid()) {
            return true;
        }
        if (!item.canPlayerPickup() || item.getPickupDelay() >= 32000) {
            return true;
        }
        return item.getItemStack().getType() == Material.DRAGON_EGG;
    }

    public void resetTimer() {
        this.remainingSeconds = Math.max(1, config.getIntervalSeconds());
    }

    public void syncWithConfig() {
        int interval = Math.max(1, config.getIntervalSeconds());
        if (!config.isAutoClearEnabled()) {
            stop();
            this.remainingSeconds = interval;
            return;
        }
        if (this.remainingSeconds > interval || this.remainingSeconds <= 0) {
            this.remainingSeconds = interval;
        }
        if (this.task == null) {
            this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        }
    }

    public boolean isAutoClearEnabled() {
        return config.isAutoClearEnabled();
    }

    public int getRemainingSeconds() {
        if (!config.isAutoClearEnabled()) {
            return 0;
        }
        return Math.max(0, remainingSeconds);
    }

    public String getCountdownSmallCaps() {
        if (!config.isAutoClearEnabled()) {
            return SmallCapsUtil.toSmallCaps("Deaktiviert");
        }
        int sec = getRemainingSeconds();
        int mins = sec / 60;
        int secs = sec % 60;
        String raw = String.format("%02dm %02ds", mins, secs);
        return SmallCapsUtil.toSmallCaps(raw);
    }

    public String getCountdownDigital() {
        if (!config.isAutoClearEnabled()) {
            return "--:--";
        }
        int sec = getRemainingSeconds();
        int mins = sec / 60;
        int secs = sec % 60;
        return String.format("%02d:%02d", mins, secs);
    }
}
