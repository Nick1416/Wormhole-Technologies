package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.stargate.GateNetwork;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

import java.util.*;

/** Per-player clue web. Definitions stay common; KnowledgeData saves each player's discoveries. */
public final class ClueWeb {
    private ClueWeb() {}

    public static final class Node {
        public final String id, icon, advancement, legacyVisit;
        public final int x, y, planet, gateBit;
        public Acquisition acquired;
        Node(String id, int x, int y, String icon, int planet, String advancement, int gateBit, String legacyVisit) {
            this.id=id; this.x=x; this.y=y; this.icon=icon; this.planet=planet;
            this.advancement=advancement; this.gateBit=gateBit; this.legacyVisit=legacyVisit;
        }
    }
    public static final class Fact {
        public final String id, node, when;
        final String[] legacy;
        Fact(String id, String node, String when, String legacy) {
            this.id=id; this.node=node; this.when=when;
            this.legacy=legacy.isEmpty()?new String[0]:legacy.split(",");
        }
    }
    private static final class Link {
        final String a,b,when;
        Link(String a,String b,String when){this.a=a;this.b=b;this.when=when;}
    }
    public static final Node[] NODES = {
        new Node("matter", 0, 0, "ITEM_NAQUADAH_ORE", 0, "", -1, ""),
        new Node("power", 150, -58, "ITEM_NAQUADAH_GENERATOR", 0, "", -1, ""),
        new Node("refining", 150, 58, "ITEM_HIGH_ENERGY_REFINER", 0, "", -1, ""),
        new Node("assembly", 300, -58, "ITEM_QUANTUM_ASSEMBLY_CONTROLLER", 0, "", -1, ""),
        new Node("aetherius", 1040, 205, "AETHERIUS", 0, "", -1, ""),
        new Node("gate", 450, 0, "ITEM_DIALING_COMPUTER", 0, "", -1, ""),
        new Node("p3x", 600, -65, "ITEM_ANCIENT_STONE", 1, "p3x_1416", 0, "p3x_arrival"),
        new Node("hydro", 600, -195, "ITEM_ASHEN_REGOLITH", 1, "p3x_1416", 0, "p3x_arrival"),
        new Node("derelict", 600, 65, "ITEM_HULL_PLATING", 2, "derelict_vessel", 1, "derelict_arrival"),
        new Node("vorani", 430, 335, "RAW_XENOLITH", 3, "tal_vora", 3, ""),
        new Node("selvora", 585, 335, "NEUTRONIUM_SUPERCONDUCTOR", 4, "sel_vora", 4, ""),
        new Node("utopis", 750, 65, "ITEM_UTOPIS_CONSOLE", 6, "utopis", 6, "utopis_arrival"),
        new Node("time", 900, 125, "TIME_DILATED_CHIP", 0, "", -1, ""),
        new Node("dialing", 565, 0, "ITEM_DIALING_COMPUTER", 0, "", -1, ""),
        new Node("emerald", 300, -135, "VANILLA_EMERALD", 0, "", -1, ""),
        new Node("aluminum", 170, -210, "ALUMINUM_CLUE", 0, "", -1, ""),
        new Node("chromium", 300, -210, "CHROMIUM", 0, "", -1, ""),
        new Node("silicon", 430, -210, "SILICON", 0, "", -1, ""),
        new Node("pressurizer", 300, -295, "ITEM_PRESSURIZER", 0, "", -1, ""),
        new Node("chrono", 900, 205, "ITEM_RELATIVISTIC_COMPUTER", 0, "", -1, ""),
        new Node("elyndra", 1050, 0, "ITEM_ELYNDRA_NAQUADAH_ORE", 5, "leap_of_faith", 5, "elyndra_arrival"),
        new Node("qfm", 430, 140, "ITEM_QUANTUM_FIELD_MODULATOR", 0, "", -1, ""),
        new Node("talvora", 430, 260, "RAW_XENOLITH", 0, "", -1, ""),
        new Node("timechip", 600, 200, "TIME_DILATED_CHIP", 0, "", -1, ""),
        new Node("network", 770, 200, "ITEM_GATE_NETWORK_COMPUTER", 0, "", -1, "")
    };
    public static final Fact[] FACTS = {
        new Fact("matter_craft", "matter", "start", "ow_synthetic"),
        new Fact("matter_mine", "matter", "start", "ow_synthetic"),
        new Fact("matter_more", "matter", "t:p3", "ow_naquadah"),
        new Fact("matter_compress", "matter", "i:ITEM_COMPRESSED_NAQUADAH|i:GEM|i:PICKAXE", ""),
        new Fact("power_generator", "power", "c:ow_naquadah|t:p3|i:ITEM_NAQUADAH_GENERATOR", "ow_synthetic"),
        new Fact("power_fade", "power", "t:p3", "ow_refiner"),
        new Fact("power_refiner", "power", "i:ITEM_NAQUADAH_GENERATOR|i:ITEM_HIGH_ENERGY_REFINER|a:high_energy_refiner", "ow_refiner"),
        new Fact("power_reactor", "power", "i:ITEM_NAQUADAH_REACTOR|a:naquadah_reactor|i:PRYSMIAN|i:ITEM_PRYSMIAN_LOGIC_FRAME|i:ITEM_PRYSMIAN_ORE", ""),
        new Fact("refine_silicon", "refining", "i:ITEM_HIGH_ENERGY_REFINER|a:high_energy_refiner|i:ITEM_NAQUADAH_GENERATOR|i:SILICON|t:p6", ""),
        new Fact("refine_diamond", "refining", "i:GEM|i:PICKAXE|i:ITEM_HIGH_ENERGY_REFINER&x:diamond", ""),
        new Fact("refine_circuits", "refining", "c:ow_chamber", "ow_chamber"),
        new Fact("refine_quartz", "refining", "v:p3x&c:p3x_hydrothermal&i:ITEM_HIGH_ENERGY_REFINER|v:p3x&c:p3x_hydrothermal&a:high_energy_refiner", ""),
        new Fact("assembly_build", "assembly", "i:ITEM_NAQUADAH_GENERATOR|i:ITEM_QUANTUM_ASSEMBLY_FRAME|i:ITEM_QUANTUM_ASSEMBLY_CONTROLLER|a:quantum_assembly_chamber|c:ow_chamber|t:p4", ""),
        new Fact("assembly_frame", "assembly", "t:p4|i:ITEM_QUANTUM_ASSEMBLY_FRAME|a:quantum_assembly_chamber", "ow_assembly"),
        new Fact("assembly_faces", "assembly", "t:p4|i:ITEM_QUANTUM_ASSEMBLY_FRAME|i:ITEM_QUANTUM_ASSEMBLY_CONTROLLER|a:quantum_assembly_chamber|c:ow_chamber", ""),
        new Fact("assembly_control", "assembly", "t:p4|i:ITEM_QUANTUM_ASSEMBLY_CONTROLLER|a:quantum_assembly_chamber|c:ow_chamber", "ow_assembly"),
        new Fact("assembly_diamond", "assembly", "i:GEM|i:PICKAXE", ""),
        new Fact("aetherius_make", "aetherius", "i:TIME_DILATED_CHIP|i:ITEM_GATE_NETWORK_COMPUTER|a:relativistic_computer|i:AETHERIUS|a:aetherius|i:ITEM_RELATIVISTIC_COMPUTER|a:chrono_field_generator", ""),
        new Fact("aetherius_time", "aetherius", "t:p10|i:ITEM_RELATIVISTIC_COMPUTER|a:chrono_field_generator|i:AETHERIUS|a:aetherius|i:TIME_DILATED_CHIP|i:ITEM_GATE_NETWORK_COMPUTER|a:relativistic_computer", ""),
        new Fact("gate_build", "gate", "t:p7|anyv|built:gate", "p3x_arrival,derelict_arrival,talvora_arrival,utopis_arrival,elyndra_arrival"),
        new Fact("gate_dial", "gate", "t:p7|i:ITEM_DIALING_COMPUTER|anyv", ""),
        new Fact("gate_return", "gate", "i:GATE_LOCATOR|k:p3x_address|anyv", ""),
        new Fact("gate_pads", "gate", "i:ITEM_WORMHOLE_PAD|a:wormhole_pad|v:p3x&t:p8&i:ITEM_NAQUADAH_CRYSTAL|v:p3x&t:p8&a:naquadah_crystal", ""),
        new Fact("p3x_builders", "p3x", "v:p3x", "p3x_arrival"),
        new Fact("p3x_vessel", "p3x", "k:derelict_address|t:vessel_echo", ""),
        new Fact("p3x_materials", "p3x", "i:ITEM_NAQUADAH_CRYSTAL|i:ITEM_NATURAL_NAQUADAH_ORE|a:naquadah_crystal|t:p8", "p3x_arrival"),
        new Fact("p3x_research", "p3x", "x:repo|x:researchdrone", ""),
        new Fact("p3x_elyndra", "p3x", "c:p3x_elyndra_lead", "p3x_elyndra_lead"),
        new Fact("hydro_pools", "hydro", "c:p3x_hydrothermal", "p3x_hydrothermal"),
        new Fact("hydro_refine", "hydro", "c:p3x_hydrothermal", ""),
        new Fact("derelict_danger", "derelict", "v:derelict", ""),
        new Fact("derelict_search", "derelict", "v:derelict", ""),
        new Fact("derelict_talvora", "derelict", "v:derelict", ""),
        new Fact("derelict_logs", "derelict", "v:derelict&x:repo", ""),
        new Fact("derelict_modulator", "derelict", "c:derelict_qfm", "derelict_qfm"),
        new Fact("derelict_utopis", "derelict", "c:derelict_utopis_lead", "derelict_utopis_lead"),
        new Fact("vorani_home", "vorani", "x:vorani", ""),
        new Fact("vorani_research", "vorani", "v:vorani&x:repo|v:vorani&x:researchdrone", ""),
        new Fact("vorani_moon", "vorani", "k:sel_vora_address", ""),
        new Fact("vorani_miners", "vorani", "v:selvora|v:vorani&k:sel_vora_address", ""),
        new Fact("selvora_pits", "selvora", "v:selvora", "selvora_arrival"),
        new Fact("selvora_peace", "selvora", "v:selvora&t:p11|v:selvora&r:4|v:selvora&a:miner_drone", ""),
        new Fact("selvora_super", "selvora", "x:neutronium", "selvora_superconductor"),
        new Fact("selvora_storm", "selvora", "k:elyndra_address&x:neutronium", ""),
        new Fact("utopis_gravity", "utopis", "v:utopis", "utopis_arrival"),
        new Fact("utopis_towers", "utopis", "v:utopis&r:6|v:utopis&t:p10|v:utopis&c:utopis_console|v:utopis&x:repo|v:utopis&x:researchdrone", ""),
        new Fact("utopis_archives", "utopis", "c:utopis_console", "utopis_console"),
        new Fact("utopis_droids", "utopis", "c:utopis_console|c:utopis_dilation", "utopis_arrival,utopis_console"),
        new Fact("time_chip", "time", "v:utopis&c:utopis_dilation|v:utopis&c:utopis_console|v:elyndra&c:utopis_dilation", "utopis_dilation"),
        new Fact("time_network", "time", "i:TIME_DILATED_CHIP|i:ITEM_GATE_NETWORK_COMPUTER|a:relativistic_computer|t:p10&i:TIME_DILATED_CHIP", ""),
        new Fact("time_chrono", "time", "t:p10|a:chrono_field_generator", ""),
        new Fact("elyndra_arrival", "elyndra", "v:elyndra", "elyndra_arrival"),
        new Fact("elyndra_sanctuary", "elyndra", "r:5|t:p10|a:ascended_guide", "elyndra_arrival"),
        new Fact("assembly_prysmian", "assembly", "x:pressure|i:QUANTUM_CIRCUIT|i:PRYSMIAN", ""),
        new Fact("chrono_build", "chrono", "t:p10|i:ITEM_RELATIVISTIC_COMPUTER|a:chrono_field_generator|i:TIME_DILATED_CHIP|i:ITEM_GATE_NETWORK_COMPUTER|a:relativistic_computer|i:AETHERIUS|a:aetherius", ""),
        new Fact("p3x_guardian", "p3x", "c:guardian_encounter|a:guardian_sentinel|v:derelict", ""),
        new Fact("p3x_vessel_warning", "p3x", "k:derelict_address|t:vessel_echo|v:derelict", ""),
        new Fact("p3x_vessel_known", "p3x", "k:derelict_address|v:derelict", ""),
        new Fact("derelict_talvora_known", "derelict", "k:tal_vora_address", ""),
        new Fact("derelict_disruptor", "derelict", "t:p12|i:DISRUPTOR", ""),
        new Fact("dialing_open", "dialing", "built:gate", ""),
        new Fact("emerald_grow", "emerald", "x:pressure", ""),
        new Fact("emerald_pressure", "emerald", "x:pressure", ""),
        new Fact("aluminum_find", "aluminum", "x:pressure", ""),
        new Fact("chromium_find", "chromium", "x:pressure", ""),
        new Fact("silicon_refine", "silicon", "x:pressure", ""),
        new Fact("pressurizer_merge", "pressurizer", "x:pressure", ""),
        new Fact("pressurizer_smelt", "pressurizer", "x:pressure", ""),
        new Fact("elyndra_echo", "elyndra", "v:elyndra&t:p10", ""),
        new Fact("qfm_crossing", "qfm", "t:p13", ""),
        new Fact("talvora_distance", "talvora", "x:talvora", ""),
        new Fact("talvora_cities", "talvora", "x:talvora_address", ""),
        new Fact("timechip_make", "timechip", "t:p13", ""),
        new Fact("network_upgrade", "network", "t:p13", ""),
        new Fact("city_spire", "vorani", "c:talvora_city", ""),
        new Fact("city_trade", "vorani", "c:talvora_city|t:p14", ""),
        new Fact("city_nanites", "vorani", "t:p14", ""),
        new Fact("city_moon", "vorani", "t:p14", "")
    };
    private static final Link[] LINKS = {
        new Link("matter", "power", ""),
        new Link("matter", "refining", ""),
        new Link("power", "refining", "f:power_refiner"),
        new Link("power", "assembly", ""),
        new Link("assembly", "gate", "t:p7"),
        new Link("gate", "p3x", "t:p0|k:p3x_address"),
        new Link("gate", "derelict", "v:p3x"),
        new Link("p3x", "hydro", "c:p3x_hydrothermal"),
        new Link("talvora", "vorani", "k:tal_vora_address|i:INTERGALACTIC_COORDINATES"),
        new Link("vorani", "selvora", "k:sel_vora_address"),
        new Link("derelict", "utopis", "c:derelict_utopis_lead"),
        new Link("utopis", "time", "c:utopis_console|c:utopis_dilation"),
        new Link("time", "chrono", "t:p10|i:TIME_DILATED_CHIP|a:relativistic_computer"),
        new Link("chrono", "aetherius", "never"),
        new Link("gate", "dialing", "never"),
        new Link("assembly", "emerald", "never"),
        new Link("emerald", "aluminum", "never"),
        new Link("emerald", "chromium", "never"),
        new Link("emerald", "silicon", "never"),
        new Link("aluminum", "pressurizer", "never"),
        new Link("chromium", "pressurizer", "never"),
        new Link("silicon", "pressurizer", "never"),
        new Link("p3x", "elyndra", "c:p3x_elyndra_lead"),
        new Link("selvora", "elyndra", "f:selvora_storm"),
        new Link("derelict", "qfm", "never"),
        new Link("derelict", "talvora", "never"),
        new Link("qfm", "timechip", "never"),
        new Link("qfm", "network", "never"),
        new Link("talvora", "timechip", "never"),
        new Link("talvora", "network", "never"),
        new Link("timechip", "network", "never")
    };

