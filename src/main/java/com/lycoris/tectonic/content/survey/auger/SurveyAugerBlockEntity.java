package com.lycoris.tectonic.content.survey.auger;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.compendium.BookSync;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.survey.ChunkSurvey;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.createmod.catnip.lang.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SurveyAugerBlockEntity extends KineticBlockEntity {
    private static final int RADIUS_IRON      = 2;
    private static final int RADIUS_BRASS     = 3;
    private static final int RADIUS_DIAMOND   = 5;
    private static final int RADIUS_NETHERITE = 7;
    private static final int RADIUS_CREATIVE  = 10;

    private static final int OBSIDIAN_EXTRA_RADIUS = 2;
    private static final float OBSIDIAN_INTERVAL = 1.5f;
    private static final float QUARTZ_INTERVAL = 0.5f;

    public static final int SLOT_HEAD = 0;
    public static final int SLOT_COMPENDIUM = 1;
    private static final int INVENTORY_SIZE = 2;

    public static final int CYCLE_TICKS = 160;
    public static final int PAGE_TICKS = 40;
    public static final int SLIDE_TICKS = 40;
    private static final int TURN_START = 12;
    private static final int TURN_END = 28;

    public final ItemStackHandler inventory = new ItemStackHandler(INVENTORY_SIZE) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_HEAD -> acceptsHead(stack);
                case SLOT_COMPENDIUM ->
                        stack.getItem() instanceof TectonicCompendiumItem;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == SLOT_HEAD) {
                spiralOffsets.clear();
                spiralIndex = 0;
                updateStress();
            }
            if (slot == SLOT_COMPENDIUM) {
                bookPending = true;
                seenRevision = -1;
            }
            setChanged();
            if (level != null && !level.isClientSide) sendData();
        }
    };

    private int tickCounter;
    private int spiralIndex;
    private boolean bookPending;
    private int seenRevision = -1;
    private int surveyedCount;
    private int veinCount;
    private int waitingCount;
    private List<int[]> spiralOffsets = new ArrayList<>();
    private int slideTick;
    private int prevSlideTick;
    private int bookTick;
    private int prevBookTick;

    private final Map<ResourceLocation, LongLinkedOpenHashSet> surveyed = new LinkedHashMap<>();
    private final LongLinkedOpenHashSet waiting = new LongLinkedOpenHashSet();
    private final LongLinkedOpenHashSet ready = new LongLinkedOpenHashSet();
    private final LongOpenHashSet veins = new LongOpenHashSet();

    public SurveyAugerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public float calculateStressApplied() {
        float base = TConfigs.server().auger.augerSuPerRpm.get();
        ItemStack head = inventory.getStackInSlot(SLOT_HEAD);
        if (!(head.getItem() instanceof DrillHeadItem item)) return base;
        return base * (float) item.getHeadType().spec().stats().stressMultiplier();
    }

    private void updateStress() {
        if (level != null && !level.isClientSide && hasNetwork())
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
    }

    private HeadBranch branch() {
        ItemStack head = inventory.getStackInSlot(SLOT_HEAD);
        return head.getItem() instanceof DrillHeadItem item ? item.getHeadType().spec().branch() : HeadBranch.MAIN;
    }

    private int surveyInterval(float rpm) {
        int interval = TConfigs.server().auger.getAugerInterval(rpm);
        float factor = switch (branch()) {
            case QUARTZ -> QUARTZ_INTERVAL;
            case OBSIDIAN -> OBSIDIAN_INTERVAL;
            default -> 1;
        };
        return Math.max(1, Math.round(interval * factor));
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel serverLevel) serverTick(serverLevel, worldPosition);
        else animate();
    }

    private void animate() {
        boolean working = getSpeed() != 0 && hasHead() && hasBook()
                && (spiralOffsets.isEmpty() || spiralIndex < spiralOffsets.size());
        prevSlideTick = slideTick;
        prevBookTick = bookTick;
        slideTick = Mth.clamp(slideTick + (working ? 1 : -1), 0, SLIDE_TICKS);
        int phase = bookTick % PAGE_TICKS;
        if (working || phase > TURN_START && phase < TURN_END) bookTick++;
        if (bookTick == CYCLE_TICKS) {
            bookTick = 0;
            prevBookTick -= CYCLE_TICKS;
        }
    }

    public float slideTime(float partialTick) {
        return Mth.lerp(partialTick, prevSlideTick, slideTick);
    }

    public float bookTime(float partialTick) {
        return Mth.lerp(partialTick, prevBookTick, bookTick);
    }

    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
        super.addPropagationLocations(block, state, neighbours);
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
        Direction facing = getBlockState().getValue(SurveyAugerBlock.HORIZONTAL_FACING);
        return worldPosition.relative(facing.getClockWise());
    }

    private boolean isPort(KineticBlockEntity other) {
        return other instanceof SurveyAugerPortBlockEntity && other.getBlockPos().equals(portPos());
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1).expandTowards(0, 2, 0);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!level.isClientSide) ItemHelper.dropContents(level, worldPosition, inventory);
    }

    private void serverTick(ServerLevel level, BlockPos pos) {
        if (bookPending) writeToBook(level);

        float rpm = Math.abs(getSpeed());
        if (rpm == 0) return;

        if (!hasHead() || !hasBook()) return;

        if (spiralOffsets.isEmpty()) {
            spiralOffsets = buildSpiral(getRadius());
            spiralIndex   = 0;
        }

        tickCounter++;
        if (tickCounter < surveyInterval(rpm)) return;
        tickCounter = 0;

        ItemStack compendium = inventory.getStackInSlot(SLOT_COMPENDIUM);
        UUID bookId = TectonicCompendiumItem.bookId(compendium);
        CompendiumBook book = CompendiumBook.get(level.getServer(), bookId);
        if (book == null) return;
        if (book.mapRevision() != seenRevision) collectReady(level, book);

        if (!ready.isEmpty()) {
            long packed = ready.removeFirstLong();
            waiting.remove(packed);
            visit(level, book, new ChunkPos(packed));
        } else if (spiralIndex < spiralOffsets.size()) {
            int[]    offset = spiralOffsets.get(spiralIndex);
            ChunkPos center = new ChunkPos(pos);
            ChunkPos target = new ChunkPos(center.x + offset[0], center.z + offset[1]);

            visit(level, book, target);
            if (branch() == HeadBranch.AMETHYST) {
                ChunkPos mother = OreDeposits.getMotherPos(level, target);
                if (mother != null) visit(level, book, mother);
            }
            spiralIndex++;
        } else {
            return;
        }
        count(level);
        BookSync.view(level.getServer(), bookId, book);
        TectonicCompendiumItem.refreshSummary(compendium, book);
        updateComparators(level, pos);
        setChanged();
        sendData();
    }

    private void collectReady(ServerLevel level, CompendiumBook book) {
        seenRevision = book.mapRevision();
        ResourceLocation dimension = level.dimension().location();
        ready.clear();
        for (long packed : waiting) {
            ChunkPos chunk = new ChunkPos(packed);
            if (book.isOpen(SquareKey.of(dimension, chunk.x, chunk.z))) ready.add(packed);
        }
    }

    private void count(ServerLevel level) {
        LongLinkedOpenHashSet done = surveyed.get(level.dimension().location());
        surveyedCount = done == null ? 0 : done.size();
        veinCount = veins.size();
        waitingCount = waiting.size();
    }

    private void updateComparators(ServerLevel level, BlockPos pos) {
        Direction facing = getBlockState().getValue(SurveyAugerBlock.HORIZONTAL_FACING);
        BlockPos origin = SurveyAugerShape.originOf(pos, facing, SurveyAugerShape.CORE);
        for (int cell = 0; cell < SurveyAugerShape.CELLS; cell++) {
            BlockPos part = SurveyAugerShape.at(origin, facing, cell);
            level.updateNeighbourForOutputSignal(part, level.getBlockState(part).getBlock());
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (!hasHead()) {
            addNextStep(tooltip, "gui.goggles.drill_step_no_head");
            return true;
        }
        if (!hasBook()) {
            addNextStep(tooltip, "gui.goggles.auger_step_compendium");
            return true;
        }
        boolean complete = !spiralOffsets.isEmpty() && spiralIndex >= spiralOffsets.size();
        if (!complete && getSpeed() == 0) {
            addNextStep(tooltip, "gui.goggles.auger_step_idle");
            return true;
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (complete) {
            Lang.builder("create_tectonic").translate("gui.goggles.auger_complete")
                    .style(ChatFormatting.GREEN)
                    .forGoggles(tooltip);
            Lang.builder("create_tectonic")
                    .translate("gui.goggles.auger_result", surveyedCount, veinCount, waitingCount)
                    .style(ChatFormatting.GRAY)
                    .forGoggles(tooltip, 1);
        } else if (waitingCount > 0) {
            Lang.builder("create_tectonic").translate("gui.goggles.auger_waiting", waitingCount)
                    .style(ChatFormatting.GOLD)
                    .forGoggles(tooltip);
        }
        Lang.builder("create_tectonic").translate("gui.goggles.drill_head")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic").add(inventory.getStackInSlot(SLOT_HEAD).getHoverName())
                .style(ChatFormatting.AQUA)
                .forGoggles(tooltip, 1);
        Lang.builder("create_tectonic")
                .translate("gui.goggles.auger_mode_" + branch().getSerializedName())
                .style(ChatFormatting.DARK_GRAY)
                .forGoggles(tooltip, 1);
        Lang.builder("create_tectonic").translate("gui.goggles.auger_compendium")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic").add(inventory.getStackInSlot(SLOT_COMPENDIUM).getHoverName())
                .style(ChatFormatting.AQUA)
                .forGoggles(tooltip, 1);
        Lang.builder("create_tectonic").translate("gui.goggles.chunks_surveyed", spiralIndex, spiralOffsets.size())
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        return true;
    }

    private void addNextStep(List<Component> tooltip, String step) {
        Lang.builder("create_tectonic").translate("gui.goggles.auger_stats").forGoggles(tooltip);
        Lang.builder("create_tectonic").translate("gui.goggles.drill_not_working")
                .style(ChatFormatting.RED)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic").translate("gui.goggles.drill_next_step")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic").translate(step)
                .style(ChatFormatting.YELLOW)
                .forGoggles(tooltip, 1);
    }

    private void writeToBook(ServerLevel level) {
        bookPending = false;
        ItemStack compendium = inventory.getStackInSlot(SLOT_COMPENDIUM);
        if (compendium.isEmpty()) return;
        UUID bookId = TectonicCompendiumItem.bookId(compendium);
        CompendiumBook book = CompendiumBook.get(level.getServer(), bookId);
        if (book == null) return;

        surveyed.forEach((dimension, chunks) ->
                chunks.forEach(packed -> book.markKnown(dimension, new ChunkPos(packed), level.getGameTime())));
        waiting.forEach(packed -> book.markWaiting(level.dimension().location(), new ChunkPos(packed)));
        BookSync.view(level.getServer(), bookId, book);
        TectonicCompendiumItem.refreshSummary(compendium, book);
        setChanged();
    }

    private void visit(ServerLevel level, CompendiumBook book, ChunkPos chunkPos) {
        ResourceLocation dimension = level.dimension().location();
        LongLinkedOpenHashSet done = surveyed.computeIfAbsent(dimension, d -> new LongLinkedOpenHashSet());
        if (done.contains(chunkPos.toLong())) return;
        if (!book.isOpen(SquareKey.of(dimension, chunkPos.x, chunkPos.z))) {
            int side = getRadius() * 2 + 1;
            if (waiting.size() < side * side && waiting.add(chunkPos.toLong())) book.markWaiting(dimension, chunkPos);
            return;
        }

        done.add(chunkPos.toLong());
        ChunkSurvey.survey(level, chunkPos);
        book.markKnown(dimension, chunkPos, level.getGameTime());
        Placement placement = OreDeposits.placement(level, chunkPos);
        if (!placement.hasOre()) return;
        ChunkPos mother = placement.motherPos();
        veins.add((mother == null ? chunkPos : mother).toLong());
    }

    public int getComparatorOutput() {
        if (spiralOffsets.isEmpty()) return 0;
        return (int) Math.floor(15.0 * spiralIndex / spiralOffsets.size());
    }

    public int getSpiralIndex()  { return spiralIndex; }

    public boolean hasHead() {
        return acceptsHead(inventory.getStackInSlot(SLOT_HEAD));
    }

    public boolean hasBook() {
        return inventory.getStackInSlot(SLOT_COMPENDIUM).getItem() instanceof TectonicCompendiumItem;
    }

    static boolean acceptsHead(ItemStack stack) {
        return stack.getItem() instanceof DrillHeadItem && !DrillHeadItem.isWornOut(stack);
    }

    public CompoundTag saveSurveyed() {
        CompoundTag tag = new CompoundTag();
        surveyed.forEach((dimension, chunks) -> tag.putLongArray(dimension.toString(), chunks.toLongArray()));
        return tag;
    }

    public void loadSurveyed(CompoundTag tag) {
        surveyed.clear();
        for (String key : tag.getAllKeys()) {
            surveyed.put(ResourceLocation.parse(key), new LongLinkedOpenHashSet(tag.getLongArray(key)));
        }
    }

    public long[] saveWaiting() {
        return waiting.toLongArray();
    }

    public void loadWaiting(long[] chunks) {
        waiting.clear();
        ready.clear();
        for (long chunk : chunks) waiting.add(chunk);
        waitingCount = waiting.size();
        seenRevision = -1;
    }

    public void restoreSpiralIndex(int index) {
        this.spiralIndex = index;
        if (hasHead()) spiralOffsets = buildSpiral(getRadius());
    }

    private int getRadius() {
        ItemStack head = inventory.getStackInSlot(SLOT_HEAD);
        if (!(head.getItem() instanceof DrillHeadItem headItem)) return RADIUS_IRON;
        int radius = switch (headItem.getHeadType().spec().tier()) {
            case BRASS -> RADIUS_BRASS;
            case DIAMOND -> RADIUS_DIAMOND;
            case NETHERITE -> RADIUS_NETHERITE;
            case CREATIVE -> RADIUS_CREATIVE;
            default -> RADIUS_IRON;
        };
        return branch() == HeadBranch.OBSIDIAN ? radius + OBSIDIAN_EXTRA_RADIUS : radius;
    }

    private static List<int[]> buildSpiral(int radius) {
        int size = radius * 2 + 1;
        List<int[]> result = new ArrayList<>(size * size);
        int x = 0, z = 0, dx = 0, dz = -1;
        for (int i = 0; i < size * size; i++) {
            if (x >= -radius && x <= radius && z >= -radius && z <= radius)
                result.add(new int[]{x, z});
            if (x == z || (x < 0 && x == -z) || (x > 0 && x == 1 - z)) {
                int temp = dx; dx = -dz; dz = temp;
            }
            x += dx; z += dz;
        }
        return result;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(tag, provider, clientPacket);
        tag.put("inventory",       inventory.serializeNBT(provider));
        tag.putInt("tick_counter", tickCounter);
        tag.putInt("spiral_index", spiralIndex);

        if (clientPacket) {
            tag.putInt("surveyed_count", surveyedCount);
            tag.putInt("vein_count", veinCount);
            tag.putInt("waiting_count", waitingCount);
        } else {
            tag.put("surveyed_chunks", saveSurveyed());
            tag.putLongArray("waiting_chunks", saveWaiting());
            tag.putLongArray("veins", veins.toLongArray());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.read(tag, provider, clientPacket);
        if (tag.contains("inventory")) inventory.deserializeNBT(provider, tag.getCompound("inventory"));
        tickCounter = tag.getInt("tick_counter");
        spiralIndex = tag.getInt("spiral_index");

        if (clientPacket) {
            surveyedCount = tag.getInt("surveyed_count");
            veinCount = tag.getInt("vein_count");
            waitingCount = tag.getInt("waiting_count");
        } else {
            loadSurveyed(tag.getCompound("surveyed_chunks"));
            loadWaiting(tag.getLongArray("waiting_chunks"));
            veins.clear();
            for (long vein : tag.getLongArray("veins")) veins.add(vein);
            veinCount = veins.size();
            LongLinkedOpenHashSet done = surveyed.values().stream().findFirst().orElse(null);
            surveyedCount = done == null ? 0 : done.size();
            bookPending = true;
        }

        spiralOffsets = hasHead() ? buildSpiral(getRadius()) : new ArrayList<>();
    }
}
