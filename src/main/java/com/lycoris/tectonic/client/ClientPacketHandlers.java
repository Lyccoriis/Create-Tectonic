package com.lycoris.tectonic.client;

import com.lycoris.tectonic.client.compendium.HeldMap;
import com.lycoris.tectonic.client.compendium.SurveyColorCache;
import com.lycoris.tectonic.content.compendium.BookSyncPacket;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import com.lycoris.tectonic.content.compendium.HeldFeed;
import com.lycoris.tectonic.content.pneumatics.DrillPerkParticlePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void bookSync(BookSyncPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (packet.containerId() == HeldFeed.CONTAINER) {
            HeldMap.receive(packet.data());
        } else if (player.containerMenu instanceof CompendiumMenu menu && menu.containerId == packet.containerId()) {
            menu.view().apply(packet.data());
        } else {
            return;
        }
        if (packet.data().contains("colors")) {
            SurveyColorCache.receive(ResourceLocation.parse(packet.data().getString("dimension")),
                    packet.data().getList("colors", Tag.TAG_COMPOUND));
        }
    }

    public static void drillPerkParticle(DrillPerkParticlePayload packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        double x = packet.pos().getX() + 0.5;
        double y = packet.pos().getY() + 0.5;
        double z = packet.pos().getZ() + 0.5;

        ParticleOptions particle =
                packet.perkType() == DrillPerkParticlePayload.PerkType.AMETHYST
                        ? ParticleTypes.WITCH
                        : ParticleTypes.HAPPY_VILLAGER;

        for (int i = 0; i < 6; i++) {
            double ox = (mc.level.random.nextDouble() - 0.5) * 0.8;
            double oy = mc.level.random.nextDouble() * 0.5;
            double oz = (mc.level.random.nextDouble() - 0.5) * 0.8;
            mc.level.addParticle(particle, x + ox, y + oy, z + oz, 0, 0.05, 0);
        }
    }
}
