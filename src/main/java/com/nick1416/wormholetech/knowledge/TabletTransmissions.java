package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.item.HardDiamond;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Per-player decoded Guide fragments. Existing progress is restored once; later fragments require scanning Echoes. */
public final class TabletTransmissions {
    private TabletTransmissions() {}

    public static final String[] IDS = { "p2", "p3", "p6", "p9", "p4", "p7", "p0", "p8", "p12", "p13", "p14", "p11", "p10" };

    public static String idOf(String titleKey) {
        String prefix = "gui.wormholetech.tablet.";
        if (titleKey == null || !titleKey.startsWith(prefix) || !titleKey.endsWith(".title")) return "";
        return titleKey.substring(prefix.length(), titleKey.length() - ".title".length());
    }

    public static boolean isUnlocked(NBTTagCompound data, String titleKey) {
        String id = idOf(titleKey);
        if ("intro".equals(id) || "p2".equals(id)) return true;
        return data != null && data.getCompoundTag("Transmissions").getBoolean(id);
    }

    private static boolean adv(EntityPlayerMP p, String id) {
        if (p.mcServer == null) return false;
        Advancement a = p.mcServer.getAdvancementManager().getAdvancement(new ResourceLocation("wormholetech", id));
        return a != null && p.getAdvancements().getProgress(a).isDone();
    }

    private static boolean has(Set<Item> items, Item... wanted) {
        for (Item i : wanted) if (i != null && items.contains(i)) return true;
        return false;
    }

    /** Restore or grant transmissions without a message and sync. */
    public static int update(EntityPlayerMP p, KnowledgeData d) {
        if (p == null || p.world.isRemote) return 0;
        UUID id = p.getUniqueID();
        NBTTagCompound t = d.transmissions(id);
        boolean initialized = d.transmissionsInitialized(id);
        Set<Item> inv = new HashSet<Item>();
        for (int s = 0; s < p.inventory.getSizeInventory(); s++) {
            ItemStack st = p.inventory.getStackInSlot(s);
            if (!st.isEmpty()) inv.add(st.getItem());
        }

        Set<String> earn = new HashSet<String>();
        if (has(inv, Registration.ITEM_NAQUADAH_ORE) || adv(p, "craft_synthetic_ore")) earn.add("p0");

        if (has(inv, Registration.REFINED_NAQUADAH, Registration.ITEM_REFINED_NAQUADAH_BLOCK)
                || adv(p, "refined_naquadah") || d.hasClue(id, "ow_naquadah")) earn.add("p3");

        if (has(inv, Registration.ITEM_NAQUADAH_GENERATOR, Registration.ITEM_NAQUADAH_REACTOR,
                Registration.ITEM_QUANTUM_ASSEMBLY_FRAME, Registration.ITEM_QUANTUM_ASSEMBLY_CONTROLLER)
                || adv(p, "quantum_assembly_chamber") || adv(p, "naquadah_reactor")) earn.add("p4");

        if (has(inv, Registration.QUANTUM_CIRCUIT, HardDiamond.GEM, HardDiamond.PICKAXE, Registration.ITEM_COMPRESSED_NAQUADAH)
                || d.hasClue(id, "ow_chamber") || d.hasClue(id, "ow_aetherius")) earn.add("p6");

        if (has(inv, Registration.ITEM_DIALING_COMPUTER, Registration.ITEM_GATE_NETWORK_COMPUTER)) earn.add("p7");

        boolean travelled = false;
        for (String a : new String[] {"p3x_1416", "derelict_vessel", "tal_vora", "sel_vora", "utopis_address"}) {
            if (!"utopis_address".equals(a) && adv(p, a)) travelled = true;
        }
        for (String c : new String[] {"p3x_arrival", "derelict_arrival", "talvora_arrival", "utopis_arrival", "elyndra_arrival"})
            if (d.hasClue(id, c)) travelled = true;
        if (adv(p, "utopis") || adv(p, "leap_of_faith")) travelled = true;
        if (travelled || has(inv, Registration.ITEM_NAQUADAH_CRYSTAL, Registration.ITEM_WORMHOLE_PAD)
                || adv(p, "naquadah_crystal") || adv(p, "wormhole_pad")) earn.add("p8");

        if (has(inv, Registration.TITANIUM_INGOT, Registration.ITEM_TITANIUM_BLOCK, Registration.ITEM_PRESSURIZER))
            earn.add("p9");

        if (d.hasClue(id, "talvora_arrival") || d.hasClue(id, "selvora_arrival")
                || adv(p, "tal_vora") || adv(p, "sel_vora") || adv(p, "sel_vora_address")) earn.add("p11");

        if (has(inv, Registration.NANITE_CORE, Registration.TIME_DILATED_CHIP, Registration.ITEM_RELATIVISTIC_COMPUTER)
                || d.hasClue(id, "utopis_dilation") || adv(p, "relativistic_computer") || adv(p, "chrono_field_generator"))
            earn.add("p10");

        NBTTagCompound echoes = d.echoData(id);
        if ((earn.contains("p7") || has(inv, Registration.ITEM_HIGH_ENERGY_REFINER) || adv(p, "high_energy_refiner"))
                && !echoes.getBoolean("Gateway")) {
            echoes.setBoolean("Gateway", true);
            d.markDirty();
        }

        // Only the first check after upgrading restores fragments. New milestones make Echoes audible instead.
        if (!initialized) {
            String[] main = {"p3", "p4", "p6", "p7", "p8"};
            for (int i = main.length - 1; i >= 0; i--) {
                if (earn.contains(main[i]) || t.getBoolean(main[i])) {
                    for (int j = 0; j < i; j++) earn.add(main[j]);
                    break;
                }
            }
            if (earn.contains("p11") || earn.contains("p10")) {
                for (String m : main) earn.add(m);
            }
            if (!earn.isEmpty()) earn.add("p0");
            for (String k : IDS) {
                if (!"p2".equals(k) && earn.contains(k)) t.setBoolean(k, true);
            }
            d.setTransmissionsInitialized(id);
            d.markDirty();
        }
        return 0;
    }

