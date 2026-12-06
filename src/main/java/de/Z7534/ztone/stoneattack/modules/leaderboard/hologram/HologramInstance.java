package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import de.Z7534.ztone.stoneattack.modules.leaderboard.TimePeriod;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class HologramInstance {

    TextDisplay title;
    TextDisplay list;

    final List<TextDisplay> rowDisplays = new ArrayList<>();
    final List<TextDisplay> rowNameDisplays = new ArrayList<>();
    final List<TextDisplay> rowArrowDisplays = new ArrayList<>();
    final List<TextDisplay> rowValueDisplays = new ArrayList<>();

    TextDisplay self;
    TextDisplay selfName;
    TextDisplay selfArrow;
    TextDisplay selfValue;

    TextDisplay pager;
    TextDisplay arrowLeft;
    TextDisplay arrowRight;

    TimePeriod shownHighlight;

    final TextDisplay[] modeLabels = new TextDisplay[3];

    final Map<ClickBinding.Action, HoverLabel> labels = new EnumMap<>(ClickBinding.Action.class);

    final Map<ClickBinding.Action, ItemDisplay> buttonItemDisplays = new EnumMap<>(ClickBinding.Action.class);

    HoverCursor modeCursor;
    HoverCursor arrowCursor;

    ClickBinding.Action hoveredButton;

    int page = 1;
    int maxPage = 1;

    ClickBinding.Action clickedAction;
    int sinceClick;

    String renderKey;

    public List<Entity> all() {
        List<Entity> all = new ArrayList<>();
        for (Entity e : new Entity[]{title, list, self, selfName, selfArrow, selfValue, pager, arrowLeft, arrowRight}) {
            if (e != null) {
                all.add(e);
            }
        }
        for (TextDisplay row : rowDisplays) {
            if (row != null) all.add(row);
        }
        for (TextDisplay row : rowNameDisplays) {
            if (row != null) all.add(row);
        }
        for (TextDisplay row : rowArrowDisplays) {
            if (row != null) all.add(row);
        }
        for (TextDisplay row : rowValueDisplays) {
            if (row != null) all.add(row);
        }
        for (TextDisplay label : modeLabels) {
            if (label != null) {
                all.add(label);
            }
        }
        all.addAll(buttonItemDisplays.values());
        if (modeCursor != null) {
            all.addAll(modeCursor.entities());
        }
        if (arrowCursor != null) {
            all.addAll(arrowCursor.entities());
        }
        return all;
    }

    public boolean isValid() {
        for (Entity e : all()) {
            if (e == null || !e.isValid()) {
                return false;
            }
        }
        return title != null;
    }
}
