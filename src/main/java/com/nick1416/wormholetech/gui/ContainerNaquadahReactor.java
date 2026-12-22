package com.nick1416.wormholetech.gui;

import com.nick1416.wormholetech.tile.NaquadahReactorTileEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

public class ContainerNaquadahReactor extends Container {
    public static final int GUI_W = 176;
    public static final int GUI_H = 174;
    public static final int FUEL_X = 80;
    public static final int FUEL_Y = 34;

    private final NaquadahReactorTileEntity te;
    private int energy = -1;
    private int burnLeft = -1;
    private int burnTotal = -1;

    public ContainerNaquadahReactor(InventoryPlayer inv, NaquadahReactorTileEntity te) {
        this.te = te;
        addSlotToContainer(new SlotItemHandler(te.getInventory(), 0, FUEL_X, FUEL_Y) {
            @Override
            public boolean isItemValid(@Nonnull ItemStack stack) {
                return NaquadahReactorTileEntity.burnTicksFor(stack) > 0;
            }
        });

        int py = GUI_H - 82;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, py + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlotToContainer(new Slot(inv, c, 8 + c * 18, py + 58));
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int e = te.getEnergyStored();
        int bl = te.getBurnTicksLeft();
        int bt = te.getBurnTicksTotal();
        for (IContainerListener l : listeners) {
            if (e != energy) {
                l.sendWindowProperty(this, 0, e & 0xFFFF);
                l.sendWindowProperty(this, 1, (e >>> 16) & 0xFFFF);
            }
            if (bl != burnLeft) {
                l.sendWindowProperty(this, 2, bl & 0xFFFF);
                l.sendWindowProperty(this, 3, (bl >>> 16) & 0xFFFF);
            }
            if (bt != burnTotal) {
                l.sendWindowProperty(this, 4, bt & 0xFFFF);
                l.sendWindowProperty(this, 5, (bt >>> 16) & 0xFFFF);
            }
        }
        energy = e;
        burnLeft = bl;
        burnTotal = bt;
    }

    @Override
    public void updateProgressBar(int id, int data) {
        switch (id) {
            case 0: energy = (energy & 0xFFFF0000) | (data & 0xFFFF); break;
            case 1: energy = (energy & 0x0000FFFF) | ((data & 0xFFFF) << 16); break;
            case 2: burnLeft = (burnLeft & 0xFFFF0000) | (data & 0xFFFF); break;
            case 3: burnLeft = (burnLeft & 0x0000FFFF) | ((data & 0xFFFF) << 16); break;
            case 4: burnTotal = (burnTotal & 0xFFFF0000) | (data & 0xFFFF); break;
            case 5: burnTotal = (burnTotal & 0x0000FFFF) | ((data & 0xFFFF) << 16); break;
        }
    }

    public int getEnergy() { return Math.max(0, energy); }
    public int getMaxEnergy() { return te.getMaxEnergyStored(); }
    public int getBurnLeft() { return Math.max(0, burnLeft); }
    public int getBurnTotal() { return Math.max(0, burnTotal); }
    public float getBurnFraction() {
        return burnTotal > 0 ? Math.min(1f, Math.max(0f, burnLeft / (float) burnTotal)) : 0f;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return te.getWorld() != null
                && te.getWorld().getTileEntity(te.getPos()) == te
                && player.getDistanceSq(te.getPos()) <= 64.0;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!mergeItemStack(stack, 1, 37, true)) return ItemStack.EMPTY;
        } else {
            if (NaquadahReactorTileEntity.burnTicksFor(stack) <= 0
                    || !mergeItemStack(stack, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return copy;
    }
}
