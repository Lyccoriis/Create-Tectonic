package com.lycoris.tectonic.content.drill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class DrillShape {
    public enum Part { CORE, OUTPUT, FRAME, PORT }

    public record Cell(int index, int right, int up, int inward, Part part) {}

    private interface Layout {
        Cell cell(int index, int right, int up, int inward);
    }

    private static final List<Cell> ALL = new ArrayList<>();

    public static final DrillShape FRACKING = new DrillShape(1, 5, 3, 0, 2, 2, 1, DrillShape::frackingCell);
    public static final DrillShape ORE = new DrillShape(2, 3, 5, -2, 0, 0, 2, DrillShape::oreCell);

    public static final List<Cell> CELLS = Collections.unmodifiableList(ALL);

    private final List<Cell> cells;
    private final int halfWidth;
    private final int depth;
    private final int coreRight;
    private final int coreUp;
    private final int coreInward;
    private final int miningInward;

    private DrillShape(int halfWidth, int height, int depth, int coreRight, int coreUp, int coreInward,
                       int miningInward, Layout layout) {
        int first = ALL.size();
        for (int r = -halfWidth; r <= halfWidth; r++) {
            for (int u = 0; u < height; u++) {
                for (int i = 0; i < depth; i++) {
                    ALL.add(layout.cell(ALL.size(), r, u, i));
                }
            }
        }
        this.cells = List.copyOf(ALL.subList(first, ALL.size()));
        this.halfWidth = halfWidth;
        this.depth = depth;
        this.coreRight = coreRight;
        this.coreUp = coreUp;
        this.coreInward = coreInward;
        this.miningInward = miningInward;
    }

    public static DrillShape of(int cellIndex) {
        return cellIndex < ORE.cells.getFirst().index() ? FRACKING : ORE;
    }

    public List<Cell> cells() {
        return cells;
    }

    private static Cell frackingCell(int index, int r, int u, int i) {
        if (r == 0 && u == 2 && i == 2) return new Cell(index, r, u, i, Part.CORE);
        if (r != 0 && u == 2 && i == 1) return new Cell(index, r, u, i, Part.OUTPUT);
        return new Cell(index, r, u, i, Part.FRAME);
    }

    private static Cell oreCell(int index, int r, int u, int i) {
        if (u == 0 && i == 0 && r == -2) return new Cell(index, r, u, i, Part.CORE);
        if (u == 0 && i == 0 && r == 2) return new Cell(index, r, u, i, Part.PORT);
        if (u == 0 && i == 0 && r == 0) return new Cell(index, r, u, i, Part.OUTPUT);
        return new Cell(index, r, u, i, Part.FRAME);
    }

    public static BlockPos at(BlockPos origin, Direction facing, int right, int up, int inward) {
        return origin.relative(facing.getClockWise(), right).above(up).relative(facing.getOpposite(), inward);
    }

    public static BlockPos at(BlockPos origin, Direction facing, Cell cell) {
        return at(origin, facing, cell.right(), cell.up(), cell.inward());
    }

    public List<BlockPos> positions(BlockPos origin, Direction facing) {
        List<BlockPos> positions = new ArrayList<>(cells.size());
        for (Cell cell : cells) {
            positions.add(at(origin, facing, cell));
        }
        return positions;
    }

    public static BlockPos originOf(BlockPos pos, Direction facing, int cellIndex) {
        Cell cell = CELLS.get(cellIndex);
        return pos.relative(facing.getClockWise(), -cell.right())
                .below(cell.up())
                .relative(facing, cell.inward());
    }

    public BlockPos corePos(BlockPos origin, Direction facing) {
        return at(origin, facing, coreRight, coreUp, coreInward);
    }

    public BlockPos originFromCore(BlockPos corePos, Direction facing) {
        return corePos.relative(facing.getClockWise(), -coreRight).below(coreUp).relative(facing, coreInward);
    }

    public BlockPos miningPos(BlockPos corePos, Direction facing) {
        return at(originFromCore(corePos, facing), facing, 0, coreUp, miningInward);
    }

    public BlockPos portPos(BlockPos corePos, Direction facing) {
        return corePos.relative(facing.getClockWise(), -2 * coreRight);
    }

    public boolean hasFloor(Level level, BlockPos origin, Direction facing) {
        for (int right = -halfWidth; right <= halfWidth; right++) {
            for (int inward = 0; inward < depth; inward++) {
                BlockPos floorPos = at(origin, facing, right, 0, inward).below();
                if (!level.getBlockState(floorPos).isSolidRender(level, floorPos)) return false;
            }
        }
        return true;
    }

    public boolean hasSpace(Level level, BlockPos origin, Direction facing) {
        for (BlockPos p : positions(origin, facing)) {
            BlockState s = level.getBlockState(p);
            if (level.isOutsideBuildHeight(p) || !s.isAir() && !s.canBeReplaced()) return false;
        }
        return true;
    }
}
