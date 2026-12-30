package com.lycoris.tectonic.content.survey.table;

import com.lycoris.tectonic.foundation.math.BlockTurns;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public final class ResearchTableShape {
    private static final List<AABB> BOXES = List.of(
            new AABB(1, 0, 1, 5, 9, 5), new AABB(1, 0, 11, 5, 9, 15),
            new AABB(27, 0, 1, 31, 9, 5), new AABB(27, 0, 11, 31, 9, 15),
            new AABB(4, 1, 3, 28, 3, 13), new AABB(4, 3, 2, 16, 9, 14),
            new AABB(8, 6, 1, 12, 7, 3), new AABB(0, 9, 0, 32, 11, 16),
            new AABB(19, 11, 8, 29, 13, 11), new AABB(19, 11, 11, 29, 14, 13),
            new AABB(7, 11, 13, 9, 22, 15), new AABB(4, 11, 3, 12, 12, 11));
    private static final List<AABB> LENS = List.of(
            new AABB(6, 17, 12, 10, 21, 16), new AABB(7, 18, 10, 9, 20, 13));
    private static final List<AABB> DESK_STEPS = List.of(
            new AABB(17, 9.5, 1.5, 31, 11.5, 5.5),
            new AABB(17, 10.5, 5.5, 31, 13.5, 9.5),
            new AABB(17, 12.5, 9.5, 31, 15.5, 13.5));

    private static final AABB LENS_RING = new AABB(4, 18, 3, 12, 19, 11);
    private static final Vec3 LENS_PIVOT = new Vec3(8, 18.5, 7);
    private static final AABB DESK = new AABB(17, 11.5, 1.5, 31, 13.5, 13.5);
    private static final Vec3 DESK_PIVOT = new Vec3(24, 12.5, 7.5);
    private static final double LEAN = Math.toRadians(-22.5);

    private static final VoxelShape[][] SHAPES = new VoxelShape[4][2];
    private static final VoxelShape[][] COLLISIONS = new VoxelShape[4][2];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (ResearchTableBlock.Part part : ResearchTableBlock.Part.values()) {
                SHAPES[facing.get2DDataValue()][part.ordinal()] = outline(part, facing);
                COLLISIONS[facing.get2DDataValue()][part.ordinal()] =
                        Shapes.or(join(BOXES, part, facing), join(DESK_STEPS, part, facing)).optimize();
            }
        }
    }

    private ResearchTableShape() {}

    public static VoxelShape shape(ResearchTableBlock.Part part, Direction facing) {
        return SHAPES[facing.get2DDataValue()][part.ordinal()];
    }

    public static VoxelShape collision(ResearchTableBlock.Part part, Direction facing) {
        return COLLISIONS[facing.get2DDataValue()][part.ordinal()];
    }

    private static VoxelShape outline(ResearchTableBlock.Part part, Direction facing) {
        VoxelShape solid = join(BOXES, part, facing);
        if (part == ResearchTableBlock.Part.EXTENSION) return tilted(solid, DESK, DESK_PIVOT, part, facing);
        VoxelShape withLens = Shapes.or(solid, join(LENS, part, facing)).optimize();
        return tilted(withLens, LENS_RING, LENS_PIVOT, part, facing);
    }

    private static VoxelShape tilted(VoxelShape solid, AABB slab, Vec3 pivot,
                                     ResearchTableBlock.Part part, Direction facing) {
        Vec3 local = pivot.subtract(16 * part.ordinal(), 0, 0).scale(1 / 16.0);
        return BlockTurns.tilted(solid, inPart(slab, part), local, LEAN, facing);
    }

    private static AABB inPart(AABB box, ResearchTableBlock.Part part) {
        double shift = 16 * part.ordinal();
        return new AABB((box.minX - shift) / 16, box.minY / 16, box.minZ / 16,
                (box.maxX - shift) / 16, box.maxY / 16, box.maxZ / 16);
    }

    private static VoxelShape join(List<AABB> boxes, ResearchTableBlock.Part part, Direction facing) {
        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) {
            AABB local = inPart(box, part);
            if (local.minX >= 1 || local.maxX <= 0) continue;
            AABB clipped = new AABB(Math.max(local.minX, 0), local.minY, local.minZ,
                    Math.min(local.maxX, 1), local.maxY, local.maxZ);
            shape = Shapes.or(shape, BlockTurns.box(clipped, facing));
        }
        return shape.optimize();
    }
}
