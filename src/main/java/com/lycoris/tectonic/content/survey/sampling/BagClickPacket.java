package com.lycoris.tectonic.content.survey.sampling;

import com.lycoris.tectonic.CreateTectonic;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public record BagClickPacket(int containerId, int slot, int pocket) implements CustomPacketPayload {
    public static final Type<BagClickPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateTectonic.MOD_ID, "bag_click"));

    public static final StreamCodec<ByteBuf, BagClickPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BagClickPacket::containerId,
            ByteBufCodecs.VAR_INT, BagClickPacket::slot,
            ByteBufCodecs.VAR_INT, BagClickPacket::pocket,
            BagClickPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BagClickPacket packet, ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != packet.containerId() || !menu.stillValid(player)) return;
        if (packet.slot() < 0 || packet.slot() >= menu.slots.size()) return;
        Slot slot = menu.getSlot(packet.slot());
        ItemStack held = slot.getItem();
        if (!(held.getItem() instanceof FieldSampleBagItem) || held.getCount() != 1
                || !slot.allowModification(player)) return;

        ItemStack bag = held.copy();
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty()) {
            ItemStack out = FieldSampleBagItem.take(bag, packet.pocket());
            if (out.isEmpty()) return;
            menu.setCarried(out);
        } else if (!FieldSampleBagItem.insert(bag, carried)) {
            return;
        }
        slot.set(bag);
        menu.broadcastChanges();
    }
}
