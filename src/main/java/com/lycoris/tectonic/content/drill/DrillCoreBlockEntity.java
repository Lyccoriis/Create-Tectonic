package com.lycoris.tectonic.content.drill;

import com.simibubi.create.content.kinetics.base.IRotate;
import net.minecraft.util.Mth;
import com.lycoris.tectonic.client.drill.DrillSound;
import com.lycoris.tectonic.client.drill.MachineLoopSound;
import com.lycoris.tectonic.client.drill.OreDrillSounds;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModSounds;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Locale;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.createmod.catnip.lang.Lang;
import net.minecraft.ChatFormatting;

public class DrillCoreBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (status != DrillStatus.WORKING) {
            addNextStep(tooltip);
            return true;
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        Lang.builder("create_tectonic").translate("gui.goggles.drill_head")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic").add(headInventory.getStackInSlot(0).getHoverName())
                .style(ChatFormatting.AQUA)
                .forGoggles(tooltip, 1);
        if (slowdown > 1) {
            Lang.builder("create_tectonic")
                    .translate("gui.goggles.vein_crowded", String.format(Locale.ROOT, "%.1f", slowdown))
                    .style(ChatFormatting.GOLD)
                    .forGoggles(tooltip);
        }
        Lang.builder("create_tectonic").translate("gui.goggles.grade", grade.label())
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);

        if (output instanceof ItemDrillOutput items) {
            Lang.builder("create_tectonic").translate("gui.goggles.drill_output_items", items.displayCount())
                    .style(ChatFormatting.GRAY)
                    .forGoggles(tooltip);
        }
        containedFluidTooltip(tooltip, isPlayerSneaking, fluidHandler());

        return true;
    }

    private void addNextStep(List<Component> tooltip) {
        Lang.builder("create_tectonic").translate("gui.goggles.drill_stats").forGoggles(tooltip);
        Lang.builder("create_tectonic").translate("gui.goggles.drill_not_working")
                .style(ChatFormatting.RED)
                .forGoggles(tooltip);
        if (status == DrillStatus.NOTHING_HERE) {
            Lang.builder("create_tectonic").translate("gui.goggles.drill_no_ore_below")
                    .style(ChatFormatting.RED)
                    .forGoggles(tooltip);
        }
        Lang.builder("create_tectonic").translate("gui.goggles.drill_next_step")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic")
                .translate(status == DrillStatus.WRONG_OUTPUT
                        ? "gui.goggles.drill_step_wrong_output_" + kind().name()
                        : "gui.goggles.drill_step_" + status.name().toLowerCase(Locale.ROOT))
                .style(ChatFormatting.YELLOW)
                .forGoggles(tooltip, 1);
    }

    public static final int CYCLE_FRAMES = 320;
    public static final int STROKE_FRAMES = CYCLE_FRAMES / 4;
    private static final float NATIVE_SPEED = 64;
    private static final float MAX_RATE = 2;

    private float motion;
    private float prevMotion;
    private boolean motionSynced;
    private DrillStatus status = DrillStatus.IDLE;
    private Grade grade = Grade.BARREN;
    private DrillOutput output;
    private int progress;
    private int sentItems;
    private double slowdown = 1;
    private final ItemStackHandler headInventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            setChanged();
            sendData();
            refreshStatus();
            refreshStress();
        }
    };

    public DrillCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        output = kind().output().apply(this);
        behaviours.add(output.behaviour());
    }

    public ModDataComponents.DrillSavedData buildSavedData() {
        return new ModDataComponents.DrillSavedData(headInventory.getStackInSlot(0).copy());
    }

    public void restoreFromSavedData(ModDataComponents.DrillSavedData data) {
        headInventory.setStackInSlot(0, data.head().copy());
        setChanged();
        sendData();
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel) ActiveDrills.of(level).add(this);
    }

    @Override
    public void remove() {
        super.remove();
        if (level instanceof ServerLevel) ActiveDrills.of(level).remove(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (level instanceof ServerLevel) ActiveDrills.of(level).stopped(worldPosition);
    }

    @Override
    public float calculateStressApplied() {
        float base = super.calculateStressApplied();
        ItemStack head = headInventory.getStackInSlot(0);
        if (head.getItem() instanceof DrillHeadItem dh) {
            base *= dh.getHeadType().spec().stats().stressMultiplier();
        }
        lastStressApplied = base;
        return base;
    }

    private void refreshStress() {
        if (level == null || level.isClientSide || !hasNetwork()) return;
        getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!(level instanceof ServerLevel)) return;
        int stored = output instanceof ItemDrillOutput items ? items.getItemCount() : 0;
        if (stored != sentItems) {
            sentItems = stored;
            sendData();
        }
        refreshStatus();
    }

    private void refreshStatus() {
        if (!(level instanceof ServerLevel serverLevel) || output == null) return;
        ChunkPos chunk = new ChunkPos(miningPos());
        DrillStatus current = DrillCycle.check(serverLevel, chunk,
                headInventory.getStackInSlot(0), output, Math.abs(getSpeed()));
        if (current == DrillStatus.WORKING) ActiveDrills.of(level).working(serverLevel, worldPosition, chunk);
        else ActiveDrills.of(level).stopped(worldPosition);
        Grade here = OreDeposits.grade(serverLevel, chunk);
        double crowding = ActiveDrills.of(level).slowdown(worldPosition);
        if (current != status || here != grade || crowding != slowdown) {
            slowdown = crowding;
            status = current;
            grade = here;
            sendData();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (kind() == DrillKind.ORE) advanceMotion();
        else if (level.isClientSide) advanceStroke();
        if (level.isClientSide) tickSounds();
        if (!(level instanceof ServerLevel serverLevel) || status != DrillStatus.WORKING) return;
        ItemStack head = headInventory.getStackInSlot(0);
        progress++;
        if (progress < DrillCycle.cycleTicks(Math.abs(getSpeed()), head)
                * ActiveDrills.of(level).slowdown(worldPosition)) return;
        progress = 0;
        DrillCycle.run(serverLevel, new ChunkPos(miningPos()), head, output);
        decrementDurability(head);
        setChanged();
    }

    private void tickSounds() {
        DrillSound.tick(this);
        if (kind() == DrillKind.ORE) OreDrillSounds.tick(this);
        else MachineLoopSound.tick(this, ModSounds.DRILL_FLUID.get(), this::isDrilling);
    }

    private void advanceMotion() {
        prevMotion = motion;
        if (!isDrilling()) return;
        motion += Math.min(Math.abs(getSpeed()) / NATIVE_SPEED, MAX_RATE);
        if (motion < 2 * CYCLE_FRAMES) return;
        motion -= CYCLE_FRAMES;
        prevMotion -= CYCLE_FRAMES;
    }

    private void advanceStroke() {
        advanceMotion();
        if (isDrilling()) return;
        float rest = Mth.ceil(motion / STROKE_FRAMES) * STROKE_FRAMES;
        motion = Math.min(motion + 1, rest);
    }

    public float motion(float partialTick) {
        return Mth.lerp(partialTick, prevMotion, motion);
    }

    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
        super.addPropagationLocations(block, state, neighbours);
        if (kind() != DrillKind.ORE) return neighbours;
        BlockPos port = portPos();
        if (level.isLoaded(port)) neighbours.add(port);
        return neighbours;
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo,
                                     BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        return isPort(target) ? 1 : 0;
    }

    @Override
    public boolean isCustomConnection(KineticBlockEntity other, BlockState state, BlockState otherState) {
        return isPort(other);
    }

    private BlockPos portPos() {
        return kind().shape().portPos(worldPosition, getBlockState().getValue(DrillCoreBlock.HORIZONTAL_FACING));
    }

    private boolean isPort(KineticBlockEntity other) {
        return kind() == DrillKind.ORE && other instanceof DrillPortBlockEntity && other.getBlockPos().equals(portPos());
    }

    private void decrementDurability(ItemStack head) {
        if (!head.isDamageableItem()) return;
        head.setDamageValue(head.getDamageValue() + 1);
        if (DrillHeadItem.isWornOut(head)) refreshStatus();
    }

    public boolean isDrilling() {
        return status == DrillStatus.WORKING && getSpeed() != 0;
    }

    public DrillKind kind() {
        return ((DrillCoreBlock) getBlockState().getBlock()).kind();
    }

    public DrillOutput getOutput() {
        return output;
    }

    public IItemHandler itemHandler() {
        return output instanceof ItemDrillOutput items ? items.extractOnly() : null;
    }

    public IFluidHandler fluidHandler() {
        return output instanceof FluidDrillOutput fluids ? fluids.getCapability() : null;
    }

    public ItemStackHandler getHeadInventory() { return headInventory; }

    public BlockPos miningPos() {
        return kind().shape().miningPos(worldPosition, getBlockState().getValue(DrillCoreBlock.HORIZONTAL_FACING));
    }

    public boolean hasStoredOutput() {
        return !output.isEmpty();
    }

    public ItemStack takeHead() {
        ItemStack head = headInventory.getStackInSlot(0).copy();
        headInventory.setStackInSlot(0, ItemStack.EMPTY);
        return head;
    }

    public void installHead(ItemStack stack) {
        headInventory.setStackInSlot(0, stack.copyWithCount(1));
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.DRILL_ROTATION_BE.get(),
                (be, side) -> isOutputSide(be, side) ? be.itemHandler() : null
        );
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.DRILL_ROTATION_BE.get(),
                (be, side) -> isOutputSide(be, side) ? be.fluidHandler() : null
        );
    }

    private static boolean isOutputSide(DrillCoreBlockEntity be, Direction side) {
        if (be.kind() == DrillKind.ORE) return false;
        return side == null || side == be.getBlockState().getValue(DrillCoreBlock.HORIZONTAL_FACING);
    }

    @Override
    protected Block getStressConfigKey() {
        return getBlockState().getBlock();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        AABB box = super.createRenderBoundingBox();
        return kind() == DrillKind.ORE ? box.inflate(3.0) : box;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return super.getRenderBoundingBox().inflate(2.0);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(tag, provider, clientPacket);
        tag.put("head_inventory", headInventory.serializeNBT(provider));
        tag.putInt("progress", progress);
        if (kind() == DrillKind.ORE) tag.putFloat("motion", motion);
        if (clientPacket) {
            tag.putString("status", status.name());
            tag.putString("grade", grade.name());
            tag.putDouble("slowdown", slowdown);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.read(tag, provider, clientPacket);
        if (tag.contains("head_inventory"))
            headInventory.deserializeNBT(provider, tag.getCompound("head_inventory"));
        progress = tag.getInt("progress");
        if (tag.contains("motion") && !(clientPacket && motionSynced)) {
            motion = tag.getFloat("motion");
            prevMotion = motion;
            motionSynced = true;
        }
        if (clientPacket && tag.contains("status")) {
            status = DrillStatus.fromName(tag.getString("status"));
            grade = Grade.byName(tag.getString("grade"));
            slowdown = tag.getDouble("slowdown");
        }
    }
}