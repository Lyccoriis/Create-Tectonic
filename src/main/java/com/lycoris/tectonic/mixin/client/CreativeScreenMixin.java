package com.lycoris.tectonic.mixin.client;

import com.lycoris.tectonic.client.creativetab.TectonicTabScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin {
    @Inject(method = "selectTab", at = @At("TAIL"))
    private void create_tectonic$layOutOnSelect(CreativeModeTab tab, CallbackInfo ci) {
        TectonicTabScreen.apply((CreativeModeInventoryScreen) (Object) this);
    }

    @Inject(method = "refreshCurrentTabContents", at = @At("TAIL"))
    private void create_tectonic$layOutOnRefresh(Collection<ItemStack> items, CallbackInfo ci) {
        TectonicTabScreen.apply((CreativeModeInventoryScreen) (Object) this);
    }
}