    /** Introduce intergalactic travel when the player first learns Tal'Vora's address or obtains a modulator. */
    public static boolean unlockNetwork(EntityPlayerMP p, KnowledgeData d) {
        if (p == null || p.world.isRemote || p instanceof net.minecraftforge.common.util.FakePlayer) return false;
        UUID id = p.getUniqueID();
        NBTTagCompound t = d.transmissions(id);
        if (t.getBoolean("p13")) return false;
        boolean ready = d.addresses(id).getBoolean("tal_vora") || d.hasTech(id, "tal_vora_address")
                || d.hasTech(id, "quantum_field_modulator") || d.hasClue(id, "derelict_qfm")
                || adv(p, "quantum_field_modulator")
                // Preserve the chip and network information for players who already decoded Bent Time.
                || t.getBoolean("p10");
        for (int s = 0; s < p.inventory.getSizeInventory() && !ready; s++)
            ready = p.inventory.getStackInSlot(s).getItem() == Registration.ITEM_QUANTUM_FIELD_MODULATOR;
        if (!ready) ready = p.inventory.getItemStack().getItem() == Registration.ITEM_QUANTUM_FIELD_MODULATOR;
        if (!ready) {
            ResourceLocation name = Registration.ITEM_QUANTUM_FIELD_MODULATOR.getRegistryName();
            if (name != null) ready = d.clueWeb(id).getCompoundTag("Seen").getBoolean("item:" + name);
        }
        if (!ready) return false;
        // Restore older progress before granting this fragment.
        if (!d.transmissionsInitialized(id)) update(p, d);
        t.setBoolean("p13", true);
        d.markDirty();
        return true;
    }

    public static boolean checkNetwork(EntityPlayerMP p, KnowledgeData d, boolean notify) {
        if (!unlockNetwork(p, d)) return false;
        ClueWeb.update(p, d);
        if (notify) {
            if (TabletEchoes.combining()) return true;
            p.sendMessage(new TextComponentTranslation("message.wormholetech.echo.decoded",
                    new TextComponentTranslation("gui.wormholetech.tablet.p13.title")));
            sync(p, d);
        }
        return true;
    }

    public static void sync(EntityPlayerMP p, KnowledgeData d) {
        if (p instanceof net.minecraftforge.common.util.FakePlayer) return;
        com.nick1416.wormholetech.mode.ModeNetwork.CHANNEL.sendTo(
                new KnowledgeMessage(d.clientView(p.getUniqueID()), KnowledgeMessage.MODE_SYNC_ONLY), p);
        TabletEchoes.rememberSync(p, d.clientView(p.getUniqueID()));
    }

    public static void unlockAll(KnowledgeData d, UUID id) {
        NBTTagCompound t = d.transmissions(id);
        for (String k : IDS) t.setBoolean(k, true);
        d.setTransmissionsInitialized(id);
        d.echoData(id).setTag("Sources", new net.minecraft.nbt.NBTTagList());
        d.markDirty();
    }
}
