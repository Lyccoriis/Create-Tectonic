package com.lycoris.tectonic.content.survey.auger;

import com.lycoris.tectonic.foundation.PartBreaking;
import com.lycoris.tectonic.foundation.BreakPermission;
import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class SurveyAugerStructureBlock extends Block implements IWrenchable, IProxyHoveringInformation {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, SurveyAugerShape.CELLS - 1);

    public SurveyAugerStructureBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CELL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    public static BlockPos corePos(BlockPos pos, BlockState state) {
        return SurveyAugerShape.corePos(pos, state.getValue(FACING), state.getValue(CELL));
    }

    private static boolean hasCore(BlockGetter level, BlockPos pos, BlockState state) {
        BlockState core = level.getBlockState(corePos(pos, state));
        return core.is(ModBlocks.SURVEY_AUGER.get())
                && core.getValue(SurveyAugerBlock.HORIZONTAL_FACING) == state.getValue(FACING);
    }

    static InteractionResult dismantle(Level level, BlockPos clickedPos, BlockPos corePos, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.SUCCESS;
        if (player == null) return InteractionResult.PASS;
        BlockState core = level.getBlockState(corePos);
        if (!core.is(ModBlocks.SURVEY_AUGER.get())) return InteractionResult.PASS;
        if (!BreakPermission.allows(level, clickedPos, player)) return InteractionResult.SUCCESS;
        List<ItemStack> drops = Block.getDrops(core, serverLevel, corePos, level.getBlockEntity(corePos),
                player, ItemStack.EMPTY);
        level.destroyBlock(corePos, false);
        if (!player.isCreative()) drops.forEach(player.getInventory()::placeItemBackInInventory);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return dismantle(context.getLevel(), context.getClickedPos(),
                corePos(context.getClickedPos(), state), context.getPlayer());
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return onWrenched(state, context);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SurveyAugerShape.shape(state.getValue(CELL), state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SurveyAugerShape.collision(state.getValue(CELL), state.getValue(FACING));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.SURVEY_AUGER_ITEM.get());
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return corePos(pos, state);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(corePos(pos, state)) instanceof SurveyAugerBlockEntity auger
                ? auger.getComparatorOutput()
                : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return SurveyAugerBlock.useEmptyHand(level, corePos(pos, state), pos, state.getValue(CELL), player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return SurveyAugerBlock.useItem(stack, level, corePos(pos, state), player);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && hasCore(level, pos, state)) {
            PartBreaking.breakRoot(level, corePos(pos, state), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock()) && hasCore(level, pos, state))
            level.destroyBlock(corePos(pos, state), true);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
