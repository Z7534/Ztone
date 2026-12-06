package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import org.bukkit.entity.TextDisplay;

final class HoverLabel {

    final TextDisplay display;
    final float baseScale;
    final double centerOffset;
    final double nudgeDirection;

    float factor = 1f;
    double nudge = 0.0;

    HoverLabel(TextDisplay display, float baseScale, double centerOffset, double nudgeDirection) {
        this.display = display;
        this.baseScale = baseScale;
        this.centerOffset = centerOffset;
        this.nudgeDirection = nudgeDirection;
    }
}
