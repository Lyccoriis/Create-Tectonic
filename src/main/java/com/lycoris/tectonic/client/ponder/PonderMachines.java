package com.lycoris.tectonic.client.ponder;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiConsumer;

final class PonderMachines {
    private PonderMachines() {}

    static <T extends SmartBlockEntity> void sync(SceneBuilder scene, BlockPos pos, Class<T> type,
                                                  BiConsumer<T, CompoundTag> edit) {
        scene.world().modifyBlockEntity(pos, type, machine -> {
            HolderLookup.Provider registries = machine.getLevel().registryAccess();
            CompoundTag tag = machine.getUpdateTag(registries);
            edit.accept(machine, tag);
            machine.handleUpdateTag(tag, registries);
        });
    }

    static void display(CreateSceneBuilder scene, BlockPos depot, ItemStack stack) {
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, stack);
    }

    static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    static ItemStack head(String id) {
        return item("create_tectonic:head_" + id);
    }
}