    static {
        node("matter").acquired = new Acquisition("ITEM_NAQUADAH_ORE,REFINED_NAQUADAH,ITEM_REFINED_NAQUADAH_BLOCK,ITEM_COMPRESSED_NAQUADAH", "craft_synthetic_ore,refined_naquadah", "");
        node("power").acquired = new Acquisition("ITEM_NAQUADAH_GENERATOR,ITEM_NAQUADAH_REACTOR", "naquadah_reactor", "");
        node("refining").acquired = new Acquisition("ITEM_HIGH_ENERGY_REFINER", "high_energy_refiner", "");
        node("assembly").acquired = new Acquisition("ITEM_QUANTUM_ASSEMBLY_CONTROLLER", "quantum_assembly_chamber", "built:assembly");
        node("aetherius").acquired = new Acquisition("AETHERIUS", "aetherius", "");
        node("gate").acquired = new Acquisition("ITEM_DIALING_COMPUTER,ITEM_GATE_NETWORK_COMPUTER,ITEM_ANCIENT_GATE_FRAME", "", "anyv|found:gate|built:gate");
        node("p3x").acquired = new Acquisition("ITEM_ANCIENT_STONE,ITEM_NATURAL_NAQUADAH_ORE,ITEM_NAQUADAH_CRYSTAL", "", "v:p3x");
        node("hydro").acquired = new Acquisition("", "", "c:p3x_hydrothermal|found:hydro");
        node("derelict").acquired = new Acquisition("ITEM_HULL_PLATING,ITEM_MODULATOR_CRADLE,ITEM_QUANTUM_FIELD_MODULATOR", "quantum_field_modulator", "v:derelict");
        node("vorani").acquired = new Acquisition("", "", "x:vorani_met|found:vorani_city");
        node("selvora").acquired = new Acquisition("ITEM_NEUTRONIUM_ORE,NEUTRONIUM_INGOT,NEUTRONIUM_SUPERCONDUCTOR,ITEM_MOON_REGOLITH", "miner_drone", "v:selvora");
        node("utopis").acquired = new Acquisition("ITEM_UTOPIS_CONSOLE", "", "v:utopis|found:utopis");
        node("time").acquired = new Acquisition("TIME_DILATED_CHIP,ITEM_RELATIVISTIC_COMPUTER", "relativistic_computer,chrono_field_generator", "");
        node("dialing").acquired = new Acquisition("ITEM_DIALING_COMPUTER,ITEM_GATE_NETWORK_COMPUTER", "", "built:dialing");
        node("emerald").acquired = new Acquisition("VANILLA_EMERALD,VANILLA_EMERALD_BLOCK", "", "");
        node("aluminum").acquired = new Acquisition("ALUMINUM_CLUE", "", "");
        node("chromium").acquired = new Acquisition("ITEM_CHROMIUM_ORE,CHROMIUM", "", "");
        node("silicon").acquired = new Acquisition("SILICON", "", "");
        node("pressurizer").acquired = new Acquisition("ITEM_PRESSURIZER", "", "built:pressurizer");
        node("chrono").acquired = new Acquisition("ITEM_RELATIVISTIC_COMPUTER", "chrono_field_generator", "");
        node("elyndra").acquired = new Acquisition("ITEM_ELYNDRA_NAQUADAH_ORE", "ascended_guide", "v:elyndra");
        node("qfm").acquired = new Acquisition("ITEM_QUANTUM_FIELD_MODULATOR", "quantum_field_modulator", "");
        node("talvora").acquired = new Acquisition("", "", "v:vorani");
        node("timechip").acquired = new Acquisition("TIME_DILATED_CHIP", "", "");
        node("network").acquired = new Acquisition("ITEM_GATE_NETWORK_COMPUTER", "", "built:network");
    }

