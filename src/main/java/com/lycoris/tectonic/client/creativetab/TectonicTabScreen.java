package com.lycoris.tectonic.client.creativetab;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.client.gui.SlotBubble;
import com.lycoris.tectonic.mixin.client.CreativeScreenAccessor;
import com.lycoris.tectonic.registry.ModCreativeTab;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID, value = Dist.CLIENT)
public final class TectonicTabScreen {
    private static final int COLUMNS = 9;
    private static final int ROWS = 5;
    private static final int CELL = 18;
    private static final int GRID_X = 9;
    private static final int GRID_Y = 18;
    private static final int FOLD_COLUMNS = 4;
    private static final int FOLD_FACE = 3;
    private static final int TITLE_SPLIT = 5;

    private static final Map<String, TitleColors> TITLES = Map.of(
            "tectonic", new TitleColors(0xFFFFC27A, 0xFFD97A45, 0xAA2A1A14),
            "drills", new TitleColors(0xFFDDF3F7, 0xFF8FB8C4, 0xAA1C2126),
            "ingredients", new TitleColors(0xFFFFE39A, 0xFFD19A4C, 0xAA33230F));

    private static final Map<Integer, String> BANNERS = new LinkedHashMap<>();
    private static final Map<Integer, List<ItemStack>> FOLDS = new LinkedHashMap<>();

    private static int open = -1;
    private static SlotBubble bubble;
    private static boolean swallowRelease;
    private static boolean drawingTooltip;

    private TectonicTabScreen() {}

    public static void apply(CreativeModeInventoryScreen screen) {
        close();
        if (!active(screen)) return;
        BANNERS.clear();
        FOLDS.clear();
        List<ItemStack> laid = new ArrayList<>();
        banner(laid, "tectonic");
        laid.addAll(ModCreativeTab.tectonic());
        banner(laid, "drills");
        folds(laid, ModCreativeTab.heads());
        laid.add(ModCreativeTab.creativeHead());
        endRow(laid);
        folds(laid, ModCreativeTab.mechanicalDrills());
        endRow(laid);
        folds(laid, ModCreativeTab.pneumaticDrills());
        banner(laid, "ingredients");
        laid.addAll(ModCreativeTab.ingredients());

        CreativeModeInventoryScreen.ItemPickerMenu menu = screen.getMenu();
        menu.items.clear();
        menu.items.addAll(laid);
        menu.scrollTo(((CreativeScreenAccessor) screen).create_tectonic$scrollOffs());
    }

    private static void banner(List<ItemStack> laid, String id) {
        endRow(laid);
        BANNERS.put(laid.size() / COLUMNS, id);
        for (int i = 0; i < COLUMNS; i++) laid.add(ItemStack.EMPTY);
    }

    private static void endRow(List<ItemStack> laid) {
        while (laid.size() % COLUMNS != 0) laid.add(ItemStack.EMPTY);
    }

    private static void folds(List<ItemStack> laid, List<ItemStack> drills) {
        for (int start = 0; start < drills.size(); start += FOLD_COLUMNS) {
            List<ItemStack> tiers = drills.subList(start, start + FOLD_COLUMNS);
            FOLDS.put(laid.size(), tiers);
            laid.add(tiers.get(FOLD_FACE).copy());
        }
    }

    private static boolean active(Screen screen) {
        return screen instanceof CreativeModeInventoryScreen
                && CreativeScreenAccessor.create_tectonic$selectedTab() == ModCreativeTab.TECTONIC_TAB.get();
    }

    private static void close() {
        open = -1;
        bubble = null;
    }

    private static int firstRow(CreativeModeInventoryScreen screen) {
        int hidden = Mth.positiveCeilDiv(screen.getMenu().items.size(), COLUMNS) - ROWS;
        float scroll = ((CreativeScreenAccessor) screen).create_tectonic$scrollOffs();
        return Math.max((int) (scroll * hidden + 0.5f), 0);
    }

    private static int slotX(CreativeModeInventoryScreen screen, int slot) {
        return screen.getGuiLeft() + GRID_X + slot % COLUMNS * CELL;
    }

    private static int slotY(CreativeModeInventoryScreen screen, int slot) {
        return screen.getGuiTop() + GRID_Y + slot / COLUMNS * CELL;
    }

    private static int visibleSlot(CreativeModeInventoryScreen screen, int index) {
        int slot = index - firstRow(screen) * COLUMNS;
        return slot >= 0 && slot < ROWS * COLUMNS ? slot : -1;
    }

    private static int foldAt(CreativeModeInventoryScreen screen, double mouseX, double mouseY) {
        for (int index : FOLDS.keySet()) {
            int slot = visibleSlot(screen, index);
            if (slot < 0) continue;
            int left = slotX(screen, slot) - 1;
            int top = slotY(screen, slot) - 1;
            if (mouseX >= left && mouseX < left + CELL && mouseY >= top && mouseY < top + CELL) return index;
        }
        return -1;
    }

