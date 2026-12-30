package com.lycoris.tectonic.content.compendium;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookSummary;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.CompendiumBook;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.ModConfigSpec;
import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.drill.DrillCoreBlock;
import com.lycoris.tectonic.content.drill.DrillStructuralBlock;
import com.lycoris.tectonic.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class TectonicCompendiumItem extends Item {
    public TectonicCompendiumItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        BlockState state = level.getBlockState(clickedPos);
        Player player = context.getPlayer();

        if (player == null) return InteractionResult.PASS;

        BlockPos controllerPos = null;
        if (state.getBlock() instanceof DrillCoreBlock) {
            controllerPos = clickedPos;
        } else if (state.getBlock() instanceof DrillStructuralBlock) {
            controllerPos = DrillStructuralBlock.corePos(clickedPos, state);
        }

        if (controllerPos != null) {
            if (player instanceof ServerPlayer serverPlayer) {
                useOnDrill(serverPlayer, context.getHand(), controllerPos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return super.useOn(context);
    }

    private void useOnDrill(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        ItemStack stack = player.getItemInHand(hand);
        UUID bookId = bookId(stack);
        CompendiumBook book = openRecord(player, bookId);
        if (book == null) return;
        GlobalPos drill = GlobalPos.of(player.level().dimension(), pos);
        BookDrill bound = book.drill(drill);
        if (player.isShiftKeyDown()) {
            if (bound == null) return;
            book.removeDrill(drill);
            tell(player, Component.translatable("message.create_tectonic.drill_unbound",
                    pos.getX(), pos.getY(), pos.getZ()), ChatFormatting.YELLOW);
        } else {
            if (bound != null) {
                ClaimRefresh.refresh(player.server, book);
                open(player, BookHolder.held(hand), book.drill(drill).claim());
                return;
            }
            if (!book.has(BookUpgrade.DRILL_MANIFEST)) {
                tell(player, Component.translatable("message.create_tectonic.needs_drill_manifest"), ChatFormatting.RED);
                return;
            }
            if (book.putDrill(ClaimRefresh.blank(drill))) {
                ClaimRefresh.refresh(player.server, book);
                if (book.drill(drill).ore().isEmpty()) {
                    book.removeDrill(drill);
                    tell(player, Component.translatable("message.create_tectonic.drill_no_ore"), ChatFormatting.RED);
                    return;
                }
                tell(player, Component.translatable("message.create_tectonic.drill_bound",
                        pos.getX(), pos.getY(), pos.getZ()), ChatFormatting.GREEN);
            } else {
                tell(player, Component.translatable("message.create_tectonic.manifest_full",
                        TConfigs.server().compendium.maxDrills.get()), ChatFormatting.RED);
            }
        }
        BookSync.view(player.server, bookId, book);
        refreshSummary(stack, book);
    }

    private static void tell(ServerPlayer player, MutableComponent message, ChatFormatting color) {
        player.displayClientMessage(message.withStyle(color), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            open(serverPlayer, BookHolder.held(hand), null);
        }
        return InteractionResultHolder.success(stack);
    }

    public static void open(ServerPlayer player, BookHolder holder, @Nullable BookKey openAt) {
        ItemStack stack = holder.stack(player);
        UUID bookId = bookId(stack);
        holder.changed();
        CompendiumBook book = openRecord(player, bookId);
        if (book == null) return;
        player.openMenu(new SimpleMenuProvider(
                        (containerId, inventory, viewer) ->
                                new CompendiumMenu(containerId, holder, bookId, book, openAt),
                        stack.getHoverName()),
                buf -> CompendiumMenu.writeHeader(buf, bookId, openAt));
        if (player.containerMenu instanceof CompendiumMenu menu) BookSync.sendAll(player, menu);
    }

    private static CompendiumBook openRecord(ServerPlayer player, UUID bookId) {
        CompendiumBook book = CompendiumBook.get(player.server, bookId);
        if (book == null) {
            CreateTectonic.LOGGER.error("Compendium book {} could not be read, it was left untouched", bookId);
            player.displayClientMessage(Component.translatable("message.create_tectonic.book_unreadable")
                    .withStyle(ChatFormatting.RED), true);
        }
        return book;
    }

    public static UUID bookId(ItemStack stack) {
        UUID id = stack.get(ModDataComponents.BOOK_ID.get());
        if (id == null) {
            id = UUID.randomUUID();
            stack.set(ModDataComponents.BOOK_ID.get(), id);
        }
        return id;
    }

    public static void refreshSummary(ItemStack stack, CompendiumBook book) {
        BookSummary summary = book.summary();
        if (!summary.equals(stack.getOrDefault(ModDataComponents.BOOK_SUMMARY.get(), BookSummary.EMPTY))) {
            stack.set(ModDataComponents.BOOK_SUMMARY.get(), summary);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        UUID id = stack.get(ModDataComponents.BOOK_ID.get());
        if (id == null || level.getServer() == null) return;
        CompendiumBook book = CompendiumBook.get(level.getServer(), id);
        if (book == null) return;
        boolean second = level.getGameTime() % 20 == 0;
        if (entity instanceof ServerPlayer player) {
            MapCharting.chart(player, book, second);
            if (player.getOffhandItem() == stack) HeldFeed.tick(player, id, book);
        }
        if (second) refreshSummary(stack, book);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        BookSummary summary = stack.getOrDefault(ModDataComponents.BOOK_SUMMARY.get(), BookSummary.EMPTY);
        int max = maxSamples();
        tooltip.add(Component.translatable("tooltip.create_tectonic.compendium.squares", summary.squares())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_tectonic.compendium.claims", summary.claims())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_tectonic.compendium.samples_archived", summary.samples(), max)
                .withStyle(summary.samples() >= max ? ChatFormatting.RED : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_tectonic.compendium.upgrades", summary.upgrades(),
                BookUpgrade.values().length).withStyle(ChatFormatting.GRAY));
        if (summary.shared()) {
            tooltip.add(Component.translatable("tooltip.create_tectonic.compendium.shared")
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    public static int maxSamples() {
        ModConfigSpec.IntValue value = TConfigs.server().compendium.maxSamples;
        return TConfigs.serverLoaded() ? value.get() : value.getDefault();
    }

    public static String calculateTier(int reserve) {
        if (reserve <= 0)                                        return "depleted";
        if (reserve <= TConfigs.server().oreGen.tierLowThreshold.get())     return "low";
        if (reserve <= TConfigs.server().oreGen.tierQuarterThreshold.get()) return "quarter";
        if (reserve <= TConfigs.server().oreGen.tierHalfThreshold.get())    return "half";
        return                                                          "full";
    }
}