    /** Persistent acquisition conditions, independent of whether the topic itself has been decoded. */
    public static final class Acquisition {
        public final String items, advancements, conditions;
        Acquisition(String items,String advancements,String conditions) {
            this.items=items;this.advancements=advancements;this.conditions=conditions;
        }
        boolean matches(Item i) {
            if(i==null || items.isEmpty())return false;
            Item base=i;
            for(String f:items.split(","))if(item(f)==base)return true;
            return false;
        }
    }

    /** Fallback only when the original way of acquiring a node was not recorded. */
    public static String defaultAcquisition(Node n) {
        switch(n.id) {
            case "matter": case "time": return "crafted";
            case "power": case "refining": case "assembly": case "gate": return "built";
            case "aetherius": return "refined";
            case "hydro": return "found";
            case "dialing": case "pressurizer": case "chrono": case "emerald": case "timechip": case "network": return "crafted";
            case "aluminum": case "chromium": return "mined";
            case "silicon": return "refined";
            default: return n.planet>0 ? "visited" : "found";
        }
    }

    private static boolean validMethod(String how) {
        return java.util.Arrays.asList("crafted","built","visited","encountered","found","refined","mined").contains(how);
    }

    /** Older versions labelled most inventory-based and migrated acquisitions as "found". */
    static boolean migrateAcquisitionMethods(KnowledgeData d,UUID id) {
        NBTTagCompound w=d.clueWeb(id);
        if(w.getInteger("AcquisitionMethodVersion")>=1)return false;
        NBTTagCompound a=child(w,"Acquired");
        for(Node n:NODES) if(a.hasKey(n.id)) {
            String how=a.getString(n.id);
            if(!validMethod(how))how=defaultAcquisition(n);
            else if("found".equals(how) && !"hydro".equals(n.id)) {
                boolean discoveredStructure=
                    ("gate".equals(n.id) && w.getCompoundTag("AcquisitionFlags").getBoolean("found:gate"))
                    || ("utopis".equals(n.id) && w.getCompoundTag("AcquisitionFlags").getBoolean("found:utopis")
                        && !w.getCompoundTag("Visits").getBoolean(Planets.KEYS[Planets.UTOPIS]));
                how=discoveredStructure?"found":defaultAcquisition(n);
            }
            a.setString(n.id,how);
            NBTTagCompound details=new NBTTagCompound();
            details.setBoolean("Acquired",true);
            details.setString("Method",how);
            child(w,"AcquisitionDetails").setTag(n.id,details);
        }
        w.setInteger("AcquisitionMethodVersion",1);
        d.markDirty();
        return true;
    }

