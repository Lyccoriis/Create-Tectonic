package com.lycoris.tectonic.content.drill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

final class OreDrillColliders {
    private static final List<AABB> MODEL = model();

    private static final Map<Direction, List<VoxelShape>> CELLS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape whole = whole(facing);
            CELLS.put(facing, DrillShape.ORE.cells().stream().map(cell -> cut(whole, cell, facing)).toList());
        }
    }

    private OreDrillColliders() {}

    static VoxelShape of(DrillShape.Cell cell, Direction facing) {
        return CELLS.get(facing).get(cell.index() - DrillShape.ORE.cells().getFirst().index());
    }

    static VoxelShape core(Direction facing) {
        for (DrillShape.Cell cell : DrillShape.ORE.cells()) {
            if (cell.part() == DrillShape.Part.CORE) return of(cell, facing);
        }
        return Shapes.block();
    }

    private static List<AABB> model() {
        List<AABB> boxes = new ArrayList<>();
        mirrored(boxes, 25, 0, -24, 39, 9, 24);
        mirrored(boxes, 24, 0, 24, 40, 16, 40);
        mirrored(boxes, 24, 0, -40, 39, 16, -24);
        mirrored(boxes, 39, 14, -40, 40, 16, -24);
        mirrored(boxes, 39, 0, -40, 40, 2, -24);
        mirrored(boxes, 39, 2, -40, 40, 14, -38);
        mirrored(boxes, 39, 2, -26, 40, 14, -24);
        mirrored(boxes, 13, 0, -39, 24, 4, -25);
        mirrored(boxes, 16, 4, -37, 20, 26, -27);
        mirrored(boxes, 26, 16, -39, 39, 27, -25);
        mirrored(boxes, 25, 25, -39, 26, 27, -25);
        mirrored(boxes, 25, 16, -39, 26, 17, -25);
        mirrored(boxes, 25, 17, -39, 26, 25, -36);
        mirrored(boxes, 25, 17, -28, 26, 25, -25);
        mirrored(boxes, 13, 19, -34, 25, 23, -30);
        boxes.add(new AABB(-13, 0, -40, 13, 16, -24));
        boxes.add(new AABB(-13, 15, -38, 13, 27, -26));
        return boxes;
    }

    private static void mirrored(List<AABB> boxes, double x0, double y0, double z0, double x1, double y1, double z1) {
        boxes.add(new AABB(x0, y0, z0, x1, y1, z1));
        boxes.add(new AABB(-x1, y0, z0, -x0, y1, z1));
    }

    private static VoxelShape whole(Direction facing) {
        VoxelShape shape = Shapes.empty();
        for (AABB box : MODEL) {
            shape = Shapes.or(shape, turned(box, facing));
        }
        return shape;
    }

    private static VoxelShape turned(AABB box, Direction facing) {
        return switch (facing) {
            case EAST -> pixels(-box.maxZ, box.minY, box.minX, -box.minZ, box.maxY, box.maxX);
            case SOUTH -> pixels(-box.maxX, box.minY, -box.maxZ, -box.minX, box.maxY, -box.minZ);
            case WEST -> pixels(box.minZ, box.minY, -box.maxX, box.maxZ, box.maxY, -box.minX);
            default -> pixels(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        };
    }

    private static VoxelShape pixels(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Shapes.box(0.5 + x0 / 16, y0 / 16, 0.5 + z0 / 16, 0.5 + x1 / 16, y1 / 16, 0.5 + z1 / 16);
    }

    private static VoxelShape cut(VoxelShape whole, DrillShape.Cell cell, Direction facing) {
        if (cell.part() == DrillShape.Part.OUTPUT) return Shapes.block();
        BlockPos offset = DrillShape.at(BlockPos.ZERO, facing, cell)
                .subtract(DrillShape.at(BlockPos.ZERO, facing, 0, 0, 2));
        return Shapes.join(whole.move(-offset.getX(), -offset.getY(), -offset.getZ()), Shapes.block(), BooleanOp.AND)
                .optimize();
    }
}
