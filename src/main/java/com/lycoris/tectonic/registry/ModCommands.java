package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.content.ore.OreDefinition;
import com.lycoris.tectonic.content.ore.OreDeposits;
import com.lycoris.tectonic.content.ore.OreReestablish;
import com.lycoris.tectonic.content.ore.OreTable;
import com.lycoris.tectonic.content.ore.VeinSearch;
import com.lycoris.tectonic.content.survey.PopulateJob;
import com.lycoris.tectonic.foundation.DevMode;
import com.lycoris.tectonic.foundation.TectonicMessage;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class ModCommands {
    private static final String CHUNK_KEY = "command.create_tectonic.chunk.";

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("createtectonic")
                        .requires(source -> source.hasPermission(2))

                        .then(Commands.literal("devmode")
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            boolean value = BoolArgumentType.getBool(ctx, "enabled");
                                            DevMode.setEnabled(value);
                                            TectonicMessage.toOps(
                                                    ctx.getSource().getServer().getPlayerList().getPlayers(),
                                                    Component.translatable("command.create_tectonic.devmode."
                                                            + (value ? "on" : "off"))
                                            );
                                            return 1;
                                        })
                                )
                        )

                        .then(Commands.literal("chunk")

                                .then(Commands.literal("info")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel level = player.serverLevel();
                                            ChunkPos chunkPos = new ChunkPos(player.blockPosition());

                                            int reserve = OreDeposits.getReserve(level, chunkPos);
                                            String oreType = OreDeposits.getOreType(level, chunkPos);
                                            boolean known = OreDeposits.isKnown(level, chunkPos);
                                            boolean isMother = OreDeposits.isClusterCenter(level, chunkPos);
                                            float yieldChance = OreDeposits.getYieldChance(level, chunkPos);
                                            float dist = OreDeposits.getDistanceFromMother(level, chunkPos);
                                            ChunkPos mother = OreDeposits.getMotherPos(level, chunkPos);

                                            say(player, "info.chunk", chunkPos.toString());
                                            say(player, "info.ore", oreType.isEmpty() ? "none" : oreType);
                                            say(player, "info.role", Component.translatable(CHUNK_KEY + "role."
                                                    + (isMother ? "mother" : mother != null ? "satellite" : "background")));
                                            if (mother != null && !isMother) {
                                                say(player, "info.mother", mother.x, mother.z);
                                                say(player, "info.distance", String.format("%.2f", dist));
                                            }
                                            say(player, "info.yield", (int) (yieldChance * 100));

                                            if (!known) {
                                                say(player, "info.reserve.no_table");
                                            } else if (reserve < 0) {
                                                say(player, "info.reserve.none");
                                            } else if (reserve == 0) {
                                                say(player, "info.reserve.depleted");
                                            } else {
                                                say(player, "info.reserve", reserve);
                                            }

                                            return 1;
                                        })
                                )

                                .then(Commands.literal("set")
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    ServerLevel level = player.serverLevel();
                                                    ChunkPos chunkPos = new ChunkPos(player.blockPosition());

                                                    if (!OreDeposits.hasOre(level, chunkPos)) {
                                                        say(player, "no_ore", chunkPos.toString());
                                                        return 0;
                                                    }
                                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                    OreDeposits.setReserve(level, chunkPos, amount);

                                                    say(player, "set", chunkPos.toString(), amount);
                                                    return 1;
                                                })
                                        )
                                )

                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel level = player.serverLevel();
                                            ChunkPos chunkPos = new ChunkPos(player.blockPosition());

                                            OreDeposits.reset(level, chunkPos);

                                            say(player, "reset", chunkPos.toString());
                                            return 1;
                                        })
                                )
                        )

                        .then(Commands.literal("vein")
                                .then(Commands.literal("nearest")
                                        .executes(ctx -> VeinSearch.nearest(ctx.getSource().getPlayerOrException(), null))
                                        .then(oreArgument()
                                                .executes(ctx -> VeinSearch.nearest(ctx.getSource().getPlayerOrException(),
                                                        ResourceLocationArgument.getId(ctx, "ore")))
                                        )
                                )
                                .then(Commands.literal("find")
                                        .then(oreArgument()
                                                .then(Commands.argument("min", IntegerArgumentType.integer(0))
                                                        .then(Commands.argument("max", IntegerArgumentType.integer(0))
                                                                .executes(ctx -> findVeins(ctx, VeinSearch.DEFAULT_RADIUS))
                                                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, VeinSearch.MAX_RADIUS))
                                                                        .executes(ctx -> findVeins(ctx, IntegerArgumentType.getInteger(ctx, "radius")))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )

                        .then(Commands.literal("reestablish")
                                .requires(source -> source.hasPermission(4))
                                .executes(ctx -> OreReestablish.warn(ctx.getSource()))
                                .then(Commands.literal("confirm")
                                        .executes(ctx -> OreReestablish.confirm(ctx.getSource()))
                                )
                        )

                        .then(Commands.literal("ores")
                                .executes(ctx -> listOres(ctx.getSource()))
                        )

                        .then(Commands.literal("populate")
                                .executes(ctx -> populate(ctx.getSource().getPlayerOrException()))
                        )
        );
    }

    private static int listOres(CommandSourceStack source) {
        OreTable table = OreTable.server();
        String loaded = table.all().stream().map(def -> def.id().toString()).sorted().collect(Collectors.joining(", "));
        source.sendSuccess(() -> Component.translatable("command.create_tectonic.ores.loaded",
                table.all().size(), loaded), false);
        table.skipped().forEach((id, reason) -> source.sendSuccess(() -> Component.translatable(
                "command.create_tectonic.ores.skipped", id.toString(), reason), false));
        return table.all().size();
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        TectonicMessage.toPlayer(player, Component.translatable(CHUNK_KEY + key, args));
    }

    private static int populate(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ChunkPos center = new ChunkPos(player.blockPosition());
        if (!OreDeposits.isKnown(level, center)) {
            TectonicMessage.toPlayer(player, Component.translatable("command.create_tectonic.populate.no_table",
                    level.dimension().location().toString()));
            return 0;
        }

        PopulateJob.start(player, center, new ItemStack(ModItems.TECTONIC_COMPENDIUM.get()));
        return 1;
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> oreArgument() {
        return Commands.argument("ore", ResourceLocationArgument.id()).suggests(ModCommands::suggestOres);
    }

    private static CompletableFuture<Suggestions> suggestOres(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        ResourceLocation dimension = ctx.getSource().getLevel().dimension().location();
        List<ResourceLocation> ids = new ArrayList<>();
        for (OreDefinition def : OreTable.server().forDimension(dimension)) {
            ids.add(def.id());
        }
        builder.suggest("any");
        return SharedSuggestionProvider.suggestResource(ids, builder);
    }

    private static int findVeins(CommandContext<CommandSourceStack> ctx, int radius) throws CommandSyntaxException {
        return VeinSearch.find(ctx.getSource().getPlayerOrException(), ResourceLocationArgument.getId(ctx, "ore"),
                IntegerArgumentType.getInteger(ctx, "min"), IntegerArgumentType.getInteger(ctx, "max"), radius);
    }
}
