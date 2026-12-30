package com.lycoris.tectonic.content.casing;

import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class ReinforcedCasingBlock extends CasingBlock {
    public ReinforcedCasingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        BlockState encased = encasedFor(stack, level, pos, Direction.getNearest(player.getLookAngle()).getAxis());
        if (encased == null || !player.mayBuild()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        level.setBlockAndUpdate(pos, encased);
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        SoundType sound = encased.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        return ItemInteractionResult.SUCCESS;
    }

    @Nullable
    private static BlockState encasedFor(ItemStack stack, Level level, BlockPos pos, Axis axis) {
        if (AllBlocks.SHAFT.isIn(stack)) {
            return ModBlocks.REINFORCED_ENCASED_SHAFT.get().defaultBlockState().setValue(EncasedShaftBlock.AXIS, axis);
        }
        if (AllBlocks.COGWHEEL.isIn(stack) && CogWheelBlock.isValidCogwheelPosition(false, level, pos, axis)) {
            return ModBlocks.REINFORCED_ENCASED_COGWHEEL.get().defaultBlockState()
                    .setValue(EncasedCogwheelBlock.AXIS, axis);
        }
        if (AllBlocks.LARGE_COGWHEEL.isIn(stack) && CogWheelBlock.isValidCogwheelPosition(true, level, pos, axis)) {
            return ModBlocks.REINFORCED_ENCASED_LARGE_COGWHEEL.get().defaultBlockState()
                    .setValue(EncasedCogwheelBlock.AXIS, axis);
        }
        if (AllBlocks.FLUID_PIPE.isIn(stack)) {
            BlockState pipe = ModBlocks.REINFORCED_ENCASED_FLUID_PIPE.get().defaultBlockState();
            for (Direction side : Iterate.directionsInAxis(axis)) {
                pipe = pipe.setValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(side), true);
            }
            return pipe;
        }
        return null;
    }
}
