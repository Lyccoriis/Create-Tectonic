package com.lycoris.tectonic.content.compass;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.lycoris.tectonic.foundation.PacketGuards;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import com.lycoris.tectonic.content.compendium.CompendiumPackets;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record BindCompassPacket(int chunkX, int chunkZ, String dimension) implements CustomPacketPayload {
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("create_tectonic", "bind_compass");
    public static final Type<BindCompassPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<ByteBuf, BindCompassPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,         BindCompassPacket::chunkX,
            ByteBufCodecs.INT,         BindCompassPacket::chunkZ,
            ByteBufCodecs.stringUtf8(256), BindCompassPacket::dimension,
            BindCompassPacket::new
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(BindCompassPacket packet, ServerPlayer player) {
        ResourceLocation dimension = ResourceLocation.tryParse(packet.dimension());
        if (dimension == null || !PacketGuards.chunkInRange(packet.chunkX(), packet.chunkZ())) return;
        CompendiumMenu menu = CompendiumPackets.openBook(player);
        if (menu == null || player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension)) == null) return;
        if (!(menu.book().isKnown(dimension, packet.chunkX(), packet.chunkZ())
                || menu.book().sampleAt(packet.dimension(), packet.chunkX(), packet.chunkZ()) != null
                || menu.book().claim(new BookKey(dimension, packet.chunkX(), packet.chunkZ())) != null)) return;
        Component name = menu.book().veinName(packet.dimension(), packet.chunkX(), packet.chunkZ());
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof RedBrassCompassItem) {
                RedBrassCompassItem.bindTo(stack, packet.chunkX(), packet.chunkZ(), packet.dimension(), name);
                player.getInventory().setItem(i, stack);
                player.displayClientMessage(
                        Component.translatable("message.create_tectonic.compass_bound", packet.chunkX(), packet.chunkZ())
                                .withStyle(ChatFormatting.GOLD), true);
                return;
            }
        }
        player.displayClientMessage(
                Component.translatable("message.create_tectonic.compass_not_carried")
                        .withStyle(ChatFormatting.RED), true);
    }
}
