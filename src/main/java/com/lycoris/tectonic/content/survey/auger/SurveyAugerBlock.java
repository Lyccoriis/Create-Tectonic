package com.lycoris.tectonic.content.survey.auger;

import com.lycoris.tectonic.foundation.HandPlacement;
import com.lycoris.tectonic.content.compendium.BookHolder;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import net.minecraft.server.level.ServerPlayer;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

import javax.annotation.Nullable;

public class SurveyAugerBlock extends KineticBlock implements IBE<SurveyAugerBlockEntity> {
    public static final DirectionProperty HORIZONTAL_FACING =
            BlockStateProperties.HORIZONTAL_FACING;

    public SurveyAugerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getCounterClockWise();
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) removeStructure(state, level, pos);
        IBE.onRemove(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private static void removeStructure(BlockState state, Level level, BlockPos corePos) {
        Direction facing = state.getValue(HORIZONTAL_FACING);
        BlockPos origin = SurveyAugerShape.originOf(corePos, facing, SurveyAugerShape.CORE);
        for (int cell = 0; cell < SurveyAugerShape.CELLS; cell++) {
            BlockPos pos = SurveyAugerShape.at(origin, facing, cell);
            BlockState part = level.getBlockState(pos);
            if (part.getBlock() instanceof SurveyAugerStructureBlock
                    && part.getValue(SurveyAugerStructureBlock.FACING) == facing
                    && part.getValue(SurveyAugerStructureBlock.CELL) == cell) level.removeBlock(pos, false);
        }
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return SurveyAugerStructureBlock.dismantle(context.getLevel(), context.getClickedPos(),
                context.getClickedPos(), context.getPlayer());
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return onWrenched(state, context);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SurveyAugerShape.shape(SurveyAugerShape.CORE, state.getValue(HORIZONTAL_FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SurveyAugerShape.collision(SurveyAugerShape.CORE, state.getValue(HORIZONTAL_FACING));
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
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof SurveyAugerBlockEntity auger) {
            CompoundTag surveyed = auger.saveSurveyed();
            if (!surveyed.isEmpty() || auger.saveWaiting().length > 0) {
                for (ItemStack drop : drops) {
                    if (drop.getItem() == ModBlocks.SURVEY_AUGER.get().asItem()) {
                        CompoundTag tag = new CompoundTag();
                        tag.put("surveyed_chunks", surveyed);
                        tag.putLongArray("waiting_chunks", auger.saveWaiting());
                        tag.putInt("spiral_index", auger.getSpiralIndex());
                        drop.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                        break;
                    }
                }
            }
        }
        return drops;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return;
        CompoundTag tag = customData.copyTag();
        if (!tag.contains("surveyed_chunks")) return;

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof SurveyAugerBlockEntity auger) {
            auger.loadSurveyed(tag.getCompound("surveyed_chunks"));
            auger.loadWaiting(tag.getLongArray("waiting_chunks"));
            if (tag.contains("spiral_index")) {
                auger.restoreSpiralIndex(tag.getInt("spiral_index"));
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return useEmptyHand(level, pos, pos, SurveyAugerShape.CORE, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return useItem(stack, level, pos, player);
    }

    static ItemInteractionResult useItem(ItemStack held, Level level, BlockPos corePos, Player player) {
        int slot;
        if (SurveyAugerBlockEntity.acceptsHead(held)) slot = SurveyAugerBlockEntity.SLOT_HEAD;
        else if (held.getItem() instanceof TectonicCompendiumItem) slot = SurveyAugerBlockEntity.SLOT_COMPENDIUM;
        else return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(corePos) instanceof SurveyAugerBlockEntity auger))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        HandPlacement.insert(auger.inventory, slot, player, held);
        return ItemInteractionResult.SUCCESS;
    }

    static InteractionResult useEmptyHand(Level level, BlockPos corePos, BlockPos clicked, int cell, Player player) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(corePos) instanceof SurveyAugerBlockEntity auger)) return InteractionResult.PASS;

        boolean front = SurveyAugerShape.isFront(cell);
        if (!player.isShiftKeyDown()) {
            if (!front || !auger.hasBook()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer reader) TectonicCompendiumItem.open(reader, BookHolder.placed(
                    auger, auger.inventory, SurveyAugerBlockEntity.SLOT_COMPENDIUM, clicked), null);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        int slot = front ? SurveyAugerBlockEntity.SLOT_COMPENDIUM : SurveyAugerBlockEntity.SLOT_HEAD;
        if (auger.inventory.getStackInSlot(slot).isEmpty())
            slot = front ? SurveyAugerBlockEntity.SLOT_HEAD : SurveyAugerBlockEntity.SLOT_COMPENDIUM;
        ItemStack taken = auger.inventory.getStackInSlot(slot).copy();
        if (taken.isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        auger.inventory.setStackInSlot(slot, ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(taken);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getBlockEntityOptional(level, pos)
                .map(SurveyAugerBlockEntity::getComparatorOutput)
                .orElse(0);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public Class<SurveyAugerBlockEntity> getBlockEntityClass() {
        return SurveyAugerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SurveyAugerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SURVEY_AUGER_BE.get();
    }
}