    public static boolean acquire(KnowledgeData d,UUID id,Node n,String how) {
        migrateAcquisitionMethods(d,id);
        NBTTagCompound w=d.clueWeb(id);
        NBTTagCompound a=child(w,"Acquired");
        if(a.hasKey(n.id))return false;
        switch(n.id) {
            case "aluminum": case "chromium": how="mined";break;
            case "silicon": how="refined";break;
            case "dialing": case "pressurizer": how="built".equals(how)?"built":"crafted";break;
            case "emerald":
                if("refined".equals(how))how="crafted";
                break;
            default: break;
        }
        if(!validMethod(how))how=defaultAcquisition(n);
        a.setString(n.id,how);
        NBTTagCompound details=new NBTTagCompound();
        details.setBoolean("Acquired",true);
        details.setString("Method",how);
        child(w,"AcquisitionDetails").setTag(n.id,details);
        d.markDirty();
        return true;
    }

    /** Classify an item whose origin is unknown, using the nature of that item. */
    static String inferredItem(Node n,Item i) {
        if(n.planet>0)return "found";
        if("gate".equals(n.id) && i==com.nick1416.wormholetech.registry.Registration.ITEM_ANCIENT_GATE_FRAME)return "found";
        if("matter".equals(n.id) && i==com.nick1416.wormholetech.registry.Registration.REFINED_NAQUADAH)return "found";
        return defaultAcquisition(n);
    }

    public static boolean acquireItem(EntityPlayerMP p,ItemStack stack,String how) {
        if(p==null || stack==null || stack.isEmpty())return false;
        KnowledgeData d=KnowledgeData.get(p.world);
        boolean changed=false;
        remember(d.clueWeb(p.getUniqueID()),d,stack);
        FluidStack fs=FluidUtil.getFluidContained(stack);
        for(Node n:NODES) {
            boolean match=("aluminum".equals(n.id)?isAluminum(stack):n.acquired.matches(stack.getItem()))
                || ("hydro".equals(n.id) && com.nick1416.wormholetech.fluid.HydrothermalFluid.is(fs));
            if(match) {
                String method=how;
                if("unknown".equals(how))method=inferredItem(n,stack.getItem());
                if("hydro".equals(n.id) && "built".equals(how))method="found";
                changed|=acquire(d,p.getUniqueID(),n,method);
            }
        }
        return changed;
    }

    public static Node node(String id) {
        for (Node n:NODES) if(n.id.equals(id)) return n;
        return null;
    }
    private static NBTTagCompound child(NBTTagCompound p,String k) {
        if(!p.hasKey(k,10)) p.setTag(k,new NBTTagCompound());
        return p.getCompoundTag(k);
    }
    static void revealTalVoraCities(KnowledgeData d, UUID id) {
        NBTTagCompound w=d.clueWeb(id);
        boolean changed=false;
        for(Fact f:FACTS) {
            if("talvora_cities".equals(f.id)) {
                child(w,"Nodes");child(w,"Facts");
                changed |= unlock(w,f);
                if(!w.getCompoundTag("Nodes").getBoolean("talvora")) {
                    child(w,"Nodes").setBoolean("talvora",true);
                    changed=true;
                }
            }
        }
        if(changed)d.markDirty();
    }

