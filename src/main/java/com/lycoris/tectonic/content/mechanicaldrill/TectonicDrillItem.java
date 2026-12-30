package com.lycoris.tectonic.content.mechanicaldrill;

import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class TectonicDrillItem extends BlockItem {
    public TectonicDrillItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        DrillHeadItem.HeadType type = stack.get(ModDataComponents.HEAD_TYPE.get());
        if (type != null) {
            return "item.create_tectonic." + type.name().toLowerCase() + "_mechanical_drill";
        }
        return super.getDescriptionId(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DrillHeadItem.HeadType headType = stack.get(ModDataComponents.HEAD_TYPE.get());
        if (headType == null) return;

        tooltip.add(Component.translatable("create_tectonic.tooltip.mech.focus." + headType.spec().branch().name().toLowerCase())
                .withStyle(ChatFormatting.GOLD));
    }
}