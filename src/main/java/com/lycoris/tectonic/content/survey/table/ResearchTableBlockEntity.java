package com.lycoris.tectonic.content.survey.table;

import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import com.lycoris.tectonic.foundation.HandPlacement;
import com.lycoris.tectonic.content.compendium.BookHolder;
import com.lycoris.tectonic.content.compendium.BookSync;
import com.lycoris.tectonic.content.compendium.CompendiumUpgradeItem;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.survey.ChunkSurvey;
import com.lycoris.tectonic.content.survey.SurveyResult;
import com.lycoris.tectonic.content.survey.sampling.FieldSampleBagItem;
import com.lycoris.tectonic.content.survey.sampling.RockSampleItem;
import com.lycoris.tectonic.content.survey.storage.SurveyColorStorage;
import com.lycoris.tectonic.foundation.TextUtil;
import com.lycoris.tectonic.registry.ModBlockEntities;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.lang.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class ResearchTableBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_COMPENDIUM = 1;
    public static final int PROCESS_TIME = 40;
    private static final int INVENTORY_SIZE = 2;
    private static final int STUDY_HOLD = 6;
    private static final int RECHECK_TICKS = 20;

    public final ItemStackHandler inventory = new ItemStackHandler(INVENTORY_SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged();
        }
    };
    public final ResearchTableAnimation animation = new ResearchTableAnimation();

    private TableStatus status = TableStatus.NO_BOOK;
    private int processTick;
    private int queue;
    private int finished;
    private int recheck;
    private int studyTimer;
    private boolean studying;
    @Nullable
    private UUID student;

    private boolean bookShown;
    private ItemStack trayShown = ItemStack.EMPTY;
    private ItemStack bagShown = ItemStack.EMPTY;

    public ResearchTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCH_TABLE_BE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    private static boolean isInput(ItemStack stack) {
        return stack.getItem() instanceof RockSampleItem
                || stack.getItem() instanceof FieldSampleBagItem
                || stack.getItem() instanceof CompendiumUpgradeItem;
    }

    public boolean hasBook() {
        if (level.isClientSide) return bookShown;
        return !inventory.getStackInSlot(SLOT_COMPENDIUM).isEmpty();
    }

    public boolean hasInput() {
        if (level.isClientSide) return !trayShown.isEmpty() || !bagShown.isEmpty();
        return !inventory.getStackInSlot(SLOT_INPUT).isEmpty();
    }

    public ItemStack trayStack() {
        return trayShown;
    }

    public ItemStack bagStack() {
        return bagShown;
    }

    public boolean canTake(ItemStack stack) {
        if (stack.getItem() instanceof TectonicCompendiumItem) return !hasBook();
        return isInput(stack) && !hasInput();
    }

    public boolean canStudy() {
        return studying || status == TableStatus.READY;
    }

    public boolean isActive() {
        return studying && status == TableStatus.READY;
    }

    public void insert(Player player, ItemStack held) {
        int slot = held.getItem() instanceof TectonicCompendiumItem ? SLOT_COMPENDIUM : SLOT_INPUT;
        HandPlacement.insert(inventory, slot, player, held);
    }

    public void read(ServerPlayer player, BlockPos clicked) {
        TectonicCompendiumItem.open(player, BookHolder.placed(this, inventory, SLOT_COMPENDIUM, clicked), null);
    }

    public void takeOut(Player player, boolean compendiumFirst) {
        int slot = compendiumFirst ? SLOT_COMPENDIUM : SLOT_INPUT;
        if (inventory.getStackInSlot(slot).isEmpty())
            slot = compendiumFirst ? SLOT_INPUT : SLOT_COMPENDIUM;
        ItemStack taken = inventory.getStackInSlot(slot).copy();
        if (taken.isEmpty()) return;
        inventory.setStackInSlot(slot, ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(taken);
    }

    public void study(Player player) {
        studyTimer = STUDY_HOLD;
        student = player.getUUID();
        if (studying) return;
        if (level instanceof ServerLevel serverLevel) refreshStatus(serverLevel);
        studying = true;
        sendData();
    }

    public void refuse(Player player, ItemStack held) {
        if (status != TableStatus.NO_SAMPLE || isInput(held)
                || held.getItem() instanceof TectonicCompendiumItem) return;
        tell(player, Component.translatable("message.create_tectonic.research_table.wrong_item")
                .withStyle(ChatFormatting.RED));
    }

    public void showNextStep(Player player) {
        tell(player, Component.translatable("create_tectonic." + status.stepKey())
                .withStyle(ChatFormatting.GOLD));
    }

    private static void tell(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel serverLevel) serverTick(serverLevel);
        else animation.tick(this);
    }

    void countProgress() {
        processTick = Math.min(processTick + 1, PROCESS_TIME);
    }

    private void serverTick(ServerLevel level) {
        if (--recheck <= 0) refreshStatus(level);
        if (!studying) return;
        if (studyTimer-- <= 0) {
            studying = false;
            sendData();
            return;
        }
        if (status == TableStatus.READY && ++processTick >= PROCESS_TIME) finish(level);
    }

    private void contentsChanged() {
        processTick = 0;
        setChanged();
        if (!(level instanceof ServerLevel serverLevel)) return;
        refreshStatus(serverLevel);
        sendData();
    }

    private void refreshStatus(ServerLevel level) {
        recheck = RECHECK_TICKS;
        TableStatus next = computeStatus(level);
        int count = queueSize();
        if (next == status && count == queue) return;
        status = next;
        queue = count;
        sendData();
    }

    private TableStatus computeStatus(ServerLevel level) {
        ItemStack compendium = inventory.getStackInSlot(SLOT_COMPENDIUM);
        if (!(compendium.getItem() instanceof TectonicCompendiumItem)) return TableStatus.NO_BOOK;
        ItemStack input = inventory.getStackInSlot(SLOT_INPUT);
        if (input.isEmpty() || !isInput(input)) return TableStatus.NO_SAMPLE;
        if (queueSize() == 0) return TableStatus.EMPTY_BAG;
        CompendiumBook book = book(level, compendium);
        if (book == null) return TableStatus.UNREADABLE;
        if (input.getItem() instanceof CompendiumUpgradeItem item)
            return book.has(item.upgrade()) ? TableStatus.UPGRADE_KNOWN : TableStatus.READY;
        return book.canArchive(record(level, nextSample(input))) ? TableStatus.READY : TableStatus.BOOK_FULL;
    }

    private int queueSize() {
        ItemStack input = inventory.getStackInSlot(SLOT_INPUT);
        if (input.isEmpty()) return 0;
        return input.getItem() instanceof FieldSampleBagItem ? FieldSampleBagItem.peekSamples(input).size() : 1;
    }

    private static ItemStack nextSample(ItemStack input) {
        return input.getItem() instanceof FieldSampleBagItem ? FieldSampleBagItem.peekSamples(input).get(0) : input;
    }

    private void finish(ServerLevel level) {
        processTick = 0;
        ItemStack input = inventory.getStackInSlot(SLOT_INPUT);
        Component result = input.getItem() instanceof CompendiumUpgradeItem item
                ? research(level, item) : archive(level, input);
        if (result != null) announce(level, result);
        refreshStatus(level);
        setChanged();
        sendData();
    }

    private void announce(ServerLevel level, Component result) {
        finished++;
        level.playSound(null, worldPosition, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.4f,
                0.9f + level.random.nextFloat() * 0.2f);
        Player player = student == null ? null : level.getPlayerByUUID(student);
        if (player != null) tell(player, result);
    }

    @Nullable
    private Component research(ServerLevel level, CompendiumUpgradeItem item) {
        ItemStack compendium = inventory.getStackInSlot(SLOT_COMPENDIUM);
        CompendiumBook book = book(level, compendium);
        if (book == null) return null;
        book.research(item.upgrade());
        BookSync.view(level.getServer(), TectonicCompendiumItem.bookId(compendium), book);
        TectonicCompendiumItem.refreshSummary(compendium, book);
        inventory.setStackInSlot(SLOT_INPUT, ItemStack.EMPTY);
        return Component.translatable("message.create_tectonic.research_table.researched", item.getDescription())
                .withStyle(ChatFormatting.GREEN);
    }

    @Nullable
    private Component archive(ServerLevel level, ItemStack input) {
        CompoundTag stored = archiveSample(level, nextSample(input), inventory.getStackInSlot(SLOT_COMPENDIUM));
        if (stored == null) return null;
        if (input.getItem() instanceof FieldSampleBagItem) FieldSampleBagItem.removeFirstSample(input);
        else inventory.setStackInSlot(SLOT_INPUT, ItemStack.EMPTY);
        return describe(stored);
    }

    private static Component describe(CompoundTag sample) {
        Component name = sample.getString("custom_name").isEmpty()
                ? VeinNameGenerator.ofSample(sample) : Component.literal(sample.getString("custom_name"));
        Grade grade = Grade.byName(sample.getString("grade"));
        if (grade == Grade.BARREN)
            return Component.translatable("message.create_tectonic.research_table.archived_barren", name)
                    .withStyle(ChatFormatting.GRAY);
        return Component.translatable("message.create_tectonic.research_table.archived", name,
                        TextUtil.prettyId(sample.getString("ore_type")), grade.label(),
                        sample.getInt("reserve"), sample.getInt("yield"))
                .withStyle(ChatFormatting.GREEN);
    }

    private static CompendiumBook book(ServerLevel level, ItemStack compendium) {
        return CompendiumBook.get(level.getServer(), TectonicCompendiumItem.bookId(compendium));
    }

    private static CompoundTag record(ServerLevel tableLevel, ItemStack sample) {
        CompoundTag data = RockSampleItem.getData(sample);
        data.remove("map_colors");
        data.putString("dimension", sampleLevel(tableLevel, sample).dimension().location().toString());
        return data;
    }

    @Nullable
    private CompoundTag archiveSample(ServerLevel tableLevel, ItemStack sample, ItemStack compendium) {
        CompendiumBook book = book(tableLevel, compendium);
        if (book == null) return null;
        ItemStack working = sample.copy();
        ChunkPos chunk = new ChunkPos(RockSampleItem.getChunkX(working), RockSampleItem.getChunkZ(working));
        ServerLevel source = sampleLevel(tableLevel, working);
        SurveyResult result = ChunkSurvey.look(source, chunk);

        RockSampleItem.identify(working, result);
        CompoundTag stored = book.archive(record(tableLevel, working));
        if (stored == null) return null;
        keepColors(source, chunk, RockSampleItem.getMapColors(working));

        BookSync.sample(tableLevel.getServer(), TectonicCompendiumItem.bookId(compendium), stored);
        TectonicCompendiumItem.refreshSummary(compendium, book);
        inventory.setStackInSlot(SLOT_COMPENDIUM, compendium);
        setChanged();
        return stored;
    }

    private static void keepColors(ServerLevel level, ChunkPos chunk, @Nullable byte[] colors) {
        if (colors == null || colors.length != 256 || Arrays.equals(colors, new byte[256])) return;
        SurveyColorStorage storage = SurveyColorStorage.get(level);
        if (storage.read(chunk.x, chunk.z) == null) storage.write(chunk.x, chunk.z, colors);
    }

    private static ServerLevel sampleLevel(ServerLevel tableLevel, ItemStack sample) {
        ResourceLocation id = ResourceLocation.tryParse(RockSampleItem.getData(sample).getString("dimension"));
        if (id == null) return tableLevel;
        ServerLevel found = tableLevel.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        return found != null ? found : tableLevel;
    }

    private static ItemStack display(ItemStack stack) {
        ItemStack shown = new ItemStack(stack.getItem());
        CompoundTag data = RockSampleItem.getData(stack);
        data.remove("map_colors");
        if (!data.isEmpty()) shown.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return shown;
    }

    private ItemStack trayDisplay() {
        ItemStack input = inventory.getStackInSlot(SLOT_INPUT);
        if (input.isEmpty()) return ItemStack.EMPTY;
        if (!(input.getItem() instanceof FieldSampleBagItem)) return display(input);
        return queueSize() == 0 ? ItemStack.EMPTY : display(nextSample(input));
    }

    private ItemStack bagDisplay() {
        ItemStack input = inventory.getStackInSlot(SLOT_INPUT);
        return input.getItem() instanceof FieldSampleBagItem ? new ItemStack(input.getItem()) : ItemStack.EMPTY;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(tag, provider, clientPacket);
        if (clientPacket) {
            writeDisplay(tag, provider);
            return;
        }
        tag.put("inventory", inventory.serializeNBT(provider));
        tag.putInt("process_tick", processTick);
    }

    private void writeDisplay(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("has_book", !inventory.getStackInSlot(SLOT_COMPENDIUM).isEmpty());
        tag.put("tray", trayDisplay().saveOptional(provider));
        tag.put("bag", bagDisplay().saveOptional(provider));
        tag.putInt("queue", queue);
        tag.putInt("status", status.ordinal());
        tag.putBoolean("studying", studying);
        tag.putInt("progress", processTick);
        tag.putInt("finished", finished);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.read(tag, provider, clientPacket);
        if (clientPacket) {
            readDisplay(tag, provider);
            return;
        }
        if (tag.contains("inventory")) inventory.deserializeNBT(provider, tag.getCompound("inventory"));
        processTick = tag.getInt("process_tick");
    }

    private void readDisplay(CompoundTag tag, HolderLookup.Provider provider) {
        bookShown = tag.getBoolean("has_book");
        trayShown = ItemStack.parseOptional(provider, tag.getCompound("tray"));
        bagShown = ItemStack.parseOptional(provider, tag.getCompound("bag"));
        queue = tag.getInt("queue");
        status = TableStatus.values()[tag.getInt("status")];
        studying = tag.getBoolean("studying");
        processTick = tag.getInt("progress");
        animation.sync(tag.getInt("finished"));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        addNextStep(tooltip);
        Lang.builder("create_tectonic")
                .translate(bookShown ? "gui.goggles.table_compendium" : "gui.goggles.table_no_book")
                .style(ChatFormatting.GRAY).forGoggles(tooltip);
        Lang.builder("create_tectonic").translate("gui.goggles.table_samples", queue)
                .style(ChatFormatting.GRAY).forGoggles(tooltip);
        if (processTick > 0) {
            Lang.builder("create_tectonic")
                    .translate("gui.goggles.table_progress", processTick * 100 / PROCESS_TIME)
                    .style(ChatFormatting.AQUA).forGoggles(tooltip);
        }
        return true;
    }

    private void addNextStep(List<Component> tooltip) {
        Lang.builder("create_tectonic").translate("gui.goggles.table_stats").forGoggles(tooltip);
        if (status != TableStatus.READY) {
            Lang.builder("create_tectonic").translate("gui.goggles.drill_not_working")
                    .style(ChatFormatting.RED)
                    .forGoggles(tooltip);
        }
        Lang.builder("create_tectonic").translate("gui.goggles.drill_next_step")
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        Lang.builder("create_tectonic").translate(status.stepKey())
                .style(ChatFormatting.YELLOW)
                .forGoggles(tooltip, 1);
    }
}
