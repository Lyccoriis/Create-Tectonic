package com.lycoris.tectonic.client.compass;

import com.lycoris.tectonic.content.compass.CompassScanPacket;
import com.lycoris.tectonic.content.compass.RedBrassCompassItem;
import com.lycoris.tectonic.mixin.client.GuiAccessor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.stream.IntStream;

public final class CompassClient {
    private static final CompassScanPacket[] SCANS = new CompassScanPacket[1];
    private static final float[] ANGLE = new float[1];
    private static final float[] SPEED = new float[1];
    private static final long[] LAST_NANOS = new long[1];
    private static final float[] STIFFNESS = {40f};
    private static final float[] DAMPING = {12.6f};
    private static final float SPIN_MILLIS = 3000f;
    private static final int LINE_GAP = 12;
    private static final int BOUND_COLOR = 0xFFAA00;

    private CompassClient() {
    }

    public static void receive(CompassScanPacket packet) {
        if (packet.kind() >= 0 && packet.kind() < SCANS.length) SCANS[packet.kind()] = packet;
    }

    public static CompassScanPacket scanFor(ItemStack stack) {
        if (!(stack.getItem() instanceof RedBrassCompassItem item)) return null;
        LocalPlayer player = Minecraft.getInstance().player;
        CompassScanPacket scan = SCANS[item.kind()];
        if (player == null || scan == null) return null;
        return scan.dimension().equals(player.level().dimension().location().toString()) ? scan : null;
    }

    public static boolean isInCorrectDimension(ItemStack stack) {
        if (!RedBrassCompassItem.isBound(stack)) return false;
        if (Minecraft.getInstance().player == null) return false;
        String currentDim = Minecraft.getInstance().player.level()
                .dimension().location().toString();
        return currentDim.equals(RedBrassCompassItem.getBoundDimension(stack));
    }

    public static void renderBoundLine(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.gameMode == null) return;
        GuiAccessor gui = (GuiAccessor) minecraft.gui;
        ItemStack stack = gui.getLastToolHighlight();
        int alpha = Math.min(255, gui.getToolHighlightTimer() * 256 / 10);
        if (alpha <= 0 || !(stack.getItem() instanceof RedBrassCompassItem)
                || !RedBrassCompassItem.isBound(stack)) return;
        Component name = RedBrassCompassItem.getBoundName(stack);
        Component line = name == null
                ? Component.translatable("hud.create_tectonic.compass_bound_chunk",
                        RedBrassCompassItem.getBoundChunkX(stack), RedBrassCompassItem.getBoundChunkZ(stack))
                : Component.translatable("hud.create_tectonic.compass_bound_name", name);
        int width = minecraft.font.width(line);
        int y = graphics.guiHeight() - Math.max(Math.max(minecraft.gui.leftHeight, minecraft.gui.rightHeight), 59);
        if (!minecraft.gameMode.canHurtPlayer()) y += 14;
        graphics.drawStringWithBackdrop(minecraft.font, line, (graphics.guiWidth() - width) / 2, y - LINE_GAP,
                width, BOUND_COLOR | alpha << 24);
    }

    public static float getNeedleAngle(ItemStack stack) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !(stack.getItem() instanceof RedBrassCompassItem item)) return 0f;
        float target;
        if (isInCorrectDimension(stack)) {
            target = bearing(player, RedBrassCompassItem.getBoundChunkX(stack) * 16 + 8,
                    RedBrassCompassItem.getBoundChunkZ(stack) * 16 + 8);
        } else {
            CompassScanPacket scan = scanFor(stack);
            if (scan != null && scan.status() == CompassScanPacket.FOUND) {
                target = bearing(player, scan.x(), scan.z());
            } else if (scan != null && scan.status() == CompassScanPacket.NO_TABLE) {
                target = 0f;
            } else {
                target = System.currentTimeMillis() % (long) SPIN_MILLIS / SPIN_MILLIS;
            }
        }
        return follow(item.kind(), target);
    }

    private static float bearing(LocalPlayer player, double x, double z) {
        double worldAngle = Math.atan2(player.getX() - x, z - player.getZ()) * (180.0 / Math.PI);
        float turns = (float) ((worldAngle - player.getYRot()) / 360.0);
        return turns - (float) Math.floor(turns);
    }

    private static float follow(int kind, float target) {
        long now = System.nanoTime();
        float dt = LAST_NANOS[kind] == 0L ? 0f : Math.min(0.05f, (now - LAST_NANOS[kind]) / 1.0e9f);
        LAST_NANOS[kind] = now;
        float diff = target - ANGLE[kind];
        diff -= (float) Math.floor(diff + 0.5f);
        SPEED[kind] += (STIFFNESS[kind] * diff - DAMPING[kind] * SPEED[kind]) * dt;
        ANGLE[kind] += SPEED[kind] * dt;
        ANGLE[kind] -= (float) Math.floor(ANGLE[kind]);
        return ANGLE[kind];
    }

    public static boolean hasCompassInInventory() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && IntStream.range(0, player.getInventory().getContainerSize())
                .anyMatch(i -> player.getInventory().getItem(i).getItem() instanceof RedBrassCompassItem);
    }
}
