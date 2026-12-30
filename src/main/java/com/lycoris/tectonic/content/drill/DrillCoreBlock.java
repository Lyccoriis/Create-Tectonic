package com.lycoris.tectonic.content.drill;

import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.BlockGetter;
import com.lycoris.tectonic.foundation.HandPlacement;
import com.lycoris.tectonic.client.drill.NoParticleBlockExtensions;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.foundation.BreakPermission;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModDataComponents.DrillSavedData;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Consumer;

public class DrillCoreBlock extends HorizontalKineticBlock implements IBE<DrillCoreBlockEntity>, IWrenchable {
    private static boolean collapsing;

    private final DrillKind kind;

    public DrillCoreBlock(BlockBehaviour.Properties properties, DrillKind kind) {
        super(properties);
        this.kind = kind;
    }

    public DrillKind kind() {
        return kind;
    }

    static ItemStack buildDrillItem(DrillCoreBlockEntity core) {
        ItemStack item = new ItemStack(core.kind().item().get());
        DrillSavedData data = core.buildSavedData();
        if (data.hasData()) item.set(ModDataComponents.DRILL_SAVED_DATA.get(), data);
        return item;
    }

    public static void giveOrDrop(Level level, Player player, ItemStack stack) {
        if (player.isCreative()) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (ItemStack.isSameItemSameComponents(player.getInventory().getItem(i), stack)) return;
            }
        }
        if (!player.getInventory().add(stack)) {
            level.addFreshEntity(new ItemEntity(
                    level, player.getX(), player.getY(), player.getZ(), stack));
        }
    }

    static InteractionResult useEmptyHand(Level level, BlockPos corePos, Player player) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        return useHead(level, corePos, player, ItemStack.EMPTY);
    }

    static InteractionResult useHead(Level level, BlockPos corePos, Player player, ItemStack held) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(corePos) instanceof DrillCoreBlockEntity core)) return InteractionResult.PASS;

        if (held.getItem() instanceof DrillHeadItem) {
            ItemStack current = core.takeHead();
            player.getInventory().placeItemBackInInventory(current);
            core.installHead(HandPlacement.takeOne(held));
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            ItemStack head = core.takeHead();
            player.getInventory().placeItemBackInInventory(head);
        }
        return InteractionResult.SUCCESS;
    }

    static void collapse(Level level, BlockPos corePos, Direction facing, DrillCoreBlockEntity core,
                         boolean removeCore, Player giveTo, boolean dropDrill) {
        if (level.isClientSide || collapsing) return;
        collapsing = true;
        try {
            ItemStack drillItem = buildDrillItem(core);

            core.getOutput().spill(level, corePos);

            if (giveTo != null) {
                giveOrDrop(level, giveTo, drillItem);
            } else if (dropDrill) {
                level.addFreshEntity(new ItemEntity(level,
                        corePos.getX() + 0.5, corePos.getY() + 0.5, corePos.getZ() + 0.5, drillItem));
            }

            level.levelEvent(2001, corePos, Block.getId(AllBlocks.ANDESITE_CASING.getDefaultState()));

            DrillShape shape = core.kind().shape();
            for (BlockPos p : shape.positions(shape.originFromCore(corePos, facing), facing)) {
                if (level.getBlockState(p).getBlock() instanceof DrillStructuralBlock) level.removeBlock(p, false);
            }
            if (removeCore && level.getBlockState(corePos).getBlock() instanceof DrillCoreBlock)
                level.removeBlock(corePos, false);
        } finally {
            collapsing = false;
        }
    }

    static void breakByCreative(Level level, BlockPos corePos, Player player) {
        if (!player.isCreative() || !(level.getBlockEntity(corePos) instanceof DrillCoreBlockEntity core)) return;
        collapse(level, corePos, core.getBlockState().getValue(HORIZONTAL_FACING), core, true, null, false);
    }

    static InteractionResult dismantle(Level level, BlockPos clickedPos, BlockPos corePos, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player == null) return InteractionResult.PASS;
        BlockState state = level.getBlockState(corePos);
        if (!(state.getBlock() instanceof DrillCoreBlock)
                || !(level.getBlockEntity(corePos) instanceof DrillCoreBlockEntity core)) return InteractionResult.PASS;
        if (core.hasStoredOutput()) {
            player.displayClientMessage(
                    Component.translatable("gui.create_tectonic.drill.empty_first").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!BreakPermission.allows(level, clickedPos, player)) return InteractionResult.SUCCESS;
        collapse(level, corePos, state.getValue(HORIZONTAL_FACING), core, true, player, true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return dismantle(context.getLevel(), context.getClickedPos(), context.getClickedPos(), context.getPlayer());
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return dismantle(context.getLevel(), context.getClickedPos(), context.getClickedPos(), context.getPlayer());
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        Direction facing = state.getValue(HORIZONTAL_FACING);
        return kind == DrillKind.ORE ? facing.getClockWise().getAxis() : facing.getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        Direction facing = state.getValue(HORIZONTAL_FACING);
        return face == (kind == DrillKind.ORE ? facing.getCounterClockWise() : facing.getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (kind != DrillKind.ORE) return super.getShape(state, level, pos, context);
        return OreDrillColliders.core(state.getValue(HORIZONTAL_FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return useEmptyHand(level, pos, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DrillHeadItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return useHead(level, pos, player, stack) == InteractionResult.PASS
                ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        breakByCreative(level, pos, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos,
                         BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof DrillCoreBlockEntity core)
            collapse(level, pos, state.getValue(HORIZONTAL_FACING), core, false, null, true);
        IBE.onRemove(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public Class<DrillCoreBlockEntity> getBlockEntityClass() {
        return DrillCoreBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DrillCoreBlockEntity> getBlockEntityType() {
        return ModBlockEntities.DRILL_ROTATION_BE.get();
    }
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(kind.item().get());
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientBlockExtensions> consumer) {
        consumer.accept(NoParticleBlockExtensions.INSTANCE);
    }
}
