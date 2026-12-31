package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.book.BookSummary;
import com.lycoris.tectonic.content.survey.sampling.BagContents;
import com.lycoris.tectonic.content.survey.sampling.PickReading;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(BuiltInRegistries.DATA_COMPONENT_TYPE, CreateTectonic.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PNEUMATIC_DRILL_HEAD =
            DATA_COMPONENTS.register("pneumatic_drill_head", () ->
                    DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> PNEUMATIC_DRILL_HEAD_ITEM =
            DATA_COMPONENTS.register("pneumatic_drill_head_item", () ->
                    DataComponentType.<ItemContainerContents>builder()
                            .persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                            .build());

    private static final Codec<DrillHeadItem.HeadType> HEAD_TYPE_CODEC =
            Codec.STRING.xmap(DrillHeadItem.HeadType::byName, DrillHeadItem.HeadType::name);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DrillHeadItem.HeadType>> HEAD_TYPE =
            DATA_COMPONENTS.register("head_type", () ->
                    DataComponentType.<DrillHeadItem.HeadType>builder()
                            .persistent(HEAD_TYPE_CODEC)
                            .networkSynchronized(ByteBufCodecs.fromCodec(HEAD_TYPE_CODEC))
                            .build());

    public record DrillSavedData(ItemStack head) {
        public static final Codec<DrillSavedData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ItemStack.OPTIONAL_CODEC
                        .fieldOf("head")
                        .forGetter(DrillSavedData::head)
        ).apply(inst, DrillSavedData::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, DrillSavedData> STREAM_CODEC =
                ItemStack.OPTIONAL_STREAM_CODEC.map(DrillSavedData::new, DrillSavedData::head);

        public boolean hasData() {
            return !head.isEmpty();
        }
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DrillSavedData>> DRILL_SAVED_DATA =
            DATA_COMPONENTS.register("drill_saved_data", () ->
                    DataComponentType.<DrillSavedData>builder()
                            .persistent(DrillSavedData.CODEC)
                            .networkSynchronized(DrillSavedData.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> RESERVE_TARGET =
            DATA_COMPONENTS.register("reserve_target", () ->
                    DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ResourceLocation.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRILL_AIR =
            DATA_COMPONENTS.register("drill_air", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> COMPASS_TARGET =
            DATA_COMPONENTS.register("compass_target", () ->
                    DataComponentType.<Long>builder()
                            .persistent(Codec.LONG)
                            .networkSynchronized(ByteBufCodecs.VAR_LONG)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> COMPASS_TARGET_DIM =
            DATA_COMPONENTS.register("compass_target_dim", () ->
                    DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Component>> COMPASS_TARGET_NAME =
            DATA_COMPONENTS.register("compass_target_name", () ->
                    DataComponentType.<Component>builder()
                            .persistent(ComponentSerialization.CODEC)
                            .networkSynchronized(ComponentSerialization.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PickReading>> PICK_READING =
            DATA_COMPONENTS.register("pick_reading", () ->
                    DataComponentType.<PickReading>builder()
                            .persistent(PickReading.CODEC)
                            .networkSynchronized(PickReading.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> BOOK_ID =
            DATA_COMPONENTS.register("book_id", () ->
                    DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BookSummary>> BOOK_SUMMARY =
            DATA_COMPONENTS.register("book_summary", () ->
                    DataComponentType.<BookSummary>builder()
                            .persistent(BookSummary.CODEC)
                            .networkSynchronized(BookSummary.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BagContents>> BAG_CONTENTS =
            DATA_COMPONENTS.register("bag_contents", () ->
                    DataComponentType.<BagContents>builder()
                            .persistent(BagContents.CODEC)
                            .networkSynchronized(BagContents.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> KEPT_OUT =
            DATA_COMPONENTS.register("kept_out", () ->
                    DataComponentType.<Unit>builder()
                            .persistent(Unit.CODEC)
                            .networkSynchronized(StreamCodec.unit(Unit.INSTANCE))
                            .build());
}
