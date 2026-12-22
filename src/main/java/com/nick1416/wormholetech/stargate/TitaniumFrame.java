package com.nick1416.wormholetech.stargate;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Which blocks count as gate frame: every block registered as oredict "blockTitanium"
 * (including this mod's Titanium Block) and this mod's Reinforced Gate Frame.
 */
public final class TitaniumFrame {
    private TitaniumFrame() {}

    private static final int ANY = -1;

    private static Map<Block, Set<Integer>> accepted;

    /** Called on serverStarting (and lazily before that) so CraftTweaker / late oredict entries are included. */
    public static void refresh() {
        Map<Block, Set<Integer>> m = new HashMap<Block, Set<Integer>>();
        for (ItemStack s : OreDictionary.getOres("blockTitanium", false)) {
            Item it = s.getItem();
            if (it instanceof ItemBlock) {
                int meta = s.getMetadata() == OreDictionary.WILDCARD_VALUE ? ANY : s.getMetadata();
                add(m, ((ItemBlock) it).getBlock(), meta);
            }
        }
        add(m, Registration.REINFORCED_GATE_FRAME, ANY);
        accepted = m;
        WormholeTech.LOGGER.info("Gate frame blocks: {}", m.isEmpty() ? "none found (gate disabled)" : m.keySet());
    }

    private static void add(Map<Block, Set<Integer>> m, Block b, int meta) {
        Set<Integer> s = m.get(b);
        if (s == null) m.put(b, s = new HashSet<Integer>());
        s.add(meta);
    }

    private static Map<Block, Set<Integer>> map() {
        if (accepted == null) refresh();
        return accepted;
    }

    public static boolean available() {
        return ModConfig.stargateEnabled && !map().isEmpty();
    }

    /** Frame block of a dialable (origin) gate. */
    public static boolean isTitanium(IBlockState state) {
        Set<Integer> metas = map().get(state.getBlock());
        if (metas == null) return false;
        if (metas.contains(ANY)) return true;
        Block b = state.getBlock();
        return metas.contains(b.damageDropped(state)) || metas.contains(b.getMetaFromState(state));
    }

    /** Titanium or the return gate's Ancient Gate Frame. */
    public static boolean isAnyFrame(IBlockState state) {
        return state.getBlock() == Registration.ANCIENT_GATE_FRAME || isTitanium(state);
    }
}
