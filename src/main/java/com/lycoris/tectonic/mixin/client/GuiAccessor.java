package com.lycoris.tectonic.mixin.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Gui.class)
public interface GuiAccessor {
    @Accessor
    int getToolHighlightTimer();

    @Accessor
    ItemStack getLastToolHighlight();
}
