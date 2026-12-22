package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.WormholeTech;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: player knowledge snapshot (Repository, Digital Tablet, or silent sync). */
public class KnowledgeMessage implements IMessage {
    public static final byte MODE_OPEN_REPO = 0;
    public static final byte MODE_OPEN_TABLET = 1;
    public static final byte MODE_OPEN_TABLET_REPO = 2;
    public static final byte MODE_SYNC_ONLY = 3;

    public NBTTagCompound data = new NBTTagCompound();
    public byte mode = MODE_OPEN_REPO;

    public KnowledgeMessage() {}
    public KnowledgeMessage(NBTTagCompound d) { this(d, MODE_OPEN_REPO); }
    public KnowledgeMessage(NBTTagCompound d, byte mode) { this.data = d; this.mode = mode; }

    @Override
    public void fromBytes(ByteBuf b) {
        mode = b.readByte();
        data = ByteBufUtils.readTag(b);
        if (data == null) data = new NBTTagCompound();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeByte(mode);
        ByteBufUtils.writeTag(b, data);
    }

    public static class Handler implements IMessageHandler<KnowledgeMessage, IMessage> {
        @Override
        public IMessage onMessage(KnowledgeMessage m, MessageContext ctx) {
            WormholeTech.PROXY.handleKnowledgeMessage(m.data, m.mode);
            return null;
        }
    }
}
