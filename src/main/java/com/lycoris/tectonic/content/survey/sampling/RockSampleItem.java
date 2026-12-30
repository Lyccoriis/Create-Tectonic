package com.lycoris.tectonic.content.survey.sampling;

import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.ore.names.VeinNameGenerator;
import com.lycoris.tectonic.content.survey.SurveyResult;
import com.lycoris.tectonic.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

public class RockSampleItem extends Item {
    public RockSampleItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ChunkPos pos, Player collector, Level level, String oreType, Grade grade) {
        ItemStack stack = new ItemStack(
                ModItems.ROCK_SAMPLE.get());

        CompoundTag tag = new CompoundTag();
        tag.putInt("chunk_x", pos.x);
        tag.putInt("chunk_z", pos.z);
        tag.putString("collector", collector.getName().getString());
        tag.putLong("day_collected", level.getDayTime() / 24000L);
        tag.putLong("time_collected", level.getDayTime() % 24000L);
        tag.putString("dimension", level.dimension().location().toString());
        tag.putInt("y_level", collector.getBlockY());

        String biome = level.getBiome(collector.blockPosition())
                .unwrapKey()
                .map(k -> k.location().toString())
                .orElse("unknown");
        tag.putString("biome", biome);
        tag.putBoolean("identified", false);

        tag.putString("ore_type_prospected", oreType);
        tag.putString("grade", grade.name());
        tag.putString("vein_name", VeinNameGenerator.generate(oreType, pos.x, pos.z));

        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static void identify(ItemStack stack, SurveyResult result) {
        CompoundTag tag = getData(stack);
        tag.putBoolean("identified", true);
        boolean oreChanged = !result.oreType().equals(tag.getString("ore_type_prospected"));
        tag.putString("ore_type", result.oreType());
        tag.putInt("reserve", result.reserve());
        tag.putString("grade", result.grade().name());
        tag.putInt("yield", Math.round(result.yieldChance() * 100));
        if (result.grade() == Grade.MOTHER_LODE) {
            tag.putInt("mother_chunk_x", result.chunk().x);
            tag.putInt("mother_chunk_z", result.chunk().z);
        } else {
            tag.remove("mother_chunk_x");
            tag.remove("mother_chunk_z");
        }

        if (oreChanged || !tag.contains("vein_name"))
            tag.putString("vein_name", VeinNameGenerator.generate(result.oreType(), result.chunk().x, result.chunk().z));

        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static boolean isFrom(ItemStack stack, String dimension, ChunkPos chunk) {
        CompoundTag tag = getData(stack);
        return tag.getInt("chunk_x") == chunk.x && tag.getInt("chunk_z") == chunk.z
                && tag.getString("dimension").equals(dimension);
    }

    public static byte[] getMapColors(ItemStack stack) {
        CompoundTag tag = getData(stack);
        if (!tag.contains("map_colors")) return null;
        return tag.getByteArray("map_colors");
    }

    public static void setMapColors(ItemStack stack, byte[] colors) {
        CompoundTag tag = getData(stack);
        tag.putByteArray("map_colors", colors);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static CompoundTag getData(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return new CompoundTag();
        return data.copyTag();
    }

    public static boolean isIdentified(ItemStack stack)  { return getData(stack).getBoolean("identified"); }
    public static int getChunkX(ItemStack stack)          { return getData(stack).getInt("chunk_x"); }
    public static int getChunkZ(ItemStack stack)          { return getData(stack).getInt("chunk_z"); }
    public static String getVeinName(ItemStack stack)     { return getData(stack).getString("vein_name"); }
    public static String getOreType(ItemStack stack)      { return getData(stack).getString("ore_type"); }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = getData(stack);
        if (tag.getBoolean("identified") && !tag.getString("vein_name").isEmpty())
            return Component.literal(tag.getString("vein_name")).withStyle(ChatFormatting.WHITE);
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = getData(stack);
        if (tag.isEmpty()) return;

        if (tag.contains("grade"))
            tooltip.add(Grade.byName(tag.getString("grade")).quality().withStyle(ChatFormatting.GRAY));
    }
}