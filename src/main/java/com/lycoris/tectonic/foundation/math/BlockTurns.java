package com.lycoris.tectonic.foundation.math;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public final class BlockTurns {
    private BlockTurns() {}

    public static Vec3 turn(Vec3 point, Direction facing) {
        return switch (facing) {
            case EAST -> new Vec3(1 - point.z, point.y, point.x);
            case SOUTH -> new Vec3(1 - point.x, point.y, 1 - point.z);
            case WEST -> new Vec3(point.z, point.y, 1 - point.x);
            default -> point;
        };
    }

    public static Vec3 lean(Vec3 point, Vec3 pivot, double angle) {
        double y = point.y - pivot.y;
        double z = point.z - pivot.z;
        return new Vec3(point.x,
                pivot.y + y * Math.cos(angle) - z * Math.sin(angle),
                pivot.z + y * Math.sin(angle) + z * Math.cos(angle));
    }

    public static VoxelShape box(AABB box, Direction facing) {
        return Shapes.create(new AABB(
                turn(new Vec3(box.minX, box.minY, box.minZ), facing),
                turn(new Vec3(box.maxX, box.maxY, box.maxZ), facing)));
    }

    public static VoxelShape tilted(VoxelShape straight, AABB slab, Vec3 pivot, double angle, Direction facing) {
        Direction back = facing.getAxis() == Direction.Axis.X ? facing.getOpposite() : facing;
        return TiltedShape.of(straight, List.of(slab),
                point -> turn(lean(point, pivot, angle), facing),
                point -> lean(turn(point, back), pivot, -angle));
    }
}
