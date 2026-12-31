package com.nick1416.wormholetech.assembly;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;

public class ContainerQuantumAssembly extends Container {
    public static final int GUI_W = 176;
    public static final int GUI_H = 186;

    private final QuantumAssemblyTileEntity te;
    private int energy = -1;
    private int progress = -1;
    private int totalTime = -1;
    private int status = -1;
    private int problem = -1;

    public ContainerQuantumAssembly(InventoryPlayer inv, QuantumAssemblyTileEntity te) {
        this.te = te;
        ItemStackHandler h = te.getInventory();

        // 4 input slots in a 2x2 grid on the left
        addSlotToContainer(new SlotItemHandler(h, 0, 26, 34));
        addSlotToContainer(new SlotItemHandler(h, 1, 44, 34));
        addSlotToContainer(new SlotItemHandler(h, 2, 26, 52));
        addSlotToContainer(new SlotItemHandler(h, 3, 44, 52));

        // 1 output slot on the right
        addSlotToContainer(new SlotItemHandler(h, QuantumAssemblyTileEntity.OUTPUT_SLOT, 134, 43) {
            @Override
            public boolean isItemValid(@Nonnull ItemStack stack) {
                return false;
            }
        });

        // Player inventory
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
        int p = te.getProgress();
        int t = te.getTotalTime();
        int s = te.getStatus();
        int problemNow = te.getStructureProblem();
        for (IContainerListener l : listeners) {
            if (e != energy) {
                l.sendWindowProperty(this, 0, e & 0xFFFF);
                l.sendWindowProperty(this, 1, (e >>> 16) & 0xFFFF);
            }
            if (p != progress) l.sendWindowProperty(this, 2, p);
            if (t != totalTime) l.sendWindowProperty(this, 3, t);
            if (s != status) l.sendWindowProperty(this, 4, s);
            if (problemNow != problem) l.sendWindowProperty(this, 5, problemNow);
        }
        energy = e;
        progress = p;
        totalTime = t;
        status = s;
        this.problem = problemNow;
    }

    @Override
    public void updateProgressBar(int id, int data) {
        switch (id) {
            case 0: energy = (energy & 0xFFFF0000) | (data & 0xFFFF); break;
            case 1: energy = (energy & 0x0000FFFF) | ((data & 0xFFFF) << 16); break;
            case 2: progress = data; break;
            case 3: totalTime = data; break;
            case 4: status = data; break;
            case 5: problem = data; break;
        }
    }

    public int getEnergy() { return Math.max(0, energy); }
    public int getMaxEnergy() { return te.getMaxEnergyStored(); }
    public int getStructureProblem() { return problem; }
    public int getStatus() { return Math.max(0, status); }
    public float getProgressFraction() {
        return totalTime > 0 ? Math.min(1f, Math.max(0f, progress / (float) totalTime)) : 0f;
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
        if (index < 5) {
            if (!mergeItemStack(stack, 5, 41, true)) return ItemStack.EMPTY;
        } else {
            if (!mergeItemStack(stack, 0, 4, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return copy;
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, net.minecraft.inventory.ClickType clickType, EntityPlayer player) {
        int output = 4;
        ItemStack before = getSlot(output).getStack().copy();
        ItemStack result = super.slotClick(slotId, dragType, clickType, player);
        ItemStack after = getSlot(output).getStack();
        if (!player.world.isRemote && !before.isEmpty()
                && (after.getItem() != before.getItem() || after.getCount() < before.getCount()))
            com.nick1416.wormholetech.knowledge.ClueAcquisitionEvents.machineOutput(player, before, "crafted");
        return result;
    }
}
