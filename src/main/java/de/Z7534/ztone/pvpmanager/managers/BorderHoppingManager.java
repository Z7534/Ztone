package de.Z7534.ztone.pvpmanager.managers;

import de.Z7534.ztone.pvpmanager.Pvpmanager;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class BorderHoppingManager {

    private final Pvpmanager plugin;
    private boolean enabled;
    private boolean vulnerableEnabled;
    private boolean renewCombatTag;
    private boolean pushBackEnabled;
    private double pushBackForce;

    public BorderHoppingManager(Pvpmanager plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfigManager().config();
        this.vulnerableEnabled = cfg.getBoolean("Anti Border Hopping.Vulnerable.Enabled", false);
        boolean barrierEnabled = cfg.getBoolean("Anti Border Hopping.Barrier.Enabled", false);
        this.pushBackEnabled = cfg.getBoolean("Anti Border Hopping.Push Back.Enabled", false);
        this.enabled = this.vulnerableEnabled || barrierEnabled || this.pushBackEnabled;
        this.renewCombatTag = cfg.getBoolean("Anti Border Hopping.Vulnerable.Renew Combat Tag", true);
        this.pushBackForce = cfg.getDouble("Anti Border Hopping.Push Back.Force", 1.2);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean handleZoneEntry(Player player, Location from, Location to) {
        if (!isEnabled() || !plugin.getCombatManager().isTagged(player.getUniqueId())) {
            return false;
        }

        if (vulnerableEnabled && renewCombatTag) {
            plugin.getCombatManager().tag(player, null);
        }

        if (pushBackEnabled) {
            pushBack(player, from, to);
            return true;
        }

        return false;
    }

    private void pushBack(Player player, Location from, Location to) {
        Vector direction = from.toVector().subtract(to.toVector()).normalize();
        if (direction.lengthSquared() == 0) {
            direction = player.getLocation().getDirection().multiply(-1);
        }
        player.setVelocity(direction.multiply(pushBackForce));

        plugin.getMessageDispatcher().send(player, "Pushback_Warning");
    }
}
