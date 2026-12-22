package com.nick1416.wormholetech.drone;

import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Xenolith Chip programs. Miner programs come first (ordinals 0..MINERS-1, matching Miner Drone meta),
 * followed by companion programs (DEFENSIVE, RESEARCH).
 */
public enum DroneProgram {
    // Wormhole Tech dimension-specific miners
    NAQUADAH("naquadah", 0x6FA8FF, null),
    // Vanilla + Wormhole Tech Overworld miners (always available)
    COAL("coal", 0x2B2B2B, null),
    IRON("iron", 0xD8AF93, null),
    GOLD("gold", 0xFFD83A, null),
    REDSTONE("redstone", 0xD03030, null),
    LAPIS("lapis", 0x2A4FC8, null),
    DIAMOND("diamond", 0x4AEDD9, null),
    QUARTZ("quartz", 0xF0EAE0, null),
    CHROMIUM("chromium", 0xB8C8D8, null),
    // OreDict Overworld miners (active when another mod provides the material)
    COPPER("copper", 0xE07A3A, new String[] { "oreCopper", "ingotCopper" }),
    TIN("tin", 0xB8B8C8, new String[] { "oreTin", "ingotTin" }),
    LEAD("lead", 0x5A5A7A, new String[] { "oreLead", "ingotLead" }),
    SILVER("silver", 0xDDE6F0, new String[] { "oreSilver", "ingotSilver" }),
    NICKEL("nickel", 0xC8C89A, new String[] { "oreNickel", "ingotNickel" }),
    PLATINUM("platinum", 0x9EE6F0, new String[] { "orePlatinum", "ingotPlatinum" }),
    ALUMINUM("aluminum", 0xC9D0D8, new String[] { "oreAluminum", "oreAluminium", "ingotAluminum", "ingotAluminium" }),
    URANIUM("uranium", 0x6FE04A, new String[] { "oreUranium", "ingotUranium" }),
    SULFUR("sulfur", 0xD8C24A, new String[] { "oreSulfur", "dustSulfur" }),
    // Wormhole Tech off-world miners
    XENOLITH("xenolith", 0x3FC8B4, null),
    TITANIUM("titanium", 0xC8D2DC, null),
    // Companion programs (not miner drones)
    DEFENSIVE("defensive", 0xFF7A1A, null),
    RESEARCH("research", 0xC9A0FF, null);

    public final String id;
    public final int color;
    /** OreDict output priority list for external-mod miners, or null for built-in / companion programs. */
    public final String[] outputOres;

    DroneProgram(String id, int color, String[] outputOres) {
        this.id = id;
        this.color = color;
        this.outputOres = outputOres;
    }

    public static final DroneProgram[] VALUES = values();
    /** First MINERS entries (0..MINERS-1) are miner programs. */
    public static final int MINERS = 20;
    public static final DroneProgram[] MINER_PROGRAMS;
    static {
        MINER_PROGRAMS = new DroneProgram[MINERS];
        System.arraycopy(VALUES, 0, MINER_PROGRAMS, 0, MINERS);
    }

    public boolean isMiner() { return ordinal() < MINERS; }

    /** True if this program's material exists in the current pack. */
    public boolean isAvailable() {
        if (outputOres == null) return true;
        return !produce().isEmpty();
    }

    /** Produces one unit of this miner program's ore/material, or EMPTY if unavailable/non-miner. */
    public ItemStack produce() {
        switch (this) {
            case NAQUADAH: return new ItemStack(Registration.ITEM_NATURAL_NAQUADAH_ORE);
            case COAL:     return new ItemStack(Blocks.COAL_ORE);
            case IRON:     return new ItemStack(Blocks.IRON_ORE);
            case GOLD:     return new ItemStack(Blocks.GOLD_ORE);
            case REDSTONE: return new ItemStack(Blocks.REDSTONE_ORE);
            case LAPIS:    return new ItemStack(Blocks.LAPIS_ORE);
            case DIAMOND:  return new ItemStack(Blocks.DIAMOND_ORE);
            case QUARTZ:   return new ItemStack(Blocks.QUARTZ_ORE);
            case CHROMIUM: return new ItemStack(Registration.ITEM_CHROMIUM_ORE);
            case XENOLITH: return new ItemStack(Registration.RAW_XENOLITH);
            case TITANIUM: return new ItemStack(Registration.ITEM_TITANIUM_ORE);
            default:
                if (outputOres == null) return ItemStack.EMPTY;
                for (String name : outputOres) {
                    for (ItemStack s : OreDictionary.getOres(name, false)) {
                        if (!s.isEmpty()) {
                            ItemStack out = s.copy();
                            out.setCount(1);
                            if (out.getMetadata() == OreDictionary.WILDCARD_VALUE) out.setItemDamage(0);
                            return out;
                        }
                    }
                }
                return ItemStack.EMPTY;
        }
    }

    /** Lang key of the "works only ..." line for a miner program. */
    public String whereKey() {
        return this == NAQUADAH ? "tooltip.wormholetech.miner_drone.naquadah"
                : this == XENOLITH ? "tooltip.wormholetech.miner_drone.tal_vora"
                : this == TITANIUM ? "tooltip.wormholetech.miner_drone.sel_vora"
                : "tooltip.wormholetech.miner_drone.overworld";
    }

    public static DroneProgram byMeta(int m) { return m >= 0 && m < VALUES.length ? VALUES[m] : NAQUADAH; }
}
