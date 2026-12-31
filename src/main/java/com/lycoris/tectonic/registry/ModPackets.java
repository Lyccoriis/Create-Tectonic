package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.client.ClientAccess;
import com.lycoris.tectonic.client.ClientPacketHandlers;
import com.lycoris.tectonic.client.compass.CompassClient;
import com.lycoris.tectonic.content.compass.BindCompassPacket;
import com.lycoris.tectonic.content.compass.CompassScanPacket;
import com.lycoris.tectonic.content.compendium.BookSquareRequestPacket;
import com.lycoris.tectonic.content.compendium.BookSyncPacket;
import com.lycoris.tectonic.content.compendium.ClaimsRequestPacket;
import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.CompendiumPackets;
import com.lycoris.tectonic.content.ore.ClientOreTable;
import com.lycoris.tectonic.content.survey.sampling.BagClickPacket;
import com.lycoris.tectonic.content.ore.OreTableSyncPayload;
import com.lycoris.tectonic.content.pneumatics.DrillMiningPayload;
import com.lycoris.tectonic.content.pneumatics.DrillMiningTracker;
import com.lycoris.tectonic.content.pneumatics.DrillPerkParticlePayload;
import com.lycoris.tectonic.content.pneumatics.PneumaticPackets;
import com.lycoris.tectonic.foundation.PacketGuards;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModPackets {
    public static final String VERSION = "14";

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);

        registerPneumatics(registrar);
        registerCompendium(registrar);

        registrar.playToClient(OreTableSyncPayload.TYPE, OreTableSyncPayload.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ClientOreTable.receive(packet.entries());
                    ClientAccess.oreTableChanged();
                }));

        registrar.playToClient(CompassScanPacket.TYPE, CompassScanPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> CompassClient.receive(packet)));

        registrar.playToServer(BagClickPacket.TYPE, BagClickPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() ->
                        PacketGuards.player(ctx, PacketGuards.Limit.INPUT).ifPresent(player -> BagClickPacket.handle(packet, player))));

        registrar.playToServer(BindCompassPacket.TYPE, BindCompassPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() ->
                        PacketGuards.player(ctx, PacketGuards.Limit.EDIT).ifPresent(player -> BindCompassPacket.handle(packet, player))));
    }

    private static void registerPneumatics(PayloadRegistrar registrar) {
        registrar.playToClient(DrillPerkParticlePayload.TYPE, DrillPerkParticlePayload.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> ClientPacketHandlers.drillPerkParticle(packet)));

        registrar.playBidirectional(DrillMiningPayload.TYPE, DrillMiningPayload.STREAM_CODEC,
                new DirectionalPayloadHandler<>(
                        (packet, ctx) -> ctx.enqueueWork(() -> {
                            if (ctx.player().level().getEntity(packet.entityId()) instanceof Player miner)
                                DrillMiningTracker.setDrilling(miner.getUUID(), packet.drilling());
                        }),
                        (packet, ctx) -> ctx.enqueueWork(() ->
                                PacketGuards.player(ctx, PacketGuards.Limit.INPUT).ifPresent(player -> PneumaticPackets.miningRequest(player, packet)))
                ));
    }

    private static void registerCompendium(PayloadRegistrar registrar) {
        registrar.playToServer(CompendiumActionPacket.TYPE, CompendiumActionPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() ->
                        PacketGuards.player(ctx, PacketGuards.Limit.EDIT).ifPresent(player -> CompendiumPackets.action(player, packet))));

        registrar.playToServer(BookSquareRequestPacket.TYPE, BookSquareRequestPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() ->
                        PacketGuards.player(ctx, PacketGuards.Limit.REGION).ifPresent(player -> CompendiumPackets.squareRequest(player, packet))));

        registrar.playToServer(ClaimsRequestPacket.TYPE, ClaimsRequestPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() ->
                        PacketGuards.player(ctx, PacketGuards.Limit.REQUEST).ifPresent(player -> CompendiumPackets.claimsRequest(player, packet))));

        registrar.playToClient(BookSyncPacket.TYPE, BookSyncPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> ClientPacketHandlers.bookSync(packet)));
    }
}
