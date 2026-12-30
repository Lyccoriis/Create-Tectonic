package com.lycoris.tectonic.client.mechanicaldrill;

import com.lycoris.tectonic.client.head.HeadModels;
import com.lycoris.tectonic.content.mechanicaldrill.MechanicalDrillHeads;
import com.lycoris.tectonic.content.mechanicaldrill.TectonicDrillBlock;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ActorVisual;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class TectonicDrillActorVisual extends ActorVisual {
    private final TransformedInstance drillHead;
    private final Direction facing;
    private double rotation;
    private double previousRotation;

    public TectonicDrillActorVisual(VisualizationContext visualizationContext, VirtualRenderWorld contraption, MovementContext context) {
        super(visualizationContext, contraption, context);
        BlockState state = context.state;
        this.facing = state.getValue(TectonicDrillBlock.FACING);
        this.drillHead = this.instancerProvider.instancer(InstanceTypes.TRANSFORMED, Models.partial(HeadModels.get(MechanicalDrillHeads.fromContext(context).spec()))).createInstance();
    }

    @Override
    public void tick() {
        this.previousRotation = rotation;
        if (!context.disabled && !VecHelper.isVecPointingTowards(context.relativeMotion, this.facing.getOpposite())) {
            float deg = context.getAnimationSpeed();
            rotation += deg / 20.0F;
            rotation %= 360;
        }
    }

    @Override
    public void beginFrame() {
        drillHead.setIdentityTransform()
                .translate(context.localPos)
                .center()
                .rotateToFace(facing.getOpposite())
                .rotateZDegrees((float) getRotation())
                .uncenter()
                .setChanged();
    }

    protected double getRotation() {
        return AngleHelper.angleLerp(AnimationTickHolder.getPartialTicks(), previousRotation, rotation);
    }

    @Override
    protected void _delete() {
        drillHead.delete();
    }
}
