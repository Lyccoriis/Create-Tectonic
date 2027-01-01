package com.lycoris.tectonic.content.head;

import com.lycoris.tectonic.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DrillHeadItem extends Item {
    public enum HeadType {
        IRON(HeadTier.IRON, HeadBranch.MAIN),
        BRASS(HeadTier.BRASS, HeadBranch.MAIN),
        DIAMOND(HeadTier.DIAMOND, HeadBranch.MAIN),
        NETHERITE(HeadTier.NETHERITE, HeadBranch.MAIN),
        IRON_AMETHYST(HeadTier.IRON, HeadBranch.AMETHYST),
        BRASS_AMETHYST(HeadTier.BRASS, HeadBranch.AMETHYST),
        DIAMOND_AMETHYST(HeadTier.DIAMOND, HeadBranch.AMETHYST),
        NETHERITE_AMETHYST(HeadTier.NETHERITE, HeadBranch.AMETHYST),
        IRON_OBSIDIAN(HeadTier.IRON, HeadBranch.OBSIDIAN),
        BRASS_OBSIDIAN(HeadTier.BRASS, HeadBranch.OBSIDIAN),
        DIAMOND_OBSIDIAN(HeadTier.DIAMOND, HeadBranch.OBSIDIAN),
        NETHERITE_OBSIDIAN(HeadTier.NETHERITE, HeadBranch.OBSIDIAN),
        IRON_QUARTZ(HeadTier.IRON, HeadBranch.QUARTZ),
        BRASS_QUARTZ(HeadTier.BRASS, HeadBranch.QUARTZ),
        DIAMOND_QUARTZ(HeadTier.DIAMOND, HeadBranch.QUARTZ),
        NETHERITE_QUARTZ(HeadTier.NETHERITE, HeadBranch.QUARTZ),
        CREATIVE(HeadTier.CREATIVE, HeadBranch.MAIN);

        private final HeadSpec spec;

        HeadType(HeadTier tier, HeadBranch branch) {
            this.spec = new HeadSpec(tier, branch);
        }

        public HeadSpec spec() {
            return spec;
        }

        public static HeadType byName(String name) {
            for (HeadType type : values()) {
                if (type.name().equals(name)) return type;
            }
            return IRON;
        }
    }

    private final HeadType headType;

    public DrillHeadItem(Properties properties, HeadType headType) {
        super(properties);
        this.headType = headType;
    }

    public HeadType getHeadType() {
        return headType;
    }

    public static boolean isWornOut(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage();
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        HeadStats stats = headType.spec().stats();
        return stats.wears() ? stats.maxDurability() : 0;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack candidate) {
        return switch (headType.spec().tier()) {
            case IRON -> candidate.is(ModTags.REPAIRS_IRON_HEADS);
            case BRASS -> candidate.is(ModTags.REPAIRS_BRASS_HEADS);
            case DIAMOND -> candidate.is(ModTags.REPAIRS_DIAMOND_HEADS);
            case NETHERITE -> candidate.is(ModTags.REPAIRS_NETHERITE_HEADS);
            case CREATIVE -> false;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (headType == HeadType.CREATIVE) {
            tooltip.add(Component.translatable("create_tectonic.tooltip.head.creative").withStyle(ChatFormatting.AQUA));
            return;
        }

        addDurabilityLine(stack, tooltip);
    }

    private void addDurabilityLine(ItemStack stack, List<Component> tooltip) {
        int max = stack.getMaxDamage();
        int current = max - stack.getDamageValue();
        double percent = (double) current / max;

        ChatFormatting color = ChatFormatting.RED;
        if (percent > 0.75) color = ChatFormatting.GREEN;
        else if (percent > 0.50) color = ChatFormatting.YELLOW;
        else if (percent > 0.25) color = ChatFormatting.GOLD;

        tooltip.add(Component.translatable("create_tectonic.tooltip.durability").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(current)).withStyle(color))
                .append(Component.literal(" / " + max).withStyle(ChatFormatting.WHITE)));
        if (isWornOut(stack)) {
            tooltip.add(Component.translatable("create_tectonic.tooltip.head.worn_out").withStyle(ChatFormatting.RED));
        }
    }
}