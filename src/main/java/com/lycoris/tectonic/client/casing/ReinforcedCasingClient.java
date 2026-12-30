package com.lycoris.tectonic.client.casing;

import com.lycoris.tectonic.registry.ModBlocks;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.CasingConnectivity;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.fluids.PipeAttachmentModel;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class ReinforcedCasingClient {
    private ReinforcedCasingClient() {}

    public static void register() {
        CTSpriteShiftEntry casing = TectonicSpriteShifts.REINFORCED_CASING;
        Couple<CTSpriteShiftEntry> sides = TectonicSpriteShifts.REINFORCED_COGWHEEL_SIDE;

        CasingConnectivity connectivity = CreateClient.CASING_CONNECTIVITY;
        connectivity.makeCasing(ModBlocks.REINFORCED_CASING.get(), casing);
        connectivity.make(ModBlocks.REINFORCED_ENCASED_SHAFT.get(), casing,
                (state, face) -> face.getAxis() != state.getValue(EncasedShaftBlock.AXIS));
        connectivity.make(ModBlocks.REINFORCED_ENCASED_COGWHEEL.get(), casing,
                ReinforcedCasingClient::cogSideConnects);
        connectivity.make(ModBlocks.REINFORCED_ENCASED_LARGE_COGWHEEL.get(), casing,
                ReinforcedCasingClient::cogSideConnects);
        connectivity.make(ModBlocks.REINFORCED_ENCASED_FLUID_PIPE.get(), casing,
                (state, face) -> !state.getValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(face)));

        connect(ModBlocks.REINFORCED_CASING, new EncasedCTBehaviour(casing));
        connect(ModBlocks.REINFORCED_ENCASED_SHAFT, new EncasedCTBehaviour(casing));
        connect(ModBlocks.REINFORCED_ENCASED_COGWHEEL, new EncasedCogCTBehaviour(casing, sides));
        connect(ModBlocks.REINFORCED_ENCASED_LARGE_COGWHEEL, new EncasedCogCTBehaviour(casing));
        connect(ModBlocks.REINFORCED_ENCASED_FLUID_PIPE, new EncasedCTBehaviour(casing));
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(
                ModBlocks.REINFORCED_ENCASED_FLUID_PIPE.getId(), PipeAttachmentModel::withAO);
    }

    private static boolean cogSideConnects(BlockState state, Direction face) {
        return face.getAxis() == state.getValue(EncasedCogwheelBlock.AXIS)
                && !state.getValue(face.getAxisDirection() == AxisDirection.POSITIVE
                        ? EncasedCogwheelBlock.TOP_SHAFT
                        : EncasedCogwheelBlock.BOTTOM_SHAFT);
    }

    private static void connect(DeferredBlock<?> block, ConnectedTextureBehaviour behaviour) {
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(
                block.getId(), model -> new CTModel(model, behaviour));
    }
}
