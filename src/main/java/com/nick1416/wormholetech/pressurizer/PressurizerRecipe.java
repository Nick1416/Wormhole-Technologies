package com.nick1416.wormholetech.pressurizer;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** The one Hydrothermal Pressurizer recipe: aluminum (or iron if no aluminum exists) + chromium + silicon (+ water, coal) -> emerald. */
public final class PressurizerRecipe {
    private PressurizerRecipe() {}

    public static final int TICKS = 2400;          // 2 minutes
    public static final int WATER_PER_EMERALD = 8000;   // 8 buckets
    public static final int COAL_PER_EMERALD = 8;
    public static final int TANK = 16000;

    public static final String[] ALUMINUM = {"ingotAluminum", "ingotAluminium", "dustAluminum", "dustAluminium"};
    public static final String[] IRON_FALLBACK = {"ingotIron"};
    public static final String[] CHROMIUM = {"ingotChromium", "gemChromium"};
    public static final String[] SILICON = {com.nick1416.wormholetech.tile.RefinerRecipes.SILICON, "silicon"};
    public static final String[] COAL = {"coal", "charcoal"};

    /** True when any loaded mod registers aluminum in the OreDictionary. */
    public static boolean hasAluminum() {
        for (String n : ALUMINUM) {
            if (!OreDictionary.getOres(n, false).isEmpty()) return true;
        }
        return false;
    }

    /** Aluminum OreDict names when present, otherwise iron ingot fallback for pure standalone worlds. */
    public static String[] aluminumOres() {
        return hasAluminum() ? ALUMINUM : IRON_FALLBACK;
    }

    /** Mineral slot index (0..2) -> accepted oredict names. */
    public static String[] mineralOres(int slot) {
        if (slot == 0) return aluminumOres();
        if (slot == 1) return CHROMIUM;
        return SILICON;
    }

    public static boolean matches(ItemStack s, String[] names) {
        if (s.isEmpty()) return false;
        int[] ids = OreDictionary.getOreIDs(s);
        for (String n : names) {
            if (!OreDictionary.doesOreNameExist(n)) continue;
            int id = OreDictionary.getOreID(n);
            for (int i : ids) if (i == id) return true;
        }
        return false;
    }

    public static boolean isCoal(ItemStack s) {
        return matches(s, COAL) || (!s.isEmpty() && s.getItem() == net.minecraft.init.Items.COAL);
    }

    public static java.util.List<ItemStack> stacks(String[] names) {
        java.util.List<ItemStack> l = new java.util.ArrayList<ItemStack>();
        for (String n : names) for (ItemStack s : OreDictionary.getOres(n, false)) l.add(s.copy());
        return l;
    }
}
