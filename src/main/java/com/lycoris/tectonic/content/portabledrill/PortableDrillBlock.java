package com.lycoris.tectonic.content.portabledrill;

import com.lycoris.tectonic.foundation.HandPlacement;
import com.lycoris.tectonic.content.drill.DrillClaims;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.foundation.BreakPermission;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public class PortableDrillBlock extends Block implements IBE<PortableDrillBlockEntity>, IWrenchable {
    public static final DirectionProperty HORIZONTAL_FACING = BlockStateProperties.HORIZONTAL_FACING;

    public static final BooleanProperty WINDOW = BooleanProperty.create("window");

    private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(Shapes.or(
            Block.box(0, 0, 0, 4, 4, 4),
            Block.box(12, 0, 0, 16, 4, 4),
            Block.box(0, 0, 12, 4, 4, 16),
            Block.box(12, 0, 12, 16, 4, 16),
            Block.box(0, 0, 4, 2, 3, 12),
            Block.box(14, 0, 4, 16, 3, 12),
            Block.box(1, 4, 1, 3, 14, 3),
            Block.box(13, 4, 1, 15, 14, 3),
            Block.box(1, 4, 13, 3, 14, 15),
            Block.box(13, 4, 13, 15, 14, 15),
            Block.box(0, 14, 0, 3, 16, 16),
            Block.box(13, 14, 0, 16, 16, 16),
            Block.box(1, 15, 1, 15, 16, 15)), Direction.NORTH);

    public PortableDrillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(HORIZONTAL_FACING, Direction.NORTH)
                .setValue(WINDOW, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(PortableDrillBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, WINDOW);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockState below = level.getBlockState(context.getClickedPos().below());
        Player player = context.getPlayer();
        if (below.isAir() || !below.getFluidState().isEmpty()) {
            if (player != null && level.isClientSide)
                player.displayClientMessage(Component.translatable("message.create_tectonic.portable_drill.needs_ground")
                        .withStyle(ChatFormatting.RED), true);
            return null;
        }
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos.above()).canBeReplaced()) {
            if (player != null && level.isClientSide)
                player.displayClientMessage(Component.translatable("gui.create_tectonic.drill.not_enough_space")
                        .withStyle(ChatFormatting.RED), true);
            return null;
        }
        if (level instanceof ServerLevel serverLevel && player != null
                && !DrillClaims.veinAllows(serverLevel, new ChunkPos(pos), pos.getY(), player)) {
            DrillClaims.refuse(player, "message.create_tectonic.vein_claimed");
            return null;
        }
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(HORIZONTAL_FACING));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
                                   boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, fromPos, movedByPiston);
        if (!level.isClientSide) withBlockEntityDo(level, pos, PortableDrillBlockEntity::refreshStatus);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide) return;
        BlockPos top = pos.above();
        BlockState above = level.getBlockState(top);
        if (!above.canBeReplaced() && !above.is(ModBlocks.PORTABLE_DRILL_TOP.get())) return;
        BlockState wanted = ModBlocks.PORTABLE_DRILL_TOP.get().defaultBlockState()
                .setValue(PortableDrillTopBlock.HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING));
        if (level.setBlock(top, wanted, UPDATE_ALL)) level.invalidateCapabilities(top);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (movedByPiston && !state.is(newState.getBlock())) {
            level.removeBlockEntity(pos);
            return;
        }
        if (!state.is(newState.getBlock()) && level.getBlockState(pos.above()).is(ModBlocks.PORTABLE_DRILL_TOP.get()))
            level.removeBlock(pos.above(), false);
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof DrillHeadItem) {
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            return onBlockEntityUseItemOn(level, pos, drill -> {
                ItemStack current = drill.takeHead();
                player.getInventory().placeItemBackInInventory(current);
                drill.installHead(HandPlacement.takeOne(stack));
                return ItemInteractionResult.SUCCESS;
            });
        }
        return onBlockEntityUseItemOn(level, pos, drill -> FluidUtil.interactWithFluidHandler(player, hand, drill.lavaHandler())
                ? ItemInteractionResult.SUCCESS
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        return onBlockEntityUse(level, pos, drill -> {
            if (player.isShiftKeyDown()) {
                if (level.isClientSide || drill.takeHeadFor(player)) return InteractionResult.SUCCESS;
                return InteractionResult.PASS;
            }
            if (!drill.hasStoredOutput()) return InteractionResult.PASS;
            if (!level.isClientSide) {
                giveOutput(drill, player);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2f,
                        1f + level.random.nextFloat());
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (context.getClickedFace().getAxis().isVertical()) return IWrenchable.super.onWrenched(state, context);
        Level level = context.getLevel();
        if (!level.isClientSide) {
            level.setBlock(context.getClickedPos(), state.cycle(WINDOW), UPDATE_ALL);
            IWrenchable.playRotateSound(level, context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !context.getLevel().isClientSide) {
            if (!BreakPermission.allows(context.getLevel(), context.getClickedPos(), player))
                return InteractionResult.SUCCESS;
            withBlockEntityDo(context.getLevel(), context.getClickedPos(), drill -> giveOutput(drill, player));
        }
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    private static void giveOutput(PortableDrillBlockEntity drill, Player player) {
        for (int slot = 0; slot < drill.inventory().getSlots(); slot++) {
            ItemStack stack = drill.inventory().getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            drill.inventory().setStackInSlot(slot, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getBlockEntityOptional(level, pos)
                .map(drill -> ItemHandlerHelper.calcRedstoneFromInventory(drill.inventory()))
                .orElse(0);
    }

    @Override
    public Class<PortableDrillBlockEntity> getBlockEntityClass() {
        return PortableDrillBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PortableDrillBlockEntity> getBlockEntityType() {
        return ModBlockEntities.PORTABLE_DRILL_BE.get();
    }
}
