package com.lycoris.tectonic.mixin;

import com.lycoris.tectonic.content.compendium.CartographyUpgradeHandler;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CartographyTableMenu.class)
public class CartographyTableMenuMixin {
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void installCompendiumSlots(CallbackInfo ci) {
        CartographyUpgradeHandler.installSlots((CartographyTableMenu) (Object) this);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void onQuickMoveStack(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        CartographyTableMenu menu = (CartographyTableMenu) (Object) this;

        int totalSlots = menu.slots.size();
        if (slotIndex < 0 || slotIndex >= totalSlots) return;

        ItemStack clicked = menu.slots.get(slotIndex).getItem();
        if (clicked.isEmpty()) return;
        if (!(clicked.getItem() instanceof TectonicCompendiumItem)) return;

        ItemStack slot0 = menu.getSlot(0).getItem();
        if (!slot0.isEmpty()) return;

        ItemStack toMove = clicked.split(1);
        menu.getSlot(0).set(toMove);
        menu.slots.get(slotIndex).setChanged();
        menu.broadcastChanges();

        cir.setReturnValue(ItemStack.EMPTY);
    }
}