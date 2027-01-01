package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.head.HeadStats.PneumaticStats;
import com.lycoris.tectonic.content.head.HeadBranch;
import com.lycoris.tectonic.content.head.HeadTier;
import com.lycoris.tectonic.content.mechanicaldrill.MechanicalDrillHeads;
import com.lycoris.tectonic.foundation.BreakPermission;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModEnchantments;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

@EventBusSubscriber(modid = CreateTectonic.MOD_ID)
public class PneumaticDrillEvents {
    @SubscribeEvent
    public static void onSwing(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() instanceof PneumaticDrillItem
                || player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof PneumaticDrillItem) {
            player.swingTime = 0;
            player.swinging = false;
        }
    }

    private static boolean breakingExtra;
    private static BlockPos silkPos;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (breakingExtra || event instanceof BreakPermission.Probe) return;
        silkPos = null;

        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof PneumaticDrillItem)) return;

        player.swingTime = 0;
        player.swinging = false;

        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        String headTypeName = stack.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());

        int veinLevel = 0;
        if (headTypeName != null && BacktankHelper.hasAir(player, stack) && !player.isShiftKeyDown()) {
            veinLevel = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .get(ModEnchantments.VEIN_MINER)
                    .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
                    .orElse(0);
        }

        if (veinLevel > 0 && state.is(Tags.Blocks.ORES)) {
            int maxBlocks = switch (veinLevel) {
                case 1 -> TConfigs.server().pneumaticDrill.veinMinerFirst.get();
                case 2 -> TConfigs.server().pneumaticDrill.veinMinerSecond.get();
                default -> TConfigs.server().pneumaticDrill.veinMinerThird.get();
            };

            PneumaticStats stats = PneumaticDrillPerks.statsOf(headTypeName);
            if (level.random.nextFloat() < stats.silkChance()) {
                silkPos = pos.immutable();
            } else if (PneumaticDrillPerks.specOf(headTypeName).branch() == HeadBranch.AMETHYST) {
                PneumaticDrillPerks.applyPerks(player, stack, pos, state, level, true);
            }
            spendAir(player, stack, pos, stats);

            VeinMinerHelper.tryVeinMine(player, stack, pos, state, level, maxBlocks);
            return;
        }

        if (headTypeName != null && BacktankHelper.hasAir(player, stack) && !player.isShiftKeyDown()) {
            PneumaticStats stats = PneumaticDrillPerks.statsOf(headTypeName);
            if (level.random.nextFloat() < stats.silkChance()) {
                silkPos = pos.immutable();
                spendAir(player, stack, pos, stats);

                if (PneumaticDrillPerks.getBaseTier(headTypeName) == HeadTier.NETHERITE) {
                    PneumaticDrillPerks.applyAoe(player, stack, pos, level, stats);
                }
                return;
            }
        }

        boolean consumeAir = PneumaticDrillPerks.applyPerks(player, stack, pos, state, level);
        if (consumeAir) BacktankHelper.tryConsumeAir(player, stack);
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        BlockPos pos = event.getPos();
        if (!pos.equals(silkPos) || !(event.getTool().getItem() instanceof PneumaticDrillItem)) return;
        silkPos = null;

        ServerLevel level = event.getLevel();
        event.getDrops().clear();
        for (ItemStack drop : Block.getDrops(event.getState(), level, pos, event.getBlockEntity(),
                event.getBreaker(), MechanicalDrillHeads.silkTouchTool(level))) {
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop);
            entity.setDefaultPickUpDelay();
            event.getDrops().add(entity);
        }
        event.setDroppedExperience(0);
    }

    static boolean breakExtra(ServerPlayer player, ItemStack drill, BlockPos pos, boolean silkTouch) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || !level.mayInteract(player, pos)) return false;
        if (state.requiresCorrectToolForDrops() && !drill.isCorrectToolForDrops(state)) return false;

        BlockPos outer = silkPos;
        silkPos = silkTouch ? pos.immutable() : null;
        breakingExtra = true;
        try {
            return player.gameMode.destroyBlock(pos);
        } finally {
            breakingExtra = false;
            silkPos = outer;
        }
    }

    static void spendAir(ServerPlayer player, ItemStack drill, BlockPos pos, PneumaticStats stats) {
        if (player.level().random.nextFloat() < stats.airSaveChance()) {
            PneumaticDrillPerks.sendParticle(player, pos, DrillPerkParticlePayload.PerkType.AIR_SAVE);
        } else {
            BacktankHelper.tryConsumeAir(player, drill);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();

        if (player.level().isClientSide) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof PneumaticDrillItem)) return;

        int currentBuffer = BacktankHelper.getBufferAir(stack);
        if (currentBuffer >= BacktankHelper.bufferMax()) return;

        List<ItemStack> backtanks = BacktankUtil.getAllWithAir(player);
        if (backtanks.isEmpty()) return;

        BacktankUtil.consumeAir(player, backtanks.getFirst(), 10);
        BacktankHelper.setBufferAir(stack, currentBuffer + 10);
    }

    @SubscribeEvent
    public static void onBlockBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        ItemStack stack = player.getMainHandItem();

        if (!(stack.getItem() instanceof PneumaticDrillItem)) return;

        String typeName = stack.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());
        if (typeName == null) return;

        float multiplier = BacktankHelper.getSpeedMultiplier(player, stack);

        if (BacktankHelper.hasAir(player, stack)) {
            multiplier *= PneumaticDrillPerks.statsOf(typeName).speedMultiplier();
        }

        event.setNewSpeed(event.getOriginalSpeed() * multiplier);
    }
}
