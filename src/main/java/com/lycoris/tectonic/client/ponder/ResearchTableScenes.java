package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.content.survey.table.ResearchTableBlockEntity;
import com.lycoris.tectonic.registry.ModItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public final class ResearchTableScenes {
    private static final BlockPos MAIN = new BlockPos(2, 1, 2);
    private static final BlockPos BOOK_SIDE = new BlockPos(3, 1, 2);

    private ResearchTableScenes() {}

    public static void studying(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("research_table", "Studying Samples");
        ItemStack book = ModItems.TECTONIC_COMPENDIUM.asItem().getDefaultInstance();
        ItemStack sample = ModItems.ROCK_SAMPLE.asItem().getDefaultInstance();
        show(scene, util);

        scene.overlay().showText(70)
                .text("A Research Table studies Rock Samples into a Tectonic Compendium")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(MAIN));
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(BOOK_SIDE), Pointing.DOWN, 35)
                .rightClick()
                .withItem(book);
        scene.idle(7);
        display(scene, true, ItemStack.EMPTY, false, 0);
        scene.idle(33);
        scene.overlay().showControls(util.vector().topOf(MAIN), Pointing.DOWN, 35)
                .rightClick()
                .withItem(sample);
        scene.idle(7);
        display(scene, true, sample, false, 0);
        scene.idle(33);
        scene.overlay().showText(70)
                .text("Right click lays the book and the samples on it")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(MAIN));
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(MAIN), Pointing.DOWN, 35)
                .rightClick();
        scene.idle(40);
        scene.overlay().showText(70)
                .text("Holding right click studies one sample at a time")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(MAIN));
        for (int progress = 5; progress <= 40; progress += 5) {
            display(scene, true, sample, true, progress);
            scene.idle(5);
        }
        display(scene, true, ItemStack.EMPTY, false, 0);
        scene.effects().indicateSuccess(MAIN);
        scene.idle(40);
        scene.markAsFinished();
    }

    public static void book(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("research_table_book", "Using the Book");
        ItemStack upgrade = ModItems.FIELD_QUILL.asItem().getDefaultInstance();
        show(scene, util);
        display(scene, true, ItemStack.EMPTY, false, 0);
        scene.idle(10);

        scene.overlay().showControls(util.vector().topOf(MAIN), Pointing.DOWN, 35)
                .rightClick()
                .withItem(upgrade);
        scene.idle(7);
        display(scene, true, upgrade, false, 0);
        scene.idle(33);
        scene.overlay().showText(70)
                .text("Studying an upgrade item teaches it to the book")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(MAIN));
        scene.idle(60);
        display(scene, true, ItemStack.EMPTY, false, 0);
        scene.effects().indicateSuccess(MAIN);
        scene.idle(20);

        BookGui panel = BookGui.complete();
        scene.overlay().showControls(util.vector().topOf(BOOK_SIDE), Pointing.DOWN, 30)
                .rightClick();
        scene.idle(35);
        scene.overlay().showText(60)
                .text("An empty hand on the book side opens the Compendium")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BOOK_SIDE));
        scene.idle(65);
        panel.show(scene);
        scene.idle(15);
        panel.turn(scene, BookGui.Page.INDEX, BookGui.Spot.ORES);
        scene.overlay().showText(60)
                .text("It starts on the index of every ore found")
                .attachKeyFrame()
                .independent(70);
        scene.idle(70);
        panel.hide(scene);
        scene.idle(15);

        scene.overlay().showControls(util.vector().topOf(BOOK_SIDE), Pointing.DOWN, 35)
                .rightClick()
                .whileSneaking();
        scene.idle(7);
        display(scene, false, ItemStack.EMPTY, false, 0);
        scene.idle(33);
        scene.overlay().showText(70)
                .text("Sneaking with an empty hand takes things back out")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BOOK_SIDE));
        scene.idle(80);
    }

    private static void show(SceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(0, 0, 6);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 1, 2, 3, 1, 2), Direction.DOWN);
        scene.idle(15);
    }

    private static void display(SceneBuilder scene, boolean book, ItemStack tray, boolean studying, int progress) {
        PonderMachines.sync(scene, MAIN, ResearchTableBlockEntity.class, (table, tag) -> {
            tag.putBoolean("has_book", book);
            tag.put("tray", tray.saveOptional(table.getLevel().registryAccess()));
            tag.putBoolean("studying", studying);
            tag.putInt("progress", progress);
        });
    }
}
