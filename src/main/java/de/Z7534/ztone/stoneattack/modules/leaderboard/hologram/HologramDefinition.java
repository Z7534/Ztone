package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import de.Z7534.ztone.stoneattack.modules.leaderboard.LeaderboardType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;

public class HologramDefinition {

    private final LeaderboardType type;
    private String world;
    private int x;
    private int y;
    private int z;
    private BlockFace facing;
    private double heightBlocks;

    public HologramDefinition(LeaderboardType type, String world, int x, int y, int z, BlockFace facing) {
        this(type, world, x, y, z, facing, HologramLayout.DEFAULT_HEIGHT);
    }

    public HologramDefinition(LeaderboardType type, String world, int x, int y, int z, BlockFace facing,
                              double heightBlocks) {
        this.type = type;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.facing = facing;
        this.heightBlocks = clampHeight(heightBlocks);
    }

    public static double clampHeight(double height) {
        double whole = Math.rint(height);
        return Math.max(HologramLayout.MIN_HEIGHT, Math.min(HologramLayout.MAX_HEIGHT, whole));
    }

    public static boolean isWallFace(BlockFace face) {
        return face == BlockFace.NORTH || face == BlockFace.SOUTH
                || face == BlockFace.EAST || face == BlockFace.WEST;
    }

    public LeaderboardType getType() {
        return type;
    }

    public String getWorldName() {
        return world;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public BlockFace getFacing() {
        return facing;
    }

    public double getHeightBlocks() {
        return heightBlocks;
    }

    public void setHeightBlocks(double heightBlocks) {
        this.heightBlocks = clampHeight(heightBlocks);
    }

    public void update(String world, int x, int y, int z, BlockFace facing) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.facing = facing;
    }

    public BoardFrame frame() {
        World w = Bukkit.getWorld(world);
        if (w == null) {
            return null;
        }
        return new BoardFrame(w, x, y, z, facing);
    }

    public Location center() {
        BoardFrame frame = frame();
        return frame == null ? null : frame.at(0, 0, 0);
    }

    public Location teleportLocation() {
        BoardFrame frame = frame();
        return frame == null ? null : frame.standingSpot();
    }
}
