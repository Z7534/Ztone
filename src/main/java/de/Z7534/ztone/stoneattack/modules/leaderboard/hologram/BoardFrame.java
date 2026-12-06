package de.Z7534.ztone.stoneattack.modules.leaderboard.hologram;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

public final class BoardFrame {

    private final World world;
    private final BlockFace facing;
    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final double normalX;
    private final double normalZ;
    private final double rightX;
    private final double rightZ;
    private final float yaw;

    public BoardFrame(World world, int blockX, int blockY, int blockZ, BlockFace facing) {
        this.world = world;
        this.facing = facing;
        this.normalX = facing.getModX();
        this.normalZ = facing.getModZ();
        this.rightX = normalZ;
        this.rightZ = -normalX;
        this.centerX = blockX + 0.5 + normalX * 0.5;
        this.centerY = blockY + 0.5;
        this.centerZ = blockZ + 0.5 + normalZ * 0.5;
        this.yaw = yawOf(facing);
    }

    public static float yawOf(BlockFace face) {
        return switch (face) {
            case WEST -> 90f;
            case NORTH -> 180f;
            case EAST -> -90f;
            default -> 0f;
        };
    }

    public World getWorld() {
        return world;
    }

    public BlockFace getFacing() {
        return facing;
    }

    public float getYaw() {
        return yaw;
    }

    public Location at(double u, double v, double w) {
        return new Location(world,
                centerX + rightX * u + normalX * w,
                centerY + v,
                centerZ + rightZ * u + normalZ * w,
                yaw, 0f);
    }

    public double[] lookTarget(Location eye, Vector direction, double maxDistance) {
        double denominator = direction.getX() * normalX + direction.getZ() * normalZ;
        if (denominator > -1.0E-4) {
            return null;
        }
        double distance = ((centerX - eye.getX()) * normalX + (centerZ - eye.getZ()) * normalZ) / denominator;
        if (distance < 0 || distance > maxDistance) {
            return null;
        }
        double hitX = eye.getX() + direction.getX() * distance;
        double hitY = eye.getY() + direction.getY() * distance;
        double hitZ = eye.getZ() + direction.getZ() * distance;
        double u = (hitX - centerX) * rightX + (hitZ - centerZ) * rightZ;
        double v = hitY - centerY;
        return new double[]{u, v};
    }

    public Location standingSpot() {
        Location loc = at(0, -0.5, 2.0);
        loc.setYaw(yawOf(facing.getOppositeFace()));
        loc.setPitch(0f);
        return loc;
    }
}
