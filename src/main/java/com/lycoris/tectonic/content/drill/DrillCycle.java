package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.compat.Mods;
import com.lycoris.tectonic.compat.sable.SubLevels;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.head.HeadStats;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreOutput;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.gen.Placement;
import com.lycoris.tectonic.content.ore.gen.YieldCalculator;
import com.lycoris.tectonic.foundation.DevMode;
import com.lycoris.tectonic.foundation.TectonicMessage;
import com.lycoris.tectonic.registry.ModTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;

import java.util.List;

public final class DrillCycle {
    private static final String JUNK_COBBLESTONE = "minecraft:cobblestone";
    private static final String JUNK_GRAVEL = "minecraft:gravel";
    private static final String JUNK_TUFF = "minecraft:tuff";
    private static final String JUNK_STONE = "minecraft:stone";

    private DrillCycle() {}

    public static DrillStatus check(ServerLevel level, ChunkPos chunk, ItemStack head,
                                    DrillOutput output, float speed) {
        return check(level, chunk, OreDeposits.placement(level, chunk), head, output, speed);
    }

    public static DrillStatus check(ServerLevel level, ChunkPos chunk, Placement placement, ItemStack head,
                                    DrillOutput output, float speed) {
        if (onSubLevel(level, chunk)) return DrillStatus.SUB_LEVEL;
        if (head.isEmpty()) return DrillStatus.NO_HEAD;
        if (!(head.getItem() instanceof DrillHeadItem drillHead)) return DrillStatus.NO_HEAD;
        if (DrillHeadItem.isWornOut(head)) return DrillStatus.BROKEN;
        return checkSite(level, placement, drillHead.getHeadType().spec().tier(), output, speed);
    }

    public static DrillStatus checkSite(ServerLevel level, Placement placement, HeadTier tier,
                                        DrillOutput output, float speed) {
        OreDefinition ore = placement.ore();
        if (ore == null) return DrillStatus.NOTHING_HERE;
        if (!tier.canMine(ore.requiredHead())) return DrillStatus.WRONG_TIER;
        if (!output.accepts(ore.output())) return DrillStatus.WRONG_OUTPUT;
        if (OreDeposits.reserve(level, placement) <= 0) return DrillStatus.DEPLETED;
        if (!output.hasRoomFor(ore.output(), 1)) return DrillStatus.FULL;
        if (speed == 0) return DrillStatus.IDLE;
        return DrillStatus.WORKING;
    }

    public static void run(ServerLevel level, ChunkPos chunk, ItemStack head, DrillOutput output) {
        if (onSubLevel(level, chunk) || !(head.getItem() instanceof DrillHeadItem drillHead)) return;
        Placement placement = OreDeposits.placement(level, chunk);
        OreDefinition ore = placement.ore();
        if (ore == null) return;

        HeadStats stats = drillHead.getHeadType().spec().stats();
        boolean creative = drillHead.getHeadType() == DrillHeadItem.HeadType.CREATIVE;
        YieldCalculator.YieldOutcome outcome = creative
                ? YieldCalculator.YieldOutcome.ORE
                : YieldCalculator.roll(placement, level.random);

        int cost = 0;
        if (!creative) {
            double volatileChance = stats.extraReserveChance();
            cost = volatileChance > 0 && level.random.nextFloat() < volatileChance ? 2 : 1;
        }

        boolean single = BuiltInRegistries.ITEM.get(ore.output().id()).builtInRegistryHolder().is(ModTags.SINGLE_DROP_ITEMS);
        int units = outcome == YieldCalculator.YieldOutcome.ORE && !single ? stats.fortune().roll(level.random) : 1;
        int produced = produce(level, placement, output, outcome, units, cost);

        if (DevMode.isEnabled()) {
            TectonicMessage.toOps(level.players().stream().filter(player -> player.hasPermissions(2)).toList(),
                    Component.translatable("message.create_tectonic.drill_debug", outcome.name(), produced, cost,
                            OreDeposits.reserve(level, placement), chunk.toString()));
        }
    }

