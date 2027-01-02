package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ReinforcedCasingScenes {
    private static final BlockPos FAR_SHAFT = new BlockPos(3, 1, 2);
    private static final BlockPos NEAR_SHAFT = new BlockPos(1, 1, 2);

    private ReinforcedCasingScenes() {}

    public static void shaft(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("reinforced_shaft_casing", "Encasing Shafts with Reinforced Casing");
        scene.configureBasePlate(0, 0, 5);
        BlockState casing = ModBlocks.REINFORCED_CASING.get().defaultBlockState();
        scene.world().setBlocks(util.select().fromTo(1, 1, 3, 1, 1, 4), casing, false);
        scene.world().setBlocks(util.select().fromTo(3, 1, 3, 3, 1, 4), casing, false);
        scene.world().showSection(util.select().layer(0), Direction.UP);

        Selection shaft = util.select().cuboid(new BlockPos(0, 1, 2), new Vec3i(5, 0, 2));
        scene.world().showSection(shaft, Direction.DOWN);
        scene.idle(20);

        encase(scene, util, shaft, FAR_SHAFT, util.vector().topOf(FAR_SHAFT), Pointing.DOWN);
        encase(scene, util, shaft, NEAR_SHAFT, util.vector().topOf(NEAR_SHAFT.below()), Pointing.UP);

        scene.overlay().showText(70)
                .text("Reinforced Casing can be used to encase Shafts")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(NEAR_SHAFT));
        scene.idle(80);
    }

    private static void encase(CreateSceneBuilder scene, SceneBuildingUtil util, Selection shaft, BlockPos at,
                               Vec3 hand, Pointing pointing) {
        scene.overlay().showControls(hand, pointing, 60).rightClick().withItem(casing());
        scene.idle(7);
        scene.world().setBlocks(util.select().position(at), ModBlocks.REINFORCED_ENCASED_SHAFT.get()
                .defaultBlockState().setValue(EncasedShaftBlock.AXIS, Axis.X), true);
        scene.world().setKineticSpeed(shaft, 32);
        scene.idle(10);
    }

    private static ItemStack casing() {
        return new ItemStack(ModBlocks.REINFORCED_CASING_ITEM.get());
    }
}
