package com.lycoris.tectonic.content.ore;

import com.lycoris.tectonic.content.head.HeadTier;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public record OreDefinition(ResourceLocation key, OreOutput output, int spawnWeight, int clusterSize,
                            int minReserve, int maxReserve, int depletionRate,
                            HeadTier requiredHead,
                            List<ResourceLocation> dimensions,
                            List<BiomeBonus> biomeBonuses,
                            List<BiomeFilter> biomeBlacklist,
                            List<JunkDrop> junkDrops,
                            List<String> namePrefixes, boolean infinite,
                            int regrowthPercent, int regrowthDays) {
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");
    private static final ResourceLocation NETHER = ResourceLocation.withDefaultNamespace("the_nether");
    private static final int MAX_LIST_SIZE = 256;

    public record BiomeBonus(String tag, String biome, float rarity, float size,
                             float reserve, float dominance) {}

    public record BiomeFilter(String tag, String biome) {}

    public record JunkDrop(String item, int weight) {}

    public OreDefinition {
        requiredHead = requiredHead != null ? requiredHead : HeadTier.IRON;
        dimensions = dimensions != null ? List.copyOf(dimensions) : List.of();
        biomeBonuses = biomeBonuses != null ? List.copyOf(biomeBonuses) : List.of();
        biomeBlacklist = biomeBlacklist != null ? List.copyOf(biomeBlacklist) : List.of();
        junkDrops = junkDrops != null ? List.copyOf(junkDrops) : null;
        namePrefixes = namePrefixes != null ? List.copyOf(namePrefixes) : List.of();
    }

    public ResourceLocation id() {
        return output.id();
    }

    public boolean isFluid() {
        return output instanceof OreOutput.Fluid;
    }

    public boolean isItem() {
        return output instanceof OreOutput.Item;
    }

    public int mbPerOperation() {
        return output instanceof OreOutput.Fluid fluid ? fluid.mbPerOperation() : 0;
    }

    public boolean isNetherOnly() {
        return !dimensions.isEmpty() && dimensions.contains(NETHER) && !dimensions.contains(OVERWORLD);
    }

    public String dimensionKey() {
        return isNetherOnly() ? "nether" : "overworld";
    }

    @Override
    public String toString() {
        return id() + " [" + (isFluid() ? "FLUID" : "ITEM") + "]"
                + " (spawn=" + spawnWeight + ", size=" + clusterSize
                + ", reserve=" + minReserve + "-" + maxReserve
                + ", depletion=" + depletionRate
                + (isFluid() ? ", mb=" + mbPerOperation() : "")
                + ", head=" + requiredHead.getSerializedName() + ", dim=" + dimensionKey() + ")";
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, OreDefinition> STREAM_CODEC =
            StreamCodec.of(OreDefinition::encode, OreDefinition::decode);

    private static void encode(RegistryFriendlyByteBuf buf, OreDefinition def) {
        buf.writeResourceLocation(def.key);
        buf.writeBoolean(def.isFluid());
        buf.writeResourceLocation(def.id());
        if (def.output instanceof OreOutput.Item item) {
            writeItem(buf, item);
            buf.writeVarInt(item.alternatives().size());
            item.alternatives().forEach(other -> {
                buf.writeResourceLocation(other.id());
                writeItem(buf, other);
            });
        } else {
            buf.writeVarInt(def.mbPerOperation());
        }
        buf.writeVarInt(def.spawnWeight);
        buf.writeVarInt(def.clusterSize);
        buf.writeVarInt(def.minReserve);
        buf.writeVarInt(def.maxReserve);
        buf.writeVarInt(def.depletionRate);
        buf.writeUtf(def.requiredHead.getSerializedName());
        writeList(buf, def.dimensions, FriendlyByteBuf::writeResourceLocation);
        writeList(buf, def.biomeBonuses, (b, bonus) -> {
            writeNullable(b, bonus.tag());
            writeNullable(b, bonus.biome());
            b.writeFloat(bonus.rarity());
            b.writeFloat(bonus.size());
            b.writeFloat(bonus.reserve());
            b.writeFloat(bonus.dominance());
        });
        writeList(buf, def.biomeBlacklist, (b, filter) -> {
            writeNullable(b, filter.tag());
            writeNullable(b, filter.biome());
        });
        buf.writeBoolean(def.junkDrops != null);
        if (def.junkDrops != null) writeList(buf, def.junkDrops, (b, drop) -> {
            b.writeUtf(drop.item());
            b.writeVarInt(drop.weight());
        });
        writeList(buf, def.namePrefixes, FriendlyByteBuf::writeUtf);
        buf.writeBoolean(def.infinite);
        buf.writeVarInt(def.regrowthPercent);
        buf.writeVarInt(def.regrowthDays);
    }

    private static OreDefinition decode(RegistryFriendlyByteBuf buf) {
        ResourceLocation key = buf.readResourceLocation();
        boolean fluid = buf.readBoolean();
        ResourceLocation id = buf.readResourceLocation();
        OreOutput output = fluid
                ? new OreOutput.Fluid(id, buf.readVarInt())
                : readItems(buf, id);
        int spawnWeight = buf.readVarInt();
        int clusterSize = buf.readVarInt();
        int minReserve = buf.readVarInt();
        int maxReserve = buf.readVarInt();
        int depletionRate = buf.readVarInt();
        HeadTier head = HeadTier.lenient(buf.readUtf());
        List<ResourceLocation> dimensions = readList(buf, FriendlyByteBuf::readResourceLocation);
        List<BiomeBonus> bonuses = readList(buf, b -> {
            String tag = readNullable(b);
            String biome = readNullable(b);
            float rarity = b.readFloat();
            float size = b.readFloat();
            float reserve = b.readFloat();
            return new BiomeBonus(tag, biome, rarity, size, reserve, b.readFloat());
        });
        List<BiomeFilter> blacklist = readList(buf, b -> {
            String tag = readNullable(b);
            return new BiomeFilter(tag, readNullable(b));
        });
        List<JunkDrop> drops = buf.readBoolean()
                ? readList(buf, b -> new JunkDrop(b.readUtf(), b.readVarInt()))
                : null;
        return new OreDefinition(key, output, spawnWeight, clusterSize, minReserve, maxReserve,
                depletionRate, head, dimensions, bonuses, blacklist, drops,
                readList(buf, FriendlyByteBuf::readUtf), buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
    }

    private static void writeItem(RegistryFriendlyByteBuf buf, OreOutput.Item item) {
        buf.writeVarInt(item.count());
        DataComponentPatch.STREAM_CODEC.encode(buf, item.components());
        buf.writeVarInt(item.weight());
    }

    private static OreOutput.Item readItem(RegistryFriendlyByteBuf buf, ResourceLocation id, List<OreOutput.Item> alternatives) {
        return new OreOutput.Item(id, buf.readVarInt(), DataComponentPatch.STREAM_CODEC.decode(buf),
                buf.readVarInt(), alternatives);
    }

    private static OreOutput.Item readItems(RegistryFriendlyByteBuf buf, ResourceLocation id) {
        int count = buf.readVarInt();
        DataComponentPatch components = DataComponentPatch.STREAM_CODEC.decode(buf);
        int weight = buf.readVarInt();
        int size = buf.readVarInt();
        if (size > MAX_LIST_SIZE) throw new DecoderException("Ore list too large: " + size);
        List<OreOutput.Item> alternatives = new ArrayList<>(size);
        for (int i = 0; i < size; i++) alternatives.add(readItem(buf, buf.readResourceLocation(), List.of()));
        return new OreOutput.Item(id, count, components, weight, alternatives);
    }

    private static <T> void writeList(FriendlyByteBuf buf, List<T> list,
                                      BiConsumer<FriendlyByteBuf, T> writer) {
        buf.writeVarInt(list.size());
        for (T element : list) writer.accept(buf, element);
    }

    private static <T> List<T> readList(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> reader) {
        int size = buf.readVarInt();
        if (size > MAX_LIST_SIZE) throw new DecoderException("Ore list too large: " + size);
        List<T> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) list.add(reader.apply(buf));
        return list;
    }

    private static void writeNullable(FriendlyByteBuf buf, String value) {
        buf.writeBoolean(value != null);
        if (value != null) buf.writeUtf(value);
    }

    private static String readNullable(FriendlyByteBuf buf) {
        return buf.readBoolean() ? buf.readUtf() : null;
    }
}
