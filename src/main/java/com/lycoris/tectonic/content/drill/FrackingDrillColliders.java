package com.lycoris.tectonic.content.drill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

final class FrackingDrillColliders {
    private static final Map<Direction, List<VoxelShape>> CELLS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape model = model(facing);
            CELLS.put(facing, DrillShape.FRACKING.cells().stream().map(cell -> cut(model, cell, facing)).toList());
        }
    }

    private FrackingDrillColliders() {}

    static VoxelShape of(DrillShape.Cell cell, Direction facing) {
        return CELLS.get(facing).get(cell.index() - DrillShape.FRACKING.cells().getFirst().index());
    }

    private static VoxelShape model(Direction facing) {
        return Shapes.or(
                both(facing, 0, 0, 0, 8, 9, 15), both(facing, 0, 0, 33, 8, 9, 48),
                both(facing, 1, 0, 15, 7, 6, 33),
                both(facing, 1, 9, 7, 7, 17, 16), both(facing, 1, 9, 32, 7, 17, 41),
                both(facing, 1, 17, 11, 7, 25, 19), both(facing, 1, 17, 29, 7, 25, 37),
                both(facing, 1, 25, 14, 7, 32, 22), both(facing, 1, 25, 26, 7, 32, 34),
                both(facing, 0, 28, 13, 8, 32, 35),
                box(facing, 8, 33, 3, 40, 47, 45),
                box(facing, 15, 32, 0, 33, 48, 12),
                box(facing, 16, 32, 36, 32, 48, 48),
                both(facing, 0, 32, 16, 12, 48, 32),
                box(facing, 15, 46, 15, 33, 49, 33),
                both(facing, 0, 48, 17, 12, 50, 31),
                both(facing, 2, 50, 20, 10, 70, 28),
                both(facing, 0, 69, 17, 13, 79, 31),
                box(facing, 12, 71, 14, 36, 80, 34),
                box(facing, 13, 59, 15, 35, 70, 33),
                both(facing, 0, 61, 18, 15, 68, 30),
                box(facing, 21, 60, 21, 27, 72, 27),
                box(facing, 20, 36, 20, 28, 62, 28),
                box(facing, 9, 2, 9, 39, 18, 39),
                box(facing, 14, 18, 14, 34, 36, 34));
    }

    private static VoxelShape both(Direction facing, int x, int y, int z, int endX, int endY, int endZ) {
        return Shapes.or(box(facing, x, y, z, endX, endY, endZ), box(facing, 48 - endX, y, z, 48 - x, endY, endZ));
    }

    private static VoxelShape box(Direction facing, int x, int y, int z, int endX, int endY, int endZ) {
        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();
        double firstX = 0.5 + (right.getStepX() * (x - 24) + back.getStepX() * (z - 24)) / 16.0;
        double firstZ = 0.5 + (right.getStepZ() * (x - 24) + back.getStepZ() * (z - 24)) / 16.0;
        double lastX = 0.5 + (right.getStepX() * (endX - 24) + back.getStepX() * (endZ - 24)) / 16.0;
        double lastZ = 0.5 + (right.getStepZ() * (endX - 24) + back.getStepZ() * (endZ - 24)) / 16.0;
        return Shapes.box(Math.min(firstX, lastX), y / 16.0, Math.min(firstZ, lastZ),
                Math.max(firstX, lastX), endY / 16.0, Math.max(firstZ, lastZ));
    }

    private static VoxelShape cut(VoxelShape model, DrillShape.Cell cell, Direction facing) {
        BlockPos offset = DrillShape.at(BlockPos.ZERO, facing, cell)
                .subtract(DrillShape.at(BlockPos.ZERO, facing, 0, 0, 1));
        return Shapes.join(model.move(-offset.getX(), -offset.getY(), -offset.getZ()), Shapes.block(), BooleanOp.AND)
                .optimize();
    }
}
