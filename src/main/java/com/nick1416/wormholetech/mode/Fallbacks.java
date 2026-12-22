package com.nick1416.wormholetech.mode;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Fallback content for packs without a diamond nugget.
 * Decided once, the first time a recipe condition asks (JSON recipes load after every mod's
 * preInit), so other mods' oredict entries are already known.
 */
public final class Fallbacks {
    private Fallbacks() {}

    private static Boolean nugget;

    /** Mods known to add nuggetDiamond (some register their oredict late, so ask by mod id too). */
    private static final String[] NUGGET_MODS = { "thermalfoundation" };

    private static boolean otherOre(String name) {
        for (ItemStack s : OreDictionary.getOres(name, false))
            if (s.getItem() != Registration.DIAMOND_NUGGET) return true;
        return false;
    }

    public static synchronized void decide() {
        if (nugget != null) return;
        boolean nuggetMod = false;
        for (String m : NUGGET_MODS) nuggetMod |= Loader.isModLoaded(m);
        nugget = !nuggetMod && !otherOre("nuggetDiamond");
        if (nugget) {
            OreDictionary.registerOre("nuggetDiamond", Registration.DIAMOND_NUGGET);
            Registration.DIAMOND_NUGGET.setCreativeTab(net.minecraft.creativetab.CreativeTabs.MATERIALS);
        }
        WormholeTech.LOGGER.info("Fallbacks: diamond nugget {}",
                nugget ? "ON (no nuggetDiamond found)" : "off");
    }

    /** True when this mod's own Diamond Nugget is the pack's nuggetDiamond. */
    public static boolean nugget() { decide(); return nugget; }

    /** Items hidden from JEI when their fallback is off. */
    public static Item[] hidden() {
        decide();
        return nugget ? new Item[0] : new Item[] { Registration.DIAMOND_NUGGET };
    }
}
