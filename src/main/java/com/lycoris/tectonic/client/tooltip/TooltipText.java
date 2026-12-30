package com.lycoris.tectonic.client.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class TooltipText {
    private static final String PREFIX = "create_tectonic.tooltip.";

    private TooltipText() {}

    static MutableComponent text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    static MutableComponent colored(ChatFormatting color, String key, Object... args) {
        return text(key, args).withStyle(color);
    }

    static MutableComponent indented(ChatFormatting color, String key, Object... args) {
        return Component.literal("  ").append(text(key, args)).withStyle(color);
    }

    static MutableComponent stat(ChatFormatting labelColor, ChatFormatting valueColor, String label, String value) {
        MutableComponent line = colored(labelColor, "stat." + label);
        if (!value.isEmpty()) line.append(Component.literal(value).withStyle(valueColor));
        return line;
    }
}
