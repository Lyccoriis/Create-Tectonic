package com.lycoris.tectonic.client.head;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.head.HeadSpec;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class HeadModels {
    private static final Map<HeadSpec, PartialModel> MODELS = new HashMap<>();

    private static final Map<HeadSpec, PartialModel> ORE_MODELS = new HashMap<>();

    private static final Map<HeadSpec, PartialModel> AUGER_MODELS = new HashMap<>();

    private static final Map<HeadSpec, PartialModel> PORTABLE_MODELS = new HashMap<>();

    private static final Map<HeadSpec, PartialModel> FRACKING_MODELS = new HashMap<>();

    static {
        for (HeadSpec spec : HeadSpec.ALL) {
            MODELS.put(spec, PartialModel.of(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "block/drillhead/" + spec.id())));
            ORE_MODELS.put(spec, PartialModel.of(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "block/drill/ore/head_" + spec.id())));
            AUGER_MODELS.put(spec, PartialModel.of(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "block/survey/auger/head_" + spec.id())));
            PORTABLE_MODELS.put(spec, PartialModel.of(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "block/portabledrill/head_" + spec.id())));
            FRACKING_MODELS.put(spec, PartialModel.of(
                    ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "block/drill/fracking/bit_" + spec.id())));
        }
    }

    public static PartialModel get(HeadSpec spec) {
        return MODELS.get(spec);
    }

    public static PartialModel of(ItemStack stack) {
        if (!(stack.getItem() instanceof DrillHeadItem item)) return null;
        return get(item.getHeadType().spec());
    }

    public static PartialModel ore(ItemStack stack) {
        if (!(stack.getItem() instanceof DrillHeadItem item)) return null;
        return ORE_MODELS.get(item.getHeadType().spec());
    }

    public static PartialModel auger(ItemStack stack) {
        if (!(stack.getItem() instanceof DrillHeadItem item)) return null;
        return AUGER_MODELS.get(item.getHeadType().spec());
    }

    public static PartialModel portable(ItemStack stack) {
        if (!(stack.getItem() instanceof DrillHeadItem item)) return null;
        return PORTABLE_MODELS.get(item.getHeadType().spec());
    }

    public static PartialModel fracking(ItemStack stack) {
        if (!(stack.getItem() instanceof DrillHeadItem item)) return null;
        return FRACKING_MODELS.get(item.getHeadType().spec());
    }

    public static void init() {}
}
