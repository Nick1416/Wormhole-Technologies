package com.nick1416.wormholetech.tile;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.block.StargatePortalBlock;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.stargate.GateShape;
import com.nick1416.wormholetech.stargate.TitaniumFrame;
import com.nick1416.wormholetech.world.ModDimensions;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Opens a wormhole in an adjacent titanium gate frame. Needs RF and a destination selected by a player.
 * Slot 1 is the upgrade slot: a Time Dilated Chip there turns the block into a Gate Network Computer
 * (and taking it out turns it back). The Gate Network Computer also needs Aetherius in slot 2, which
 * wears down while a wormhole is open and recovers while closed. Conditions are re-checked every 20
 * ticks and on neighbour changes; any failure collapses the wormhole and the player has to dial again.
 */
public class DialingComputerTileEntity extends TileEntity implements ITickable {

    // Index 0 is reserved so saved upgrade and Aetherius slots retain their original positions.
    private static final int SLOT_LEGACY_ADDRESS = 0;
    public static final int SLOT_UPGRADE = 1, SLOT_AETHERIUS = 2, SLOTS = 3;
    public static final int STATUS_DISABLED = 0, STATUS_NO_ADDRESS = 1, STATUS_NEED_AETHERIUS = 2,
            STATUS_NO_FRAME = 3, STATUS_NEED_POWER = 4, STATUS_READY = 5, STATUS_OPEN = 6, STATUS_NEED_CLOCK = 7,
            STATUS_NEED_MODULATOR = 8, STATUS_UNREACHABLE = 9, STATUS_HERE = 10,
            STATUS_NEED_NEUTRONIUM = 11, STATUS_NEED_SUPERCONDUCTORS = 12;
    public static final String[] STATUS_KEYS = {
            "disabled", "no_address", "need_aetherius", "no_frame", "need_power", "ready", "open", "need_clock",
            "need_modulator", "unreachable", "here", "need_neutronium", "need_superconductors" };

