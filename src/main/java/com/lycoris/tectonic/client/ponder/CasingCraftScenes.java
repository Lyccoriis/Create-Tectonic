package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class CasingCraftScenes {
    private static final BlockPos CASING = new BlockPos(2, 1, 2);

    private CasingCraftScenes() {}

    public static void making(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("reinforced_casing_making", "Making Reinforced Casing");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().position(CASING), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(60)
                .text("Andesite Casing is the base of a tougher casing")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CASING));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(CASING), Pointing.DOWN, 35)
                .rightClick()
                .withItem(ModItems.REINFORCED_IRON_SHEET.asItem().getDefaultInstance());
        scene.idle(7);
        scene.world().setBlock(CASING, ModBlocks.REINFORCED_CASING.get().defaultBlockState(), true);
        scene.idle(33);
        scene.overlay().showText(70)
                .text("A Reinforced Iron Sheet used on it makes Reinforced Casing")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CASING));
        scene.idle(80);
    }
}