    /** Initialize a player's web, converting the old clue unlocks once. */
    static boolean initialize(NBTTagCompound player, boolean existing) {
        if(player.hasKey("ClueWeb",10)) return false;
        NBTTagCompound w=new NBTTagCompound();
        player.setTag("ClueWeb",w);
        for(String k:new String[]{"Nodes","Facts","ViewedNodes","ViewedFacts","Visits","PendingLegacy","Legacy"})
            w.setTag(k,new NBTTagCompound());
        NBTTagCompound old=player.getCompoundTag("Clues");
        if(existing) {
            NBTTagCompound legacy=old.copy();
            for(TabletClues.Category cat:TabletClues.CATEGORIES)
                for(String c:cat.clues) if(TabletClues.isStarter(c)) legacy.setBoolean(c,true);
            w.setTag("Legacy",legacy.copy());
            // Before this update, Moon Miners could also grant the Vorani clue outside Tal'Vora.
            if(legacy.getBoolean("talvora_arrival") && !player.getCompoundTag("Transmissions").getBoolean("p11"))
                w.getCompoundTag("Visits").setBoolean(Planets.KEYS[Planets.TAL_VORA],true);
            for(Fact f:FACTS) for(String c:f.legacy)
                if(legacy.getBoolean(c)) w.getCompoundTag("PendingLegacy").setBoolean(f.id,true);
            for(Node n:NODES) if(n.planet>0 && !n.legacyVisit.isEmpty() && legacy.getBoolean(n.legacyVisit))
                w.getCompoundTag("Visits").setBoolean(Planets.KEYS[n.planet],true);
        }
        applyLegacy(w);
        for(Fact f:FACTS) if("start".equals(f.when)) unlock(w,f);
        return true;
    }

    static boolean discoverVorani(EntityPlayerMP p,KnowledgeData d) {
        if(p==null || p instanceof net.minecraftforge.common.util.FakePlayer || p.world.isRemote)return false;
        UUID id=p.getUniqueID();
        NBTTagCompound w=d.clueWeb(id);
        if(w.getBoolean("VoraniKnown"))return false;
        boolean met=w.getBoolean("VoraniMet");
        if(!met)for(com.nick1416.wormholetech.talvora.EntityAlienVillager v:p.world.getEntitiesWithinAABB(
                com.nick1416.wormholetech.talvora.EntityAlienVillager.class,p.getEntityBoundingBox().grow(12.0D))) {
            if(v.isEntityAlive() && p.canEntityBeSeen(v)){met=true;break;}
        }
        if(met) {
            w.setBoolean("VoraniMet",true);
            w.setBoolean("VoraniKnown",true);
        } else {
            TabletEchoes.discoverCity(p,d);
            if(d.hasClue(id,"talvora_city") || d.transmissions(id).getBoolean("p14")) {
                w.setBoolean("VoraniKnown",true);
                child(w,"AcquisitionFlags").setBoolean("found:vorani_city",true);
            }
        }
        if(!w.getBoolean("VoraniKnown"))return false;
        d.markDirty();
        return true;
    }

    static void metVorani(EntityPlayerMP p,KnowledgeData d) {
        NBTTagCompound w=d.clueWeb(p.getUniqueID());
        if(!w.getBoolean("VoraniKnown")) {
            w.setBoolean("VoraniMet",true);
            d.markDirty();
        }
        update(p,d);
        syncAcquired(p,d);
    }

    private static boolean allowed(NBTTagCompound w,Node n) {
        if("vorani".equals(n.id))return w.getBoolean("VoraniKnown");
        if(n.planet>0) return w.getCompoundTag("Visits").getBoolean(Planets.KEYS[n.planet]);
        if("time".equals(n.id)) {
            NBTTagCompound v=w.getCompoundTag("Visits");
            return v.getBoolean(Planets.KEYS[Planets.UTOPIS]) || v.getBoolean(Planets.KEYS[Planets.ELYNDRA]);
        }
        return true;
    }
    private static boolean allowedFact(NBTTagCompound w,Fact f) {
        // Neutronium obtained elsewhere should still reveal what to do with it.
        if(("selvora_super".equals(f.id) || "selvora_storm".equals(f.id)) && w.getBoolean("NeutroniumFound")) return true;
        Node n=node(f.node);
        return n!=null && allowed(w,n);
    }
    public static boolean elyndraKnown(NBTTagCompound client) {
        return client.getCompoundTag("Tech").getBoolean("elyndra_address");
    }
    private static boolean unlock(NBTTagCompound w,Fact f) {
        Node n=node(f.node);
        if(n==null || !allowedFact(w,f)) return false;
        NBTTagCompound fs=w.getCompoundTag("Facts");
        if(fs.getBoolean(f.id)) return false;
        if("selvora_super".equals(f.id) && fs.getBoolean("selvora_storm")) return false;
        // Secondary time facts should not reveal the topic before its first fact.
        if("time".equals(n.id) && !"time_chip".equals(f.id) && !fs.getBoolean("time_chip")) return false;
        fs.setBoolean(f.id,true);
        w.getCompoundTag("Nodes").setBoolean(n.id,true);
        return true;
    }
    private static boolean applyLegacy(NBTTagCompound w) {
        NBTTagCompound pending=w.getCompoundTag("PendingLegacy");
        boolean changed=false;
        for(Fact f:FACTS) if(pending.getBoolean(f.id) && allowedFact(w,f)) {
            unlock(w,f);
            w.getCompoundTag("ViewedFacts").setBoolean(f.id,true);
            w.getCompoundTag("ViewedNodes").setBoolean(f.node,true);
            pending.removeTag(f.id);
            changed=true;
        }
        return changed;
    }

    static boolean isAluminum(ItemStack s) {
        if(s==null || s.isEmpty())return false;
        if(com.nick1416.wormholetech.pressurizer.PressurizerRecipe.matches(s,
                com.nick1416.wormholetech.pressurizer.PressurizerRecipe.ALUMINUM))return true;
        if(com.nick1416.wormholetech.pressurizer.PressurizerRecipe.matches(s,new String[]{"oreAluminum","oreAluminium"}))return true;
        net.minecraft.block.state.IBlockState ore=com.nick1416.wormholetech.world.AluminumOreGenerator.aluminumState();
        return ore!=null && s.getItem()==Item.getItemFromBlock(ore.getBlock())
                && s.getMetadata()==ore.getBlock().getMetaFromState(ore);
    }

    public static ItemStack iconStack(Node n) {
        if("aluminum".equals(n.id)) {
            net.minecraft.block.state.IBlockState ore=com.nick1416.wormholetech.world.AluminumOreGenerator.aluminumState();
            if(ore!=null) {
                Item i=Item.getItemFromBlock(ore.getBlock());
                if(i!=net.minecraft.init.Items.AIR)return new ItemStack(i,1,ore.getBlock().getMetaFromState(ore));
            }
            java.util.List<ItemStack> ores=com.nick1416.wormholetech.pressurizer.PressurizerRecipe.stacks(
                    com.nick1416.wormholetech.pressurizer.PressurizerRecipe.ALUMINUM);
            if(!ores.isEmpty()) {
                ItemStack s=ores.get(0);
                s.setCount(1);
                if(s.getMetadata()==net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE)s.setItemDamage(0);
                return s;
            }
            return new ItemStack(net.minecraft.init.Items.IRON_INGOT);
        }
        Item i=item(n.icon);
        return i==null?ItemStack.EMPTY:new ItemStack(i);
    }

