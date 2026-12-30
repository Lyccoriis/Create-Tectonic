package com.lycoris.tectonic.client.compass;

import com.lycoris.tectonic.content.compass.CompassScanPacket;
import com.lycoris.tectonic.content.compass.RedBrassCompassItem;
import com.lycoris.tectonic.registry.ModItems;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

public final class CompassScanTooltip implements TooltipModifier {
    private static final String PREFIX = "create_tectonic.tooltip.compass.";

    private CompassScanTooltip() {
    }

    public static void register() {
        add(ModItems.RED_BRASS_COMPASS.get());
    }

    private static void add(Item item) {
        TooltipModifier.REGISTRY.register(item,
                new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE).andThen(new CompassScanTooltip()));
    }

    @Override
    public void modify(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof RedBrassCompassItem)) return;
        List<Component> lines = new ArrayList<>();
        if (RedBrassCompassItem.isBound(stack) && CompassClient.isInCorrectDimension(stack)) {
            lines.add(line(ChatFormatting.GOLD, "bound", RedBrassCompassItem.getBoundChunkX(stack),
                    RedBrassCompassItem.getBoundChunkZ(stack)));
        } else {
            addScan(lines, stack);
        }
        event.getToolTip().addAll(1, lines);
    }

    private static void addScan(List<Component> lines, ItemStack stack) {
        CompassScanPacket scan = CompassClient.scanFor(stack);
        if (scan == null) return;
        if (scan.status() == CompassScanPacket.NO_TABLE) {
            lines.add(line(ChatFormatting.RED, "scan.no_table"));
        } else if (scan.status() == CompassScanPacket.NONE_IN_RANGE) {
            lines.add(line(ChatFormatting.RED, "scan.none"));
        } else {
            lines.add(line(ChatFormatting.GOLD, "scan.found"));
        }
    }

    private static Component line(ChatFormatting color, String key, Object... args) {
        return Component.translatable(PREFIX + key, args).withStyle(color);
    }
}
