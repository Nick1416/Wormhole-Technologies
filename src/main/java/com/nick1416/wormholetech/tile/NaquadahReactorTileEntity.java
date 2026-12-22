package com.nick1416.wormholetech.tile;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.block.NaquadahReactorBlock;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mid-tier fuelable Naquadah Reactor TileEntity.
 * Burns Refined Naquadah ingots (1x duration) or Blocks of Refined Naquadah (9x duration)
 * to generate naquadahReactorRfPerTick RF/t and push RF to all 6 adjacent sides.
 */
public class NaquadahReactorTileEntity extends TileEntity implements ITickable {

    private final ItemStackHandler inv = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            markDirty();
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return burnTicksFor(stack) > 0;
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }
    };

    private final IItemHandler hopperHandler = new IItemHandler() {
        @Override public int getSlots() { return inv.getSlots(); }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return inv.getStackInSlot(slot); }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return inv.insertItem(slot, stack, simulate);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override public int getSlotLimit(int slot) { return inv.getSlotLimit(slot); }
    };

    private final ReactorEnergy energy = new ReactorEnergy(
            ModConfig.naquadahReactorBuffer, ModConfig.naquadahReactorMaxExtract);

    private int burnTicksLeft;
    private int burnTicksTotal;

    public static int burnTicksFor(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.getItem() == Registration.REFINED_NAQUADAH) return ModConfig.naquadahReactorBurnTicks;
        if (stack.getItem() == Registration.ITEM_REFINED_NAQUADAH_BLOCK) return ModConfig.naquadahReactorBurnTicks * 9;
        int ingotId = OreDictionary.getOreID("ingotNaquadah");
        int blockId = OreDictionary.getOreID("blockNaquadah");
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (id == ingotId) return ModConfig.naquadahReactorBurnTicks;
            if (id == blockId) return ModConfig.naquadahReactorBurnTicks * 9;
        }
        return 0;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    public ItemStackHandler getInventory() { return inv; }
    public int getEnergyStored() { return energy.getEnergyStored(); }
    public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
    public int getBurnTicksLeft() { return burnTicksLeft; }
    public int getBurnTicksTotal() { return burnTicksTotal; }
    public boolean isBurning() { return burnTicksLeft > 0; }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;

        boolean dirty = false;

        // Only consume new fuel when the buffer has room for energy
        if (burnTicksLeft <= 0 && energy.getEnergyStored() < energy.getMaxEnergyStored()) {
            ItemStack fuel = inv.getStackInSlot(0);
            int ticks = burnTicksFor(fuel);
            if (ticks > 0) {
                inv.extractItem(0, 1, false);
                burnTicksLeft = ticks;
                burnTicksTotal = ticks;
                dirty = true;
            }
        }

        if (burnTicksLeft > 0) {
            burnTicksLeft--;
            energy.generate(ModConfig.naquadahReactorRfPerTick);
            if (burnTicksLeft == 0) burnTicksTotal = 0;
            dirty = true;
        }

        // Push RF to all 6 adjacent sides
        if (energy.getEnergyStored() > 0) {
            for (EnumFacing face : EnumFacing.VALUES) {
                BlockPos targetPos = pos.offset(face);
                if (!world.isBlockLoaded(targetPos)) continue;
                TileEntity te = world.getTileEntity(targetPos);
                if (te == null) continue;
                IEnergyStorage target = te.getCapability(CapabilityEnergy.ENERGY, face.getOpposite());
                if (target == null || !target.canReceive()) continue;
                int canExtract = energy.extractEnergy(ModConfig.naquadahReactorMaxExtract, true);
                if (canExtract <= 0) break;
                int accepted = target.receiveEnergy(canExtract, false);
                if (accepted > 0) {
                    energy.extractEnergy(accepted, false);
                    dirty = true;
                }
            }
        }

        setActive(burnTicksLeft > 0);
        if (dirty) markDirty();
    }

    private void setActive(boolean active) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof NaquadahReactorBlock
                && state.getValue(NaquadahReactorBlock.ACTIVE) != active) {
            world.setBlockState(pos, state.withProperty(NaquadahReactorBlock.ACTIVE, active), 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Items", inv.serializeNBT());
        tag.setInteger("Energy", energy.getEnergyStored());
        tag.setInteger("BurnLeft", burnTicksLeft);
        tag.setInteger("BurnTotal", burnTicksTotal);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("Items")) inv.deserializeNBT(tag.getCompoundTag("Items"));
        energy.setEnergy(tag.getInteger("Energy"));
        burnTicksLeft = tag.getInteger("BurnLeft");
        burnTicksTotal = tag.getInteger("BurnTotal");
    }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityEnergy.ENERGY
                || cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || super.hasCapability(cap, facing);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
        if (cap == CapabilityEnergy.ENERGY) return (T) energy;
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return (T) hopperHandler;
        return super.getCapability(cap, facing);
    }

    private static class ReactorEnergy extends EnergyStorage {
        public ReactorEnergy(int capacity, int maxExtract) {
            super(capacity, 0, maxExtract);
        }
        public void setEnergy(int value) { this.energy = Math.max(0, Math.min(value, getMaxEnergyStored())); }
        public void generate(int amount) { this.energy = Math.min(this.energy + amount, getMaxEnergyStored()); }
        @Override public boolean canReceive() { return false; }
    }
}