    private static void remember(NBTTagCompound w,KnowledgeData d,ItemStack s) {
        if(s==null || s.isEmpty())return;
        Item it=s.getItem();
        NBTTagCompound seen=child(w,"Seen");
        String key=null;
        if(it==com.nick1416.wormholetech.registry.Registration.ITEM_REPOSITORY)key="repo";
        else if(it==com.nick1416.wormholetech.registry.Registration.COMPANION_DRONE && s.getMetadata()==1)key="researchdrone";
        else if(it==net.minecraft.init.Items.DIAMOND)key="diamond";
        else if(isAluminum(s))key="aluminum";
        if(key!=null && !seen.getBoolean(key)){seen.setBoolean(key,true);d.markDirty();}
        ResourceLocation name=it.getRegistryName();
        if(name!=null && ("wormholetech".equals(name.getResourceDomain()) || it==net.minecraft.init.Items.EMERALD)) {
            String k="item:"+name;
            if(!seen.getBoolean(k)){seen.setBoolean(k,true);d.markDirty();}
        }
    }

    private static void rememberFlag(Context c,String key) {
        NBTTagCompound seen=child(c.w,"Seen");
        if(!seen.getBoolean(key)){seen.setBoolean(key,true);c.d.markDirty();}
    }

    private static final Map<String,Item> ITEMS=new HashMap<>();
    public static Item item(String field) {
        if("VANILLA_EMERALD".equals(field))return net.minecraft.init.Items.EMERALD;
        if("VANILLA_EMERALD_BLOCK".equals(field))return Item.getItemFromBlock(net.minecraft.init.Blocks.EMERALD_BLOCK);
        if("ALUMINUM_CLUE".equals(field))return null;
        if(ITEMS.containsKey(field)) return ITEMS.get(field);
        Item found=null;
        for(Class<?> c:new Class<?>[]{com.nick1416.wormholetech.registry.Registration.class,com.nick1416.wormholetech.item.HardDiamond.class}) {
            try {
                Object o=c.getField(field).get(null);
                if(o instanceof Item) {found=(Item)o;break;}
            } catch(ReflectiveOperationException ignored) {}
        }
        if(found!=null) ITEMS.put(field,found);
        return found;
    }

    private static final class Context {
        final EntityPlayerMP p; final KnowledgeData d; final UUID id; final NBTTagCompound w;
        final Set<Item> inv=new HashSet<>();
        Context(EntityPlayerMP p,KnowledgeData d) {
            this.p=p;this.d=d;this.id=p.getUniqueID();this.w=d.clueWeb(id);
            for(int i=0;i<p.inventory.getSizeInventory();i++) {
                ItemStack s=p.inventory.getStackInSlot(i);
                if(!s.isEmpty()) {inv.add(s.getItem());remember(w,d,s);}
            }
        }
        boolean adv(String a) {
            if(p.mcServer==null || a.isEmpty()) return false;
            Advancement adv=p.mcServer.getAdvancementManager().getAdvancement(new ResourceLocation("wormholetech",a));
            return adv!=null && p.getAdvancements().getProgress(adv).isDone();
        }
        boolean test(String expr) {
            if(expr==null || expr.isEmpty() || "start".equals(expr)) return true;
            for(String alt:expr.split("\\|")) {
                boolean all=true;
                for(String term:alt.split("&")) if(!term(term)){all=false;break;}
                if(all) return true;
            }
            return false;
        }
        boolean special(String v) {
            NBTTagCompound seen=w.getCompoundTag("Seen");
            switch(v) {
                case "pressure":
                    return com.nick1416.wormholetech.pressurizer.PressurizerRecipe.hasAluminum()
                        && (d.echoData(id).getBoolean("PressureReady") || d.echoData(id).getBoolean("RefiningReady")
                                || d.transmissions(id).getBoolean("p9"));
                case "repo":
                    if(seen.getBoolean("repo") || d.isRepoLinked(id))return true;
                    return false;
                case "researchdrone":
                    if(seen.getBoolean("researchdrone"))return true;
                    for(com.nick1416.wormholetech.drone.EntityCompanionDrone drone:p.world.getEntitiesWithinAABB(
                            com.nick1416.wormholetech.drone.EntityCompanionDrone.class,p.getEntityBoundingBox().grow(32,16,32))) {
                        if(drone.getMode()==com.nick1416.wormholetech.drone.EntityCompanionDrone.RESEARCH
                                && id.equals(drone.getOwnerId())) {
                            rememberFlag(this,"researchdrone");
                            return true;
                        }
                    }
                    return false;
                case "diamond": case "aluminum": return seen.getBoolean(v);
                case "talvora": return d.addresses(id).getBoolean("tal_vora") || d.hasTech(id, "tal_vora_address")
                        || hereTalVora() || w.getCompoundTag("Visits").getBoolean(Planets.KEYS[Planets.TAL_VORA])
                        || d.hasClue(id,"talvora_arrival") || w.getBoolean("VoraniKnown");
                case "talvora_address": return d.addresses(id).getBoolean("tal_vora") || d.hasTech(id, "tal_vora_address");
                case "vorani": return w.getBoolean("VoraniKnown");
                case "vorani_met": return w.getBoolean("VoraniMet");
                case "neutronium":
                    return d.hasClue(id,"selvora_superconductor") || term("i:ITEM_NEUTRONIUM_ORE")
                            || term("i:NEUTRONIUM_INGOT") || term("i:NEUTRONIUM_SUPERCONDUCTOR");
                default: throw new IllegalArgumentException("Unknown clue condition: x:"+v);
            }
        }
        boolean hereTalVora() {
            int dim=p.world.provider.getDimension();
            return dim!=0 && dim==com.nick1416.wormholetech.ModConfig.talVoraDimensionId;
        }
        boolean term(String t) {
            if("never".equals(t)) return false;
            if("anyv".equals(t)) return !w.getCompoundTag("Visits").hasNoTags();
            int colon=t.indexOf(':');
            if(colon<0) throw new IllegalArgumentException("Unknown clue condition: "+t);
            String k=t.substring(0,colon),v=t.substring(colon+1);
            switch(k) {
                case "c": return d.hasClue(id,v);
                case "t": return d.transmissions(id).getBoolean(v);
                case "a": return adv(v);
                case "i": {
                    Item found=item(v);
                    if(found==null)return false;
                    if(inv.contains(found))return true;
                    ResourceLocation name=found.getRegistryName();
                    return name!=null && w.getCompoundTag("Seen").getBoolean("item:"+name);
                }
                case "x": return special(v);
                case "k": return d.hasTech(id,v);
                case "r": return d.percent(id,Integer.parseInt(v))>0;
                case "f": return w.getCompoundTag("Facts").getBoolean(v);
                case "found": case "built": return w.getCompoundTag("AcquisitionFlags").getBoolean(t);
                case "v": {Node n=node(v);return n!=null && w.getCompoundTag("Visits").getBoolean(Planets.KEYS[n.planet]);}
                default: throw new IllegalArgumentException("Unknown clue condition: "+t);
            }
        }
    }

