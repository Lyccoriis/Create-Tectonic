package com.lycoris.tectonic.content.survey;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.compendium.book.BookClaim;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.compendium.book.SquareKey;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.foundation.TectonicMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID)
public final class PopulateJob {
    private static final int SIDE = 96;
    private static final int CHUNKS_PER_TICK = 64;
    private static final int CLAIMS = 40;
    private static final int MAP_ZOOM = 2;
    private static final int AREA_GAP = 3;
    private static final Queue<PopulateJob> JOBS = new ArrayDeque<>();

    private final UUID playerId;
    private final ServerLevel level;
    private final ChunkPos center;
    private final ItemStack compendium;
    private final CompendiumBook book;
    private final Set<ChunkPos> veins = new LinkedHashSet<>();
    private int next;
    private int withOre;
    private int mothers;

    private PopulateJob(ServerPlayer player, ChunkPos center, ItemStack compendium, CompendiumBook book) {
        this.playerId = player.getUUID();
        this.level = player.serverLevel();
        this.center = center;
        this.compendium = compendium;
        this.book = book;
    }

    public static void start(ServerPlayer player, ChunkPos center, ItemStack compendium) {
        CompendiumBook book = CompendiumBook.get(player.server, TectonicCompendiumItem.bookId(compendium));
        if (book == null) return;
        for (BookUpgrade upgrade : BookUpgrade.values()) book.research(upgrade);
        openSquares(book, player.level().dimension().location(), center);
        JOBS.add(new PopulateJob(player, center, compendium, book));
        TectonicMessage.toPlayer(player, Component.translatable("command.create_tectonic.populate.start",
                SIDE, SIDE, center.x, center.z));
    }

    private static void openSquares(CompendiumBook book, ResourceLocation dimension, ChunkPos center) {
        SquareKey first = SquareKey.of(dimension, center.x - SIDE / 2, center.z - SIDE / 2);
        SquareKey last = SquareKey.of(dimension, center.x + SIDE / 2 - 1, center.z + SIDE / 2 - 1);
        List<SquareKey> squares = new ArrayList<>();
        for (int x = first.x(); x <= last.x(); x++) {
            for (int z = first.z(); z <= last.z(); z++) {
                squares.add(new SquareKey(dimension, x, z));
            }
        }
        book.addMap(new ItemStack(Items.FILLED_MAP), MAP_ZOOM, dimension, squares);
        book.addMap(new ItemStack(Items.FILLED_MAP), MAP_ZOOM, dimension,
                List.of(new SquareKey(dimension, last.x() + AREA_GAP, last.z())));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        PopulateJob job = JOBS.peek();
        if (job != null && job.step()) {
            JOBS.remove();
            job.finish();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        JOBS.clear();
    }

    private boolean step() {
        int end = Math.min(SIDE * SIDE, next + CHUNKS_PER_TICK);
        for (; next < end; next++) {
            ChunkPos target = new ChunkPos(center.x - SIDE / 2 + next % SIDE, center.z - SIDE / 2 + next / SIDE);
            if (ChunkSurvey.survey(level, target).hasOre()) {
                withOre++;
                if (veins.size() < CLAIMS) {
                    ChunkPos mother = OreDeposits.placement(level, target).motherPos();
                    veins.add(mother == null ? target : mother);
                }
            }
            if (OreDeposits.isClusterCenter(level, target)) mothers++;
            book.markKnown(level.dimension().location(), target, level.getGameTime());
        }
        return next >= SIDE * SIDE;
    }

    private void claimVeins() {
        List<ChunkPos> found = List.copyOf(veins);
        if (found.isEmpty()) return;
        for (int i = 0; i < CLAIMS; i++) {
            ChunkPos vein = found.get(i % found.size());
            Placement placement = OreDeposits.placement(level, vein);
            int x = vein.x + i / found.size() * SIDE;
            book.putClaim(new BookClaim(level.dimension().location(), x, vein.z, placement.oreType(),
                    Math.max(0, OreDeposits.reserve(level, placement)), placement.pool(), level.getGameTime(), false));
        }
    }

    private void finish() {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
        if (player == null) return;
        claimVeins();
        TectonicCompendiumItem.refreshSummary(compendium, book);
        if (!player.getInventory().add(compendium)) {
            player.drop(compendium, false);
        }
        TectonicMessage.toPlayer(player, Component.translatable("command.create_tectonic.populate.done",
                level.dimension().location().toString(), next, withOre, mothers, next - withOre));
    }
}
