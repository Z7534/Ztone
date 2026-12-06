package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.List;

final class HoverCursor {

    static final class Part {
        final TextDisplay display;
        final double pivotU;
        final double pivotV;
        final float scaleX;
        final float scaleY;
        final int rgb;
        final int maxAlpha;
        int shownAlpha = 0;

        Part(TextDisplay display, double pivotU, double pivotV, float scaleX, float scaleY, int rgb, int maxAlpha) {
            this.display = display;
            this.pivotU = pivotU;
            this.pivotV = pivotV;
            this.scaleX = scaleX;
            this.scaleY = scaleY;
            this.rgb = rgb;
            this.maxAlpha = maxAlpha;
        }
    }

    final boolean modeKind;
    final double centerU;
    final double centerV;

    final List<Part> body = new ArrayList<>();
    Part shine;
    double shineTravel;

    ClickBinding.Action at;
    double offU;
    double offV;
    float scale = 1f;
    int level;
    int lost;
    int shineTick = -1;

    HoverCursor(boolean modeKind, double centerU, double centerV) {
        this.modeKind = modeKind;
        this.centerU = centerU;
        this.centerV = centerV;
    }

    List<Entity> entities() {
        List<Entity> all = new ArrayList<>();
        for (Part p : body) {
            all.add(p.display);
        }
        if (shine != null) {
            all.add(shine.display);
        }
        return all;
    }
}
