package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.client.gui.SlotBubble;
import com.lycoris.tectonic.content.survey.sampling.BagContents;
import com.mojang.blaze3d.systems.RenderSystem;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

final class BagGui extends GuiPanel {
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int COLUMNS = 4;

    private final ItemStack bag;
    private final ItemStack[] pockets = new ItemStack[BagContents.POCKETS];
    private int marked = -1;

    BagGui(ItemStack bag) {
        this.bag = bag;
        clear();
    }

    void put(SceneBuilder scene, int pocket, ItemStack stack) {
        scene.addInstruction(ponder -> {
            pockets[pocket] = stack.copy();
            marked = pocket;
        });
    }

    @Override
    protected void clear() {
        Arrays.fill(pockets, ItemStack.EMPTY);
        marked = -1;
    }

    @Override
    protected void draw(GuiGraphics graphics, int width, int height) {
        int x = width * 2 / 5 - 8;
        int y = height / 2 - 40;
        SlotBubble bubble = SlotBubble.at(x, y, COLUMNS, pockets.length / COLUMNS, true, width, height, true);
        graphics.blitSprite(SLOT, x - 1, y - 1, 18, 18);
        graphics.renderItem(bag, x, y);
        RenderSystem.enableBlend();
        bubble.draw(graphics);
        for (int i = 0; i < pockets.length; i++) {
            graphics.renderItem(pockets[i], bubble.itemX(i), bubble.itemY(i));
            graphics.renderItemDecorations(Minecraft.getInstance().font, pockets[i], bubble.itemX(i), bubble.itemY(i));
        }
        if (marked >= 0) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.renderOutline(bubble.itemX(marked) - 1, bubble.itemY(marked) - 1, 18, 18, MARK_COLOR);
            graphics.pose().popPose();
        }
    }
}
