package com.lycoris.tectonic.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlock;
import com.simibubi.create.content.contraptions.Contraption;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Contraption.class)
public class ContraptionDropMixin {
    @WrapOperation(method = "addBlocksToWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void create_tectonic$keepDrillHead(BlockState state, LevelAccessor level, BlockPos pos,
                                               BlockEntity none, Operation<Void> original,
                                               @Local StructureTemplate.StructureBlockInfo info) {
        BlockEntity saved = none;
        if (state.getBlock() instanceof TectonicDrillBlock && info.nbt() != null && level instanceof Level world)
            saved = BlockEntity.loadStatic(pos, state, info.nbt(), world.registryAccess());
        original.call(state, level, pos, saved);
    }
}