    private final Energy energy = new Energy(ModConfig.dialingComputerBuffer, ModConfig.dialingComputerMaxReceive);
    private final ItemStackHandler inv = new ItemStackHandler(SLOTS) {
        @Override protected void onContentsChanged(int slot) { markDirty(); requestCheck(); }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return valid(slot, stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!valid(slot, stack)) return stack;
            return super.insertItem(slot, stack, simulate);
        }
    };

    /** What each slot takes: the Time Dilated Chip, and (Gate Network Computer only) Aetherius. */
    public boolean valid(int slot, ItemStack s) {
        if (s.isEmpty()) return false;
        if (slot == SLOT_UPGRADE) return s.getItem() == Registration.TIME_DILATED_CHIP;
        if (slot == SLOT_AETHERIUS) return isNetwork() && s.getItem() == Registration.AETHERIUS;
        return false;
    }

    /** True for the Gate Network Computer (a Dialing Computer with the Time Dilated Chip). */
    public boolean isNetwork() { return this instanceof GateNetworkComputerTileEntity; }

    public boolean hasUpgrade() { return inv.getStackInSlot(SLOT_UPGRADE).getItem() == Registration.TIME_DILATED_CHIP; }

    public boolean hasAetherius() { return inv.getStackInSlot(SLOT_AETHERIUS).getItem() == Registration.AETHERIUS; }

    private boolean open;
    private int selected = -1;
    private ItemStack legacyAddress = ItemStack.EMPTY;
    private GateShape gate;
    private int status = STATUS_NO_ADDRESS;
    private int timer;
    private boolean checkRequested = true;

    public int getSelected() { return selected; }

    public void select(int i) {
        if (i != -1 && !com.nick1416.wormholetech.knowledge.KnownAddresses.supports(isNetwork(), i)) return;
        if (selected == i) return;
        if (isOpen()) close(true);
        selected = i;
        markDirty();
        requestCheck();
    }

    protected boolean hasAddress() { return selected >= 0; }

    /** A Modulator is needed only when the destination lies in another galaxy than this gate. */
    protected boolean needsModulator() {
        if (ModDimensions.isElyndra(destination())) return false; // the superconductor arrays replace it
        return ModDimensions.galaxy(destination()) != ModDimensions.galaxy(world.provider.getDimension());
    }

    /** Dimension of the selected destination. */
    public int destination() {
        return selected >= 0 ? com.nick1416.wormholetech.stargate.GateNetwork.dimension(selected) : ModDimensions.id();
    }

    protected boolean destinationAvailable() {
        return selected >= 0 && com.nick1416.wormholetech.stargate.GateNetwork.registered(selected);
    }

    /** Return an address item left in this computer by an older version. */
    public void returnLegacyAddress(EntityPlayer p) {
        if (world == null || world.isRemote || !(p instanceof net.minecraft.entity.player.EntityPlayerMP)) return;
        if (legacyAddress.isEmpty()) return;
        net.minecraft.entity.player.EntityPlayerMP mp = (net.minecraft.entity.player.EntityPlayerMP) p;
        com.nick1416.wormholetech.knowledge.KnowledgeData d = com.nick1416.wormholetech.knowledge.KnowledgeData.get(world);
        int i = com.nick1416.wormholetech.knowledge.KnownAddresses.legacyIndex(legacyAddress);
        if (com.nick1416.wormholetech.knowledge.KnownAddresses.unlock(d, p.getUniqueID(), i))
            com.nick1416.wormholetech.knowledge.KnownAddresses.announce(mp, i);
        ItemStack returned = legacyAddress;
        legacyAddress = ItemStack.EMPTY;
        if (!p.inventory.addItemStackToInventory(returned))
            net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 1.0,
                    pos.getZ() + 0.5, returned);
        markDirty();
        com.nick1416.wormholetech.knowledge.TabletTransmissions.sync(mp, d);
    }

    public ItemStack takeLegacyAddress() {
        ItemStack s = legacyAddress;
        legacyAddress = ItemStack.EMPTY;
        return s;
    }

    public void setLegacyAddress(ItemStack s) { legacyAddress = s == null ? ItemStack.EMPTY : s; }

    private void saveLegacy(NBTTagCompound tag) {
        if (!legacyAddress.isEmpty()) tag.setTag("LegacyAddress", legacyAddress.writeToNBT(new NBTTagCompound()));
    }

    /** A Quantum Field Modulator touches one of the gate's titanium frame blocks. */
    public boolean modulatorAtGate(GateShape g) {
        if (g == null) return false;
        for (int y = -1; y <= g.height; y++)
            for (int x = -1; x <= g.width; x++) {
                if (!(y == -1 || y == g.height || x == -1 || x == g.width)) continue;
                BlockPos f = g.interior(x, y);
                for (EnumFacing d : EnumFacing.VALUES)
                    if (world.getBlockState(f.offset(d)).getBlock() == Registration.QUANTUM_FIELD_MODULATOR) return true;
            }
        return false;
    }

    public void requestCheck() { checkRequested = true; }

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        if (isNetwork() != hasUpgrade()) { com.nick1416.wormholetech.block.DialingComputerBlock.swap(this); return; }
        if (isNetwork()) wearAetherius();
        if (open) {
            int cost = ModConfig.dialingComputerRfPerTick();
            if (energy.getEnergyStored() < cost) {
                close(true);
                status = STATUS_NEED_POWER;
                return;
            }
            energy.consume(cost);
            markDirty();
        }
        if (checkRequested || ++timer >= 20) {
            timer = 0;
            checkRequested = false;
            evaluate();
        }
    }

    /** Gate Network Computer: the Aetherius wears while a wormhole is open (lost at zero) and recovers while closed. */
    private void wearAetherius() {
        ItemStack a = inv.getStackInSlot(SLOT_AETHERIUS);
        if (a.isEmpty() || a.getItem() != Registration.AETHERIUS) return;
        int wear = com.nick1416.wormholetech.item.ItemAetherius.getWear(a);
        if (open) {
            if (wear + 1 >= com.nick1416.wormholetech.item.ItemAetherius.maxWear()) {
                inv.setStackInSlot(SLOT_AETHERIUS, ItemStack.EMPTY); // worn out: lost, the wormhole collapses
                world.playSound(null, pos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 0.8F, 0.6F);
            } else {
                com.nick1416.wormholetech.item.ItemAetherius.setWear(a, wear + 1);
            }
            markDirty();
        } else if (wear > 0) {
            com.nick1416.wormholetech.item.ItemAetherius.setWear(a, wear - 1);
            markDirty();
        }
    }

    /** Recompute status; collapses the wormhole if a condition failed. */
    public void evaluate() {
        GateShape found = null;
        int s;
        if (ModDimensions.isElyndra(world.provider.getDimension())) s = STATUS_UNREACHABLE; // nothing answers out here
        else if (!TitaniumFrame.available() || (!ModDimensions.isRegistered() && !ModDimensions.isDerelictRegistered() && !ModDimensions.isTalVoraRegistered())) s = STATUS_DISABLED;
        else if (!hasAddress()) s = STATUS_NO_ADDRESS;
        else if (!destinationAvailable()) s = STATUS_DISABLED;
        else if (destination() == world.provider.getDimension()) s = STATUS_HERE;
        else if (isNetwork() && !hasAetherius()) s = STATUS_NEED_AETHERIUS;
        else if ((found = findGate()) == null) s = STATUS_NO_FRAME;
        else if (needsModulator() && !modulatorAtGate(found)) s = STATUS_NEED_MODULATOR;
        else if (ModDimensions.isElyndra(destination()) && !ModDimensions.isNeutroniumWorld(world.provider.getDimension())) s = STATUS_NEED_NEUTRONIUM;
        else if (ModDimensions.isElyndra(destination()) && !com.nick1416.wormholetech.elyndra.FarGate.arraysPowered(world, found)) s = STATUS_NEED_SUPERCONDUCTORS;
        else if (!open && energy.getEnergyStored() < ModConfig.dialingComputerRfPerTick()) s = STATUS_NEED_POWER;
        else s = open ? STATUS_OPEN : STATUS_READY;

        if (open) {
            if (s != STATUS_OPEN || !sameGate(found, gate)) {
                close(true);
                if (s == STATUS_OPEN) s = STATUS_READY;
            } else {
                fillPortal(); // re-fill cells that were knocked out but are empty again
            }
        }
        status = s;
    }

    private static boolean sameGate(GateShape a, GateShape b) {
        return a != null && b != null && a.bottomLeft.equals(b.bottomLeft) && a.axis == b.axis
                && a.width == b.width && a.height == b.height;
    }

    /** Server: handle the GUI Dial/Close button. */
    public void toggle(EntityPlayer by) {
        if (open) {
            close(true);
            evaluate();
            return;
        }
        if (by instanceof net.minecraft.entity.player.EntityPlayerMP) {
            com.nick1416.wormholetech.knowledge.KnowledgeData d = com.nick1416.wormholetech.knowledge.KnowledgeData.get(world);
            int known = com.nick1416.wormholetech.knowledge.KnownAddresses.update(
                    (net.minecraft.entity.player.EntityPlayerMP) by, d);
            if (selected < 0 || !com.nick1416.wormholetech.knowledge.KnownAddresses.supports(isNetwork(), selected)
                    || (known & (1 << selected)) == 0) {
                by.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("gui.wormholetech.dialing.unknown_address"), true);
                return;
            }
        }
        evaluate();
        if (status == STATUS_UNREACHABLE) {
            // the far galaxy has no gate to connect to yet
            world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 0.5F);
            if (by != null) by.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(
                    ModDimensions.isElyndra(world.provider.getDimension()) ? "message.wormholetech.dialing.silent" : "message.wormholetech.dialing.unreachable"), true);
            return;
        }
        if (status != STATUS_READY) return;
        gate = findGate();
        if (gate == null) return;
        open = true;
        fillPortal();
        status = STATUS_OPEN;
        BlockPos c = gate.interior(gate.width / 2, gate.height / 2);
        world.playSound(null, c, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 1.0F, 0.6F);
        world.playSound(null, c, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 0.5F, 1.4F);
        if (ModDimensions.isElyndra(destination())) com.nick1416.wormholetech.elyndra.FarGate.ignite((net.minecraft.world.WorldServer) world, gate, pos);
        markDirty();
    }

    public void close(boolean sound) {
        if (!open) return;
        open = false;
        if (gate != null && world != null) {
            IBlockState air = net.minecraft.init.Blocks.AIR.getDefaultState();
            for (int y = 0; y < gate.height; y++)
                for (int x = 0; x < gate.width; x++) {
                    BlockPos p = gate.interior(x, y);
                    if (world.getBlockState(p).getBlock() == Registration.STARGATE_PORTAL) world.setBlockState(p, air, 2);
                }
            if (sound) world.playSound(null, gate.interior(gate.width / 2, gate.height / 2),
                    SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 0.6F);
        }
        gate = null;
        markDirty();
    }

    private void fillPortal() {
        if (gate == null) return;
        IBlockState ps = Registration.STARGATE_PORTAL.getDefaultState().withProperty(StargatePortalBlock.AXIS, gate.axis);
        for (int y = 0; y < gate.height; y++)
            for (int x = 0; x < gate.width; x++) {
                BlockPos p = gate.interior(x, y);
                if (world.isAirBlock(p)) world.setBlockState(p, ps, 2);
            }
    }

    private GateShape findGate() {
        for (EnumFacing f : EnumFacing.VALUES) {
            GateShape g = GateShape.findFromFrameBlock(world, pos.offset(f), TitaniumFrame::isTitanium);
            if (g != null) { com.nick1416.wormholetech.stargate.GateRegistryData.register(world, g); return g; }
        }
        return null;
    }

    public boolean isOpen() { return open; }
    public int getStatus() { return status; }
    public int getEnergyStored() { return energy.getEnergyStored(); }
    public int getMaxEnergy() { return energy.getMaxEnergyStored(); }
    public IItemHandlerModifiable items() { return inv; }

    /** Used when the block swaps between Dialing and Gate Network Computer. */
    public void setEnergyStored(int e) { energy.setEnergy(e); markDirty(); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Energy", energy.getEnergyStored());
        tag.setTag("Items", inv.serializeNBT());
        tag.setBoolean("UpgradeSlot", true);
        tag.setInteger("Selected", selected);
        saveLegacy(tag);
        tag.setBoolean("Open", open);
        if (gate != null) tag.setTag("Gate", gate.write());
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        energy.setEnergy(tag.getInteger("Energy"));
        legacyAddress = tag.hasKey("LegacyAddress", 10) ? new ItemStack(tag.getCompoundTag("LegacyAddress")) : ItemStack.EMPTY;
        ItemStack oldAddress = ItemStack.EMPTY;
        if (tag.hasKey("Items")) {
            // older saves had 1 slot; ItemStackHandler would shrink to the saved size, so copy across
            ItemStackHandler old = new ItemStackHandler();
            old.deserializeNBT(tag.getCompoundTag("Items"));
            for (int i = 0; i < SLOTS; i++) {
                ItemStack stack = i < old.getSlots() ? old.getStackInSlot(i) : ItemStack.EMPTY;
                if (i == SLOT_LEGACY_ADDRESS) oldAddress = stack;
                else inv.setStackInSlot(i, stack);
            }
        }
        selected = tag.hasKey("Selected") ? tag.getInteger("Selected") : -1;
        if (selected < -1 || selected >= com.nick1416.wormholetech.stargate.GateNetwork.count()) selected = -1;
        if (!oldAddress.isEmpty()) {
            int old = com.nick1416.wormholetech.knowledge.KnownAddresses.legacyIndex(oldAddress);
            if (old == com.nick1416.wormholetech.stargate.GateNetwork.TAL_VORA && !isNetwork()) old = -1;
            if (old >= 0) selected = old;
            // Preserve legacy contents for return to the first player using the computer.
            legacyAddress = oldAddress;
        }
        // a Gate Network Computer from before the upgrade slot existed keeps working: give it its chip
        if (isNetwork() && !tag.getBoolean("UpgradeSlot") && inv.getStackInSlot(SLOT_UPGRADE).isEmpty())
            inv.setStackInSlot(SLOT_UPGRADE, new ItemStack(Registration.TIME_DILATED_CHIP));
        open = tag.getBoolean("Open");
        gate = GateShape.read(tag.getCompoundTag("Gate"));
        if (gate == null) open = false;
    }

    /** Automation sees only the upgrade slot and, on a network computer, the Aetherius slot. */
    private final net.minecraftforge.items.IItemHandler automation = new net.minecraftforge.items.IItemHandler() {
        private int map(int slot) {
            if (slot < 0 || slot >= getSlots()) throw new RuntimeException("Invalid slot: " + slot);
            return slot == 0 ? SLOT_UPGRADE : SLOT_AETHERIUS;
        }
        public int getSlots() { return isNetwork() ? 2 : 1; }
        public ItemStack getStackInSlot(int slot) { return inv.getStackInSlot(map(slot)); }
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return inv.insertItem(map(slot), stack, simulate); }
        public ItemStack extractItem(int slot, int amount, boolean simulate) { return inv.extractItem(map(slot), amount, simulate); }
        public int getSlotLimit(int slot) { return inv.getSlotLimit(map(slot)); }
        public boolean isItemValid(int slot, ItemStack stack) { return inv.isItemValid(map(slot), stack); }
    };

    @Override
    public boolean hasCapability(Capability<?> cap, EnumFacing facing) {
        return cap == CapabilityEnergy.ENERGY || cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || super.hasCapability(cap, facing);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> cap, EnumFacing facing) {
        if (cap == CapabilityEnergy.ENERGY) return (T) energy;
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return (T) automation;
        return super.getCapability(cap, facing);
    }

    private static class Energy extends EnergyStorage {
        Energy(int cap, int maxReceive) { super(cap, maxReceive, 0); }
        void setEnergy(int v) { this.energy = Math.min(Math.max(0, v), getMaxEnergyStored()); }
        void consume(int a) { this.energy -= Math.min(a, this.energy); }
        @Override public boolean canReceive() { return true; }
        @Override public boolean canExtract() { return false; }
    }
}
