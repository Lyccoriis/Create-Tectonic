package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public class ProspectorScenes {
    public static void reading(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("prospector_pickaxe", "Reading the Ground");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos rock = util.grid().at(2, 1, 2);
        BlockPos farRock = util.grid().at(4, 1, 2);
        ItemStack pick = ModItems.PROSPECTOR_PICKAXE.asItem().getDefaultInstance();
        ItemStack sample = ModItems.ROCK_SAMPLE.asItem().getDefaultInstance();

        scene.world().showSection(util.select().position(rock), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(rock), Pointing.DOWN, 35)
                .rightClick()
                .withItem(pick);
        scene.idle(7);
        scene.overlay().showOutline(PonderPalette.WHITE, "chunk", util.select().fromTo(1, 0, 1, 3, 0, 3), 70);
        scene.idle(33);
        scene.overlay().showText(70)
                .text("A Prospector's Pick reads the chunk under the rock it is used on")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(rock));
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(rock), Pointing.DOWN, 35)
                .withItem(sample);
        scene.idle(7);
        scene.world().createItemEntity(util.vector().topOf(rock), util.vector().of(0.04, 0.25, 0.08), sample);
        scene.effects().indicateSuccess(rock);
        scene.idle(33);
        scene.overlay().showText(70)
                .text("Ore in the chunk gives a Rock Sample and the grade of the ground")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(rock));
        scene.idle(80);

        scene.world().showSection(util.select().position(farRock), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(farRock), Pointing.DOWN, 35)
                .rightClick()
                .withItem(pick);
        scene.idle(40);
        scene.overlay().showText(70)
                .text("Another chunk with the same ore is compared against the last one")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(farRock));
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(farRock), Pointing.DOWN, 35)
                .rightClick()
                .withItem(pick);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.RED, "carried", util.select().position(farRock), 60);
        scene.effects().indicateRedstone(farRock);
        scene.idle(30);
        scene.overlay().showText(70)
                .colored(PonderPalette.RED)
                .text("A chunk gives no new sample while its first one is still carried")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(farRock));
        scene.idle(80);
    }
}
