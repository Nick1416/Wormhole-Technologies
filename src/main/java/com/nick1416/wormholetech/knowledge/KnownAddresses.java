package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.stargate.GateNetwork;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;

import java.util.UUID;

/** Persistent, per-player gate addresses. Indices are those of GateNetwork. */
public final class KnownAddresses {
    private KnownAddresses() {}
    /** Preserve a customized threshold from older configs for the one-time migration only. */
    public static int legacyTalVoraResearch = 25;

    public static int legacyIndex(ItemStack s) {
        if (s == null || s.isEmpty()) return -1;
        Item i = s.getItem();
        if (i == Registration.ANCIENT_TABLET) return 0;
        if (i == Registration.DERELICT_COORDINATES) return 1;
        if (i == Registration.INTERGALACTIC_COORDINATES) return GateNetwork.TAL_VORA;
        return -1;
    }

    public static boolean adv(EntityPlayerMP p, String name) {
        if (p.mcServer == null) return false;
        Advancement a = p.mcServer.getAdvancementManager().getAdvancement(new ResourceLocation("wormholetech", name));
        return a != null && p.getAdvancements().getProgress(a).isDone();
    }

    public static boolean supports(boolean network, int i) {
        return i >= 0 && i < GateNetwork.count() && (network || i == 0 || i == 1);
    }

    public static boolean unlock(KnowledgeData d, UUID id, int i) {
        if (i < 0 || i >= GateNetwork.count()) return false;
        NBTTagCompound a = d.addresses(id);
        String key = GateNetwork.KEYS[i];
        if (a.getBoolean(key)) return false;
        a.setBoolean(key, true);
        String tech = tech(i);
        if (tech != null) d.discover(id, tech);
        d.markDirty();
        return true;
    }

    private static String tech(int i) {
        switch (i) {
            case 0: return "p3x_address";
            case 1: return "derelict_address";
            case GateNetwork.TAL_VORA: return "tal_vora_address";
            case GateNetwork.SEL_VORA: return "sel_vora_address";
            case GateNetwork.ELYNDRA: return "elyndra_address";
            case GateNetwork.UTOPIS: return "utopis_address";
            default: return null;
        }
    }

    public static void announce(EntityPlayerMP p, int i) {
        TabletTransmissions.checkNetwork(p, KnowledgeData.get(p.world), true);
        if (i == GateNetwork.TAL_VORA) {
            p.sendMessage(new TextComponentTranslation("message.wormholetech.dialing.talvora_decoded"));
            return;
        }
        String key = i == GateNetwork.ELYNDRA ? "gui.wormholetech.network.far_point"
                : "gui.wormholetech.network.dest." + GateNetwork.KEYS[i];
        p.sendStatusMessage(new TextComponentTranslation("message.wormholetech.dialing.address_decoded",
                new TextComponentTranslation(key)), true);
    }

    /** Restore previous progress and collect existing research, advancement and visit unlocks. */
    public static int update(EntityPlayerMP p, KnowledgeData d) {
        if (p == null || p.world.isRemote) return 0;
        UUID id = p.getUniqueID();
        NBTTagCompound a = d.addresses(id);
        int known = GateNetwork.visitedMask(p);
        boolean migrated = d.addressesMigrated(id);
        boolean echoMigrated = d.echoData(id).getBoolean("AddressEchoMigration");
        if (!migrated) {
            NBTTagCompound visits = d.clueWeb(id).getCompoundTag("Visits");
            for (int i = 0; i < GateNetwork.count(); i++) {
                int planet = planet(i);
                if (planet > 0 && visits.getBoolean(Planets.KEYS[planet])) known |= 1 << i;
            }
            if (adv(p, "p3x_1416") || d.percent(id, Planets.P3X) > 0
                    || d.hasClue(id, "p3x_arrival") || d.echoData(id).getBoolean("VisitedP3X")
                    || d.transmissions(id).getBoolean("p0"))
                known |= 1;
            d.setAddressesMigrated(id);
        }

        if (d.hasTech(id, "p3x_address")) known |= 1;
        if (d.hasTech(id, "derelict_address")) known |= 1 << 1;
        if (d.hasTech(id, "tal_vora_address")) known |= 1 << GateNetwork.TAL_VORA;

        // Preserve addresses earned under the previous rules, once. New discoveries require an Echo.
        NBTTagCompound echoes = d.echoData(id);
        if (!echoes.getBoolean("AddressEchoMigration")) {
            if (adv(p, "guardian_sentinel")) known |= 1 << 1;
            boolean qfm = d.hasTech(id, "quantum_field_modulator") || adv(p, "quantum_field_modulator");
            for (int slot = 0; slot < p.inventory.getSizeInventory() && !qfm; slot++)
                qfm = p.inventory.getStackInSlot(slot).getItem() == Registration.ITEM_QUANTUM_FIELD_MODULATOR;
            if (d.percent(id, Planets.DERELICT) >= legacyTalVoraResearch || qfm)
                known |= 1 << GateNetwork.TAL_VORA;
            echoes.setBoolean("AddressEchoMigration", true);
            d.markDirty();
        }
        if (d.hasTech(id, "sel_vora_address")) known |= 1 << GateNetwork.SEL_VORA;
        if (d.hasTech(id, "elyndra_address")) known |= 1 << GateNetwork.ELYNDRA;
        if (d.hasTech(id, "utopis_address")) known |= 1 << GateNetwork.UTOPIS;

        for (int i = 0; i < GateNetwork.count(); i++) {
            if ((known & (1 << i)) != 0 && unlock(d, id, i)) {
                // The old coordinate items are gone; announce newly learned addresses that replaced them.
                if (migrated && echoMigrated && (i == 1 || i == GateNetwork.TAL_VORA)) {
                    announce(p, i);
                }
            }
        }
        return mask(d, id);
    }

    public static int mask(KnowledgeData d, UUID id) {
        NBTTagCompound a = d.addresses(id);
        int m = 0;
        for (int i = 0; i < GateNetwork.count(); i++)
            if ((i == GateNetwork.HOME || a.getBoolean(GateNetwork.KEYS[i])) && GateNetwork.registered(i))
                m |= 1 << i;
        return m;
    }

    public static int visible(KnowledgeData d, UUID id, boolean network) {
        int m = mask(d, id), out = 0;
        for (int i = 0; i < GateNetwork.count(); i++)
            if ((m & (1 << i)) != 0 && supports(network, i)) out |= 1 << i;
        return out;
    }

    /** Discovered addresses shown by a computer, including those it cannot dial.
     *  Home is always available to Gate Network Computers and is not a discovered address. */
    public static int listed(KnowledgeData d, UUID id, boolean network) {
        int m = mask(d, id);
        if (!network) m &= ~(1 << GateNetwork.HOME);
        return m;
    }

    public static String reachKey(int i) {
        if (i == GateNetwork.TAL_VORA || i == GateNetwork.SEL_VORA)
            return "gui.wormholetech.dialing.out_of_reach.galaxy";
        if (i == GateNetwork.ELYNDRA)
            return "gui.wormholetech.dialing.out_of_reach.elyndra";
        return "gui.wormholetech.dialing.out_of_reach.network";
    }

    private static int planet(int i) {
        switch (i) {
            case 0: return Planets.P3X;
            case 1: return Planets.DERELICT;
            case GateNetwork.TAL_VORA: return Planets.TAL_VORA;
            case GateNetwork.SEL_VORA: return Planets.SEL_VORA;
            case GateNetwork.ELYNDRA: return Planets.ELYNDRA;
            case GateNetwork.UTOPIS: return Planets.UTOPIS;
            default: return -1;
        }
    }
}
