package com.lycoris.tectonic.client.ponder;

import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

public final class ReinforcedCasingScenes {
    private static final BlockPos FAR_SHAFT = new BlockPos(3, 1, 2);
    private static final BlockPos NEAR_SHAFT = new BlockPos(1, 1, 2);
    private static final BlockPos PIPE = new BlockPos(3, 1, 1);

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

    public static void pipe(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("reinforced_encased_fluid_pipe", "Encasing Fluid Pipes with Reinforced Casing");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().position(2, 0, 5), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showControls(util.vector().topOf(PIPE), Pointing.DOWN, 35).rightClick()
                .withItem(casing());
        scene.idle(7);
        scene.world().setBlock(PIPE, ModBlocks.REINFORCED_ENCASED_FLUID_PIPE.get().defaultBlockState()
                .setValue(FluidPipeBlock.SOUTH, true)
                .setValue(FluidPipeBlock.WEST, true), true);
        scene.idle(10);

        scene.idle(23);
        scene.overlay().showText(60)
                .text("Reinforced Casing can be used to encase Fluid Pipes")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(PIPE));
        scene.idle(70);

        scene.world().destroyBlock(util.grid().at(2, 1, 1));
        scene.world().modifyBlock(util.grid().at(1, 1, 1), s -> s.setValue(FluidPipeBlock.EAST, false)
                .setValue(FluidPipeBlock.NORTH, true), false);
        scene.idle(5);
        scene.overlay().showLine(PonderPalette.RED, util.vector().of(1.5, 1.75, 1), util.vector().of(1.5, 1.75, 2), 80);
        scene.idle(5);
        scene.addKeyframe();
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(3.5, 2, 1.5), util.vector().of(3.5, 2, 2), 80);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(3, 2, 1.5), util.vector().of(3.5, 2, 1.5), 80);
        scene.idle(25);

        scene.overlay().showText(60)
                .text("Encased Pipes keep the connections they had when encased")
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(PIPE, Direction.WEST));
        scene.idle(70);

        BlockState plain = AllBlocks.FLUID_PIPE.getDefaultState();
        for (BooleanProperty side : FluidPipeBlock.PROPERTY_BY_DIRECTION.values()) {
            plain = plain.setValue(side, false);
        }
        scene.world().setBlock(util.grid().at(3, 2, 1), plain.setValue(FluidPipeBlock.EAST, true)
                .setValue(FluidPipeBlock.WEST, true), false);
        scene.world().setBlock(util.grid().at(1, 2, 1), plain.setValue(FluidPipeBlock.UP, true)
                .setValue(FluidPipeBlock.DOWN, true), false);
        scene.world().showSection(util.select().layer(2), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(util.grid().at(1, 1, 1), s -> s.setValue(FluidPipeBlock.UP, true)
                .setValue(FluidPipeBlock.NORTH, false), false);
        scene.idle(20);

        scene.overlay().showText(60)
                .colored(PonderPalette.RED)
                .text("Blocks placed next to it afterwards will not change them")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().centerOf(3, 2, 1));
        scene.idle(70);
    }

    private static ItemStack casing() {
        return new ItemStack(ModBlocks.REINFORCED_CASING_ITEM.get());
    }
}
