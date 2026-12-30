package com.lycoris.tectonic.content.survey.sampling;

import com.lycoris.tectonic.content.compendium.BookSync;
import com.lycoris.tectonic.content.compendium.CompendiumPackets;
import com.lycoris.tectonic.content.compendium.TectonicCompendiumItem;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import com.lycoris.tectonic.content.ore.Grade;
import com.lycoris.tectonic.content.survey.ChunkSurvey;
import com.lycoris.tectonic.content.survey.SurveyResult;
import com.lycoris.tectonic.content.survey.storage.ChunkMapColorSampler;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class ProspectorPickaxeItem extends PickaxeItem {
    private static final int DUST = 12;

    public ProspectorPickaxeItem(Properties properties) {
        super(Tiers.IRON, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level   = context.getLevel();
        BlockPos pos  = context.getClickedPos();
        Player player = context.getPlayer();

        if (player == null) return InteractionResult.FAIL;

        BlockState state = level.getBlockState(pos);
        if (!state.is(ModTags.PROSPECTABLE)) {
            if (level.isClientSide)
                player.displayClientMessage(Component.translatable("message.create_tectonic.prospector.no_sample_here").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }

        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;

        ServerLevel serverLevel = serverPlayer.serverLevel();
        ChunkPos chunkPos = new ChunkPos(pos);

        if (refuseDuplicate(serverPlayer, chunkPos)) return InteractionResult.FAIL;

        SurveyResult result = ChunkSurvey.look(serverLevel, chunkPos);

        if (!result.hasOre()) {
            player.displayClientMessage(Component.translatable("message.create_tectonic.prospector.dry_ground")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD), true);
            return InteractionResult.SUCCESS;
        }

        ItemStack sample = RockSampleItem.create(chunkPos, player, level, result.oreType(), result.grade());
        RockSampleItem.setMapColors(sample, ChunkMapColorSampler.sample(serverLevel, chunkPos));

        ItemStack pick = context.getItemInHand();
        report(serverPlayer, pick, result);
        effects(serverLevel, pos, state, context.getClickLocation(), result);
        pick.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
        logInBook(serverPlayer, sample);

        if (!depositIntoBag(player, sample) && !player.addItem(sample)) {
            player.drop(sample, false);
        }

        return InteractionResult.SUCCESS;
    }

    private static boolean refuseDuplicate(ServerPlayer player, ChunkPos chunk) {
        String dimension = player.level().dimension().location().toString();
        for (ItemStack held : player.getInventory().items) {
            String refusal = null;
            if (held.getItem() instanceof RockSampleItem && RockSampleItem.isFrom(held, dimension, chunk)) {
                refusal = "already_held";
            } else if (held.getItem() instanceof FieldSampleBagItem && FieldSampleBagItem.peekSamples(held).stream()
                    .anyMatch(bagged -> RockSampleItem.isFrom(bagged, dimension, chunk))) {
                refusal = "already_bagged";
            }
            if (refusal != null) {
                player.displayClientMessage(Component.translatable("message.create_tectonic.prospector." + refusal)
                        .withStyle(ChatFormatting.RED), true);
                return true;
            }
        }
        return false;
    }

    private static void report(ServerPlayer player, ItemStack pick, SurveyResult result) {
        Grade grade = result.grade();
        MutableComponent line = grade.quality()
                .withStyle(grade == Grade.MOTHER_LODE ? ChatFormatting.GOLD : ChatFormatting.GREEN);

        String dimension = result.dimension().location().toString();
        long chunk = result.chunk().toLong();
        PickReading last = pick.get(ModDataComponents.PICK_READING.get());
        int streak = 0;
        if (last != null && last.comparableWith(dimension, chunk, result.oreType())) {
            PickReading.Trend trend = last.trendTo(grade);
            line = switch (trend) {
                case RICHER -> Component.translatable("message.create_tectonic.prospector.richer", line);
                case POORER -> Component.translatable("message.create_tectonic.prospector.poorer", line);
                case SAME -> Component.translatable("message.create_tectonic.prospector.same", line);
            };
            if (trend == PickReading.Trend.RICHER) {
                streak = last.richerStreak() + 1;
                chime(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5f);
            } else if (trend == PickReading.Trend.POORER) {
                chime(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f);
            }
        }
        pick.set(ModDataComponents.PICK_READING.get(),
                new PickReading(dimension, chunk, result.oreType(), grade.name(), streak));
        player.displayClientMessage(line, true);
    }

    private static void chime(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    private static void effects(ServerLevel level, BlockPos pos, BlockState state, Vec3 at, SurveyResult result) {
        level.playSound(null, pos, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 1f, 1.2f);
        if (result.grade() == Grade.MOTHER_LODE) {
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4f, 1.4f);
        }
        ParticleOptions dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
        level.sendParticles(dust, at.x, at.y + 0.1, at.z, DUST, 0.15, 0.1, 0.15, 0.05);
    }

    private static void logInBook(ServerPlayer player, ItemStack sample) {
        ItemStack compendium = CompendiumPackets.carried(player);
        if (compendium.isEmpty()) return;
        UUID bookId = TectonicCompendiumItem.bookId(compendium);
        CompendiumBook book = CompendiumBook.get(player.server, bookId);
        if (book == null) return;
        CompoundTag record = RockSampleItem.getData(sample);
        record.remove("map_colors");
        CompoundTag stored = book.add(record);
        if (stored == null) return;
        BookSync.sample(player.server, bookId, stored);
        TectonicCompendiumItem.refreshSummary(compendium, book);
    }

    private static boolean depositIntoBag(Player player, ItemStack sample) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof FieldSampleBagItem && FieldSampleBagItem.insert(stack, sample)) return true;
        }
        ItemStack offhand = player.getOffhandItem();
        return offhand.getItem() instanceof FieldSampleBagItem && FieldSampleBagItem.insert(offhand, sample);
    }
}
