package com.nick1416.wormholetech.assembly;

import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;

/** Input-only power port on a formed Quantum Assembly Chamber's frame. */
public class QuantumAssemblyFrameTileEntity extends TileEntity {
    private BlockPos controller;
    private long lastLookup = Long.MIN_VALUE;

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    void unlink(BlockPos controller) {
        if (controller.equals(this.controller)) {
            this.controller = null;
            lastLookup = Long.MIN_VALUE;
            notifyNeighbors();
        }
    }

    void announce(BlockPos p) {
        QuantumAssemblyTileEntity current=controllerAt(controller);
        if(current==null || p.equals(controller)) controller=p.toImmutable();
        notifyNeighbors();
    }

    private void notifyNeighbors() {
        if (world != null && !world.isRemote)
            world.notifyNeighborsOfStateChange(pos, Registration.QUANTUM_ASSEMBLY_FRAME, false);
    }

    private QuantumAssemblyTileEntity controllerAt(BlockPos p) {
        if (p == null || !world.isBlockLoaded(p)) return null;
        TileEntity te = world.getTileEntity(p);
        if (!(te instanceof QuantumAssemblyTileEntity) || te.isInvalid()) return null;
        QuantumAssemblyTileEntity c = (QuantumAssemblyTileEntity) te;
        return c.acceptsFrame(pos) ? c : null;
    }

    private QuantumAssemblyTileEntity findController() {
        if (world == null || isInvalid()
                || world.getBlockState(pos).getBlock() != Registration.QUANTUM_ASSEMBLY_FRAME) return null;
        QuantumAssemblyTileEntity c = controllerAt(controller);
        if (c != null) return c;
        long now = world.getTotalWorldTime();
        if (controller == null && lastLookup == now) return null;
        controller = null;
        lastLookup = now;
        for (BlockPos p : BlockPos.getAllInBox(pos.add(-2, -2, -2), pos.add(2, 2, 2))) {
            c = controllerAt(p);
            if (c != null) {
                controller = p.toImmutable();
                return c;
            }
        }
        return null;
    }

    private final IEnergyStorage input = new IEnergyStorage() {
        @Override public int receiveEnergy(int maxReceive, boolean simulate) {
            QuantumAssemblyTileEntity c = findController();
            if (c == null || world.isRemote) return 0;
            // Revalidate before accepting energy so a freshly broken chamber cannot receive power.
            if (!acceptLoaded(c)) return 0;
            if (!c.validateStructure()) return 0;
            c = findController();
            if (c == null) return 0;
            IEnergyStorage target = c.getCapability(CapabilityEnergy.ENERGY, null);
            if (target == null) return 0;
            int received = target.receiveEnergy(maxReceive, simulate);
            if (!simulate && received > 0) c.markDirty();
            return received;
        }
        @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
        @Override public int getEnergyStored() {
            QuantumAssemblyTileEntity c = findController();
            return c == null ? 0 : c.getEnergyStored();
        }
        @Override public int getMaxEnergyStored() {
            QuantumAssemblyTileEntity c = findController();
            return c == null ? 0 : c.getMaxEnergyStored();
        }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return findController() != null; }
    };

    private boolean acceptLoaded(QuantumAssemblyTileEntity c) {
        return world.isAreaLoaded(c.getChamberCenter(), 1, false);
    }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
        return (cap == CapabilityEnergy.ENERGY && findController() != null) || super.hasCapability(cap, facing);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
        if (cap == CapabilityEnergy.ENERGY && findController() != null) return (T) input;
        return super.getCapability(cap, facing);
    }
}
