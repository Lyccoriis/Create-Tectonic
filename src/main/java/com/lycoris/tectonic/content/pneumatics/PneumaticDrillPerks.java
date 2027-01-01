package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadSpec;
import com.lycoris.tectonic.content.head.HeadStats.PneumaticStats;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class PneumaticDrillPerks {
    public static boolean applyPerks(
            ServerPlayer player,
            ItemStack drill,
            BlockPos pos,
            BlockState state,
            ServerLevel level
    ) {
        return applyPerks(player, drill, pos, state, level, false);
    }

    public static boolean applyPerks(
            ServerPlayer player,
            ItemStack drill,
            BlockPos pos,
            BlockState state,
            ServerLevel level,
            boolean suppressAoe
    ) {
        String headTypeName = drill.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());
        if (headTypeName == null) return true;
        if (!BacktankHelper.hasAir(player, drill)) return true;
        if (player.isShiftKeyDown()) return true;

        HeadBranch branch = specOf(headTypeName).branch();
        PneumaticStats stats = statsOf(headTypeName);
        boolean isNetherite = getBaseTier(headTypeName) == HeadTier.NETHERITE;

        boolean consumeAir = true;

        if (branch == HeadBranch.AMETHYST) applyAmethyst(player, pos, state, level, stats);
        if (branch == HeadBranch.QUARTZ) consumeAir = applyQuartz(player, pos, level, stats);

        if (branch == HeadBranch.OBSIDIAN || isNetherite && !suppressAoe) {
            applyAoe(player, drill, pos, level, stats);
        }

        return consumeAir;
    }

    private static void applyAmethyst(
            ServerPlayer player, BlockPos pos, BlockState state,
            ServerLevel level, PneumaticStats stats
    ) {
        if (!state.is(Tags.Blocks.ORES) || state.is(ModTags.SINGLE_DROP_BLOCKS)) return;
        if (player.isCreative() || !state.canHarvestBlock(level, pos, player)) return;

        int extra = stats.fortune().roll(level.random) - 1;
        if (extra > 0) {
            sendParticle(player, pos, DrillPerkParticlePayload.PerkType.AMETHYST);
            for (int i = 0; i < extra; i++) {
                for (ItemStack drop : Block.getDrops(state, level, pos, null)) {
                    if (!drop.is(state.getBlock().asItem())) Block.popResource(level, pos, drop);
                }
            }
        }
    }

    private static boolean applyQuartz(ServerPlayer player, BlockPos pos, ServerLevel level, PneumaticStats stats) {
        if (level.random.nextFloat() < stats.airSaveChance()) {
            sendParticle(player, pos, DrillPerkParticlePayload.PerkType.AIR_SAVE);
            return false;
        }
        return true;
    }

    static void applyAoe(
            ServerPlayer player, ItemStack drill,
            BlockPos origin, ServerLevel level, PneumaticStats stats
    ) {
        if (player.isShiftKeyDown()) return;

        Direction face = getMinedFace(player, level);
        int size = stats.aoeSize();

        BlockPos center = origin;
        if (size == 5 && face.getAxis() != Direction.Axis.Y) {
            center = origin.above();
        }

        for (BlockPos aoePos : getAoePositions(center, face, size)) {
            if (aoePos.equals(origin)) continue;
            if (!BacktankHelper.hasAir(player, drill)) break;

            boolean silkTouch = level.random.nextFloat() < stats.silkChance();
            if (PneumaticDrillEvents.breakExtra(player, drill, aoePos, silkTouch)) {
                PneumaticDrillEvents.spendAir(player, drill, aoePos, stats);
            }
        }
    }

    private static Direction getMinedFace(Player player, ServerLevel level) {
        Vec3 eyePos = player.getEyePosition(1.0f);
        Vec3 lookVec = player.getLookAngle();
        Vec3 reach = eyePos.add(lookVec.scale(6.0));

        HitResult hit = level.clip(new ClipContext(
                eyePos, reach,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                player
        ));

        if (hit.getType() == HitResult.Type.BLOCK) {
            return ((BlockHitResult) hit).getDirection();
        }

        return player.getDirection();
    }

    private static List<BlockPos> getAoePositions(BlockPos center, Direction face, int size) {
        List<BlockPos> positions = new ArrayList<>();
        int half = size / 2;

        Direction right;
        Direction up;

        switch (face.getAxis()) {
            case X -> { right = Direction.SOUTH; up = Direction.UP; }
            case Z -> { right = Direction.EAST;  up = Direction.UP; }
            default -> { right = Direction.EAST;  up = Direction.SOUTH; }
        }

        for (int r = -half; r <= half; r++) {
            for (int u = -half; u <= half; u++) {
                BlockPos offset = center
                        .relative(right, r)
                        .relative(up, u);
                positions.add(offset);
            }
        }

        return positions;
    }

    public static HeadSpec specOf(String headTypeName) {
        return HeadSpec.parse(headTypeName).result().orElse(new HeadSpec(HeadTier.IRON, HeadBranch.MAIN));
    }

    public static HeadTier getBaseTier(String headTypeName) {
        HeadTier tier = specOf(headTypeName).tier();
        return tier == HeadTier.CREATIVE ? HeadTier.IRON : tier;
    }

    public static PneumaticStats statsOf(String headTypeName) {
        return specOf(headTypeName).stats().pneumatic();
    }

    public static void sendParticle(Player player, BlockPos pos, DrillPerkParticlePayload.PerkType type) {
        if (!(player.level() instanceof ServerLevel)) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                (ServerPlayer) player,
                new DrillPerkParticlePayload(pos, type)
        );
    }
}