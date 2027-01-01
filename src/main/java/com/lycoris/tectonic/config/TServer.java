package com.lycoris.tectonic.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class TServer {
    public final Drills drills;
    public final PortableDrill portableDrill;
    public final Auger auger;
    public final OreGen oreGen;
    public final Compass compass;
    public final Compendium compendium;
    public final PneumaticDrill pneumaticDrill;
    public final ModConfigSpec.BooleanValue debug;

    TServer(ModConfigSpec.Builder builder) {
        drills = new Drills(builder);
        portableDrill = new PortableDrill(builder);
        auger = new Auger(builder);
        oreGen = new OreGen(builder);
        compass = new Compass(builder);
        compendium = new Compendium(builder);
        pneumaticDrill = new PneumaticDrill(builder);
        debug = builder
                .comment("Print drill debug messages to chat and the log.")
                .define("debug", false);
    }

    public static class PneumaticDrill {
        public final ModConfigSpec.IntValue airBuffer;
        public final ModConfigSpec.IntValue airPerBlock;
        public final ModConfigSpec.IntValue veinMinerFirst;
        public final ModConfigSpec.IntValue veinMinerSecond;
        public final ModConfigSpec.IntValue veinMinerThird;

        PneumaticDrill(ModConfigSpec.Builder builder) {
            builder.push("pneumatic_drill");
            airBuffer = builder.comment("Air the pneumatic drill holds on its own, in mB.")
                    .defineInRange("air_buffer", 250, 1, 100000);
            airPerBlock = builder.comment("Air used for each block mined, in mB of buffer or units of backtank air.")
                    .defineInRange("air_per_block", 1, 0, 1000);
            veinMinerFirst = builder.comment("Most blocks Vein Miner I breaks at once.")
                    .defineInRange("vein_miner_blocks_1", 16, 1, 1024);
            veinMinerSecond = builder.comment("Most blocks Vein Miner II breaks at once.")
                    .defineInRange("vein_miner_blocks_2", 32, 1, 1024);
            veinMinerThird = builder.comment("Most blocks Vein Miner III and above breaks at once.")
                    .defineInRange("vein_miner_blocks_3", 64, 1, 1024);
            builder.pop();
        }
    }

    public static class Compendium {
        public final ModConfigSpec.IntValue maxSamples;
        public final ModConfigSpec.IntValue maxSquares;
        public final ModConfigSpec.IntValue maxDrills;
        public final ModConfigSpec.IntValue maxKnownSquares;

        Compendium(ModConfigSpec.Builder builder) {
            builder.push("compendium");
            maxSamples = builder
                    .comment("Rock samples one compendium book can hold.")
                    .defineInRange("max_samples", 512, 1, 2048);
            maxSquares = builder
                    .comment("Open squares of 32 by 32 chunks one compendium book can hold from taped maps.")
                    .defineInRange("max_squares", 256, 1, 1024);
            maxDrills = builder
                    .comment("Drills one compendium book can list.")
                    .defineInRange("max_drills", 256, 1, 1024);
            maxKnownSquares = builder
                    .comment("Squares of 32 by 32 chunks one compendium book keeps survey data for.")
                    .defineInRange("max_known_squares", 1024, 16, 4096);
            builder.pop();
        }
    }

    public static class Drills {
        public final ModConfigSpec.IntValue basicSuPerRpm;
        public final ModConfigSpec.IntValue frackingSuPerRpm;
        public final ModConfigSpec.IntValue fullRateDrillsPerVein;
        public final ModConfigSpec.IntValue drillSpeedFactor;
        public final ModConfigSpec.IntValue drillMinInterval;
        public final ModConfigSpec.IntValue basicIntervalMultiplier;
        public final ModConfigSpec.DoubleValue headSpeedMultiplier;
        public final ModConfigSpec.DoubleValue headDurabilityMultiplier;
        public final ModConfigSpec.IntValue basicItemBuffer;
        public final ModConfigSpec.IntValue fluidTankCapacity;

        Drills(ModConfigSpec.Builder builder) {
            builder.push("drill");
            basicSuPerRpm = builder
                    .comment("Stress units applied per RPM for the ore drill.")
                    .defineInRange("basic_su_per_rpm", 256, 1, Integer.MAX_VALUE);
            frackingSuPerRpm = builder
                    .comment("Stress units applied per RPM for the fracking drill.")
                    .defineInRange("fracking_su_per_rpm", 128, 1, Integer.MAX_VALUE);
            fullRateDrillsPerVein = builder
                    .comment("Working drills one vein carries at full rate.",
                            "Past this every drill on the vein slows by drills / this number.")
                    .defineInRange("full_rate_drills_per_vein", 4, 1, 1024);
            drillSpeedFactor = builder
                    .comment("interval (ticks) = max(drill_min_interval, floor(drill_speed_factor / rpm))")
                    .defineInRange("drill_speed_factor", 6000, 1, Integer.MAX_VALUE);
            drillMinInterval = builder
                    .comment("Minimum ticks between drill cycles regardless of RPM")
                    .defineInRange("drill_min_interval", 25, 1, Integer.MAX_VALUE);
            basicIntervalMultiplier = builder
                    .comment("Interval multiplier for the drills (2 = half speed)")
                    .defineInRange("basic_interval_multiplier", 2, 1, 10);
            headSpeedMultiplier = builder
                    .comment("Multiplies the mining speed of every drill head.")
                    .defineInRange("head_speed_multiplier", 1.0, 0.1, 10.0);
            headDurabilityMultiplier = builder
                    .comment("Multiplies the durability of every drill head.")
                    .defineInRange("head_durability_multiplier", 1.0, 0.1, 10.0);
            builder.pop();

            builder.push("buffers");
            basicItemBuffer = builder
                    .comment("Number of output slots on the ore drill.")
                    .defineInRange("basic_item_buffer", 18, 9, 27);
            fluidTankCapacity = builder
                    .comment("Tank size of the fracking drill in mB.")
                    .defineInRange("fluid_tank_capacity", 4000, 1000, 64000);
            builder.pop();
        }
    }

    public static class PortableDrill {
        public final ModConfigSpec.IntValue maxRpm;
        public final ModConfigSpec.IntValue lavaPerTick;
        public final ModConfigSpec.IntValue lavaCapacity;

        PortableDrill(ModConfigSpec.Builder builder) {
            builder.push("portable_drill");
            maxRpm = builder
                    .comment("RPM the portable drill runs at with no redstone signal.")
                    .defineInRange("max_rpm", 256, 1, 256);
            lavaPerTick = builder
                    .comment("Lava burned per tick at full speed, in mB. A redstone signal slows the drill and cuts this in proportion.")
                    .defineInRange("lava_per_tick", 2, 1, 1000);
            lavaCapacity = builder
                    .comment("Lava the portable drill holds, in mB.")
                    .defineInRange("lava_capacity", 12000, 1000, 1000000);
            builder.pop();
        }
    }

    public static class Auger {
        public final ModConfigSpec.IntValue augerSuPerRpm;
        public final ModConfigSpec.IntValue augerSpeedFactor;
        public final ModConfigSpec.IntValue augerMinInterval;
        public final ModConfigSpec.IntValue radiusIron;
        public final ModConfigSpec.IntValue radiusBrass;
        public final ModConfigSpec.IntValue radiusDiamond;
        public final ModConfigSpec.IntValue radiusNetherite;
        public final ModConfigSpec.IntValue radiusCreative;
        public final ModConfigSpec.IntValue radiusObsidianExtra;

        Auger(ModConfigSpec.Builder builder) {
            builder.push("auger");
            augerSuPerRpm = builder
                    .comment("Stress units applied per RPM for the survey auger.")
                    .defineInRange("auger_su_per_rpm", 94, 1, Integer.MAX_VALUE);
            augerSpeedFactor = builder
                    .comment("interval (ticks) = max(auger_min_interval, floor(auger_speed_factor / rpm))")
                    .defineInRange("auger_speed_factor", 6000, 1, Integer.MAX_VALUE);
            augerMinInterval = builder
                    .comment("Minimum ticks between auger survey cycles regardless of RPM")
                    .defineInRange("auger_min_interval", 100, 1, Integer.MAX_VALUE);
            radiusIron = builder.comment("Survey radius in chunks with an iron head.")
                    .defineInRange("radius_iron", 2, 1, 16);
            radiusBrass = builder.comment("Survey radius in chunks with a brass head.")
                    .defineInRange("radius_brass", 3, 1, 16);
            radiusDiamond = builder.comment("Survey radius in chunks with a diamond head.")
                    .defineInRange("radius_diamond", 5, 1, 16);
            radiusNetherite = builder.comment("Survey radius in chunks with a netherite head.")
                    .defineInRange("radius_netherite", 7, 1, 16);
            radiusCreative = builder.comment("Survey radius in chunks with a creative head.")
                    .defineInRange("radius_creative", 10, 1, 16);
            radiusObsidianExtra = builder.comment("Extra survey radius in chunks of obsidian heads.")
                    .defineInRange("radius_obsidian_extra", 2, 0, 8);
            builder.pop();
        }

        public int getAugerInterval(float rpm) {
            if (rpm <= 0) return augerMinInterval.get();
            return Math.max(augerMinInterval.get(), (int) (augerSpeedFactor.get() / rpm));
        }
    }

    public static class Compass {
        public final ModConfigSpec.IntValue redBrassRange;
        public final ModConfigSpec.ConfigValue<List<? extends String>> redBrassDimensions;

        Compass(ModConfigSpec.Builder builder) {
            builder.push("compass");
            redBrassRange = builder
                    .comment("How far the red brass compass looks for a vein, in chunks.")
                    .defineInRange("red_brass_range", 48, 1, 256);
            redBrassDimensions = builder
                    .comment("Dimension ids the red brass compass works in.")
                    .defineListAllowEmpty("red_brass_dimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld",
                            value -> value instanceof String);
            builder.pop();
        }
    }

    public static class OreGen {
        public final ModConfigSpec.IntValue chunkMinOre;
        public final ModConfigSpec.BooleanValue infiniteVeins;
        public final ModConfigSpec.IntValue biomeSampleY;
        public final ModConfigSpec.ConfigValue<List<? extends String>> dimensionDensity;
        public final ModConfigSpec.DoubleValue gradePoorFrom;
        public final ModConfigSpec.DoubleValue gradeFairFrom;
        public final ModConfigSpec.DoubleValue gradeGoodFrom;
        public final ModConfigSpec.DoubleValue backgroundOreChance;
        public final ModConfigSpec.IntValue regrowthPercent;
        public final ModConfigSpec.IntValue regrowthDays;
        public final ModConfigSpec.DoubleValue motherThreshold;
        public final ModConfigSpec.DoubleValue boundaryNoiseAmplitude;
        public final ModConfigSpec.DoubleValue boundaryNoiseScale;
        public final ModConfigSpec.LongValue layoutSalt;
        public final ModConfigSpec.DoubleValue biomeRarityIntensity;
        public final ModConfigSpec.DoubleValue biomeSizeIntensity;
        public final ModConfigSpec.DoubleValue biomeReserveIntensity;
        public final ModConfigSpec.DoubleValue biomeDominanceIntensity;
        public final ModConfigSpec.DoubleValue yieldFalloffExponent;
        public final ModConfigSpec.DoubleValue yieldMinimum;
        public final ModConfigSpec.DoubleValue missEmptyChance;
        public final ModConfigSpec.DoubleValue missJunkChance;
        public final ModConfigSpec.IntValue junkWeightCobblestone;
        public final ModConfigSpec.IntValue junkWeightGravel;
        public final ModConfigSpec.IntValue junkWeightTuff;
        public final ModConfigSpec.IntValue junkWeightStone;
        public final ModConfigSpec.IntValue tierLowThreshold;
        public final ModConfigSpec.IntValue tierQuarterThreshold;
        public final ModConfigSpec.IntValue tierHalfThreshold;

        OreGen(ModConfigSpec.Builder builder) {
            builder.push("reserve");
            chunkMinOre = builder
                    .comment("Reserve of chunks outside all clusters. Cluster veins never go below it either.")
                    .defineInRange("chunk_min_ore", 100, 1, 100_000);
            infiniteVeins = builder
                    .comment("No vein ever runs out. One ore file can do the same with \"infinite\": true.")
                    .define("infinite_veins", false);
            biomeSampleY = builder
                    .comment("Height at which a chunk's biome is read for vein biome rules. Lower it below 0 to match cave biomes.",
                            "Changing it can move veins in an existing world.")
                    .defineInRange("biome_sample_y", 64, -2048, 2047);
            dimensionDensity = builder
                    .comment("Vein cluster frequency per dimension, as \"id=multiplier\". 2.0 doubles it, 0.5 halves it.",
                            "Changing it moves veins in an existing world.")
                    .defineListAllowEmpty("dimension_density", List.of(), () -> "minecraft:overworld=1.0",
                            value -> value instanceof String);
            backgroundOreChance = builder
                    .comment("Chance from 0 to 1 that a chunk outside all clusters holds any ore.",
                            "0 leaves every such chunk barren, 1 gives each of them ore.")
                    .defineInRange("background_ore_chance", 1.0, 0.0, 1.0);
            regrowthPercent = builder
                    .comment("A drained vein grows back up to this percent of its full reserve. 0 turns regrowth off.")
                    .defineInRange("regrowth_percent", 10, 0, 100);
            regrowthDays = builder
                    .comment("In game days an empty vein takes to grow back to regrowth_percent.")
                    .defineInRange("regrowth_days", 7, 1, 1000);
            builder.pop();

            builder.push("cluster_generation");
            motherThreshold = builder
                    .comment("Average number of cluster mothers per chunk.",
                            "The world is cut into 4 by 4 chunk cells with one mother at most, so the top value 0.0625 fills every cell.",
                            "Changing it on a live world adds or removes mothers, the rest keep their place.")
                    .defineInRange("mother_threshold", 0.01, 0.001, 0.0625);
            boundaryNoiseAmplitude = builder
                    .comment("How far a cluster edge moves in or out, in chunks, from simplex noise.",
                            "0 gives round clusters. 3 gives heavily organic shapes.")
                    .defineInRange("boundary_noise_amplitude", 2.5, 0.0, 32.0);
            boundaryNoiseScale = builder
                    .comment("Noise frequency for boundary distortion.",
                            "Lower = smoother large blobs. Higher = jagged edges.",
                            "Recommended range: 0.05 to 0.3.")
                    .defineInRange("boundary_noise_scale", 0.12, 0.01, 2.0);
            layoutSalt = builder
                    .comment("Mixed into the ore layout. 0 follows the world seed only.",
                            "Set a private number before a public world opens and never change it afterwards.")
                    .defineInRange("layout_salt", 0L, Long.MIN_VALUE, Long.MAX_VALUE);
            builder.pop();

            builder.push("biome_rules");
            biomeRarityIntensity = builder
                    .comment("How strongly the rarity of biome bonuses in the ore files applies.",
                            "0 turns the effect off, 1 uses the ore file values as written, above 1 exaggerates them.")
                    .defineInRange("biome_rarity_intensity", 1.0, 0.0, 3.0);
            biomeSizeIntensity = builder
                    .comment("How strongly the cluster size of biome bonuses in the ore files applies.",
                            "0 turns the effect off, 1 uses the ore file values as written, above 1 exaggerates them.")
                    .defineInRange("biome_size_intensity", 1.0, 0.0, 3.0);
            biomeReserveIntensity = builder
                    .comment("How strongly the reserve of biome bonuses in the ore files applies.",
                            "0 turns the effect off, 1 uses the ore file values as written, above 1 exaggerates them.")
                    .defineInRange("biome_reserve_intensity", 1.0, 0.0, 3.0);
            biomeDominanceIntensity = builder
                    .comment("How strongly the dominance of biome bonuses in the ore files applies.",
                            "Dominance decides which cluster wins where clusters overlap.",
                            "0 turns the effect off, 1 uses the ore file values as written, above 1 exaggerates them.")
                    .defineInRange("biome_dominance_intensity", 1.0, 0.0, 3.0);
            builder.pop();

            builder.push("yield");
            yieldFalloffExponent = builder
                    .comment("Exponent for yield chance falloff with distance from mother.",
                            "1.0 = linear. 2.0 = quadratic (steeper edge dropoff).")
                    .defineInRange("yield_falloff_exponent", 1.5, 0.1, 10.0);
            yieldMinimum = builder
                    .comment("Minimum yield chance floor for any satellite chunk.",
                            "0.0 = no floor. 0.05 = at least 5% even at cluster edge.")
                    .defineInRange("yield_minimum", 0.03, 0.0, 1.0);
            builder.pop();

            builder.push("miss_outcomes");
            missEmptyChance = builder
                    .comment("Probability of nothing on a failed yield roll.")
                    .defineInRange("miss_empty_chance", 0.70, 0.0, 1.0);
            missJunkChance = builder
                    .comment("Probability of junk output on a failed yield roll.",
                            "Remaining probability (1 - empty - junk) = rare find chance.")
                    .defineInRange("miss_junk_chance", 0.25, 0.0, 1.0);
            builder.pop();

            builder.push("junk_drops");
            junkWeightCobblestone = builder.defineInRange("junk_weight_cobblestone", 40, 0, 1000);
            junkWeightGravel = builder.defineInRange("junk_weight_gravel",      30, 0, 1000);
            junkWeightTuff = builder.defineInRange("junk_weight_tuff",        20, 0, 1000);
            junkWeightStone = builder.defineInRange("junk_weight_stone",       10, 0, 1000);
            builder.pop();

            builder.push("grades");
            gradePoorFrom = builder.comment("Yield chance from which a chunk reads as poor instead of trace.")
                    .defineInRange("grade_poor_from", 0.2, 0.0, 1.0);
            gradeFairFrom = builder.comment("Yield chance from which a chunk reads as fair.")
                    .defineInRange("grade_fair_from", 0.4, 0.0, 1.0);
            gradeGoodFrom = builder.comment("Yield chance from which a chunk reads as good.")
                    .defineInRange("grade_good_from", 0.65, 0.0, 1.0);
            builder.pop();

            builder.push("tier_thresholds");
            tierLowThreshold = builder.comment("Reserve at or below this is low tier.").defineInRange("tier_low_threshold",     1000,  0, 10000000);
            tierQuarterThreshold = builder.comment("Reserve at or below this is quarter tier.").defineInRange("tier_quarter_threshold", 10000, 0, 10000000);
            tierHalfThreshold = builder.comment("Reserve at or below this is half tier.").defineInRange("tier_half_threshold",    45000, 0, 10000000);
            builder.pop();
        }
    }
}
