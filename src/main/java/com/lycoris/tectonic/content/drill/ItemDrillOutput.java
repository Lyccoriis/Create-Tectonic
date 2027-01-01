package com.lycoris.tectonic.content.drill;

import com.lycoris.tectonic.config.TConfigs;
import com.lycoris.tectonic.content.ore.OreOutput;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

import java.util.function.IntSupplier;

public class ItemDrillOutput extends BlockEntityBehaviour implements DrillOutput {
    public static final BehaviourType<ItemDrillOutput> TYPE = new BehaviourType<>();

    private final IntSupplier slots;
    private final Buffer inventory;

    private int clientCount;

    public ItemDrillOutput(SmartBlockEntity be) {
        this(be, () -> TConfigs.server().drills.basicItemBuffer.get());
    }

    public ItemDrillOutput(SmartBlockEntity be, IntSupplier slots) {
        super(be);
        this.slots = slots;
        inventory = new Buffer(slots.getAsInt());
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean accepts(OreOutput output) {
        return output instanceof OreOutput.Item;
    }

    @Override
    public boolean hasRoomFor(OreOutput output, int units) {
        return insert(output, units, true);
    }

    @Override
    public boolean insert(OreOutput output, int units, boolean simulate) {
        if (!(output instanceof OreOutput.Item ore)) return false;
        if (!BuiltInRegistries.ITEM.containsKey(ore.id()) || units <= 0) return false;
        fitToConfig();
        IItemHandlerModifiable open = openSlots();
        ItemStackHandler scratch = new ItemStackHandler(open.getSlots());
        for (int slot = 0; slot < open.getSlots(); slot++) {
            scratch.setStackInSlot(slot, open.getStackInSlot(slot).copy());
        }
        ItemStack stack = ore.stack();
        int total = units * ore.count();
        return stackInto(scratch, stack, total) && (simulate || stackInto(open, stack, total));
    }

    private IItemHandlerModifiable openSlots() {
        return new RangedWrapper(inventory, 0, slots.getAsInt());
    }

    private void fitToConfig() {
        int configured = slots.getAsInt();
        if (inventory.getSlots() == configured) return;
        if (inventory.getSlots() < configured) {
            inventory.resize(configured);
            return;
        }
        IItemHandlerModifiable open = openSlots();
        int size = configured;
        for (int slot = configured; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            ItemStack left = ItemHandlerHelper.insertItemStacked(open, stack, false);
            inventory.setStackInSlot(slot, left);
            if (!left.isEmpty()) size = slot + 1;
        }
        if (size < inventory.getSlots()) inventory.resize(size);
    }

    @Override
    public void lazyTick() {
        if (!blockEntity.getLevel().isClientSide) fitToConfig();
    }

    private static boolean stackInto(IItemHandler target, ItemStack template, int total) {
        int left = total;
        while (left > 0) {
            ItemStack stack = template.copyWithCount(Math.min(left, template.getMaxStackSize()));
            left -= stack.getCount();
            if (!ItemHandlerHelper.insertItemStacked(target, stack, false).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public boolean isEmpty() {
        return getItemCount() == 0;
    }

    @Override
    public void spill(Level level, BlockPos pos) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy()));
        }
    }

    @Override
    public BlockEntityBehaviour behaviour() {
        return this;
    }

    public int getItemCount() {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            count += inventory.getStackInSlot(slot).getCount();
        }
        return count;
    }

    public int displayCount() {
        return blockEntity.getLevel() != null && blockEntity.getLevel().isClientSide ? clientCount : getItemCount();
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public IItemHandler extractOnly() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return inventory.getSlots();
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return slot < inventory.getSlots() ? inventory.getStackInSlot(slot) : ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return stack;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot < inventory.getSlots() ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return Item.ABSOLUTE_MAX_STACK_SIZE;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return false;
            }
        };
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.write(tag, provider, clientPacket);
        if (clientPacket) {
            tag.putInt("stored", getItemCount());
            return;
        }
        tag.put("output", inventory.serializeNBT(provider));
    }

    @Override
    public void read(CompoundTag tag, HolderLookup.Provider provider, boolean clientPacket) {
        super.read(tag, provider, clientPacket);
        if (clientPacket) {
            clientCount = tag.getInt("stored");
            return;
        }
        inventory.deserializeNBT(provider, tag.getCompound("output"));
        fitToConfig();
    }

    private class Buffer extends ItemStackHandler {
        private Buffer(int size) {
            super(size);
        }

        private void resize(int size) {
            NonNullList<ItemStack> next = NonNullList.withSize(size, ItemStack.EMPTY);
            for (int slot = 0; slot < Math.min(size, stacks.size()); slot++) {
                next.set(slot, stacks.get(slot));
            }
            stacks = next;
            blockEntity.setChanged();
        }

        @Override
        protected void onContentsChanged(int slot) {
            blockEntity.setChanged();
        }
    }
}
