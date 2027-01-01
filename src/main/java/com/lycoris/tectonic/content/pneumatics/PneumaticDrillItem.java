package com.lycoris.tectonic.content.pneumatics;

import com.lycoris.tectonic.foundation.HandPlacement;
import com.lycoris.tectonic.client.pneumatics.PneumaticDrillRenderer;
import com.lycoris.tectonic.content.head.DrillHeadItem;
import com.lycoris.tectonic.content.head.HeadItems;
import com.lycoris.tectonic.content.head.HeadSpec;
import com.lycoris.tectonic.registry.ModDataComponents;
import com.lycoris.tectonic.registry.ModSounds;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

public class PneumaticDrillItem extends Item {
    public static final int BAR_COLOR = 15724527;

    public PneumaticDrillItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SimpleCustomRenderer.create(this, new PneumaticDrillRenderer()));
    }

    @Override
    public boolean shouldCauseReequipAnimation(
            ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.OFF_HAND) return InteractionResultHolder.pass(player.getItemInHand(hand));

        ItemStack mainhand = player.getItemInHand(InteractionHand.MAIN_HAND);

        if (player.isShiftKeyDown() && (mainhand.isEmpty()
                || mainhand.getItem() instanceof DrillHeadItem && !DrillHeadItem.isWornOut(mainhand))) {
            if (!level.isClientSide) {
                ItemStack drill = player.getItemInHand(hand);
                ItemStack oldHead = installedHead(drill);

                if (mainhand.getItem() instanceof DrillHeadItem headItem) {
                    drill.set(ModDataComponents.PNEUMATIC_DRILL_HEAD.get(), headItem.getHeadType().name());
                    drill.set(ModDataComponents.PNEUMATIC_DRILL_HEAD_ITEM.get(),
                            ItemContainerContents.fromItems(List.of(HandPlacement.takeOne(mainhand.copy()))));
                } else {
                    drill.remove(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());
                    drill.remove(ModDataComponents.PNEUMATIC_DRILL_HEAD_ITEM.get());
                }

                player.setItemInHand(InteractionHand.MAIN_HAND, oldHead);

                player.level().playSound(null, player.blockPosition(),
                        ModSounds.HEAD_SWAP.get(),
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        Tier tier = toolTier(stack);
        return tier != null && canHarvest(tier, state) ? tier.getSpeed() : 1.0F;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        Tier tier = toolTier(stack);
        return tier != null && canHarvest(tier, state);
    }

    private static boolean canHarvest(Tier tier, BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(tier.getIncorrectBlocksForDrops());
    }

    private static Tier toolTier(ItemStack stack) {
        String typeName = stack.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());
        if (typeName == null) return null;
        return HeadSpec.parse(typeName).result()
                .map(spec -> switch (spec.tier()) {
                    case IRON, BRASS -> Tiers.IRON;
                    case DIAMOND -> Tiers.DIAMOND;
                    case NETHERITE, CREATIVE -> Tiers.NETHERITE;
                })
                .orElse(null);
    }

    private ItemStack installedHead(ItemStack drill) {
        String typeName = drill.get(ModDataComponents.PNEUMATIC_DRILL_HEAD.get());
        if (typeName == null) return ItemStack.EMPTY;
        ItemContainerContents stored = drill.get(ModDataComponents.PNEUMATIC_DRILL_HEAD_ITEM.get());
        if (stored != null) return stored.copyOne();
        return HeadSpec.parse(typeName).result()
                .map(spec -> new ItemStack(HeadItems.head(spec)))
                .orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int air = BacktankHelper.getBufferAir(stack);
        return Math.round(13.0F * Mth.clamp((float) air / BacktankHelper.bufferMax(), 0.0F, 1.0F));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }
}