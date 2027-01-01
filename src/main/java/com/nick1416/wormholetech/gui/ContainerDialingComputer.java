package com.nick1416.wormholetech.gui;

import com.nick1416.wormholetech.tile.DialingComputerTileEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class ContainerDialingComputer extends SyncedIntsContainer {

    public static final int GUI_HEIGHT = 240;
    public static final int SLOT_Y = 29;
    /** Upgrade slot, between the power readout and the address list. */
    public static final int UPGRADE_X = 152;
    public static final int PLAYER_INV_Y = GUI_HEIGHT - 82;   // 102
    public static final int HOTBAR_Y = PLAYER_INV_Y + 58;      // 160
    public static final int BUTTON_ID = 0;
    public static final int SELECT_BASE = 10, CLEAR = 9;

    private static final int ENERGY = 0, STATUS = 1, OPEN = 2, ADDRESSES = 3, SELECTED = 4, UNREACHABLE = 5;
    private final EntityPlayer viewer;

    protected final DialingComputerTileEntity te;
    /** Machine slots before the player inventory. */
    public final int teSlots;

    public DialingComputerTileEntity getTe() { return te; }

    public ContainerDialingComputer(InventoryPlayer playerInv, DialingComputerTileEntity te) { this(playerInv, te, 0); }

    protected ContainerDialingComputer(InventoryPlayer playerInv, DialingComputerTileEntity te, int extraInts) {
        super(6 + extraInts);
        this.te = te;
        this.viewer = playerInv.player;
        addSlotToContainer(new SlotItemHandler(te.items(), DialingComputerTileEntity.SLOT_UPGRADE, UPGRADE_X, SLOT_Y));
        teSlots = 1;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlotToContainer(new Slot(playerInv, c + r * 9 + 9, 8 + c * 18, PLAYER_INV_Y + r * 18));
        for (int c = 0; c < 9; c++)
            addSlotToContainer(new Slot(playerInv, c, 8 + c * 18, HOTBAR_Y));
    }

    @Override
    protected int[] readServerValues() {
        int known = 0, unreachable = 0;
        if (viewer instanceof net.minecraft.entity.player.EntityPlayerMP && !te.getWorld().isRemote) {
            com.nick1416.wormholetech.knowledge.KnowledgeData d =
                    com.nick1416.wormholetech.knowledge.KnowledgeData.get(te.getWorld());
            com.nick1416.wormholetech.knowledge.KnownAddresses.update(
                    (net.minecraft.entity.player.EntityPlayerMP) viewer, d);
            known = com.nick1416.wormholetech.knowledge.KnownAddresses.visible(d, viewer.getUniqueID(), te.isNetwork());
            unreachable = com.nick1416.wormholetech.knowledge.KnownAddresses.listed(d, viewer.getUniqueID(), te.isNetwork()) & ~known;
        }
        int selected = te.getSelected();
        if (selected >= 0 && (known & (1 << selected)) == 0) selected = -1;
        return new int[] { te.getEnergyStored(), te.getStatus(), te.isOpen() ? 1 : 0, known, selected, unreachable };
    }

    public int getClientEnergy() { return synced(ENERGY); }
    public int getClientStatus() { return synced(STATUS); }
    public boolean isClientOpen() { return synced(OPEN) != 0; }
    public int getClientAddresses() { return synced(ADDRESSES); }
    public int getClientUnreachable() { return synced(UNREACHABLE); }
    public int getClientSelected() { return synced(SELECTED); }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !player.isSpectator() && !te.isInvalid() && te.getWorld().getTileEntity(te.getPos()) == te
                && player.getDistanceSq(te.getPos().getX() + 0.5, te.getPos().getY() + 0.5, te.getPos().getZ() + 0.5) <= 64;
    }

    /** Dial/Close and address selection (sent with the vanilla enchant packet). */
    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        if (!canInteractWith(player)) return false;
        if (id == BUTTON_ID) {
            te.toggle(player);
            return true;
        }
        if (!(player instanceof net.minecraft.entity.player.EntityPlayerMP)) return false;
        net.minecraft.entity.player.EntityPlayerMP mp = (net.minecraft.entity.player.EntityPlayerMP) player;
        com.nick1416.wormholetech.knowledge.KnowledgeData d =
                com.nick1416.wormholetech.knowledge.KnowledgeData.get(te.getWorld());
        com.nick1416.wormholetech.knowledge.KnownAddresses.update(mp, d);
        int known = com.nick1416.wormholetech.knowledge.KnownAddresses.visible(d, player.getUniqueID(), te.isNetwork());
        if (id == CLEAR) {
            int current = te.getSelected();
            if (current >= 0 && (known & (1 << current)) != 0) te.select(-1);
            return true;
        }
        int i = id - SELECT_BASE;
        if (i >= 0 && i < com.nick1416.wormholetech.stargate.GateNetwork.count()
                && !com.nick1416.wormholetech.knowledge.KnownAddresses.supports(te.isNetwork(), i)
                && (com.nick1416.wormholetech.knowledge.KnownAddresses.listed(d, player.getUniqueID(), te.isNetwork()) & (1 << i)) != 0) {
            mp.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(
                    com.nick1416.wormholetech.knowledge.KnownAddresses.reachKey(i)), true);
            return true;
        }
        if (i >= 0 && i < com.nick1416.wormholetech.stargate.GateNetwork.count() && (known & (1 << i)) != 0) {
            te.select(i);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack in = slot.getStack();
        ItemStack ret = in.copy();
        if (index < teSlots) {
            if (!this.mergeItemStack(in, teSlots, this.inventorySlots.size(), true)) return ItemStack.EMPTY;
        } else {
            int to = -1;
            for (int i = 0; i < teSlots && to < 0; i++) if (getSlot(i).isItemValid(in) && !getSlot(i).getHasStack()) to = i;
            if (to < 0) return ItemStack.EMPTY;
            getSlot(to).putStack(in.splitStack(1));
        }
        if (in.isEmpty()) slot.putStack(ItemStack.EMPTY); else slot.onSlotChanged();
        if (in.getCount() == ret.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, in);
        return ret;
    }
}
