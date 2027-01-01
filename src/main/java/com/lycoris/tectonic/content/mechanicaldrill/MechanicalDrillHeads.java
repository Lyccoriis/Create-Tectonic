package com.lycoris.tectonic.content.mechanicaldrill;

import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadStats.MechanicalStats;
import com.lycoris.tectonic.registry.ModTags;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

import java.util.function.Consumer;

public final class MechanicalDrillHeads {
    private MechanicalDrillHeads() {
    }

    public static DrillHeadItem.HeadType fromContext(MovementContext context) {
        if (context.blockEntityData != null && context.blockEntityData.contains("HeadType")) {
            return DrillHeadItem.HeadType.byName(context.blockEntityData.getString("HeadType"));
        }
        return DrillHeadItem.HeadType.IRON;
    }

    public static float speedMultiplier(DrillHeadItem.HeadType type, Level level, BlockPos breakingPos) {
        MechanicalStats stats = type.spec().stats().mechanical();
        double multiplier = stats.speedMultiplier();
        if (isObsidian(type)) {
            float hardness = level.getBlockState(breakingPos).getDestroySpeed(level, breakingPos);
            if (hardness > 0) {
                multiplier *= 1.0 + obsidianLogBonus(stats, hardness);
            }
        }
        return (float) multiplier;
    }

    private static float obsidianLogBonus(MechanicalStats stats, float hardness) {
        return (float) (Math.log(Math.max(1.0, hardness)) * stats.resistanceMultiplier());
    }

    private static boolean isQuartz(DrillHeadItem.HeadType type) {
        return type.spec().branch() == HeadBranch.QUARTZ;
    }

    public static boolean isObsidian(DrillHeadItem.HeadType type) {
        return type.spec().branch() == HeadBranch.OBSIDIAN;
    }

    public static boolean rollSilkTouch(DrillHeadItem.HeadType type, RandomSource random) {
        return isQuartz(type) && random.nextFloat() < type.spec().stats().mechanical().silkChance();
    }

    public static int rollDropCopies(DrillHeadItem.HeadType type, BlockState state, RandomSource random) {
        if (!state.is(Tags.Blocks.ORES) || state.is(ModTags.SINGLE_DROP_BLOCKS)) return 1;
        return type.spec().stats().mechanical().fortune().roll(random);
    }

    public static void breakBlock(Level level, BlockPos pos, boolean silkTouch, int copies, Consumer<ItemStack> output) {
        ItemStack tool = silkTouch ? silkTouchTool(level) : ItemStack.EMPTY;
        Item block = level.getBlockState(pos).getBlock().asItem();
        BlockHelper.destroyBlockAs(level, pos, null, tool, 1.0F, stack -> {
            int times = stack.is(block) ? 1 : copies;
            for (int i = 0; i < times; i++) {
                output.accept(stack.copy());
            }
        });
    }

    public static ItemStack silkTouchTool(Level level) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        return tool;
    }
}
