package com.nick1416.wormholetech.mode;

import com.nick1416.wormholetech.WormholeTech;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** Mod network channel (weather, knowledge sync, bedrock mining). */
public final class ModeNetwork {
    private ModeNetwork() {}

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(WormholeTech.MODID);

    public static void register() {
        CHANNEL.registerMessage(com.nick1416.wormholetech.world.P3XWeather.StormHandler.class,
                com.nick1416.wormholetech.world.P3XWeather.StormMessage.class, 2, Side.CLIENT);
        CHANNEL.registerMessage(com.nick1416.wormholetech.knowledge.KnowledgeMessage.Handler.class,
                com.nick1416.wormholetech.knowledge.KnowledgeMessage.class, 3, Side.CLIENT);
        CHANNEL.registerMessage(com.nick1416.wormholetech.item.HardDiamond.BedrockHandler.class,
                com.nick1416.wormholetech.item.HardDiamond.BedrockMessage.class, 4, Side.SERVER);
        CHANNEL.registerMessage(com.nick1416.wormholetech.knowledge.ClueViewMessage.Handler.class,
                com.nick1416.wormholetech.knowledge.ClueViewMessage.class, 5, Side.SERVER);
    }
}
