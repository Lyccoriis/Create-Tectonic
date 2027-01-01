package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class BacktankHelper {
    public static final float NO_AIR_SPEED_MULTIPLIER = 0.3F;

    public static int bufferMax() {
        return TConfigs.server().pneumaticDrill.airBuffer.get();
    }

    public static int getBufferAir(ItemStack drill) {
        return Math.min(bufferMax(), drill.getOrDefault(ModDataComponents.DRILL_AIR.get(), bufferMax()));
    }

    public static void setBufferAir(ItemStack drill, int amount) {
        int clamped = Math.max(0, Math.min(bufferMax(), amount));
        drill.set(ModDataComponents.DRILL_AIR.get(), clamped);
    }

    public static boolean bufferHasAir(ItemStack drill) {
        return getBufferAir(drill) > 0;
    }

    public static boolean hasAir(Player player, ItemStack drill) {
        return player.isCreative() || !BacktankUtil.getAllWithAir(player).isEmpty() || bufferHasAir(drill);
    }

    public static boolean tryConsumeAir(Player player, ItemStack drill) {
        if (player.isCreative()) return true;

        List<ItemStack> backtanks = BacktankUtil.getAllWithAir(player);
        if (!backtanks.isEmpty()) {
            BacktankUtil.consumeAir(player, backtanks.getFirst(), TConfigs.server().pneumaticDrill.airPerBlock.get());
            return true;
        }

        int current = getBufferAir(drill);
        if (current > 0) {
            setBufferAir(drill, current - TConfigs.server().pneumaticDrill.airPerBlock.get());
            return true;
        }

        return false;
    }

    public static float getSpeedMultiplier(Player player, ItemStack drill) {
        if (player.isCreative()) return 1.0F;
        return hasAir(player, drill) ? 1.0F : NO_AIR_SPEED_MULTIPLIER;
    }
}