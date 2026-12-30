package com.lycoris.tectonic.content.survey.table;

import com.lycoris.tectonic.foundation.math.BlockTurns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ResearchTableAnimation {
    private static final int WRITE_TICKS = 8;
    private static final int TURN_TICKS = 12;
    private static final int DUST_EVERY = 3;
    private static final int BRUSH_EVERY = 10;
    private static final float LENS_STEP = 0.2f;
    private static final Vec3 TRAY = new Vec3(8 / 16.0, 13 / 16.0, 7 / 16.0);

    private boolean synced;
    private int finished;
    private int turnTick = -1;
    private int studyTick;
    private float lens;
    private float prevLens;

    void sync(int count) {
        if (synced && count != finished) turnTick = 0;
        finished = count;
        synced = true;
    }

    void tick(ResearchTableBlockEntity table) {
        boolean active = table.isActive();
        prevLens = lens;
        lens = Mth.approach(lens, active ? 1 : 0, LENS_STEP);
        turnPage(table);
        if (!active) {
            studyTick = 0;
            return;
        }
        table.countProgress();
        if (studyTick % DUST_EVERY == 0) dust(table);
        if (studyTick % BRUSH_EVERY == 0) sound(table, table.getBlockPos(), SoundEvents.BRUSH_GENERIC, 0.25f);
        studyTick++;
    }

    public float lens(float partialTick) {
        return Mth.lerp(partialTick, prevLens, lens);
    }

    public float pageTurn(float partialTick) {
        if (turnTick < 0) return 0;
        float turn = Mth.clamp((turnTick + partialTick - WRITE_TICKS) / TURN_TICKS, 0, 1);
        return turn * turn * (3 - 2 * turn);
    }

    private void turnPage(ResearchTableBlockEntity table) {
        if (turnTick < 0) return;
        turnTick++;
        if (turnTick == WRITE_TICKS) {
            Direction facing = table.getBlockState().getValue(ResearchTableBlock.FACING);
            BlockPos book = ResearchTableBlock.getExtensionPos(table.getBlockPos(), facing);
            sound(table, book, SoundEvents.BOOK_PAGE_TURN, 0.6f);
        }
        if (turnTick >= WRITE_TICKS + TURN_TICKS) turnTick = -1;
    }

    private static void sound(ResearchTableBlockEntity table, BlockPos pos, SoundEvent sound, float volume) {
        Level level = table.getLevel();
        level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, sound, SoundSource.BLOCKS,
                volume, 0.9f + level.random.nextFloat() * 0.2f, false);
    }

    private static void dust(ResearchTableBlockEntity table) {
        ItemStack sample = table.trayStack();
        if (sample.isEmpty()) return;
        Level level = table.getLevel();
        RandomSource random = level.random;
        Direction facing = table.getBlockState().getValue(ResearchTableBlock.FACING);
        Vec3 at = BlockTurns.turn(TRAY, facing).add(Vec3.atLowerCornerOf(table.getBlockPos()));
        level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, sample),
                at.x + (random.nextDouble() - 0.5) * 0.25, at.y, at.z + (random.nextDouble() - 0.5) * 0.25,
                (random.nextDouble() - 0.5) * 0.04, 0.06, (random.nextDouble() - 0.5) * 0.04);
    }
}
