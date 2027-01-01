package de.Z7534.ztone.claims.model;

import java.util.ArrayList;
import java.util.List;

public enum ClaimPermission {

    BUILD("Bauen", "Blöcke abbauen und platzieren"),
    BUCKETS("Eimer", "Eimer mit Wasser und Lava platzieren oder aufheben"),
    CONTAINERS("Container", "Container, Werkbänke und Co. benutzen"),
    DOORS("Türen", "Türen, Zäune, Falltüren benutzen"),
    REDSTONE("Redstone", "Hebel, Knöpfe, Druckplatten benutzen"),
    ITEMS("Items", "Items droppen und aufheben"),
    ATTACK_MOBS("Mobs", "Tiere, Monster, Dorfbewohner und Co. angreifen"),
    PVP("PvP", "PvP"),
    VEHICLES("Fahrzeuge", "Boote, Loren, Pferde und Co. benutzen"),
    ENTITY_INTERACT("Entities", "Rahmen, Armorstands, handeln - mit Entities interagieren"),
    FIRE_EXPLOSIONS("Feuer/TNT", "Feuer legen und TNT zünden"),
    BELLS_NOTEBLOCKS("Glocken/Noten", "Glocken, Notenblöcke und Co. verwenden"),
    SPAWNER("Spawner", "Spawner benutzen und verwalten"),
    SIT("Sitzen", "Hinsetzen und Hinlegen");

    private final String shortName;
    private final String description;

    ClaimPermission(String shortName, String description) {
        this.shortName = shortName;
        this.description = description;
    }

    public String shortName() {
        return shortName;
    }

    public String description() {
        return description;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public static final int ALL_MASK;
    public static final int NONE_MASK = 0;

    static {
        int mask = 0;
        for (ClaimPermission p : values()) {
            mask |= p.bit();
        }
        ALL_MASK = mask;
    }

    public static boolean has(int mask, ClaimPermission permission) {
        return (mask & permission.bit()) != 0;
    }

    public static int with(int mask, ClaimPermission permission, boolean value) {
        return value ? (mask | permission.bit()) : (mask & ~permission.bit());
    }

    public static int countEnabled(int mask) {
        int count = 0;
        for (ClaimPermission p : values()) {
            if (has(mask, p)) {
                count++;
            }
        }
        return count;
    }

    public static String formatMask(int mask) {
        int total = values().length;
        int masked = mask & ALL_MASK;
        if (masked == ALL_MASK) {
            return "Alle (" + total + "/" + total + ")";
        }
        if (masked == NONE_MASK) {
            return "Keine (0/" + total + ")";
        }
        List<String> enabled = new ArrayList<>();
        for (ClaimPermission p : values()) {
            if (has(masked, p)) {
                enabled.add(p.shortName());
            }
        }
        return String.join(", ", enabled) + " (" + enabled.size() + "/" + total + ")";
    }

    public static String formatDiff(int oldMask, int newMask) {
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        for (ClaimPermission p : values()) {
            boolean had = has(oldMask, p);
            boolean now = has(newMask, p);
            if (!had && now) {
                added.add("+" + p.shortName());
            } else if (had && !now) {
                removed.add("-" + p.shortName());
            }
        }
        if (added.isEmpty() && removed.isEmpty()) {
            return "Keine Änderung (" + formatMask(newMask) + ")";
        }
        List<String> parts = new ArrayList<>();
        if (!added.isEmpty()) {
            parts.add(String.join(", ", added));
        }
        if (!removed.isEmpty()) {
            parts.add(String.join(", ", removed));
        }
        return String.join(" | ", parts) + " -> Aktiv: " + formatMask(newMask);
    }
}
