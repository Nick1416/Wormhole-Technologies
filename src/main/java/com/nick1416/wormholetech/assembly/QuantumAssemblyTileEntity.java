package com.nick1416.wormholetech.assembly;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * TileEntity for the Quantum Assembly Chamber controller.
 * Validates a 3x3x3 hollow multiblock behind the controller:
 *  - 20 edge & corner blocks: Quantum Assembly Frame
 *  - Center (1 block): Air (open core)
 *  - 6 face centers: Controller on this face; Frame or Glass on the other 5 faces.
 */
public class QuantumAssemblyTileEntity extends TileEntity implements ITickable {

    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOT = 4;

    public static final int IDLE = 0;
    public static final int RUNNING = 1;
    public static final int NEED_RF = 2;
    public static final int OUTPUT_FULL = 3;
    public static final int INCOMPLETE = 4;

    private final ItemStackHandler inv = new ItemStackHandler(5) {
        @Override
        protected void onContentsChanged(int slot) {
            markDirty();
        }
    };

    private final IItemHandler automationHandler = new IItemHandler() {
        @Override public int getSlots() { return inv.getSlots(); }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return inv.getStackInSlot(slot); }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot < 0 || slot >= INPUT_SLOTS) return stack;
            return inv.insertItem(slot, stack, simulate);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != OUTPUT_SLOT) return ItemStack.EMPTY;
            return inv.extractItem(slot, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return inv.getSlotLimit(slot); }
    };

    private final MachineEnergy energy = new MachineEnergy(
            ModConfig.quantumAssemblyBuffer, ModConfig.quantumAssemblyMaxReceive);

    private boolean formed;
    private BlockPos missingPos;
    private String missingKey = "frame";
    private int checkCooldown;
    private int progress;
    private int totalTime;
    private int status = INCOMPLETE;

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    public ItemStackHandler getInventory() { return inv; }
    public boolean isFormed() { return formed; }
    public int getEnergyStored() { return energy.getEnergyStored(); }
    public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
    public int getProgress() { return progress; }
    public int getTotalTime() { return totalTime; }
    public int getStatus() { return status; }

    /** 0 = generic, 1 = missing frame, 2 = missing face block, 3 = inner core, 4 = misplaced glass. */
    public int getStructureProblem() {
        if (missingPos == null) return 0;
        switch (missingKey) {
            case "frame": return 1;
            case "face": return 2;
            case "center": return 3;
            case "glass": return 4;
            default: return 0;
        }
    }

    public BlockPos getChamberCenter() {
        if (world == null) return pos;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof QuantumAssemblyControllerBlock)) return pos;
        EnumFacing facing = state.getValue(QuantumAssemblyControllerBlock.FACING);
        return pos.offset(facing.getOpposite());
    }

    public boolean validateStructure() {
        boolean wasFormed = formed;
        boolean result = checkStructure();
        if (world != null && !world.isRemote && wasFormed != result) {
            EnumFacing facing = null;
            if (world.isBlockLoaded(pos)) {
                IBlockState self = world.getBlockState(pos);
                if (self.getBlock() instanceof QuantumAssemblyControllerBlock)
                    facing = self.getValue(QuantumAssemblyControllerBlock.FACING);
            }
            if (facing != null) linkedCenter = pos.offset(facing.getOpposite());
            notifyFrames(result);
        }
        return result;
    }

    private BlockPos linkedCenter;

    private void notifyFrames(boolean connect) {
        if (linkedCenter == null || world == null || world.isRemote) return;
        for (int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) for(int dx=-1;dx<=1;dx++) {
            if(dx==0 && dy==0 && dz==0) continue;
            BlockPos p=linkedCenter.add(dx,dy,dz);
            if(!world.isBlockLoaded(p)) continue;
            TileEntity te=world.getTileEntity(p);
            if(te instanceof QuantumAssemblyFrameTileEntity) {
                QuantumAssemblyFrameTileEntity frame=(QuantumAssemblyFrameTileEntity)te;
                if(connect) {
                    frame.announce(pos);
                } else frame.unlink(pos);
            }
        }
        if(!connect) linkedCenter=null;
    }

    boolean acceptsFrame(BlockPos p) {
        if(!formed || isInvalid() || world==null || !world.isBlockLoaded(pos)) return false;
        IBlockState self=world.getBlockState(pos);
        if(!(self.getBlock() instanceof QuantumAssemblyControllerBlock)) return false;
        BlockPos center=getChamberCenter();
        int x=Math.abs(p.getX()-center.getX()), y=Math.abs(p.getY()-center.getY()), z=Math.abs(p.getZ()-center.getZ());
        return x<=1 && y<=1 && z<=1 && x+y+z>0 && !p.equals(pos)
            && world.isBlockLoaded(p) && world.getBlockState(p).getBlock()==Registration.QUANTUM_ASSEMBLY_FRAME;
    }

    @Override
    public void invalidate() {
        formed=false;
        notifyFrames(false);
        super.invalidate();
    }

    private boolean checkStructure() {
        formed = false;
        missingPos = null;
        missingKey = "frame";
        if (world == null) return false;
        IBlockState self = world.getBlockState(pos);
        if (!(self.getBlock() instanceof QuantumAssemblyControllerBlock)) return false;
        EnumFacing facing = self.getValue(QuantumAssemblyControllerBlock.FACING);
        BlockPos center = pos.offset(facing.getOpposite());

        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    BlockPos p = center.add(dx, dy, dz);
                    if (p.equals(pos)) continue;
                    int axes = (dx != 0 ? 1 : 0) + (dy != 0 ? 1 : 0) + (dz != 0 ? 1 : 0);
                    if (axes == 0) {
                        if (!world.isAirBlock(p)) {
                            missingPos = p;
                            missingKey = "center";
                            return false;
                        }
                    } else if (axes >= 2) {
                        if (world.getBlockState(p).getBlock() != Registration.QUANTUM_ASSEMBLY_FRAME) {
                            missingPos = p;
                            IBlockState actual = world.getBlockState(p);
                            missingKey = isGlassBlock(actual.getBlock(), actual) ? "glass" : "frame";
                            return false;
                        }
                    } else {
                        Block b = world.getBlockState(p).getBlock();
                        if (b != Registration.QUANTUM_ASSEMBLY_FRAME && !isGlassBlock(b, world.getBlockState(p))) {
                            missingPos = p;
                            missingKey = "face";
                            return false;
                        }
                    }
                }
            }
        }
        formed = true;
        return true;
    }

    private static boolean isGlassBlock(Block b, IBlockState state) {
        if (b == Blocks.GLASS || b == Blocks.STAINED_GLASS) return true;
        Item item = Item.getItemFromBlock(b);
        if (item == net.minecraft.init.Items.AIR) return false;
        ItemStack stack = new ItemStack(item, 1, b.damageDropped(state));
        if (stack.isEmpty()) return false;
        int glassId = OreDictionary.getOreID("blockGlass");
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (id == glassId) return true;
        }
        return false;
    }

    public void sendStructureHint(EntityPlayer player) {
        if (missingPos != null) {
            player.sendMessage(new TextComponentTranslation(
                    "msg.wormholetech.quantum_assembly.incomplete." + missingKey,
                    missingPos.getX(), missingPos.getY(), missingPos.getZ()));
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.REDSTONE,
                        missingPos.getX() + 0.5, missingPos.getY() + 0.5, missingPos.getZ() + 0.5,
                        12, 0.25, 0.25, 0.25, 0.0);
            }
        } else {
            player.sendMessage(new TextComponentTranslation("msg.wormholetech.quantum_assembly.incomplete.generic"));
        }
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;

        if (--checkCooldown <= 0) {
            checkCooldown = 20;
            validateStructure();
        }

        if (!formed) {
            status = INCOMPLETE;
            progress = 0;
            totalTime = 0;
            setActive(false);
            return;
        }

        QuantumAssemblyRecipes.Recipe recipe = QuantumAssemblyRecipes.match(inv, INPUT_SLOTS);
        if (recipe == null) {
            status = IDLE;
            progress = 0;
            totalTime = 0;
            setActive(false);
            return;
        }

        if (!inv.insertItem(OUTPUT_SLOT, recipe.output.copy(), true).isEmpty()) {
            status = OUTPUT_FULL;
            setActive(false);
            return;
        }

        int rfCost = recipe.rfPerTick();
        if (energy.getEnergyStored() < rfCost) {
            status = NEED_RF;
            setActive(false);
            return;
        }

        energy.consume(rfCost);
        totalTime = recipe.ticks;
        progress++;
        status = RUNNING;
        setActive(true);

        if ((world.getTotalWorldTime() & 3L) == 0L && world instanceof WorldServer) {
            BlockPos c = getChamberCenter();
            ((WorldServer) world).spawnParticle(EnumParticleTypes.END_ROD,
                    c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5,
                    2, 0.22, 0.22, 0.22, 0.01);
        }

        if (progress >= recipe.ticks) {
            QuantumAssemblyRecipes.consume(recipe, inv, INPUT_SLOTS);
            inv.insertItem(OUTPUT_SLOT, recipe.output.copy(), false);
            progress = 0;
            markDirty();
        }
    }

    private void setActive(boolean active) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof QuantumAssemblyControllerBlock
                && state.getValue(QuantumAssemblyControllerBlock.ACTIVE) != active) {
            world.setBlockState(pos, state.withProperty(QuantumAssemblyControllerBlock.ACTIVE, active), 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Items", inv.serializeNBT());
        tag.setInteger("Energy", energy.getEnergyStored());
        tag.setInteger("Progress", progress);
        tag.setInteger("TotalTime", totalTime);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("Items")) inv.deserializeNBT(tag.getCompoundTag("Items"));
        energy.setEnergy(tag.getInteger("Energy"));
        progress = tag.getInteger("Progress");
        totalTime = tag.getInteger("TotalTime");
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
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return (T) automationHandler;
        return super.getCapability(cap, facing);
    }

    private static class MachineEnergy extends EnergyStorage {
        public MachineEnergy(int capacity, int maxReceive) {
            super(capacity, maxReceive, 0);
        }
        public void setEnergy(int v) { this.energy = Math.max(0, Math.min(v, getMaxEnergyStored())); }
        public void consume(int v) { this.energy = Math.max(0, this.energy - v); }
        @Override public boolean canExtract() { return false; }
    }
}