    private static boolean overBubble(double mouseX, double mouseY) {
        return bubble != null && bubble.contains(mouseX, mouseY);
    }

    private static void sound() {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!active(event.getScreen())) return;
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) event.getScreen();
        double mouseX = event.getMouseX();
        double mouseY = event.getMouseY();
        boolean empty = screen.getMenu().getCarried().isEmpty();
        if (overBubble(mouseX, mouseY)) {
            int cell = bubble.cellAt(mouseX, mouseY);
            List<ItemStack> entries = FOLDS.get(open);
            if (empty && cell >= 0 && cell < entries.size()) {
                screen.getMenu().setCarried(entries.get(cell).copy());
                close();
            }
            swallowRelease = true;
            event.setCanceled(true);
            return;
        }
        int fold = foldAt(screen, mouseX, mouseY);
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_RIGHT || !empty || fold < 0) {
            close();
            return;
        }
        if (fold == open) {
            close();
        } else {
            int slot = visibleSlot(screen, fold);
            open = fold;
            bubble = SlotBubble.at(slotX(screen, slot), slotY(screen, slot), FOLD_COLUMNS,
                    Mth.positiveCeilDiv(FOLDS.get(fold).size(), FOLD_COLUMNS), true, screen.width, screen.height, false);
        }
        sound();
        swallowRelease = true;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!swallowRelease) return;
        swallowRelease = false;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (overBubble(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
        else close();
    }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (bubble == null || event.getKeyCode() != GLFW.GLFW_KEY_ESCAPE) return;
        close();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClosing(ScreenEvent.Closing event) {
        close();
    }

    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.Pre event) {
        if (drawingTooltip || bubble == null) return;
        if (active(Minecraft.getInstance().screen)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (!active(event.getScreen())) return;
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) event.getScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        drawBanners(screen, graphics, font);

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        for (int index : FOLDS.keySet()) {
            int slot = visibleSlot(screen, index);
            if (slot >= 0) dot(graphics, slotX(screen, slot), slotY(screen, slot), index == open);
        }
        graphics.pose().popPose();

        if (bubble != null) drawBubble(graphics, font, event.getMouseX(), event.getMouseY());
    }

    private static void drawBanners(CreativeModeInventoryScreen screen, GuiGraphics graphics, Font font) {
        int first = firstRow(screen);
        RenderSystem.enableDepthTest();
        BANNERS.forEach((row, id) -> {
            int visible = row - first;
            if (visible < 0 || visible >= ROWS) return;
            int left = screen.getGuiLeft() + GRID_X - 1;
            int top = screen.getGuiTop() + GRID_Y - 1 + visible * CELL;
            Component title = Component.translatable("creative_section.create_tectonic." + id);
            graphics.blitSprite(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "section_banner_" + id),
                    left, top, COLUMNS * CELL, CELL);
            drawTitle(graphics, font, title, left, top, TITLES.get(id));
        });
    }

    private static void drawTitle(GuiGraphics graphics, Font font, Component title, int left, int top,
            TitleColors colors) {
        int width = font.width(title);
        graphics.fill(left + 2, top + 2, left + width + 8, top + CELL - 2, colors.box());
        graphics.drawString(font, title, left + 5, top + 5, colors.bottom(), true);
        graphics.enableScissor(left + 5, top + 5, left + 5 + width, top + 5 + TITLE_SPLIT);
        graphics.drawString(font, title, left + 5, top + 5, colors.top(), false);
        graphics.disableScissor();
    }

    private static void dot(GuiGraphics graphics, int x, int y, boolean expanded) {
        graphics.fill(x + 11, y + 11, x + 16, y + 16, 0xFF202020);
        graphics.fill(x + 12, y + 13, x + 15, y + 14, 0xFFFFFFFF);
        if (!expanded) graphics.fill(x + 13, y + 12, x + 14, y + 15, 0xFFFFFFFF);
    }

    private static void drawBubble(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        List<ItemStack> entries = FOLDS.get(open);
        int hovered = bubble.cellAt(mouseX, mouseY);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 320);
        bubble.draw(graphics);
        for (int i = 0; i < entries.size(); i++) {
            graphics.renderItem(entries.get(i), bubble.itemX(i), bubble.itemY(i));
        }
        if (hovered >= 0 && hovered < entries.size()) {
            bubble.highlight(graphics, hovered);
            drawingTooltip = true;
            graphics.renderTooltip(font, entries.get(hovered), mouseX, mouseY);
            drawingTooltip = false;
        }
        graphics.pose().popPose();
    }

    private record TitleColors(int top, int bottom, int box) {}
}
