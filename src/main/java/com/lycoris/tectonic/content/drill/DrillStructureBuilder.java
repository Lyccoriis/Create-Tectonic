package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.content.drill.DrillShape.Cell;
import com.lycoris.tectonic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class DrillStructureBuilder {
    private DrillStructureBuilder() {}

    public static void place(Level level, BlockPos origin, Direction facing, DrillCoreBlock core) {
        DrillShape shape = core.kind().shape();
        for (BlockPos p : shape.positions(origin, facing)) {
            if (level.getBlockState(p).isAir() || level.getBlockState(p).canBeReplaced())
                level.destroyBlock(p, false);
        }

        for (Cell cell : shape.cells()) {
            if (cell.part() == DrillShape.Part.CORE || cell.part() == DrillShape.Part.OUTPUT) continue;
            placeCell(level, origin, facing, core, cell);
        }

        level.setBlock(shape.corePos(origin, facing), core.defaultBlockState()
                .setValue(DrillCoreBlock.HORIZONTAL_FACING, facing), 3);

        for (Cell cell : shape.cells()) {
            if (cell.part() == DrillShape.Part.OUTPUT) placeCell(level, origin, facing, core, cell);
        }
    }

    private static void placeCell(Level level, BlockPos origin, Direction facing, DrillCoreBlock core, Cell cell) {
        level.setBlock(DrillShape.at(origin, facing, cell), blockFor(core, cell).defaultBlockState()
                .setValue(DrillStructuralBlock.FACING, facing)
                .setValue(DrillStructuralBlock.CELL, cell.index()), 3);
    }

    private static Block blockFor(DrillCoreBlock core, Cell cell) {
        if (core.kind() != DrillKind.ORE) return ModBlocks.DRILL_STRUCTURE.get();
        return cell.part() == DrillShape.Part.PORT ? ModBlocks.ORE_DRILL_PORT.get() : ModBlocks.ORE_DRILL_STRUCTURE.get();
    }
}