    public static boolean update(EntityPlayer player,KnowledgeData d) {
        if(!(player instanceof EntityPlayerMP) || player.world.isRemote) return false;
        EntityPlayerMP p=(EntityPlayerMP)player;
        migrateAcquisitionMethods(d,p.getUniqueID());
        Context c=new Context(p,d);
        NBTTagCompound w=c.w, visits=w.getCompoundTag("Visits");
        int here=Planets.indexOf(p.world.provider.getDimension());
        int mask=p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getInteger(GateNetwork.VISITED_TAG);
        boolean changed=false;
        NBTTagCompound legacy=w.getCompoundTag("Legacy");
        for(Node n:NODES) if(n.planet>0) {
            boolean visited=here==n.planet || (mask & (1<<n.gateBit))!=0 || c.adv(n.advancement)
                || (!n.legacyVisit.isEmpty() && legacy.getBoolean(n.legacyVisit));
            String key=Planets.KEYS[n.planet];
            if(visited && !visits.getBoolean(key)){visits.setBoolean(key,true);changed=true;}
        }
        if(migrateFactConditions(w))changed=true;
        if(!w.getBoolean("VoraniKnown") && !w.hasKey("VoraniMigration")) {
            UUID id=p.getUniqueID();
            if("encountered".equals(w.getCompoundTag("Acquired").getString("vorani")))
                w.setBoolean("VoraniMet",true);
            if(d.transmissions(id).getBoolean("p14"))w.setBoolean("VoraniKnown",true);
        }
        discoverVorani(p,d);
        if(!w.hasKey("VoraniMigration")) {
            w.setBoolean("VoraniMigration",true);
            if(!w.getBoolean("VoraniKnown")) {
                child(w,"Nodes").removeTag("vorani");
                child(w,"ViewedNodes").removeTag("vorani");
                child(w,"Acquired").removeTag("vorani");
                child(w,"AcquisitionDetails").removeTag("vorani");
                for(Fact f:FACTS)if("vorani".equals(f.node)) {
                    child(w,"Facts").removeTag(f.id);
                    child(w,"ViewedFacts").removeTag(f.id);
                    child(w,"PendingLegacy").removeTag(f.id);
                }
            }
            changed=true;
        }
        if(!w.getBoolean("NeutroniumFound") && c.special("neutronium")) {
            w.setBoolean("NeutroniumFound",true);
            changed=true;
        }
        if(!w.getBoolean("ElyndraClueMigration")) {
            w.setBoolean("ElyndraClueMigration",true);
            changed=true;
            if(!(d.hasTech(c.id,"elyndra_address") && c.special("neutronium"))) {
                child(w,"Facts").removeTag("selvora_storm");
                child(w,"ViewedFacts").removeTag("selvora_storm");
            }
        }
        if(applyLegacy(w)) changed=true;

        boolean fresh=false;
        // Two passes allow facts that depend on another fact to settle.
        for(int pass=0;pass<2;pass++) for(Fact f:FACTS) {
            if(!w.getCompoundTag("Facts").getBoolean(f.id) && allowedFact(w,f) && c.test(f.when))
                fresh |= unlock(w,f);
        }
        // The full instructions replace the earlier hint.
        if(w.getCompoundTag("Facts").getBoolean("selvora_storm") && w.getCompoundTag("Facts").getBoolean("selvora_super")) {
            child(w,"Facts").removeTag("selvora_super");
            child(w,"ViewedFacts").removeTag("selvora_super");
            changed=true;
        }
        // Backfill existing progress without replacing any method already recorded.
        for(Node n:NODES) {
            if(w.getCompoundTag("Acquired").hasKey(n.id))continue;
            String how=null;
            // Prefer a recorded visit for a planet node discovered by passive scanning.
            if(n.planet>0 && !"hydro".equals(n.id) && !"vorani".equals(n.id) && c.test("v:"+n.id))how="visited";
            if(how==null && !n.acquired.advancements.isEmpty())
                for(String a:n.acquired.advancements.split(","))if(c.adv(a)) {
                    if(java.util.Arrays.asList("craft_synthetic_ore","naquadah_reactor","high_energy_refiner",
                        "quantum_assembly_chamber","relativistic_computer","chrono_field_generator").contains(a))how="crafted";
                    else if("aetherius".equals(a))how="refined";
                    else if("ascended_guide".equals(a))how="encountered";
                    else if("miner_drone".equals(a))how="crafted";
                    else how="found";
                    break;
                }
            if(how==null && "aluminum".equals(n.id) && w.getCompoundTag("Seen").getBoolean("aluminum"))how="mined";
            if(how==null)for(Item i:c.inv)if(n.acquired.matches(i)){
                how=inferredItem(n,i);
                // Passive discovery of a node's associated item without an event: use the node's default.
                if(n.planet<0 || n.planet==0)how=defaultAcquisition(n);
                break;
            }
            if(how==null && "hydro".equals(n.id)) {
                for(int s=0;s<p.inventory.getSizeInventory();s++) {
                    ItemStack stack=p.inventory.getStackInSlot(s);
                    if(!stack.isEmpty() && com.nick1416.wormholetech.fluid.HydrothermalFluid.is(FluidUtil.getFluidContained(stack))) {
                        how="found";break;
                    }
                }
                if(how==null && here==Planets.P3X && nearHydrothermal(p))how="found";
            }
            if(how==null && "talvora".equals(n.id) && c.test("v:vorani"))how="visited";
            if(how==null && "derelict".equals(n.id) && d.hasTech(c.id,"quantum_field_modulator"))how="found";
            if(how==null && "utopis".equals(n.id) && d.hasClue(c.id,"utopis_console"))how="found";
            if(how==null && !n.acquired.conditions.isEmpty()) {
                for(String alt:n.acquired.conditions.split("\\|")) {
                    if(c.test(alt)) {
                        how=alt.startsWith("v:")?"visited":alt.startsWith("built:")?"built":
                            alt.startsWith("found:")?"found":defaultAcquisition(n);
                        break;
                    }
                }
                if("vorani".equals(n.id) && how!=null && c.test("x:vorani_met"))how="encountered";
            }
            if(how==null) {
                // Nearby creatures count as encounters, including creatures seen outside their home world.
                how=ClueAcquisitionEvents.nearbyEncounter(p,n);
            }
            if(how!=null)changed|=acquire(d,c.id,n,how);
        }
        if(!w.getBoolean("AcquisitionInitialized")) {
            w.setBoolean("AcquisitionInitialized",true);
            changed=true;
        }

        NBTTagList links=new NBTTagList();
        NBTTagCompound nodes=w.getCompoundTag("Nodes");
        for(Link l:LINKS) {
            boolean a=nodes.getBoolean(l.a),b=nodes.getBoolean(l.b);
            if(a && b) {
                NBTTagCompound e=new NBTTagCompound();
                e.setString("From",l.a);e.setString("To",l.b);links.appendTag(e);
            } else if(a && !b && c.test(l.when)) {
                Node from=node(l.a),to=node(l.b);
                // Only a direction is sent for an undiscovered destination.
                double dx=to.x-from.x,dy=to.y-from.y,len=Math.sqrt(dx*dx+dy*dy);
                NBTTagCompound e=new NBTTagCompound();
                e.setString("From",l.a);
                e.setInteger("DX",(int)Math.round(dx/len*100));
                e.setInteger("DY",(int)Math.round(dy/len*100));
                links.appendTag(e);
            }
        }
        if(!links.equals(w.getTagList("Links",10))) {w.setTag("Links",links);changed=true;}
        if(changed || fresh) d.markDirty();
        return fresh;
    }

