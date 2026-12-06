package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import de.Z7534.ztone.stoneattack.modules.leaderboard.LeaderboardType;
import de.Z7534.ztone.stoneattack.modules.leaderboard.TimePeriod;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class HologramBoard {

    public static final double BACKGROUND_WIDTH = 3.0;

    private final LeaderboardType type;
    private final HologramLayout layout;
    private final BoardFrame frame;
    private final List<Entity> entities = new ArrayList<>();
    private final Map<TimePeriod, List<Entity>> highlights = new EnumMap<>(TimePeriod.class);
    private final Map<ClickBinding.Action, double[]> buttonAreas = new EnumMap<>(ClickBinding.Action.class);
    private final List<Entity> interactions = new ArrayList<>();

    private final List<ItemDisplay> packBackgrounds = new ArrayList<>();
    private final List<Entity> fallbackEntities = new ArrayList<>();

    public HologramBoard(LeaderboardType type, HologramLayout layout, BoardFrame frame) {
        this.type = type;
        this.layout = layout;
        this.frame = frame;
    }

    public LeaderboardType getType() {
        return type;
    }

    public HologramLayout getLayout() {
        return layout;
    }

    public BoardFrame getFrame() {
        return frame;
    }

    public List<Entity> getEntities() {
        return entities;
    }

    public Map<TimePeriod, List<Entity>> getHighlights() {
        return highlights;
    }

    public Map<ClickBinding.Action, double[]> getButtonAreas() {
        return buttonAreas;
    }

    public List<Entity> getInteractions() {
        return interactions;
    }

    public List<ItemDisplay> getPackBackgrounds() {
        return packBackgrounds;
    }

    public void addPackBackground(ItemDisplay piece) {
        if (piece != null) {
            packBackgrounds.add(piece);
        }
    }

    public List<Entity> getFallbackEntities() {
        return fallbackEntities;
    }

    public boolean isValid() {
        for (Entity entity : entities) {
            if (entity == null || !entity.isValid()) {
                return false;
            }
        }
        return !entities.isEmpty();
    }
}
