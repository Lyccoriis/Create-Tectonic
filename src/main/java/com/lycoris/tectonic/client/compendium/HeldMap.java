package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.HeldFeed;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.compendium.book.BookArea;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.BookView;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.content.drill.DrillStatus;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(value = Dist.CLIENT, modid = CreateTectonic.MOD_ID)
public final class HeldMap {
    private static final int BORDER = 8;
    private static final int INNER = 128;
    private static final int SIDE = INNER + BORDER * 2;
    private static final int PIXELS = 4;
    private static final int REPAINT_TICKS = 4;
    private static final int PALE = 0xFFE8D6A8;
    private static final int VEIN = 0xFF2B1A06;
    private static final ResourceLocation PAGE =
            ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "compendium_held");

    @Nullable private static UUID bookId;
    private static BookView view = new BookView();
    private static final SquareTextures TEXTURES = new SquareTextures(() -> view, HeldMap::mode);
    @Nullable private static DynamicTexture page;
    private static int ticks;
    private static int paintedAt;

    private static ResourceLocation dimension = ResourceLocation.withDefaultNamespace("overworld");
    private static double centerX;
    private static double centerZ;
    private static int zoom = 2;

    private HeldMap() {}

    public static void receive(CompoundTag data) {
        UUID id = data.getUUID(HeldFeed.BOOK);
        if (!id.equals(bookId)) {
            bookId = id;
            view = new BookView();
            TEXTURES.close();
        }
        view.apply(data);
        if (data.contains("colors")) {
            SurveyColorCache.receive(ResourceLocation.parse(data.getString("dimension")),
                    data.getList("colors", Tag.TAG_COMPOUND));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        bookId = null;
        view = new BookView();
        TEXTURES.close();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        ticks++;
        TEXTURES.tick();
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getHand() != InteractionHand.OFF_HAND
                || !(event.getItemStack().getItem() instanceof TectonicCompendiumItem)) return;
        UUID held = event.getItemStack().get(ModDataComponents.BOOK_ID.get());
        if (held == null || !held.equals(bookId)) return;
        event.setCanceled(true);

        HumanoidArm arm = player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float equip = event.getEquipProgress();
        float swing = event.getSwingProgress();
        float root = Mth.sqrt(swing);
        float lift = Mth.sin(root * Mth.PI);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(side * 0.125f, -0.125f, 0);
        if (!player.isInvisible()) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(side * 10));
            arm(pose, event.getMultiBufferSource(), event.getPackedLight(), equip, swing, arm);
            pose.popPose();
        }
        pose.translate(side * 0.51f, -0.08f - equip * 1.2f, -0.75f);
        pose.translate(side * -0.5f * lift, 0.4f * Mth.sin(root * Mth.TWO_PI) - 0.3f * lift,
                -0.3f * Mth.sin(swing * Mth.PI));
        pose.mulPose(Axis.XP.rotationDegrees(lift * -45));
        pose.mulPose(Axis.YP.rotationDegrees(side * lift * -30));
        map(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        pose.popPose();
    }

    private static void arm(PoseStack pose, MultiBufferSource buffers, int light, float equip, float swing,
                            HumanoidArm arm) {
        Minecraft mc = Minecraft.getInstance();
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float root = Mth.sqrt(swing);
        pose.translate(side * (-0.3f * Mth.sin(root * Mth.PI) + 0.64000005f),
                0.4f * Mth.sin(root * Mth.TWO_PI) - 0.6f - equip * 0.6f,
                -0.4f * Mth.sin(swing * Mth.PI) - 0.71999997f);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45));
        pose.mulPose(Axis.YP.rotationDegrees(side * Mth.sin(root * Mth.PI) * 70));
        pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(swing * swing * Mth.PI) * -20));
        pose.translate(side * -1, 3.6f, 3.5f);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 120));
        pose.mulPose(Axis.XP.rotationDegrees(200));
        pose.mulPose(Axis.YP.rotationDegrees(side * -135));
        pose.translate(side * 5.6f, 0, 0);
        AbstractClientPlayer player = mc.player;
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher()
                .<AbstractClientPlayer>getRenderer(player);
        if (arm == HumanoidArm.RIGHT) {
            renderer.renderRightHand(pose, buffers, light, player);
        } else {
            renderer.renderLeftHand(pose, buffers, light, player);
        }
    }

    private static void map(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player) {
        if (page == null) {
            page = new DynamicTexture(SIDE, SIDE, true);
            Minecraft.getInstance().getTextureManager().register(PAGE, page);
            paintedAt = ticks - REPAINT_TICKS;
        }
        if (ticks - paintedAt >= REPAINT_TICKS) {
            paintedAt = ticks;
            compose(page, player);
        }
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(0.38f, 0.38f, 0.38f);
        pose.translate(-0.5f, -0.5f, 0);
        pose.scale(1f / INNER, 1f / INNER, 1f / INNER);
        quad(pose, buffers, PAGE, -BORDER, -BORDER, SIDE, light);
        marker(pose, buffers, light, player);
    }

    private static void marker(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player) {
        if (!player.level().dimension().location().equals(dimension)) return;
        double x = (player.getX() / 16 - centerX) * zoom;
        double z = (player.getZ() / 16 - centerZ) * zoom;
        float half = INNER / 2f;
        PlayerMark mark = PlayerMark.of(x / half, z / half);
        float edge = PlayerMark.SIZE / 2f;
        pose.pushPose();
        pose.translate(Math.clamp((float) x + half, edge, INNER - edge),
                Math.clamp((float) z + half, edge, INNER - edge), -0.02f);
        if (mark == PlayerMark.HERE) pose.mulPose(Axis.ZP.rotationDegrees(player.getYRot()));
        quad(pose, buffers, mark.texture, -edge, -edge, PlayerMark.SIZE, light);
        pose.popPose();
    }

    private static void quad(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float x, float y,
                             float side, int light) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.text(texture));
        Matrix4f matrix = pose.last().pose();
        buffer.addVertex(matrix, x, y + side, 0).setColor(-1).setUv(0, 1).setLight(light);
        buffer.addVertex(matrix, x + side, y + side, 0).setColor(-1).setUv(1, 1).setLight(light);
        buffer.addVertex(matrix, x + side, y, 0).setColor(-1).setUv(1, 0).setLight(light);
        buffer.addVertex(matrix, x, y, 0).setColor(-1).setUv(0, 0).setLight(light);
    }

    private static int mode() {
        if (bookId == null) return 0;
        int mode = CompendiumViewState.of(bookId).mode;
        return mode == CompendiumViewState.NO_VIEW || view.has(BookUpgrade.ASSAY_LEDGER) ? mode : 0;
    }

    private static void locate(LocalPlayer player) {
        CompendiumViewState state = CompendiumViewState.of(bookId);
        BookArea area = view.areas().get(state.area);
        double[] camera = area == null ? null : state.cameras.get(state.area);
        dimension = area == null ? player.level().dimension().location() : area.dimension();
        centerX = camera == null ? player.getX() / 16 : camera[0];
        centerZ = camera == null ? player.getZ() / 16 : camera[1];
        zoom = state.zoom;
    }

    private static void compose(DynamicTexture target, LocalPlayer player) {
        locate(player);
        CompendiumViewState state = CompendiumViewState.of(bookId);
        NativeImage image = target.getPixels();
        Sheet.stitched((x0, y0, x1, y1, color) -> fill(image, x0, y0, x1, y1, color), 0, 0, SIDE, SIDE);
        TEXTURES.frame();
        Set<SquareTextures.Tile> shown = new HashSet<>();
        double left = centerX - INNER / 2.0 / zoom;
        double top = centerZ - INNER / 2.0 / zoom;
        for (int y = 0; y < INNER; y++) {
            int chunkZ = Mth.floor(top + y / (double) zoom);
            for (int x = 0; x < INNER; x++) {
                int chunkX = Mth.floor(left + x / (double) zoom);
                SquareKey key = SquareKey.of(dimension, chunkX, chunkZ);
                SquareTextures.Tile tile = view.squares().containsKey(key) ? TEXTURES.get(key, mode()) : null;
                if (tile == null || !tile.painted()) {
                    SquareTextures.put(image, x + BORDER, y + BORDER, PALE);
                    continue;
                }
                shown.add(tile);
                int u = Mth.floor((left + x / (double) zoom - key.firstChunkX()) * PIXELS);
                int v = Mth.floor((top + y / (double) zoom - key.firstChunkZ()) * PIXELS);
                image.setPixelRGBA(x + BORDER, y + BORDER, tile.pixels().getPixelRGBA(
                        Math.clamp(u, 0, SquareTextures.SIZE - 1), Math.clamp(v, 0, SquareTextures.SIZE - 1)));
            }
        }
        if (state.borders && zoom > 1) {
            for (SquareTextures.Tile tile : shown) {
                for (SquareTextures.Edge edge : tile.edges) edge(image, edge, left, top);
            }
        }
        if (state.drills) drills(image, left, top);
        target.upload();
    }

    private static void edge(NativeImage image, SquareTextures.Edge edge, double left, double top) {
        int x = Mth.floor((edge.chunkX() - left) * zoom);
        int y = Mth.floor((edge.chunkZ() - top) * zoom);
        switch (edge.side()) {
            case SquareTextures.TOP -> inside(image, x, y, x + zoom, y + 1, VEIN);
            case SquareTextures.BOTTOM -> inside(image, x, y + zoom - 1, x + zoom, y + zoom, VEIN);
            case SquareTextures.WEST -> inside(image, x, y, x + 1, y + zoom, VEIN);
            default -> inside(image, x + zoom - 1, y, x + zoom, y + zoom, VEIN);
        }
    }

    private static void drills(NativeImage image, double left, double top) {
        int size = zoom >= 8 ? 6 : zoom >= 4 ? 4 : 2;
        int inner = size > 2 ? size - 2 : size;
        for (BookDrill drill : view.drills().values()) {
            if (!drill.pos().dimension().location().equals(dimension)) continue;
            int x = Mth.floor(((drill.pos().pos().getX() >> 4) - left) * zoom) + zoom / 2;
            int y = Mth.floor(((drill.pos().pos().getZ() >> 4) - top) * zoom) + zoom / 2;
            int color = BookData.isBad(drill.status()) ? 0xFFFF4040
                    : drill.status() == DrillStatus.WORKING ? 0xFF7DFF5A : 0xFFFFD24A;
            inside(image, x - size / 2, y - size / 2, x + size / 2, y + size / 2, 0xFF1C1206);
            inside(image, x - inner / 2, y - inner / 2, x + inner / 2, y + inner / 2, color);
        }
    }

    private static void inside(NativeImage image, int x0, int y0, int x1, int y1, int color) {
        fill(image, Math.max(x0, 0) + BORDER, Math.max(y0, 0) + BORDER, Math.min(x1, INNER) + BORDER,
                Math.min(y1, INNER) + BORDER, color);
    }

    private static void fill(NativeImage image, int x0, int y0, int x1, int y1, int color) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) SquareTextures.put(image, x, y, color);
        }
    }
}
