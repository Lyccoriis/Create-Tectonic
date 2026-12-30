package com.lycoris.tectonic.content.survey.table;

import com.lycoris.tectonic.foundation.PartBreaking;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class ResearchTableBlock extends BaseEntityBlock implements IProxyHoveringInformation {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ResearchTableShape.shape(state.getValue(PART), state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ResearchTableShape.collision(state.getValue(PART), state.getValue(FACING));
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return getMainPos(state, pos);
    }

    public ResearchTableBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(
                this.stateDefinition.any()
                        .setValue(FACING, Direction.NORTH)
                        .setValue(PART, Part.MAIN)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(ResearchTableBlock::new);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos mainPos = context.getClickedPos();
        BlockPos extPos = getExtensionPos(mainPos, facing);

        if (!context.getLevel().getBlockState(extPos).canBeReplaced(context)) {
            return null;
        }

        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(PART, Part.MAIN);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            Direction facing = state.getValue(FACING);
            BlockPos extPos = getExtensionPos(pos, facing);
            level.setBlock(extPos,
                    this.defaultBlockState()
                            .setValue(FACING, facing)
                            .setValue(PART, Part.EXTENSION),
                    3
            );
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(getMainPos(state, pos)) instanceof ResearchTableBlockEntity table))
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (table.canTake(stack)) {
            if (!level.isClientSide) table.insert(player, stack);
            return ItemInteractionResult.SUCCESS;
        }
        if (table.canStudy()) {
            if (!level.isClientSide) table.study(player);
            return ItemInteractionResult.SUCCESS;
        }
        if (!level.isClientSide && hand == InteractionHand.MAIN_HAND) table.refuse(player, stack);
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(getMainPos(state, pos)) instanceof ResearchTableBlockEntity table))
            return InteractionResult.PASS;
        if (player.isShiftKeyDown()) return takeOut(table, state.getValue(PART), level, player);
        if (state.getValue(PART) == Part.EXTENSION && player.getMainHandItem().isEmpty() && table.hasBook()) {
            if (player instanceof ServerPlayer reader) table.read(reader, pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (table.canStudy()) {
            if (!level.isClientSide) table.study(player);
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide) table.showNextStep(player);
        return InteractionResult.PASS;
    }

    private static InteractionResult takeOut(ResearchTableBlockEntity table, Part part, Level level, Player player) {
        if (!player.getMainHandItem().isEmpty() || !table.hasBook() && !table.hasInput())
            return InteractionResult.PASS;
        if (!level.isClientSide) table.takeOut(player, part == Part.EXTENSION);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!movedByPiston && !state.is(newState.getBlock()) && !level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof ResearchTableBlockEntity table) {
                for (int i = 0; i < table.inventory.getSlots(); i++) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, table.inventory.getStackInSlot(i));
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos mainPos = getMainPos(state, pos);
        if (!level.isClientSide && !mainPos.equals(pos) && level.getBlockState(mainPos).is(this)) {
            PartBreaking.breakRoot(level, mainPos, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction,
                                  BlockState neighbourState, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        if (getOtherPos(state, pos).equals(neighbourPos) && !neighbourState.is(this)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (state.getValue(PART) != Part.MAIN) return null;
        return createTickerHelper(type, ModBlockEntities.RESEARCH_TABLE_BE.get(),
                (tickLevel, tickPos, tickState, be) -> be.tick());
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(PART) == Part.MAIN) {
            return new ResearchTableBlockEntity(pos, state);
        }
        return null;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public static BlockPos getExtensionPos(BlockPos mainPos, Direction facing) {
        return mainPos.relative(facing.getClockWise());
    }

    public static BlockPos getMainPos(BlockState state, BlockPos pos) {
        if (state.getValue(PART) == Part.MAIN) return pos;
        return pos.relative(state.getValue(FACING).getCounterClockWise());
    }

    public static BlockPos getOtherPos(BlockState state, BlockPos pos) {
        if (state.getValue(PART) == Part.MAIN) {
            return getExtensionPos(pos, state.getValue(FACING));
        }
        return getMainPos(state, pos);
    }

    public enum Part implements StringRepresentable {
        MAIN("main"),
        EXTENSION("extension");

        private final String name;

        Part(String name) { this.name = name; }

        @Override
        public String getSerializedName() { return name; }

        @Override
        public String toString() { return name; }
    }
}