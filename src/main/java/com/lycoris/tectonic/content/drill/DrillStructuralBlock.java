package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.client.drill.NoParticleBlockExtensions;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;

import java.util.function.Consumer;

public class DrillStructuralBlock extends Block implements IWrenchable, IProxyHoveringInformation {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, DrillShape.CELLS.size() - 1);

    public DrillStructuralBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CELL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CELL);
    }

    static DrillShape.Cell cellOf(BlockState state) {
        return DrillShape.CELLS.get(state.getValue(CELL));
    }

    public static BlockPos originPos(BlockPos pos, BlockState state) {
        return DrillShape.originOf(pos, state.getValue(FACING), state.getValue(CELL));
    }

    public static BlockPos corePos(BlockPos pos, BlockState state) {
        return DrillShape.of(state.getValue(CELL)).corePos(originPos(pos, state), state.getValue(FACING));
    }

    public static DrillCoreBlockEntity coreOf(BlockGetter level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(corePos(pos, state)) instanceof DrillCoreBlockEntity core) return core;
        return null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(state);
    }

    private static VoxelShape shapeOf(BlockState state) {
        DrillShape.Cell cell = cellOf(state);
        Direction facing = state.getValue(FACING);
        return DrillShape.of(cell.index()) == DrillShape.ORE
                ? OreDrillColliders.of(cell, facing)
                : FrackingDrillColliders.of(cell, facing);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        Item item = level.getBlockState(corePos(pos, state)).getBlock() instanceof DrillCoreBlock core
                ? core.kind().item().get()
                : ModBlocks.ORE_DRILL_ITEM.get();
        return new ItemStack(item);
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
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return DrillCoreBlock.dismantle(context.getLevel(), context.getClickedPos(),
                corePos(context.getClickedPos(), state), context.getPlayer());
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return DrillCoreBlock.dismantle(context.getLevel(), context.getClickedPos(),
                corePos(context.getClickedPos(), state), context.getPlayer());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return DrillCoreBlock.useEmptyHand(level, corePos(pos, state), player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DrillHeadItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return DrillCoreBlock.useHead(level, corePos(pos, state), player, stack) == InteractionResult.PASS
                ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        DrillCoreBlock.breakByCreative(level, corePos(pos, state), player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock())) {
            BlockPos corePos = corePos(pos, state);
            if (level.getBlockState(corePos).getBlock() instanceof DrillCoreBlock
                    && level.getBlockEntity(corePos) instanceof DrillCoreBlockEntity core)
                DrillCoreBlock.collapse(level, corePos, state.getValue(FACING), core, true, null, true);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientBlockExtensions> consumer) {
        consumer.accept(NoParticleBlockExtensions.INSTANCE);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(
                Capabilities.ItemHandler.BLOCK,
                (level, pos, state, be, side) -> {
                    if (cellOf(state).part() != DrillShape.Part.OUTPUT) return null;
                    DrillCoreBlockEntity core = coreOf(level, pos, state);
                    return core == null ? null : core.itemHandler();
                },
                ModBlocks.DRILL_STRUCTURE.get(), ModBlocks.ORE_DRILL_STRUCTURE.get()
        );
        event.registerBlock(
                Capabilities.FluidHandler.BLOCK,
                (level, pos, state, be, side) -> {
                    if (cellOf(state).part() != DrillShape.Part.OUTPUT) return null;
                    DrillCoreBlockEntity core = coreOf(level, pos, state);
                    return core == null ? null : core.fluidHandler();
                },
                ModBlocks.DRILL_STRUCTURE.get(), ModBlocks.ORE_DRILL_STRUCTURE.get()
        );
    }
}
