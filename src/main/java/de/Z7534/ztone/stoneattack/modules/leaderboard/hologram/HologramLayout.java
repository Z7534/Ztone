package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import org.bukkit.configuration.file.FileConfiguration;

public final class HologramLayout {

    public static final double BOARD_WIDTH = 3.0;
    public static final double BACKGROUND_WIDTH = 3.0;
    public static final double BACKGROUND_HEIGHT = 3.0;

    public static final int SLOT_COUNT = 10;
    public static final double DEFAULT_HEIGHT = 3.0;
    public static final double MIN_HEIGHT = 3.0;
    public static final double MAX_HEIGHT = 12.0;

    public static final double PX_PER_BLOCK = 256.0;
    public static final double BG_TOP_PX = 227.0;
    public static final double BG_ROW_PX = 42.0;
    public static final double BG_FOOTER_PX = 247.0;
    public static final int BG_TOP_ROWS = 3;
    public static final double BG_FIRST_ROW_CENTER_PX = 122.0;

    static final double MARGIN = 0.03;
    static final double PADDING = 0.08;

    public static final double MODE_WIDTH = 0.8515;
    public static final double MODE_HEIGHT = 0.2109;

    public static final double ARROW_WIDTH = 58.0 / 256.0;
    public static final double ARROW_HEIGHT = 38.0 / 256.0;

    public static final double PAGER_HEIGHT = 0.22;

    public static final double COL_RANK_LEFT = -1.24;
    public static final double COL_NAME_LEFT = -0.78;
    public static final double COL_ARROW_CENTER = 0.14;
    public static final double COL_VAL_RIGHT = 1.24;
    public static final double NAME_MAX_WIDTH = 0.65;

    private static final double DEFAULT_TEXT_CENTER_OFFSET = 0.1125;

    private final double textCenterOffset;
    private final double requestedHeight;

    public final int perPage;
    public final float textScale;
    public final float rowTextScale;
    public final float buttonTextScale;
    public final float pagerTextScale;
    public final float arrowTextScale;
    public final float selfTextScale;

    final double line;
    final double left;
    final double width;

    final double totalHeight;
    public final double panelBottom;
    public final double panelHeight;
    public final double panelCenter;
    public final double panelTop;
    public final double pagerBottom;
    public final double modeBottom;
    public final double pagerCenter;
    public final double modeCenter;

    public final double titleCenter;
    public final double selfCenter;

    public final double fillerPx;

    final double listU;

    public HologramLayout(FileConfiguration cfg, double requestedHeight) {
        this.requestedHeight = requestedHeight;

        textScale = (float) clamp(cfg.getDouble("leaderboard.layout.text-scale", 0.85), 0.4, 1.5);
        rowTextScale = 0.52f;
        selfTextScale = 0.52f;
        buttonTextScale = (float) clamp(cfg.getDouble("leaderboard.layout.button-text-scale", 0.55), 0.3, 1.2);
        pagerTextScale = (float) clamp(cfg.getDouble("leaderboard.layout.pager-text-scale", 0.55), 0.3, 1.2);
        arrowTextScale = (float) clamp(cfg.getDouble("leaderboard.layout.arrow-text-scale", 0.70), 0.3, 1.2);
        textCenterOffset = clamp(cfg.getDouble("leaderboard.layout.text-center-offset", DEFAULT_TEXT_CENTER_OFFSET), 0.0, 0.3);

        left = -(BOARD_WIDTH / 2.0 - MARGIN);
        width = BOARD_WIDTH - 2 * MARGIN;
        listU = 0.0;
        line = BG_ROW_PX / PX_PER_BLOCK;

        totalHeight = clamp(requestedHeight, MIN_HEIGHT, MAX_HEIGHT);

        panelHeight = totalHeight;
        panelBottom = -0.5;
        panelTop = panelBottom + panelHeight;
        panelCenter = panelBottom + panelHeight / 2.0;

        titleCenter = panelTop - 0.1973;
        selfCenter = panelBottom + (768.0 - 557.0) / PX_PER_BLOCK;
        pagerCenter = panelBottom + (768.0 - 624.0) / PX_PER_BLOCK;
        pagerBottom = pagerCenter - PAGER_HEIGHT / 2.0;
        modeCenter = panelBottom + (768.0 - 695.0) / PX_PER_BLOCK;
        modeBottom = modeCenter - MODE_HEIGHT / 2.0;

        perPage = rowsForHeight(totalHeight);
        double usedPx = BG_TOP_PX + (perPage - BG_TOP_ROWS) * BG_ROW_PX + BG_FOOTER_PX;
        fillerPx = Math.max(0.0, totalHeight * PX_PER_BLOCK - usedPx);
    }

    private static int rowsForHeight(double clampedHeight) {
        double middlePx = clampedHeight * PX_PER_BLOCK - BG_TOP_PX - BG_FOOTER_PX;
        int extra = (int) Math.floor(middlePx / BG_ROW_PX + 1e-6);
        return BG_TOP_ROWS + Math.max(0, extra);
    }

    public int middleRowCount() {
        return Math.max(0, perPage - BG_TOP_ROWS);
    }

    public double slotCenter(int slot) {
        return panelTop - (BG_FIRST_ROW_CENTER_PX + slot * BG_ROW_PX) / PX_PER_BLOCK;
    }

    public double bgTopCenter() {
        return panelTop - BG_TOP_PX / 2.0 / PX_PER_BLOCK;
    }

    public double bgTopHeight() {
        return BG_TOP_PX / PX_PER_BLOCK;
    }

    public double bgRowCenter(int index) {
        return panelTop - (BG_TOP_PX + index * BG_ROW_PX + BG_ROW_PX / 2.0) / PX_PER_BLOCK;
    }

    public double bgRowHeight() {
        return BG_ROW_PX / PX_PER_BLOCK;
    }

    public double bgFillerCenter() {
        double startPx = BG_TOP_PX + middleRowCount() * BG_ROW_PX;
        return panelTop - (startPx + fillerPx / 2.0) / PX_PER_BLOCK;
    }

    public double bgFillerHeight() {
        return fillerPx / PX_PER_BLOCK;
    }

    public double bgFooterCenter() {
        return panelBottom + BG_FOOTER_PX / 2.0 / PX_PER_BLOCK;
    }

    public double bgFooterHeight() {
        return BG_FOOTER_PX / PX_PER_BLOCK;
    }

    public double modeWidth() {
        return MODE_WIDTH;
    }

    public double modeCenter(int index) {
        return switch (index) {
            case 0 -> -0.9336;
            case 1 -> 0.0;
            case 2 -> 0.9336;
            default -> 0.0;
        };
    }

    public double modeLeft(int index) {
        return modeCenter(index) - MODE_WIDTH / 2.0;
    }

    public double arrowLeftCenter() {
        return -0.6875;
    }

    public double arrowRightCenter() {
        return 0.6875;
    }

    double centerOffset() {
        return textCenterOffset;
    }

    public double effectiveHeight() {
        return totalHeight;
    }

    public double requestedHeight() {
        return requestedHeight;
    }

    public static int entriesForHeight(FileConfiguration cfg, double height) {
        return rowsForHeight(clamp(height, MIN_HEIGHT, MAX_HEIGHT));
    }

    double rowCenter(int index) {
        return slotCenter(index);
    }

    double pagerCenter() {
        return pagerCenter;
    }

    double modeCenter() {
        return modeCenter;
    }

    double textPivot(double lineCenter, double scale) {
        return lineCenter - textCenterOffset * scale;
    }

    public int maxLinePixelWidth() {
        return 2000;
    }

    public int getExactPixelWidth(float scale) {
        return 2000;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
