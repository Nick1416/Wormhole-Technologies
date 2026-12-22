package com.nick1416.wormholetech.common;

import net.minecraft.nbt.NBTTagCompound;

public class CommonProxy {
    public void preInit() {}
    public void init() {}

    /** Client opens the Digital Tablet GUI; server no-op. */
    public void openAncientTabletGui() {}
    public void openRepositoryGui(NBTTagCompound data) {}
    public void handleKnowledgeMessage(NBTTagCompound data, byte mode) {}
}