    private static final String[] REGATED = {"matter_compress", "power_reactor", "refine_silicon", "refine_diamond", "refine_quartz", "assembly_build", "assembly_diamond", "aetherius_make", "aetherius_time", "gate_return", "gate_pads", "p3x_vessel", "p3x_research", "hydro_refine", "derelict_talvora", "derelict_logs", "vorani_research", "vorani_miners", "selvora_peace", "selvora_storm", "utopis_towers", "time_network", "elyndra_echo"};

    /** Existing saves must also obey the individual fact conditions. */
    private static boolean migrateFactConditions(NBTTagCompound w) {
        if(w.getInteger("FactConditionVersion")>=1)return false;
        w.setInteger("FactConditionVersion",1);
        NBTTagCompound fs=child(w,"Facts");
        for(String f:REGATED) {
            fs.removeTag(f);
            w.getCompoundTag("PendingLegacy").removeTag(f);
        }
        NBTTagCompound nodes=child(w,"Nodes");
        for(Node n:NODES) {
            boolean any=false;
            for(Fact f:FACTS)if(f.node.equals(n.id) && fs.getBoolean(f.id)){any=true;break;}
            if(!any)nodes.removeTag(n.id);
        }
        return true;
    }

    private static boolean nearHydrothermal(EntityPlayerMP p) {
        net.minecraft.util.math.BlockPos center=p.getPosition();
        net.minecraft.block.Block fluid=com.nick1416.wormholetech.fluid.HydrothermalFluid.block();
        if(fluid==null)return false;
        for(net.minecraft.util.math.BlockPos pos:net.minecraft.util.math.BlockPos.getAllInBox(
                center.add(-4,-2,-4),center.add(4,2,4))) {
            if(p.world.isBlockLoaded(pos) && p.world.getBlockState(pos).getBlock()==fluid)return true;
        }
        return false;
    }

    public static void recordFlag(EntityPlayerMP p,String type,String node) {
        KnowledgeData d=KnowledgeData.get(p.world);
        migrateAcquisitionMethods(d,p.getUniqueID());
        NBTTagCompound flags=child(d.clueWeb(p.getUniqueID()),"AcquisitionFlags");
        String key=type+":"+node;
        if(!flags.getBoolean(key)){flags.setBoolean(key,true);d.markDirty();}
        Node n=node(node);
        if(n!=null && acquire(d,p.getUniqueID(),n,type))syncAcquired(p,d);
    }

    static void syncAcquired(EntityPlayerMP p,KnowledgeData d) {
        if(!(p instanceof net.minecraftforge.common.util.FakePlayer))TabletTransmissions.sync(p,d);
    }

    public static boolean isNew(NBTTagCompound w,String node) {
        if(!w.getCompoundTag("Nodes").getBoolean(node)) return false;
        if(!w.getCompoundTag("ViewedNodes").getBoolean(node)) return true;
        for(Fact f:FACTS) if(f.node.equals(node) && w.getCompoundTag("Facts").getBoolean(f.id)
                && !w.getCompoundTag("ViewedFacts").getBoolean(f.id)) return true;
        return false;
    }
    public static void markViewed(NBTTagCompound w,String node) {
        if(node(node)==null || !w.getCompoundTag("Nodes").getBoolean(node)) return;
        child(w,"ViewedNodes").setBoolean(node,true);
        NBTTagCompound v=child(w,"ViewedFacts");
        for(Fact f:FACTS) if(f.node.equals(node) && w.getCompoundTag("Facts").getBoolean(f.id))
            v.setBoolean(f.id,true);
    }
    static NBTTagCompound client(NBTTagCompound w) {
        NBTTagCompound out=new NBTTagCompound();
        NBTTagCompound acquired=new NBTTagCompound();
        for(Node n:NODES)if(w.getCompoundTag("Nodes").getBoolean(n.id) && w.getCompoundTag("Acquired").hasKey(n.id)) {
            String how=w.getCompoundTag("Acquired").getString(n.id);
            if(w.getInteger("AcquisitionMethodVersion")<1 && (!validMethod(how) || "found".equals(how)))
                how="hydro".equals(n.id)?"found":defaultAcquisition(n);
            acquired.setString(n.id,how);
        }
        out.setTag("Acquired",acquired);
        for(String k:new String[]{"Nodes","Facts","ViewedNodes","ViewedFacts","Links"})
            if(w.hasKey(k)) out.setTag(k,w.getTag(k).copy());
        return out;
    }
}
