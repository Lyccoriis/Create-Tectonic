package com.lycoris.tectonic.client.bag;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.client.gui.SlotBubble;
import com.lycoris.tectonic.content.survey.sampling.BagClickPacket;
import com.lycoris.tectonic.content.survey.sampling.BagContents;
import com.lycoris.tectonic.content.survey.sampling.FieldSampleBagItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID, value = Dist.CLIENT)
public final class BagFold {
    private static final int COLUMNS = 4;

    private static AbstractContainerScreen<?> screen;
    private static Slot open;
    private static SlotBubble bubble;
    private static boolean swallowRelease;
    private static boolean drawingTooltip;

    private BagFold() {}

    public static boolean isOpen(ItemStack stack) {
        return open != null && open.getItem() == stack;
    }

    private static boolean live(Screen current) {
        return open != null && current == screen && open.getItem().getItem() instanceof FieldSampleBagItem
                && screen.getMenu().slots.contains(open);
    }

    private static boolean usable(AbstractContainerScreen<?> container, Slot slot) {
        return slot.getItem().getItem() instanceof FieldSampleBagItem
                && (!(container instanceof CreativeModeInventoryScreen) || slot.container instanceof Inventory);
    }

    private static void close() {
        open = null;
        screen = null;
    }

    private static void openAt(AbstractContainerScreen<?> container, Slot slot) {
        screen = container;
        open = slot;
        bubble = SlotBubble.at(container.getGuiLeft() + slot.x, container.getGuiTop() + slot.y, COLUMNS,
                BagContents.POCKETS / COLUMNS, false, container.width, container.height, true);
    }

    private static boolean over(double mouseX, double mouseY) {
        return bubble.contains(mouseX, mouseY);
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)) return;
        int button = event.getButton();
        if (live(container) && over(event.getMouseX(), event.getMouseY())) {
            int pocket = bubble.cellAt(event.getMouseX(), event.getMouseY());
            if (pocket >= 0 && button != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) clickPocket(pocket);
            swallowRelease = true;
            event.setCanceled(true);
            return;
        }
        Slot slot = container.getSlotUnderMouse();
        boolean onBag = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && slot != null
                && usable(container, slot)
                && container.getMenu().getCarried().isEmpty() && !Screen.hasShiftDown();
        if (!onBag) {
            close();
            return;
        }
        if (live(container) && open == slot) close();
        else openAt(container, slot);
        sound(SoundEvents.ARMOR_EQUIP_LEATHER.value());
        swallowRelease = true;
        event.setCanceled(true);
    }

    private static void clickPocket(int pocket) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.gameMode == null) return;
        ItemStack carried = screen.getMenu().getCarried();
        ItemStack bag = open.getItem();
        if (carried.isEmpty() && pocket >= FieldSampleBagItem.contents(bag).pockets().size()) return;
        if (!(screen instanceof CreativeModeInventoryScreen)) {
            PacketDistributor.sendToServer(new BagClickPacket(screen.getMenu().containerId, open.index, pocket));
            sound(SoundEvents.BUNDLE_INSERT);
            return;
        }
        for (int i = 0; i < player.inventoryMenu.slots.size(); i++) {
            if (player.inventoryMenu.getSlot(i).getItem() != bag) continue;
            if (carried.isEmpty()) screen.getMenu().setCarried(FieldSampleBagItem.take(bag, pocket));
            else if (!FieldSampleBagItem.insert(bag, carried)) return;
            minecraft.gameMode.handleCreativeModeItemAdd(bag, i);
            sound(SoundEvents.BUNDLE_INSERT);
            return;
        }
    }

    private static void sound(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!swallowRelease) return;
        swallowRelease = false;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (live(event.getScreen()) && over(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
        else close();
    }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (!live(event.getScreen()) || event.getKeyCode() != GLFW.GLFW_KEY_ESCAPE) return;
        close();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClosing(ScreenEvent.Closing event) {
        close();
    }

    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.Pre event) {
        if (!drawingTooltip && live(Minecraft.getInstance().screen)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        GuiGraphics graphics = event.getGuiGraphics();
        for (Slot slot : event.getContainerScreen().getMenu().slots) {
            if (slot.isActive() && usable(event.getContainerScreen(), slot)) {
                dot(graphics, slot.x, slot.y, slot == open);
            }
        }
    }

    private static void dot(GuiGraphics graphics, int ax, int ay, boolean expanded) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(ax + 11, ay + 11, ax + 16, ay + 16, 0xFF202020);
        graphics.fill(ax + 12, ay + 13, ax + 15, ay + 14, 0xFFFFFFFF);
        if (!expanded) graphics.fill(ax + 13, ay + 12, ax + 14, ay + 15, 0xFFFFFFFF);
        graphics.pose().popPose();
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (open == null) return;
        if (!live(event.getScreen())) {
            close();
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        BagContents contents = FieldSampleBagItem.contents(open.getItem());
        int hovered = bubble.cellAt(event.getMouseX(), event.getMouseY());

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 320);
        bubble.draw(graphics);
        for (int i = 0; i < contents.pockets().size(); i++) {
            ItemStack face = contents.face(i);
            int count = contents.count(i);
            graphics.renderItem(face, bubble.itemX(i), bubble.itemY(i));
            graphics.renderItemDecorations(font, face, bubble.itemX(i), bubble.itemY(i),
                    count == 1 ? "" : String.valueOf(count));
        }
        if (hovered >= 0) bubble.highlight(graphics, hovered);
        graphics.pose().popPose();

        ItemStack carried = screen.getMenu().getCarried();
        if (!carried.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 600);
            graphics.renderItem(carried, event.getMouseX() - 8, event.getMouseY() - 8);
            graphics.renderItemDecorations(font, carried, event.getMouseX() - 8, event.getMouseY() - 8);
            graphics.pose().popPose();
        } else if (hovered >= 0 && hovered < contents.pockets().size()) {
            drawingTooltip = true;
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            graphics.renderTooltip(font, contents.face(hovered), event.getMouseX(), event.getMouseY());
            graphics.pose().popPose();
            drawingTooltip = false;
        }
    }
}
