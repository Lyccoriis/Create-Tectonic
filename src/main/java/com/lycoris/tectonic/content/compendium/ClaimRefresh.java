package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.content.compendium.book.BookClaim;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.compendium.book.DrillState;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.drill.ActiveDrills;
import com.lycoris.tectonic.content.drill.DrillCoreBlockEntity;
import com.lycoris.tectonic.content.drill.DrillCycle;
import com.lycoris.tectonic.content.drill.DrillStatus;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import com.lycoris.tectonic.foundation.PacketGuards;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ClaimRefresh {
    private static final int TICKS_PER_HOUR = 72000;

    private ClaimRefresh() {}

    static BookDrill blank(GlobalPos pos) {
        return new BookDrill(pos, DrillState.UNLOADED, DrillStatus.IDLE, "",
                pos.pos().getX() >> 4, pos.pos().getZ() >> 4, 0, 0, 0);
    }

    static void refresh(MinecraftServer server, CompendiumBook book) {
        long now = server.overworld().getGameTime();
        Set<BookKey> bound = new HashSet<>();
        Set<BookKey> seen = new HashSet<>();
        Set<BookKey> keys = new LinkedHashSet<>();
        for (BookDrill old : List.copyOf(book.drills())) {
            BookDrill drill = read(server, old);
            book.putDrill(drill);
            if (drill.ore().isEmpty()) continue;
            bound.add(drill.claim());
            if (drill.state() == DrillState.LOADED) seen.add(drill.claim());
        }
        keys.addAll(bound);
        book.claims().forEach(claim -> keys.add(claim.key()));
        for (BookKey key : keys) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, key.dimension()));
            if (level == null) continue;
            Placement placement = OreDeposits.placement(level, new ChunkPos(key.x(), key.z()));
            BookClaim old = book.claim(key);
            if (!placement.hasOre()) continue;
            book.putClaim(new BookClaim(key.dimension(), key.x(), key.z(), placement.oreType(),
                    Math.max(0, OreDeposits.reserve(level, placement)), placement.pool(),
                    old == null || seen.contains(key) ? now : old.lastSeen(),
                    old != null && old.closed() && !bound.contains(key)));
        }
    }

    static BookDrill read(MinecraftServer server, BookDrill old) {
        ServerLevel level = server.getLevel(old.pos().dimension());
        if (level == null || !PacketGuards.loaded(level, old.pos().pos())) return old.withState(DrillState.UNLOADED);
        if (!(level.getBlockEntity(old.pos().pos()) instanceof DrillCoreBlockEntity core))
            return old.withState(DrillState.GONE);

        ChunkPos chunk = new ChunkPos(core.miningPos());
        Placement placement = OreDeposits.placement(level, chunk);
        ItemStack head = core.getHeadInventory().getStackInSlot(0);
        float speed = Math.abs(core.getSpeed());
        DrillStatus status = DrillCycle.check(level, chunk, placement, head, core.getOutput(), speed);
        ChunkPos mother = placement.motherPos();
        if (mother == null) mother = chunk;
        float perHour = status == DrillStatus.WORKING ? perHour(level, core, placement, head, speed) : 0;
        return new BookDrill(old.pos(), DrillState.LOADED, status, placement.hasOre() ? placement.oreType() : "",
                mother.x, mother.z, perHour, core.calculateStressApplied() * speed, server.overworld().getGameTime());
    }

    private static float perHour(ServerLevel level, DrillCoreBlockEntity core, Placement placement,
                                 ItemStack head, float speed) {
        if (!(head.getItem() instanceof DrillHeadItem item)) return 0;
        double cycle = DrillCycle.cycleTicks(speed, head) * ActiveDrills.of(level).slowdown(core.getBlockPos());
        if (item.getHeadType() == DrillHeadItem.HeadType.CREATIVE) return 0;
        double chance = YieldCalculator.chance(placement);
        double missed = TConfigs.server().oreGen.missEmptyChance.get()
                + TConfigs.server().oreGen.missJunkChance.get();
        double taking = chance + (1 - chance) * Math.max(0, 1 - missed);
        double cost = 1 + item.getHeadType().spec().stats().extraReserveChance();
        return (float) (TICKS_PER_HOUR / cycle * taking * cost
                * Math.max(1, placement.ore().depletionRate()));
    }
}
