package com.lycoris.tectonic.content.survey.auger;

import com.lycoris.tectonic.foundation.math.BlockTurns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public final class SurveyAugerShape {
    public static final int CELLS = 12;
    public static final int CORE = 2;
    public static final int PORT = 3;

    private static final List<AABB> BOXES = List.of(
            new AABB(-16, 0, 0, -8, 16, 16), new AABB(8, 0, 0, 16, 16, 16),
            new AABB(-15, 0, -8, -9, 8, 0), new AABB(9, 0, -8, 15, 8, 0),
            new AABB(-16, 0, -16, -8, 10, -8), new AABB(8, 0, -16, 16, 10, -8),
            new AABB(-8, 0, -14, 8, 11, -5), new AABB(-6, 11, -10, 6, 14, -6),
            new AABB(-16, 16, 2, -8, 18, 14), new AABB(8, 16, 2, 16, 18, 14),
            new AABB(-15, 16, 5, -9, 40, 11), new AABB(9, 16, 5, 15, 40, 11),
            new AABB(-16, 39, 3, -8, 47, 13), new AABB(8, 39, 3, 16, 47, 13),
            new AABB(-8, 40, 0, 8, 48, 16));

    private static final AABB DESK = new AABB(-9, 12, -16, 9, 14, -4);
    private static final Vec3 DESK_PIVOT = new Vec3(0, 13, -10);
    private static final double DESK_LEAN = Math.toRadians(-22.5);
    private static final List<AABB> DESK_STEPS = List.of(
            new AABB(-9, 10, -16, 9, 12, -12),
            new AABB(-9, 11, -12, 9, 14, -8),
            new AABB(-9, 13, -8, 9, 16, -4));

    private static final VoxelShape[][] SHAPES = new VoxelShape[4][CELLS];
    private static final VoxelShape[][] COLLISIONS = new VoxelShape[4][CELLS];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int cell = 0; cell < CELLS; cell++) {
                VoxelShape solid = join(BOXES, cell, facing);
                SHAPES[facing.get2DDataValue()][cell] = withDesk(solid, cell, facing);
                COLLISIONS[facing.get2DDataValue()][cell] =
                        Shapes.or(solid, join(DESK_STEPS, cell, facing)).optimize();
            }
        }
    }

    private SurveyAugerShape() {}

    private static int right(int cell) {
        return cell & 1;
    }

    private static int inward(int cell) {
        return cell >> 1 & 1;
    }

    private static int up(int cell) {
        return cell >> 2;
    }

    public static BlockPos at(BlockPos origin, Direction facing, int cell) {
        return origin.relative(facing.getClockWise(), right(cell))
                .above(up(cell))
                .relative(facing.getOpposite(), inward(cell));
    }

    public static BlockPos originOf(BlockPos pos, Direction facing, int cell) {
        return pos.relative(facing.getClockWise(), -right(cell))
                .below(up(cell))
                .relative(facing, inward(cell));
    }

    public static BlockPos corePos(BlockPos pos, Direction facing, int cell) {
        return at(originOf(pos, facing, cell), facing, CORE);
    }

    public static boolean hasSpace(Level level, BlockPos origin, Direction facing) {
        for (int cell = 0; cell < CELLS; cell++) {
            BlockPos pos = at(origin, facing, cell);
            BlockState state = level.getBlockState(pos);
            if (level.isOutsideBuildHeight(pos) || !state.isAir() && !state.canBeReplaced()) return false;
        }
        return true;
    }

    public static boolean isFront(int cell) {
        return inward(cell) == 0;
    }

    public static VoxelShape shape(int cell, Direction facing) {
        return SHAPES[facing.get2DDataValue()][cell];
    }

    public static VoxelShape collision(int cell, Direction facing) {
        return COLLISIONS[facing.get2DDataValue()][cell];
    }

    private static AABB inCell(AABB box, int cell) {
        return box.move(16 - 16 * right(cell), -16 * up(cell), 16 - 16 * inward(cell));
    }

    private static AABB clipped(AABB box) {
        return new AABB(Math.max(box.minX / 16, 0), Math.max(box.minY / 16, 0), Math.max(box.minZ / 16, 0),
                Math.min(box.maxX / 16, 1), Math.min(box.maxY / 16, 1), Math.min(box.maxZ / 16, 1));
    }

    private static boolean overlaps(AABB box, int cell) {
        AABB local = inCell(box, cell);
        return local.minX < 16 && local.maxX > 0 && local.minY < 16 && local.maxY > 0
                && local.minZ < 16 && local.maxZ > 0;
    }

    private static VoxelShape join(List<AABB> boxes, int cell, Direction facing) {
        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) {
            if (!overlaps(box, cell)) continue;
            shape = Shapes.or(shape, BlockTurns.box(clipped(inCell(box, cell)), facing));
        }
        return shape.optimize();
    }

    private static VoxelShape withDesk(VoxelShape solid, int cell, Direction facing) {
        AABB desk = inCell(DESK, cell);
        double minX = Math.max(desk.minX / 16, 0);
        double maxX = Math.min(desk.maxX / 16, 1);
        AABB slab = new AABB(minX, desk.minY / 16, desk.minZ / 16, maxX, desk.maxY / 16, desk.maxZ / 16);
        Vec3 pivot = inCell(new AABB(DESK_PIVOT, DESK_PIVOT), cell).getMinPosition().scale(1 / 16.0);

        double sin = Math.abs(Math.sin(DESK_LEAN));
        double cos = Math.cos(DESK_LEAN);
        double halfY = (DESK.getYsize() * cos + DESK.getZsize() * sin) / 2;
        double halfZ = (DESK.getYsize() * sin + DESK.getZsize() * cos) / 2;
        AABB reach = new AABB(DESK.minX, DESK_PIVOT.y - halfY, DESK_PIVOT.z - halfZ,
                DESK.maxX, DESK_PIVOT.y + halfY, DESK_PIVOT.z + halfZ);
        if (!overlaps(reach, cell)) return solid;

        return BlockTurns.tilted(solid, slab, pivot, DESK_LEAN, facing);
    }
}
