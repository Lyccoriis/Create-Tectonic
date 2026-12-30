package com.lycoris.tectonic.content.portabledrill;

import com.lycoris.tectonic.foundation.PartBreaking;
import com.lycoris.tectonic.content.drill.FluidPortBlockEntity;
import com.lycoris.tectonic.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PortableDrillTopBlock extends Block implements EntityBlock, IWrenchable, IProxyHoveringInformation {
    public static final DirectionProperty HORIZONTAL_FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(Shapes.or(
            Block.box(0, 0, 0, 3, 4, 16),
            Block.box(13, 0, 0, 16, 4, 16),
            Block.box(1, 0, 1, 15, 13, 15),
            Block.box(3, 4, 0, 13, 12, 1),
            Block.box(3, 3, 15, 13, 13, 16)), Direction.NORTH);

    public PortableDrillTopBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(PortableDrillTopBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPortBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(HORIZONTAL_FACING));
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.PORTABLE_DRILL_ITEM.get());
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return pos.below();
    }

    private static boolean hasBase(Level level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(ModBlocks.PORTABLE_DRILL.get());
    }

    private static BlockHitResult atBase(BlockPos pos, BlockHitResult hit) {
        return new BlockHitResult(hit.getLocation(), hit.getDirection(), pos.below(), hit.isInside());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!hasBase(level, pos)) return InteractionResult.PASS;
        return level.getBlockState(pos.below()).useWithoutItem(level, player, atBase(pos, hit));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!hasBase(level, pos)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return level.getBlockState(pos.below()).useItemOn(stack, level, player, hand, atBase(pos, hit));
    }

    private static UseOnContext baseContext(UseOnContext context) {
        BlockHitResult hit = atBase(context.getClickedPos(), new BlockHitResult(context.getClickLocation(),
                context.getClickedFace(), context.getClickedPos(), context.isInside()));
        return new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(),
                context.getItemInHand(), hit);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        BlockPos base = context.getClickedPos().below();
        BlockState baseState = context.getLevel().getBlockState(base);
        if (!(baseState.getBlock() instanceof IWrenchable wrenchable)) return InteractionResult.PASS;
        return wrenchable.onWrenched(baseState, baseContext(context));
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos base = context.getClickedPos().below();
        BlockState baseState = context.getLevel().getBlockState(base);
        if (!(baseState.getBlock() instanceof IWrenchable wrenchable)) return InteractionResult.PASS;
        return wrenchable.onSneakWrenched(baseState, baseContext(context));
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && hasBase(level, pos)) PartBreaking.breakRoot(level, pos.below(), player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock()) && hasBase(level, pos))
            level.destroyBlock(pos.below(), true);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
