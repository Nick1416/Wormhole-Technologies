package com.nick1416.wormholetech.gui;

import com.nick1416.wormholetech.tile.GateNetworkComputerTileEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;

public class ContainerGateNetworkComputer extends ContainerDialingComputer {
    public ContainerGateNetworkComputer(InventoryPlayer inv, GateNetworkComputerTileEntity te, EntityPlayer player) {
        super(inv, te, 0);
    }

    public int getClientVisited() { return getClientAddresses(); }
}
