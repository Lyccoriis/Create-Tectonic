package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FluidPortBlockEntity extends BlockEntity {
    public FluidPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_PORT_BE.get(), pos, state);
    }
}
