package com.lycoris.tectonic.client.ponder;

import com.mojang.blaze3d.systems.RenderSystem;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.AnimatedOverlayElementBase;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.gui.GuiGraphics;

public abstract class GuiPanel extends AnimatedOverlayElementBase implements DeferredGui {
    protected static final int MARK_COLOR = 0xFF3FBF5C;
    private static final long BLUR_WINDOW_NANOS = 150_000_000L;

    private static long blurStamp;

    public static boolean blurring() {
        return System.nanoTime() - blurStamp < BLUR_WINDOW_NANOS;
    }

    public void show(SceneBuilder scene) {
        scene.addInstruction(ponder -> {
            ponder.addElement(this);
            setVisible(true);
            fade.startWithValue(0);
            fade.chase(1, 0.4, LerpedFloat.Chaser.EXP);
        });
    }

    public void hide(SceneBuilder scene) {
        scene.addInstruction(ponder -> fade.chase(0, 0.4, LerpedFloat.Chaser.EXP));
    }

    @Override
    public void tick(PonderScene scene) {
        fade.tickChaser();
    }

    @Override
    public void reset(PonderScene scene) {
        clear();
        fade.startWithValue(0);
        fade.chase(0, 0.4, LerpedFloat.Chaser.EXP);
    }

    @Override
    public void render(PonderScene scene, PonderUI screen, GuiGraphics graphics, float partialTicks, float fade) {}

    @Override
    public void drawDeferred(PonderScene scene, PonderUI screen, GuiGraphics graphics, float partialTicks, float fade) {
        if (fade < 0.0625f || screen.getActiveScene() != scene) return;
        blurStamp = System.nanoTime();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 50);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, fade);
        draw(graphics, screen.width, screen.height);
        graphics.setColor(1, 1, 1, 1);
        graphics.pose().popPose();
    }

    protected abstract void clear();

    protected abstract void draw(GuiGraphics graphics, int width, int height);
}
