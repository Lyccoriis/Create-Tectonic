package com.lycoris.tectonic.content.portabledrill;

import com.lycoris.tectonic.client.drill.MachineLoopSound;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.config.TServer;
import com.lycoris.tectonic.content.drill.ActiveDrills;
import com.lycoris.tectonic.content.drill.DrillCycle;
import com.lycoris.tectonic.content.drill.DrillStatus;
import com.lycoris.tectonic.content.drill.ItemDrillOutput;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import com.lycoris.tectonic.registry.ModDataMaps;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModSounds;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.TooltipHelper;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.catnip.lang.Lang;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Locale;

public class PortableDrillBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, IHaveHoveringInformation {
    private static final int OUTPUT_SLOTS = 9;
    private static final int LAVA_SYNC_STEP = 100;
    private static final float DEGREES_PER_RPM_TICK = 0.3f;

    private ItemDrillOutput output;
    private final LavaTank lava = new LavaTank();
    private final ItemStackHandler headInventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof DrillHeadItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level == null || level.isClientSide) return;
            sendData();
            refreshStatus();
        }
    };
    private final LerpedFloat slide = LerpedFloat.linear().startWithValue(0);
    private final LerpedFloat needle = LerpedFloat.linear().startWithValue(0);

    private DrillStatus status = DrillStatus.IDLE;
    private Grade grade = Grade.BARREN;
    private Component oreName = Component.empty();
    private int yieldPercent;
    private int reserve;
    private int sentItems;
    private int sentLava;
    private int progress;
    private double lavaDebt;
    private double slowdown = 1;
    private float rpm;
    private float angle;

    public PortableDrillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        output = new ItemDrillOutput(this, () -> OUTPUT_SLOTS);
        behaviours.add(output);
    }

    private static TServer.PortableDrill config() {
        return TConfigs.server().portableDrill;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel) lava.setCapacity(config().lavaCapacity.get());
    }

    private float speedShare() {
        return (15 - Math.min(15, level.getBestNeighborSignal(worldPosition))) / 15f;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            angle = (angle + rpm * DEGREES_PER_RPM_TICK) % 360;
            slide.chase(rpm > 0 ? 1 : 0, 0.125, LerpedFloat.Chaser.EXP);
            slide.tickChaser();
            needle.chase(lavaFill(), 0.125, LerpedFloat.Chaser.EXP);
            needle.tickChaser();
            MachineLoopSound.tick(this, ModSounds.PORTABLE_BURNER.get(), () -> rpm > 0);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) return;
        syncLava();
        if (status != DrillStatus.WORKING) return;

        float share = speedShare();
        lavaDebt += config().lavaPerTick.get() * share * fuelRate();
        int burn = (int) lavaDebt;
        if (burn > 0) {
            lavaDebt -= burn;
            if (lava.burn(burn) < burn) {
                refreshStatus();
                return;
            }
        }
        ItemStack head = headInventory.getStackInSlot(0);
        progress++;
        if (progress < DrillCycle.cycleTicks(config().maxRpm.get() * share, head) * slowdown) return;
        progress = 0;
        DrillCycle.run(serverLevel, new ChunkPos(worldPosition), head, output);
        wear(head);
        setChanged();
    }

    private float fuelRate() {
        DrillFuel fuel = fuelOf(lava.getFluid());
        return fuel == null ? 1 : fuel.rate();
    }

    private static DrillFuel fuelOf(FluidStack stack) {
        return stack.getFluidHolder().getData(ModDataMaps.PORTABLE_DRILL_FUEL);
    }

    private void wear(ItemStack head) {
        if (!head.isDamageableItem()) return;
        head.setDamageValue(head.getDamageValue() + 1);
        if (DrillHeadItem.isWornOut(head)) refreshStatus();
    }

    private void syncLava() {
        int amount = lava.getFluidAmount();
        if (Math.abs(amount - sentLava) < LAVA_SYNC_STEP && (amount == 0) == (sentLava == 0)) return;
        sentLava = amount;
        sendData();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide) return;
        refreshStatus();
        if (output.getItemCount() != sentItems) {
            sentItems = output.getItemCount();
            sendData();
        }
    }

    public void refreshStatus() {
        if (!(level instanceof ServerLevel serverLevel) || output == null) return;
        ChunkPos chunk = new ChunkPos(worldPosition);
        float share = speedShare();
        float speed = config().maxRpm.get() * share;
        Placement placement = OreDeposits.placement(serverLevel, chunk);
        DrillStatus current = DrillCycle.check(serverLevel, chunk, placement, headInventory.getStackInSlot(0),
                output, speed);
        if (current == DrillStatus.IDLE && share == 0) current = DrillStatus.PAUSED;
        if (current == DrillStatus.WORKING && lava.isEmpty()) current = DrillStatus.NO_FUEL;

        ActiveDrills drills = ActiveDrills.of(serverLevel);
        if (current == DrillStatus.WORKING) drills.working(serverLevel, worldPosition, chunk);
        else drills.stopped(worldPosition);
        double crowding = drills.slowdown(worldPosition);
        OreDefinition ore = placement.ore();
        Component name = ore == null ? Component.empty() : ore.output().displayName();
        Grade here = Grade.of(placement);
        int chance = Math.round(YieldCalculator.chance(placement) * 100);
        int left = Math.max(0, OreDeposits.reserve(serverLevel, placement));
        float shownRpm = current == DrillStatus.WORKING ? speed : 0;
        if (current == status && here == grade && chance == yieldPercent && left == reserve && name.equals(oreName)
                && crowding == slowdown && shownRpm == rpm)
            return;
        slowdown = crowding;
        status = current;
        grade = here;
        oreName = name;
        yieldPercent = chance;
        reserve = left;
        rpm = shownRpm;
        sendData();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }

    public ItemStack takeHead() {
        ItemStack head = headInventory.getStackInSlot(0).copy();
        headInventory.setStackInSlot(0, ItemStack.EMPTY);
        return head;
    }

    public void installHead(ItemStack stack) {
        headInventory.setStackInSlot(0, stack.copyWithCount(1));
    }

    public boolean takeHeadFor(Player player) {
        ItemStack head = takeHead();
        if (head.isEmpty()) return false;
        player.getInventory().placeItemBackInInventory(head);
        return true;
    }

    public IFluidHandler lavaHandler() {
        return lava;
    }

    public ItemStack head() {
        return headInventory.getStackInSlot(0);
    }

    public float headAngle(float partialTicks) {
        return angle + rpm * DEGREES_PER_RPM_TICK * partialTicks;
    }

    public float slideProgress(float partialTicks) {
        return slide.getValue(partialTicks);
    }

    public float needleFill(float partialTicks) {
        return needle.getValue(partialTicks);
    }

    public FluidStack lavaStack() {
        return lava.getFluid();
    }

    public float lavaFill() {
        return lava.getCapacity() <= 0 ? 0 : (float) lava.getFluidAmount() / lava.getCapacity();
    }

    private static LangBuilder lang() {
        return Lang.builder("create_tectonic");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().translate("gui.goggles.drill_status").style(ChatFormatting.GRAY).forGoggles(tooltip);
        lang().translate("gui.goggles.drill_status_" + status.name().toLowerCase(Locale.ROOT))
                .style(status == DrillStatus.WORKING ? ChatFormatting.GREEN : ChatFormatting.RED)
                .forGoggles(tooltip, 1);
        lang().translate("gui.goggles.portable_rpm", Math.round(rpm)).style(ChatFormatting.GRAY).forGoggles(tooltip);
        lang().translate("gui.goggles.ore", oreName).style(ChatFormatting.GRAY).forGoggles(tooltip);
        lang().translate("gui.goggles.grade", grade.label()).style(ChatFormatting.GRAY).forGoggles(tooltip);
        lang().translate("gui.goggles.yield", yieldPercent).style(ChatFormatting.GRAY).forGoggles(tooltip);
        lang().translate("gui.goggles.reserve_left", reserve).style(ChatFormatting.GRAY).forGoggles(tooltip);
        lang().translate("gui.goggles.drill_output_items", output.displayCount())
                .style(ChatFormatting.GRAY).forGoggles(tooltip);
        containedFluidTooltip(tooltip, isPlayerSneaking, lava);
        return true;
    }

    @Override
    public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        String problem = switch (status) {
            case NO_HEAD -> "no_head";
            case NO_FUEL -> "no_fuel";
            case WRONG_TIER -> "better_rig";
            case WRONG_OUTPUT -> "fluid_reserve";
            case DEPLETED -> "cluster_spent";
            case FULL -> "output_full";
            case WORKING -> grade == Grade.BARREN ? "barren_ground" : null;
            default -> null;
        };
        if (problem == null) return false;
        lang().translate("hint.portable_drill." + problem + ".title").style(ChatFormatting.GOLD).forGoggles(tooltip);
        Component hint = lang().translate("hint.portable_drill." + problem).component();
        for (Component line : TooltipHelper.cutTextComponent(hint, FontHelper.Palette.GRAY_AND_WHITE))
            lang().add(line.copy()).forGoggles(tooltip);
        return true;
    }

    public ItemStackHandler inventory() {
        return output.getInventory();
    }

    public boolean hasStoredOutput() {
        return !output.isEmpty();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (level instanceof ServerLevel) ActiveDrills.of(level).stopped(worldPosition);
    }

    @Override
    public void destroy() {
        super.destroy();
        output.spill(level, worldPosition);
        ItemStack head = takeHead();
        if (!head.isEmpty()) Block.popResource(level, worldPosition, head);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.PORTABLE_DRILL_BE.get(),
                (be, side) -> side == Direction.UP ? null : be.output.extractOnly()
        );
        event.registerBlock(
                Capabilities.FluidHandler.BLOCK,
                (level, pos, state, be, side) -> {
                    if (side != state.getValue(PortableDrillTopBlock.HORIZONTAL_FACING).getOpposite()) return null;
                    return level.getBlockEntity(pos.below()) instanceof PortableDrillBlockEntity drill ? drill.lava : null;
                },
                ModBlocks.PORTABLE_DRILL_TOP.get()
        );
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(tag, provider, clientPacket);
        tag.put("head", headInventory.serializeNBT(provider));
        tag.put("lava", lava.writeToNBT(provider, new CompoundTag()));
        if (clientPacket) {
            tag.putString("status", status.name());
            tag.putString("grade", grade.name());
            tag.putString("ore_name", Component.Serializer.toJson(oreName, provider));
            tag.putInt("yield", yieldPercent);
            tag.putInt("reserve", reserve);
            tag.putDouble("slowdown", slowdown);
            tag.putFloat("rpm", rpm);
            tag.putInt("lava_capacity", lava.getCapacity());
            return;
        }
        tag.putInt("progress", progress);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.read(tag, provider, clientPacket);
        headInventory.deserializeNBT(provider, tag.getCompound("head"));
        lava.readFromNBT(provider, tag.getCompound("lava"));
        if (clientPacket) {
            status = DrillStatus.fromName(tag.getString("status"));
            grade = Grade.byName(tag.getString("grade"));
            oreName = Component.Serializer.fromJson(tag.getString("ore_name"), provider);
            yieldPercent = tag.getInt("yield");
            reserve = tag.getInt("reserve");
            slowdown = tag.getDouble("slowdown");
            rpm = tag.getFloat("rpm");
            lava.setCapacity(tag.getInt("lava_capacity"));
            return;
        }
        progress = tag.getInt("progress");
    }

    private final class LavaTank extends FluidTank {
        LavaTank() {
            super(12000, fluid -> fuelOf(fluid) != null);
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
            if (status == DrillStatus.NO_FUEL && !isEmpty()) refreshStatus();
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        int burn(int amount) {
            return super.drain(amount, FluidAction.EXECUTE).getAmount();
        }
    }
}
