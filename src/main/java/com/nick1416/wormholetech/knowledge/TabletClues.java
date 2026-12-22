package com.nick1416.wormholetech.knowledge;

import net.minecraft.nbt.NBTTagCompound;

/**
 * Discovery-driven field notes and clues for the Digital Tablet (Tab 1).
 * Starter clues are always unlocked; the rest unlock per player as they progress.
 */
public final class TabletClues {
    private TabletClues() {}

    public static final class Category {
        public final String id;
        public final String[] clues;
        public Category(String id, String... clues) {
            this.id = id;
            this.clues = clues;
        }
    }

    public static final Category[] CATEGORIES = {
        new Category("overworld",
            "ow_synthetic", "ow_refiner", "ow_assembly",
            "ow_naquadah", "ow_chamber", "ow_aetherius"),
        new Category("p3x_1416",
            "p3x_arrival", "p3x_hydrothermal", "p3x_elyndra_lead"),
        new Category("derelict",
            "derelict_arrival", "derelict_qfm", "derelict_utopis_lead"),
        new Category("vorani",
            "talvora_arrival", "selvora_arrival", "selvora_superconductor"),
        new Category("utopis_elyndra",
            "utopis_arrival", "utopis_console", "utopis_dilation", "elyndra_arrival")
    };

    public static boolean isStarter(String clueId) {
        return "ow_synthetic".equals(clueId)
            || "ow_refiner".equals(clueId)
            || "ow_assembly".equals(clueId);
    }

    public static boolean isUnlocked(NBTTagCompound data, String clueId) {
        if (isStarter(clueId)) return true;
        return data != null && data.getCompoundTag("Clues").getBoolean(clueId);
    }

    public static int unlockedCount(NBTTagCompound data, Category cat) {
        int n = 0;
        for (String c : cat.clues) if (isUnlocked(data, c)) n++;
        return n;
    }

    public static int remainingCount(NBTTagCompound data, Category cat) {
        return cat.clues.length - unlockedCount(data, cat);
    }

    public static int totalUnlocked(NBTTagCompound data) {
        int n = 0;
        for (Category cat : CATEGORIES) n += unlockedCount(data, cat);
        return n;
    }

    public static int totalClues() {
        int n = 0;
        for (Category cat : CATEGORIES) n += cat.clues.length;
        return n;
    }
}
