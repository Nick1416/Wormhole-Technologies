package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.mode.ModeNetwork;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

/** Marks a clicked clue node and its currently visible facts as viewed. */
public class ClueViewMessage implements IMessage {
    private String node = "";
    public ClueViewMessage() {}
    public ClueViewMessage(String node) { this.node=node; }
    @Override public void fromBytes(ByteBuf b) { node=ByteBufUtils.readUTF8String(b); }
    @Override public void toBytes(ByteBuf b) { ByteBufUtils.writeUTF8String(b,node); }

    public static class Handler implements IMessageHandler<ClueViewMessage,IMessage> {
        @Override public IMessage onMessage(final ClueViewMessage m,MessageContext ctx) {
            if(ctx.side!=Side.SERVER) return null;
            if("@repository".equals(m.node)) {
                final EntityPlayerMP p=ctx.getServerHandler().player;
                p.getServerWorld().addScheduledTask(()-> {
                    KnowledgeData d=KnowledgeData.get(p.world);
                    if(d.clearRepoNew(p.getUniqueID()))TabletTransmissions.sync(p,d);
                });
                return null;
            }
            if(ClueWeb.node(m.node)==null) return null;
            final EntityPlayerMP p=ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(()-> {
                KnowledgeData d=KnowledgeData.get(p.world);
                net.minecraft.nbt.NBTTagCompound w=d.clueWeb(p.getUniqueID());
                if(ClueWeb.isNew(w,m.node)) {
                    ClueWeb.markViewed(w,m.node);
                    d.markDirty();
                    TabletTransmissions.sync(p,d);
                }
            });
            return null;
        }
    }
}