    private static boolean onSubLevel(ServerLevel level, ChunkPos chunk) {
        return Mods.SABLE.isLoaded() && SubLevels.contains(level, chunk);
    }

    public static int produce(ServerLevel level, Placement placement, DrillOutput output,
                              YieldCalculator.YieldOutcome outcome, int units, int cost) {
        OreDefinition ore = placement.ore();
        return switch (outcome) {
            case ORE, RARE_FIND -> mine(level, placement, ore.output(), output, units, cost);
            case JUNK -> junk(output, level.random, ore.junkDrops());
            case EMPTY -> 0;
        };
    }

    public static int cycleTicks(float rpm, ItemStack head) {
        if (rpm <= 0) return Integer.MAX_VALUE;
        int base = Math.max(TConfigs.server().drills.drillMinInterval.get(),
                (int) (TConfigs.server().drills.drillSpeedFactor.get() / rpm));
        double efficiency = head.getItem() instanceof DrillHeadItem dh
                ? dh.getHeadType().spec().stats().cycleMultiplier() : 1.0;
        double cycle = base * efficiency * TConfigs.server().drills.basicIntervalMultiplier.get();
        return Math.max(1, (int) Math.round(cycle / TConfigs.server().drills.headSpeedMultiplier.get()));
    }

    private static int mine(ServerLevel level, Placement placement, OreOutput ore,
                            DrillOutput output, int units, int cost) {
        if (ore instanceof OreOutput.Item item) ore = item.pick(level.random);
        while (units > 1 && !output.insert(ore, units, true)) units--;
        if (!output.insert(ore, units, true)) return 0;
        if (cost > 0 && OreDeposits.reserve(level, placement) <= 0) return 0;
        for (int i = 0; i < cost; i++) {
            if (OreDeposits.reserve(level, placement) > 0) OreDeposits.deplete(level, placement);
        }
        output.insert(ore, units, false);
        return units;
    }

    private static int junk(DrillOutput output, RandomSource random, List<OreDefinition.JunkDrop> oreJunk) {
        String drop = rollJunkDrop(random, oreJunk);
        if (drop == null) return 0;
        ResourceLocation id = drop.startsWith("#") ? fromTag(drop.substring(1), random) : ResourceLocation.tryParse(drop);
        if (id == null) return 0;
        return output.insert(OreOutput.Item.of(id), 1, false) ? 1 : 0;
    }

    private static ResourceLocation fromTag(String tag, RandomSource random) {
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag)))
                .flatMap(items -> items.getRandomElement(random))
                .map(item -> BuiltInRegistries.ITEM.getKey(item.value()))
                .orElse(null);
    }

    private static String rollJunkDrop(RandomSource random, List<OreDefinition.JunkDrop> oreJunk) {
        if (oreJunk != null) {
            int total = oreJunk.stream().mapToInt(OreDefinition.JunkDrop::weight).sum();
            if (total <= 0) return null;
            int roll = random.nextInt(total);
            int cum = 0;
            for (OreDefinition.JunkDrop drop : oreJunk) {
                cum += drop.weight();
                if (roll < cum) return drop.item();
            }
        }
        int wCobble = TConfigs.server().oreGen.junkWeightCobblestone.get();
        int wGravel = TConfigs.server().oreGen.junkWeightGravel.get();
        int wTuff = TConfigs.server().oreGen.junkWeightTuff.get();
        int wStone = TConfigs.server().oreGen.junkWeightStone.get();
        int total = wCobble + wGravel + wTuff + wStone;
        if (total <= 0) return JUNK_COBBLESTONE;
        int roll = random.nextInt(total);
        if (roll < wCobble) return JUNK_COBBLESTONE;
        roll -= wCobble;
        if (roll < wGravel) return JUNK_GRAVEL;
        roll -= wGravel;
        if (roll < wTuff) return JUNK_TUFF;
        return JUNK_STONE;
    }
}
