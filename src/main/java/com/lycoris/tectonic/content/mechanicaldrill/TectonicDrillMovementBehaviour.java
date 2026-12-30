package com.lycoris.tectonic.content.mechanicaldrill;

import com.lycoris.tectonic.client.mechanicaldrill.TectonicDrillActorVisual;
import com.lycoris.tectonic.client.mechanicaldrill.TectonicDrillRenderer;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ActorVisual;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.content.kinetics.drill.DrillMovementBehaviour;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

public class TectonicDrillMovementBehaviour extends DrillMovementBehaviour {
    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices, MultiBufferSource buffer) {
        TectonicDrillRenderer.renderInContraption(context, renderWorld, matrices, buffer);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public @Nullable ActorVisual createVisual(VisualizationContext visualizationContext, VirtualRenderWorld simulationWorld, MovementContext movementContext) {
        return new TectonicDrillActorVisual(visualizationContext, simulationWorld, movementContext);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (!context.world.isClientSide
                && context.contraption.getStorage().getFluids().storages.get(context.localPos) instanceof DrillMountedStorage own) {
            int before = own.fluid().getAmount();
            DrillIntake.absorb(context.world, pos, context.contraption.getStorage().getFluids(), own.tank());
            if (own.fluid().getAmount() != before) own.markDirty();
        }
        super.visitNewPosition(context, pos);
    }

    @Override
    public ItemStack canBeDisabledVia(MovementContext context) {
        ItemStack stack = super.canBeDisabledVia(context);
        stack.set(ModDataComponents.HEAD_TYPE.get(), MechanicalDrillHeads.fromContext(context));
        return stack;
    }

    @Override
    protected float getBlockBreakingSpeed(MovementContext context) {
        BlockPos breakingPos = NBTHelper.readBlockPos(context.data, "BreakingPos");
        return super.getBlockBreakingSpeed(context)
                * MechanicalDrillHeads.speedMultiplier(MechanicalDrillHeads.fromContext(context), context.world, breakingPos);
    }

    @Override
    protected void destroyBlock(MovementContext context, BlockPos breakingPos) {
        DrillHeadItem.HeadType headType = MechanicalDrillHeads.fromContext(context);
        BlockState state = context.world.getBlockState(breakingPos);
        boolean silkTouch = MechanicalDrillHeads.rollSilkTouch(headType, context.world.random);
        int copies = MechanicalDrillHeads.rollDropCopies(headType, state, context.world.random);
        MechanicalDrillHeads.breakBlock(context.world, breakingPos, silkTouch, copies, stack -> collectOrDropItem(context, stack));
    }

    @Override
    protected void onBlockBroken(MovementContext context, BlockPos pos, BlockState brokenState) {
        super.onBlockBroken(context, pos, brokenState);

        if (!MechanicalDrillHeads.isObsidian(MechanicalDrillHeads.fromContext(context))) return;

        Direction facing = context.state.getValue(TectonicDrillBlock.FACING);
        Vec3 worldFacing = context.rotation.apply(Vec3.atLowerCornerOf(facing.getNormal()));
        BlockPos behind = pos.relative(Direction.getNearest(worldFacing.x, worldFacing.y, worldFacing.z));
        if (new ChunkPos(behind).equals(new ChunkPos(pos))
                && canBreak(context.world, behind, context.world.getBlockState(behind))) {
            destroyBlock(context, behind);
        }
    }
}
