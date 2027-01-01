package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.fluid.HydrothermalFluid;
import com.nick1416.wormholetech.item.HardDiamond;
import com.nick1416.wormholetech.mode.ModeNetwork;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.UUID;

/** Every 5 s: note the planet the player stands on, Ancient Technology, and Digital Tablet field clues. */
@Mod.EventBusSubscriber(modid = WormholeTech.MODID)
public final class KnowledgeEvents {
    private KnowledgeEvents() {}
    public static final String[] TECH = { "quantum_field_modulator", "nanite_core" };

    static int techOf(Item i) {
        if (i == Registration.ITEM_QUANTUM_FIELD_MODULATOR) return 0;
        if (i == Registration.NANITE_CORE) return 1;
        return -1;
    }

    /** Explicitly unlock a single clue for a player, notifying them on the action bar if new. */
    public static void unlockClue(EntityPlayer p, String clueId) {
        if (p == null || p.world.isRemote || !(p instanceof EntityPlayerMP)) return;
        KnowledgeData d = KnowledgeData.get(p.world);
        if (d.unlockClue(p.getUniqueID(), clueId)) {
            ClueWeb.update(p, d);
            notifyNewNote((EntityPlayerMP) p, d);
        }
    }

    public static void notifyNewNote(EntityPlayerMP p, KnowledgeData d) {
        if (TabletEchoes.combining()) return;
        p.sendStatusMessage(new TextComponentTranslation("message.wormholetech.tablet.new_note"), true);
        ModeNetwork.CHANNEL.sendTo(new KnowledgeMessage(d.clientView(p.getUniqueID()), KnowledgeMessage.MODE_SYNC_ONLY), p);
    }

    /** Address reveals driven by research percent (also used by /wormholetech research). */
    public static void checkUnlocks(EntityPlayer p, KnowledgeData d) {
        UUID id = p.getUniqueID();
        boolean newClue = false;
        // Tal'Vora research past 50% reveals the moon's gate address (once)
        if (d.percent(id, Planets.TAL_VORA) > 50 && com.nick1416.wormholetech.world.ModDimensions.isSelVoraRegistered()) {
            if (d.discover(id, "sel_vora_address")) d.findPlanet(id, Planets.SEL_VORA);
            if (d.unlockClue(id, "selvora_arrival")) newClue = true;
            grant(p, "sel_vora_address"); // idempotent; also covers players who unlocked it before this advancement existed
        }
        // P3X-1416 research past 50% reveals the far address of Elyndra (once, silently: it appears on the map)
        if (d.percent(id, Planets.P3X) >= 50 && com.nick1416.wormholetech.world.ModDimensions.isElyndraRegistered()) {
            if (d.discover(id, "elyndra_address")) d.findPlanet(id, Planets.ELYNDRA);
            if (d.unlockClue(id, "p3x_elyndra_lead")) newClue = true;
            grant(p, "elyndra_address");
        }
        // Derelict vessel research >= 50% reveals the address of Utopis (the drones' homeworld)
        if (d.percent(id, Planets.DERELICT) >= 50 && com.nick1416.wormholetech.world.ModDimensions.isUtopisRegistered()) {
            if (d.discover(id, "utopis_address")) d.findPlanet(id, Planets.UTOPIS);
            if (d.unlockClue(id, "derelict_utopis_lead")) newClue = true;
            grant(p, "utopis_address");
        }
        if (newClue && p instanceof EntityPlayerMP) {
            ClueWeb.update(p, d);
            notifyNewNote((EntityPlayerMP) p, d);
        }
    }

