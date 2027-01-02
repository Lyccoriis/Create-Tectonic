package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModBlocks;
import com.lycoris.tectonic.registry.ModItems;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.ItemStack;

public final class CasingCraftScenes {
    private static final BlockPos CASING = new BlockPos(2, 1, 2);
    private static final BlockPos SMALL = new BlockPos(1, 1, 2);
    private static final BlockPos LARGE = new BlockPos(3, 1, 2);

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

    public static void cogwheels(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("reinforced_encased_cogwheel", "Encasing Cogwheels with Reinforced Casing");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        Selection line = util.select().fromTo(0, 1, 2, 4, 1, 2);
        scene.world().showSection(line, Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(line, 32);
        scene.idle(10);
        ItemStack casing = new ItemStack(ModBlocks.REINFORCED_CASING_ITEM.get());

        scene.overlay().showControls(util.vector().topOf(SMALL), Pointing.DOWN, 35).rightClick().withItem(casing);
        scene.idle(7);
        scene.world().setBlock(SMALL, ModBlocks.REINFORCED_ENCASED_COGWHEEL.get().defaultBlockState()
                .setValue(EncasedCogwheelBlock.AXIS, Axis.X)
                .setValue(EncasedCogwheelBlock.TOP_SHAFT, true)
                .setValue(EncasedCogwheelBlock.BOTTOM_SHAFT, true), true);
        scene.world().setKineticSpeed(line, 32);
        scene.idle(33);
        scene.overlay().showControls(util.vector().topOf(LARGE), Pointing.DOWN, 35).rightClick().withItem(casing);
        scene.idle(7);
        scene.world().setBlock(LARGE, ModBlocks.REINFORCED_ENCASED_LARGE_COGWHEEL.get().defaultBlockState()
                .setValue(EncasedCogwheelBlock.AXIS, Axis.X)
                .setValue(EncasedCogwheelBlock.TOP_SHAFT, true)
                .setValue(EncasedCogwheelBlock.BOTTOM_SHAFT, true), true);
        scene.world().setKineticSpeed(line, 32);

        scene.idle(33);
        scene.overlay().showText(70)
                .text("Reinforced Casing also encases cogwheels of both sizes")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(LARGE));
        scene.idle(80);
    }
}
