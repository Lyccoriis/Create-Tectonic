package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FieldGearScenes {
    private static final BlockPos ROCK = new BlockPos(4, 1, 2);
    private static final BlockPos BAG = new BlockPos(2, 1, 2);
    private static final BlockPos NEEDLE = new BlockPos(2, 1, 2);

    private FieldGearScenes() {}

    public static void haversack(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("field_sample_bag", "Carrying Samples in a Haversack");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        ItemStack bag = ModItems.FIELD_SAMPLE_BAG.asItem().getDefaultInstance();
        ItemStack sample = ModItems.ROCK_SAMPLE.asItem().getDefaultInstance();
        scene.world().showSection(util.select().position(BAG), Direction.DOWN);
        scene.idle(10);
        PonderMachines.display(scene, BAG, bag);

        scene.overlay().showControls(util.vector().topOf(BAG), Pointing.DOWN, 35).withItem(bag);
        scene.idle(40);
        scene.overlay().showText(70)
                .text("A Driller's Haversack holds samples and drill heads")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BAG));
        scene.idle(80);

        for (int i = 0; i < 3; i++) {
            scene.world().createItemEntity(util.vector().of(1.5 + i, 3, 2.5), util.vector().of(0, 0, 0), sample);
            scene.idle(5);
        }
        scene.overlay().showText(70)
                .text("Loose Rock Samples are swept into it on their own")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BAG));
        scene.idle(80);

        BagGui panel = new BagGui(bag);
        scene.overlay().showControls(util.vector().topOf(BAG), Pointing.DOWN, 30)
                .rightClick()
                .withItem(bag);
        scene.idle(35);
        scene.overlay().showText(60)
                .text("Right clicking the bag in the inventory unfolds eight pockets")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BAG));
        scene.idle(65);
        panel.show(scene);
        scene.idle(15);
        panel.put(scene, 0, PonderMachines.head("iron"));
        scene.overlay().showText(60)
                .text("Click a pocket while holding a drill head to stow it")
                .attachKeyFrame()
                .independent(90);
        scene.idle(70);
        panel.put(scene, 0, PonderMachines.head("iron").copyWithCount(3));
        scene.overlay().showText(60)
                .text("Drill heads of the same kind stack in one pocket")
                .attachKeyFrame()
                .independent(90);
        scene.idle(70);
        panel.put(scene, 1, sample);
        scene.overlay().showText(60)
                .text("Rock Samples take pockets of their own")
                .attachKeyFrame()
                .independent(90);
        scene.idle(70);
        ItemStack[] odds = {new ItemStack(Items.BREAD, 12), new ItemStack(Items.TORCH, 32),
                new ItemStack(Items.IRON_INGOT, 20), new ItemStack(Items.ENDER_PEARL, 4),
                new ItemStack(Items.COMPASS), new ItemStack(Items.OAK_LOG, 48)};
        for (int i = 0; i < odds.length; i++) {
            panel.put(scene, i + 2, odds[i]);
            scene.idle(6);
        }
        scene.overlay().showText(60)
                .text("Ordinary items fit too, so it works as a bag")
                .attachKeyFrame()
                .independent(90);
        scene.idle(70);
        panel.hide(scene);
        scene.idle(15);
    }

    public static void compass(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("redbrass_compass", "Following a Red Brass Compass");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        ItemStack compass = ModItems.RED_BRASS_COMPASS.asItem().getDefaultInstance();
        scene.world().showSection(util.select().position(ROCK), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(NEEDLE), Direction.DOWN);
        scene.idle(10);
        PonderMachines.display(scene, NEEDLE, compass);

        scene.overlay().showControls(util.vector().topOf(NEEDLE), Pointing.DOWN, 35).withItem(compass);
        scene.overlay().showLine(PonderPalette.OUTPUT, util.vector().topOf(NEEDLE),
                util.vector().topOf(ROCK), 70);
        scene.idle(40);
        scene.overlay().showText(70)
                .text("A Red Brass Compass points at the nearest vein with ore left")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(ROCK));
        scene.idle(80);

        scene.world().hideSection(util.select().position(ROCK), Direction.UP);
        scene.overlay().showControls(util.vector().topOf(NEEDLE), Pointing.DOWN, 35).withItem(compass);
        scene.idle(40);
        scene.overlay().showText(70)
                .colored(PonderPalette.RED)
                .text("The needle spins when no vein is in range")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(NEEDLE));
        scene.idle(80);

        BookGui panel = BookGui.complete();
        scene.overlay().showControls(util.vector().topOf(NEEDLE), Pointing.DOWN, 30)
                .rightClick()
                .withItem(ModItems.TECTONIC_COMPENDIUM.asItem().getDefaultInstance());
        scene.idle(35);
        scene.overlay().showText(60)
                .text("Right click with the Compendium to open a vein page")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(NEEDLE));
        scene.idle(65);
        panel.turn(scene, BookGui.Page.VEIN, BookGui.Spot.NONE);
        panel.show(scene);
        scene.idle(15);
        panel.turn(scene, BookGui.Page.VEIN, BookGui.Spot.COMPASS_TAG);
        scene.overlay().showText(60)
                .text("The compass tag aims a carried compass at that vein")
                .attachKeyFrame()
                .independent(70);
        scene.idle(70);
        panel.hide(scene);
        scene.idle(15);
    }
}