    /** Scan current dimension, research milestones, and inventory for Digital Tablet clue unlocks. */
    public static boolean scanPlayer(EntityPlayerMP p, KnowledgeData d) {
        UUID id = p.getUniqueID();
        boolean anyNew = false;

        int planet = Planets.indexOf(p.world.provider.getDimension());
        if (planet >= 0) {
            d.findPlanet(id, planet);
            if (planet == Planets.P3X) anyNew |= d.unlockClue(id, "p3x_arrival");
            else if (planet == Planets.DERELICT) anyNew |= d.unlockClue(id, "derelict_arrival");
            else if (planet == Planets.TAL_VORA) anyNew |= d.unlockClue(id, "talvora_arrival");
            else if (planet == Planets.SEL_VORA) anyNew |= d.unlockClue(id, "selvora_arrival");
            else if (planet == Planets.UTOPIS) anyNew |= d.unlockClue(id, "utopis_arrival");
            else if (planet == Planets.ELYNDRA) anyNew |= d.unlockClue(id, "elyndra_arrival");
        }

        // Address milestones already discovered in older saves
        if (d.hasTech(id, "elyndra_address")) anyNew |= d.unlockClue(id, "p3x_elyndra_lead");
        if (d.hasTech(id, "utopis_address")) anyNew |= d.unlockClue(id, "derelict_utopis_lead");
        if (d.hasTech(id, "sel_vora_address")) anyNew |= d.unlockClue(id, "selvora_arrival");

        for (int s = 0; s < p.inventory.getSizeInventory(); s++) {
            ItemStack st = p.inventory.getStackInSlot(s);
            if (st.isEmpty()) continue;
            Item item = st.getItem();

            int t = techOf(item);
            if (t >= 0 && d.discover(id, TECH[t])) {
                if (!TabletEchoes.combining()) p.sendStatusMessage(new TextComponentTranslation("message.wormholetech.knowledge.discovered",
                        new TextComponentTranslation("gui.wormholetech.repository.tech." + TECH[t])), true);
            }

            if (item == Registration.REFINED_NAQUADAH) {
                anyNew |= d.unlockClue(id, "ow_naquadah");
            } else if (item == Registration.QUANTUM_CIRCUIT) {
                anyNew |= d.unlockClue(id, "ow_chamber");
            } else if (item == HardDiamond.GEM || item == HardDiamond.PICKAXE || item == Registration.AETHERIUS) {
                anyNew |= d.unlockClue(id, "ow_aetherius");
            } else if (item == Registration.ITEM_QUANTUM_FIELD_MODULATOR) {
                anyNew |= d.unlockClue(id, "derelict_qfm");
            } else if (item == Registration.NEUTRONIUM_INGOT || item == Registration.NEUTRONIUM_SUPERCONDUCTOR) {
                anyNew |= d.unlockClue(id, "selvora_superconductor");
            } else if (item == Registration.NANITE_CORE || item == Registration.TIME_DILATED_CHIP
                    || item == Registration.ITEM_RELATIVISTIC_COMPUTER) {
                anyNew |= d.unlockClue(id, "utopis_dilation");
            } else if (item == Registration.ITEM_REPOSITORY) {
                d.linkRepo(id);
            }

            // Check Hydrothermal Fluid container / bucket
            FluidStack fs = FluidUtil.getFluidContained(st);
            if (fs != null && fs.getFluid() != null && HydrothermalFluid.NAME.equals(fs.getFluid().getName())) {
                anyNew |= d.unlockClue(id, "p3x_hydrothermal");
            }
        }
        if (planet == Planets.P3X && !d.echoData(id).getBoolean("VisitedP3X")) {
            d.echoData(id).setBoolean("VisitedP3X", true);
            d.markDirty();
        }
        TabletTransmissions.update(p, d);
        if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            KnownAddresses.update(p, d);
            anyNew |= TabletEchoes.discoverCity(p, d);
            TabletEchoes.progression(p, d);
            anyNew |= TabletTransmissions.checkNetwork(p, d, true);
        }
        anyNew |= ClueWeb.update(p, d);
        return anyNew;
    }

    private static void grant(EntityPlayer p, String id) {
        if (p instanceof EntityPlayerMP)
            com.nick1416.wormholetech.stargate.StargateTravel.grant((EntityPlayerMP) p, new net.minecraft.util.ResourceLocation(com.nick1416.wormholetech.WormholeTech.MODID, id));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP) || p.ticksExisted % 100 != 0) return;
        EntityPlayerMP mp = (EntityPlayerMP) p;
        KnowledgeData d = KnowledgeData.get(mp.world);
        boolean anyNew = scanPlayer(mp, d);
        checkUnlocks(mp, d);
        if (anyNew) {
            notifyNewNote(mp, d);
        }
        TabletEchoes.syncIfChanged(mp, d);
    }
}
