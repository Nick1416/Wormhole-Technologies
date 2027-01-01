package com.nick1416.wormholetech;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/**
 * Forge Configuration for RF rates, lifetimes, and energy costs.
 * Defaults match the pre-0.1.0 hardcoded values (no balance nerfs).
 */
public final class ModConfig {
    private ModConfig() {}

    // Naquadah Generator
    public static int naquadahGeneratorRfPerTick = 5000;
    public static int naquadahGeneratorBuffer = 500_000;
    public static int naquadahGeneratorMaxExtract = 5000;
    public static int naquadahGeneratorLifetimeTicks = 12_000;

    // Stable Wormhole Energy Converter (GeneratorTileEntity)
    public static int stableConverterRfPerTick = 100_000;
    public static int stableConverterBuffer = 10_000_000;
    public static int stableConverterMaxExtract = 100_000;

    // Relativistic Computer (config names kept; the block is now the Chrono Field Generator)
    public static int relativisticComputerUpkeepRfPerTick = 50_000;
    public static int relativisticComputerBuffer = 2_000_000;
    public static int relativisticComputerMaxReceive = 100_000;

    // High Energy Refiner (Aetherius)
    public static int highEnergyRefinerRfPerTick = 100;
    public static int highEnergyRefinerCookTimeTicks = 6_000;
    public static int highEnergyRefinerTitaniumTicks = 100;
    public static int highEnergyRefinerSiliconTicks = 100;
    /** Ticks a full Aetherius lasts while accelerating machines in a Chrono Field Generator. */
    public static int aetheriusDecayTicks = 36_000;
    public static int refinedNaquadahBlockDecayTicks = 12_000;
    /** Percent chance a Synthetic Naquadah Ore block yields 1 Refined Naquadah when mined. */
    public static int syntheticNaquadahRefineChance = 75;
    public static int echoScanTicks = 60;
    public static int echoScanRange = 5;
    public static int highEnergyRefinerBuffer = 1_000_000;
    public static int highEnergyRefinerMaxReceive = 10_000;

    // Wormhole Pad
    public static int wormholePadUpkeepRfPerTick = 50_000;
    public static int wormholePadBuffer = 2_000_000;
    public static int wormholePadMaxReceive = 100_000;
    public static int wormholePadTeleportCooldownTicks = 60;

    // stargate / P3X-1416
    public static boolean stargateEnabled = true;
    public static int p3xDimensionId = -1416;
    public static int derelictDimensionId = -1417;
    public static int talVoraDimensionId = -1418;
    public static double talVoraGravity = 1.15D;
    public static double talVoraFallDamageMultiplier = 1.5D;
    public static int talVoraVillageRegionChunks = 24;
    public static int talVoraVillageChance = 80;
    public static int selVoraDimensionId = -1419;
    public static int elyndraDimensionId = -1420;
    public static int utopisDimensionId = -1421;
    /** Gravity during an Utopis surge; between surges it is normal. */
    public static float utopisGravity = 1.2F;
    public static int utopisSurgeCycleTicks = 6000;   // one surge somewhere in every 5 minutes
    public static int utopisSurgeMinTicks = 600;      // 30 s
    public static int utopisSurgeMaxTicks = 1800;     // 90 s
    public static int p3xHydrothermalSpringChance = 10; // 1 in N chunks, 0 = off
    // Chrono Field Generator (the former Relativistic Computer block)
    public static int chronoFieldRfPerBlockPerTick = 10_000;
    public static int chronoFieldExtraTicks = 1;
    public static float utopisFallDamageMultiplier = 1.5F;
    public static double selVoraGravity = 0.85D;
    public static double selVoraFallDamageMultiplier = 0.6D;
    public static int selVoraOutpostRegionChunks = 20;
    public static int selVoraOutpostChance = 75;
    public static int selVoraMiningSiteRegionChunks = 6;  // one site per 6x6 chunks...
    public static int selVoraMiningSiteChance = 65;       // ...with this % chance
    public static int voraniMiningDronesPerSite = 3;
    public static int voraniMiningDroneSpawnWeight = 6;   // natural respawn at sites, 0 = off
    public static double voraniMiningDroneDamage = 3.0D;
    // Overworld Pressurizer minerals
    public static int chromiumOreVeinsPerChunk = 6;
    public static int chromiumOreVeinSize = 9;
    public static int chromiumOreMinY = 0;
    public static int chromiumOreMaxY = 48;
    public static boolean aluminumOreGenerationEnabled = true;
    public static int aluminumOreVeinsPerChunk = 6;
    public static int aluminumOreVeinSize = 8;
    public static int aluminumOreMinY = 20;
    public static int aluminumOreMaxY = 75;

    // Disruptor
    public static int disruptorRange = 6;
    public static int disruptorCooldownTicks = 10;
    public static int disruptorDurability = 64;
    public static int disruptorWear = 1;

    // Quantum Assembly Chamber
    public static int quantumAssemblyRfPerTick = 500;
    public static int quantumAssemblyBuffer = 2_000_000;
    public static int quantumAssemblyMaxReceive = 50_000;

    // Naquadah Reactor (mid-tier fuelable power)
    public static int naquadahReactorRfPerTick = 20_000;
    public static int naquadahReactorBuffer = 4_000_000;
    public static int naquadahReactorMaxExtract = 40_000;
    public static int naquadahReactorBurnTicks = 1_200;
    public static int regolithCrawlerSpawnWeight = 30;
    public static int derelictModulatorRoomChance = 384;
    public static int derelictRoomChance = 7;
    public static int derelictSpawnIntervalTicks = 100;
    public static int derelictCrawlerCap = 10;
    public static int dialingComputerRfPerTickSetting = -1; // -1: half the Relativistic Computer upkeep
    public static int dialingComputerBuffer = 1_000_000;
    public static int dialingComputerMaxReceive = 100_000;
    public static int p3xNaquadahOreVeinsPerChunk = 11;
    public static int p3xNaquadahOreVeinSizeMin = 4;
    public static int p3xNaquadahOreVeinSize = 8;   // max vein size
    public static int p3xNaquadahOreMinY = 5;
    public static int p3xNaquadahOreMaxY = 80;
    public static int p3xSurfaceOreClusterChance = 3; // 1 in N chunks, 0 = off
    public static int p3xCrystalsPerChunk = 3;
    public static int p3xSpireChance = 6;            // 1 in N chunks, 0 = off
    public static int p3xObeliskChance = 40;         // 1 in N chunks, 0 = off
    public static int p3xTempleChance = 60;          // 1 in N chunks, 0 = off
    public static int p3xTempleChestChance = 2;      // 1 in N temples get a chest
    public static int droneModulatorRange = 64;
    public static int droneChargeTicks = 12000;   // 10 min away from a modulator
    public static int repositoryResearchTicks = 180000; // 2.5 h to fully research a planet
    public static int repositoryResearchRange = 8;
    public static int minerDroneTicksPerItem = 400;    // 20 s per ore
    public static int xenolithOreVeinsPerChunk = 23;
    public static int xenolithDroneSpawnWeight = 5;     // 0 = off
    public static int emeraldDroneSpawnWeight = 50;     // 0 = off
    public static boolean p3xDustStorms = true;
    public static int p3xDustStormClearTicks = 36_000;   // average clear spell
    public static int p3xDustStormDurationTicks = 6_000; // average storm length
    public static int p3xCrystalCaveChance = 80;         // 1 in N chunks, 0 = off
    public static int p3xNightPatrolIntervalTicks = 1_200; // 0 = off
    public static int p3xGuardianTempleChance = 400;     // 1 in N chunks, 0 = off
    public static int p3xPrysmianOreVeinsPerChunk = 1;
    public static int p3xPrysmianOreVeinSize = 8;
    public static int p3xPrysmianOreMaxY = 16;

    /** Reads an int; if it still holds the previous default, moves it to the new default. */
    private static int migrated(Configuration cfg, String cat, String key, int def, int oldDef, int min, int max, String comment) {
        return migrated(cfg, cat, key, def, new int[] { oldDef }, min, max, comment);
    }

    /** Same, for a setting whose default has changed more than once. */
    private static int migrated(Configuration cfg, String cat, String key, int def, int[] oldDefs, int min, int max, String comment) {
        net.minecraftforge.common.config.Property p = cfg.get(cat, key, def, comment, min, max);
        for (int old : oldDefs) if (p.getInt() == old) p.set(def);
        return Math.max(min, Math.min(max, p.getInt()));
    }

    /** Dialing Computer upkeep per tick while the wormhole is open. */
    public static int dialingComputerRfPerTick() {
        return dialingComputerRfPerTickSetting >= 0 ? dialingComputerRfPerTickSetting
                : Math.max(0, relativisticComputerUpkeepRfPerTick / 2);
    }

    public static void load(File file) {
        Configuration cfg = new Configuration(file);
        cfg.load();

        final String gen = "generators";
        naquadahGeneratorRfPerTick = cfg.getInt("naquadahGeneratorRfPerTick", gen, 5000, 0, Integer.MAX_VALUE,
                "Naquadah Generator RF generated per tick");
        naquadahGeneratorBuffer = cfg.getInt("naquadahGeneratorBuffer", gen, 500_000, 1, Integer.MAX_VALUE,
                "Naquadah Generator internal RF buffer");
        naquadahGeneratorMaxExtract = cfg.getInt("naquadahGeneratorMaxExtract", gen, 5000, 0, Integer.MAX_VALUE,
                "Naquadah Generator max RF extract per tick");
        naquadahGeneratorLifetimeTicks = cfg.getInt("naquadahGeneratorLifetimeTicks", gen, 12_000, 1, Integer.MAX_VALUE,
                "Naquadah Generator lifetime in ticks (20 ticks = 1 s; 12000 = 10 min, 72000 = 60 min)");

        stableConverterRfPerTick = cfg.getInt("stableConverterRfPerTick", gen, 100_000, 0, Integer.MAX_VALUE,
                "Wormhole Energy Converter RF per tick while connected to a wormhole");
        stableConverterBuffer = cfg.getInt("stableConverterBuffer", gen, 10_000_000, 1, Integer.MAX_VALUE,
                "Stable Converter internal RF buffer");
        stableConverterMaxExtract = cfg.getInt("stableConverterMaxExtract", gen, 100_000, 0, Integer.MAX_VALUE,
                "Stable Converter max RF extract per tick");

        final String late = "late_game";
        relativisticComputerUpkeepRfPerTick = cfg.getInt("relativisticComputerUpkeepRfPerTick", late, 50_000, 0, Integer.MAX_VALUE,
                "Base RF for the Dialing Computer upkeep: open wormholes cost half of this per tick (unless dialingComputerRfPerTick is set)");
        relativisticComputerBuffer = cfg.getInt("relativisticComputerBuffer", late, 2_000_000, 1, Integer.MAX_VALUE,
                "Chrono Field Generator RF buffer");
        relativisticComputerMaxReceive = cfg.getInt("relativisticComputerMaxReceive", late, 100_000, 0, Integer.MAX_VALUE,
                "Chrono Field Generator max RF receive per tick");
        chronoFieldRfPerBlockPerTick = cfg.getInt("chronoFieldRfPerBlockPerTick", late, 10_000, 0, Integer.MAX_VALUE,
                "Chrono Field Generator RF per tick for each adjacent machine it speeds up");
        chronoFieldExtraTicks = cfg.getInt("chronoFieldExtraTicks", late, 1, 1, 9,
                "Extra ticks per tick the Chrono Field Generator gives each adjacent machine (1 = twice as fast)");

        highEnergyRefinerRfPerTick = cfg.getInt("highEnergyRefinerRfPerTick", late, 100, 0, Integer.MAX_VALUE,
                "High Energy Refiner RF consumed per tick while refining");
        // Migrate the old 1-hour, 30-minute and 15-minute defaults; custom values are left alone.
        highEnergyRefinerCookTimeTicks = migrated(cfg, late, "highEnergyRefinerCookTimeTicks", 6_000, new int[] { 72_000, 36_000, 18_000 }, 1, Integer.MAX_VALUE,
                "High Energy Refiner Compressed Naquadah -> Aetherius time in ticks (20 ticks = 1 s; 6000 = 5 min)");
        highEnergyRefinerTitaniumTicks = migrated(cfg, late, "highEnergyRefinerTitaniumTicks", 100, 200, 1, Integer.MAX_VALUE,
                "High Energy Refiner ticks to turn one silicon into a Titanium Ingot (20 ticks = 1 s; 100 = 5 s)");
        highEnergyRefinerSiliconTicks = migrated(cfg, late, "highEnergyRefinerSiliconTicks", 100, 200, 1, Integer.MAX_VALUE,
                "High Energy Refiner ticks to turn one sand into Silicon (20 ticks = 1 s; 100 = 5 s)");
        aetheriusDecayTicks = cfg.getInt("aetheriusDecayTicks", late, 36_000, 20, Integer.MAX_VALUE,
                "Ticks a full Aetherius lasts in a Chrono Field Generator while it accelerates machines (lost at zero)");
        highEnergyRefinerBuffer = cfg.getInt("highEnergyRefinerBuffer", late, 1_000_000, 1, Integer.MAX_VALUE,
                "High Energy Refiner RF buffer");
        highEnergyRefinerMaxReceive = cfg.getInt("highEnergyRefinerMaxReceive", late, 10_000, 0, Integer.MAX_VALUE,
                "High Energy Refiner max RF receive per tick");

        refinedNaquadahBlockDecayTicks = cfg.getInt("refinedNaquadahBlockDecayTicks", "wormhole_connection", 12_000, 1,
                Integer.MAX_VALUE, "Game ticks one Block of Refined Naquadah keeps a wormhole connection open "
                        + "(Duplicators, Energy Converter) before it becomes an Unstable Block of Naquadah (20 ticks = 1 s; 12000 = 10 min)");

        // Forge does not mark a config as changed when only a comment changes; refresh the old wording.
        boolean refreshSyntheticComment = false;
        try {
            if (file.isFile()) {
                String raw = new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                refreshSyntheticComment = raw.contains("drops 1 Refined Naquadah when mined or blown up")
                        || raw.contains("Silk Touch drops the ore itself");
            }
        } catch (java.io.IOException ignored) {
            // The normal Forge config handling still applies.
        }
        syntheticNaquadahRefineChance = cfg.getInt("syntheticNaquadahRefineChance", "synthetic_naquadah", 75, 0, 100,
                "Percent chance a Synthetic Naquadah Ore block drops 1 Refined Naquadah when mined (otherwise nothing)");

        echoScanTicks = cfg.getInt("echoScanTicks", "echoes", 60, 1, 1200,
                "Ticks the player must hold right-click with the Digital Tablet to decode an Echo (20 ticks = 1 second)");
        echoScanRange = cfg.getInt("echoScanRange", "echoes", 5, 1, 16,
                "Distance in blocks from an Echo source within which the Digital Tablet can scan it");

        final String sg = "stargate";
        if (cfg.hasKey(sg, "talVoraAddressResearch")) {
            com.nick1416.wormholetech.knowledge.KnownAddresses.legacyTalVoraResearch =
                    Math.max(1, Math.min(100, cfg.getCategory(sg).get("talVoraAddressResearch").getInt(25)));
            cfg.getCategory(sg).remove("talVoraAddressResearch");
        }
        stargateEnabled = cfg.getBoolean("stargateEnabled", sg, true,
                "Titanium gate + Dialing Computer + the P3X-1416 dimension. Accepts any oredict blockTitanium or Reinforced Gate Frame");
        p3xDimensionId = cfg.getInt("p3xDimensionId", sg, -1416, Integer.MIN_VALUE, Integer.MAX_VALUE,
                "Dimension ID of P3X-1416. Keep it stable once a world uses it; must not clash with another mod");
        derelictDimensionId = cfg.getInt("derelictDimensionId", sg, -1417, Integer.MIN_VALUE, Integer.MAX_VALUE,
                "Dimension ID of the derelict vessel (second gate address). Keep it stable once a world uses it; must not clash with another mod");
        net.minecraftforge.common.config.Property modRoom = cfg.get(sg, "derelictModulatorRoomChance", 384,
                "1 in N ship chunks is a modulator room with a Giant Emerald Sentinel (384 = twice as common as nether fortresses, which are 1 in 768; 0 = off)",
                0, 1_000_000);
        if (modRoom.getInt() == 770) modRoom.set(384); // migrate the old default
        talVoraDimensionId = cfg.getInt("talVoraDimensionId", sg, -1418, Integer.MIN_VALUE, Integer.MAX_VALUE,
                "Dimension ID of Tal'Vora (Intergalactic Coordinates). Keep it stable once a world uses it; must not clash with another mod");
        talVoraGravity = cfg.getFloat("talVoraGravity", sg, 1.15F, 1.0F, 1.2F,
                "Gravity on Tal'Vora relative to normal (1.15 = jumps ~1.07 blocks instead of 1.25, faster falls; capped at 1.2 so one-block steps stay jumpable)");
        talVoraFallDamageMultiplier = cfg.getFloat("talVoraFallDamageMultiplier", sg, 1.5F, 1.0F, 10.0F,
                "Fall damage multiplier on Tal'Vora");
        net.minecraftforge.common.config.Property vr = cfg.get(sg, "talVoraVillageRegionChunks", 24,
                "Tal'Vora is split into square regions of this many chunks; each may hold one alien village", 8, 1000);
        if (vr.getInt() == 40) vr.set(24); // migrate the old default
        talVoraVillageRegionChunks = Math.max(8, Math.min(1000, vr.getInt()));
        net.minecraftforge.common.config.Property vc = cfg.get(sg, "talVoraVillageChance", 80,
                "Percent chance that a Tal'Vora region holds an alien village (0 = none)", 0, 100);
        if (vc.getInt() == 50 || vc.getInt() == 65) vc.set(80); // migrate the old default
        talVoraVillageChance = Math.max(0, Math.min(100, vc.getInt()));
        utopisDimensionId = cfg.getInt("utopisDimensionId", sg, -1421, Integer.MIN_VALUE, Integer.MAX_VALUE,
                "Dimension ID of Utopis, the forbidden city world. Keep it stable; must not clash with another mod");
        // values above 1.2 (the old constant 1.4) are clamped: they stopped one-block jumps
        utopisGravity = cfg.getFloat("utopisGravity", sg, 1.2F, 1.0F, 1.2F,
                "Gravity on Utopis during a gravity surge, relative to normal (between surges it is normal). Capped at 1.2 so one-block steps stay jumpable");
        utopisSurgeCycleTicks = cfg.getInt("utopisSurgeCycleTicks", sg, 6000, 200, 1_000_000,
                "Utopis has one gravity surge at a random moment in every window of this many ticks (6000 = 5 min)");
        utopisSurgeMinTicks = cfg.getInt("utopisSurgeMinTicks", sg, 600, 20, 1_000_000, "Shortest Utopis gravity surge in ticks (600 = 30 s)");
        utopisSurgeMaxTicks = cfg.getInt("utopisSurgeMaxTicks", sg, 1800, 20, 1_000_000, "Longest Utopis gravity surge in ticks (1800 = 90 s)");
        utopisFallDamageMultiplier = cfg.getFloat("utopisFallDamageMultiplier", sg, 1.5F, 1.0F, 3.0F, "Fall damage multiplier on Utopis during a gravity surge");
        p3xHydrothermalSpringChance = cfg.getInt("p3xHydrothermalSpringChance", sg, 10, 0, 100000,
                "1 in N chunks on P3X-1416 try to place a small Hydrothermal Fluid spring on flat ground (0 = off)");
        elyndraDimensionId = cfg.getInt("elyndraDimensionId", sg, -1420, Integer.MIN_VALUE, Integer.MAX_VALUE,
                "Dimension ID of Elyndra, the far-away home world of the gate builders. Keep it stable; must not clash with another mod");
        selVoraDimensionId = cfg.getInt("selVoraDimensionId", sg, -1419, Integer.MIN_VALUE, Integer.MAX_VALUE,
                "Dimension ID of Sel'Vora, Tal'Vora's moon. Keep it stable once a world uses it; must not clash with another mod");
        selVoraGravity = cfg.getFloat("selVoraGravity", sg, 0.85F, 0.5F, 1.0F,
                "Gravity on Sel'Vora relative to normal (0.85 = higher, floatier jumps)");
        selVoraFallDamageMultiplier = cfg.getFloat("selVoraFallDamageMultiplier", sg, 0.6F, 0.0F, 1.0F,
                "Fall damage multiplier on Sel'Vora");
        selVoraOutpostRegionChunks = cfg.getInt("selVoraOutpostRegionChunks", sg, 20, 6, 1000,
                "Sel'Vora is split into square regions of this many chunks; each may hold one Vorani research outpost");
        quantumAssemblyRfPerTick = cfg.getInt("quantumAssemblyRfPerTick", gen, 500, 0, Integer.MAX_VALUE,
                "Base RF/t consumed by the Quantum Assembly Chamber while assembling (default 500)");
        quantumAssemblyBuffer = cfg.getInt("quantumAssemblyBuffer", gen, 2_000_000, 1, Integer.MAX_VALUE,
                "Quantum Assembly Chamber RF buffer (default 2000000)");
        quantumAssemblyMaxReceive = cfg.getInt("quantumAssemblyMaxReceive", gen, 50_000, 0, Integer.MAX_VALUE,
                "Quantum Assembly Chamber max RF/t received (default 50000)");

        naquadahReactorRfPerTick = cfg.getInt("naquadahReactorRfPerTick", gen, 20_000, 0, Integer.MAX_VALUE,
                "RF/t produced by the Naquadah Reactor while burning Refined Naquadah (default 20000)");
        naquadahReactorBuffer = cfg.getInt("naquadahReactorBuffer", gen, 4_000_000, 1, Integer.MAX_VALUE,
                "Naquadah Reactor RF buffer (default 4000000)");
        naquadahReactorMaxExtract = cfg.getInt("naquadahReactorMaxExtract", gen, 40_000, 0, Integer.MAX_VALUE,
                "Naquadah Reactor max RF/t pushed per side (default 40000)");
        naquadahReactorBurnTicks = cfg.getInt("naquadahReactorBurnTicks", gen, 1_200, 20, Integer.MAX_VALUE,
                "Ticks one Refined Naquadah ingot burns in the Naquadah Reactor (default 1200 = 60 s; blocks last 9x)");
        selVoraOutpostChance = cfg.getInt("selVoraOutpostChance", sg, 75, 0, 100,
                "Percent chance that a Sel'Vora region holds a research outpost (0 = none)");
        selVoraMiningSiteRegionChunks = cfg.getInt("selVoraMiningSiteRegionChunks", sg, 6, 3, 64,
                "Sel'Vora has at most one Vorani mining site per square region of this many chunks");
        selVoraMiningSiteChance = cfg.getInt("selVoraMiningSiteChance", sg, 65, 0, 100,
                "Percent of those regions that get a mining site (0 = none)");
        voraniMiningDronesPerSite = cfg.getInt("voraniMiningDronesPerSite", sg, 3, 0, 16,
                "Vorani Mining Drones placed at each new mining site (natural spawns refill a site up to one more)");
        voraniMiningDroneSpawnWeight = cfg.getInt("voraniMiningDroneSpawnWeight", sg, 6, 0, 1000,
                "Spawn weight of Vorani Mining Drones at Sel'Vora mining sites (0 = only the ones placed with the site)");
        voraniMiningDroneDamage = cfg.get(sg, "voraniMiningDroneDamage", 3.0D,
                "Damage per zap when a provoked Vorani Mining Drone defends itself (half-hearts)", 0.0D, 100.0D).getDouble();
        regolithCrawlerSpawnWeight = cfg.getInt("regolithCrawlerSpawnWeight", sg, 30, 0, 1000,
                "Spawn weight of the hostile Regolith Crawler on Sel'Vora (never inside outposts; 0 = off)");
        derelictModulatorRoomChance = Math.max(0, Math.min(1_000_000, modRoom.getInt()));
        derelictRoomChance = cfg.getInt("derelictRoomChance", sg, 7, 0, 1000,
                "1 in N ship chunks is an open room (half of them with a chest; 0 = maze only)");
        derelictSpawnIntervalTicks = cfg.getInt("derelictSpawnIntervalTicks", sg, 100, 0, 1_000_000,
                "Every N ticks each player on the derelict vessel gets up to 2 extra crawlers (drones/wisps) nearby (0 = off)");
        derelictCrawlerCap = cfg.getInt("derelictCrawlerCap", sg, 10, 0, 200,
                "Extra crawler spawning stops while this many hostile mobs are within 32 blocks of the player");
        dialingComputerRfPerTickSetting = cfg.getInt("dialingComputerRfPerTick", sg, -1, -1, Integer.MAX_VALUE,
                "Dialing Computer RF per tick while the wormhole is open (-1 = half of relativisticComputerUpkeepRfPerTick, 25,000 by default)");
        dialingComputerBuffer = cfg.getInt("dialingComputerBuffer", sg, 1_000_000, 1, Integer.MAX_VALUE, "Dialing Computer RF buffer");
        dialingComputerMaxReceive = cfg.getInt("dialingComputerMaxReceive", sg, 100_000, 0, Integer.MAX_VALUE,
                "Dialing Computer max RF receive per tick");
        // Ore defaults changed with the natural Naquadah Ore (PR "P3X exotic"): migrate untouched old defaults.
        p3xNaquadahOreVeinsPerChunk = migrated(cfg, sg, "p3xNaquadahOreVeinsPerChunk", 11, 8, 0, 64,
                "Natural Naquadah Ore veins per chunk on P3X-1416 (no ore is added to any other dimension)");
        p3xNaquadahOreVeinSizeMin = cfg.getInt("p3xNaquadahOreVeinSizeMin", sg, 4, 1, 32,
                "Smallest Natural Naquadah Ore vein on P3X-1416 (blocks)");
        p3xNaquadahOreVeinSize = migrated(cfg, sg, "p3xNaquadahOreVeinSize", 8, 6, 1, 32,
                "Largest Natural Naquadah Ore vein on P3X-1416 (blocks)");
        p3xNaquadahOreMinY = cfg.getInt("p3xNaquadahOreMinY", sg, 5, 1, 255, "Lowest Y for Naquadah ore on P3X-1416");
        p3xNaquadahOreMaxY = migrated(cfg, sg, "p3xNaquadahOreMaxY", 80, 64, 1, 255, "Highest Y for Naquadah ore on P3X-1416");
        p3xSurfaceOreClusterChance = cfg.getInt("p3xSurfaceOreClusterChance", sg, 3, 0, 1000,
                "1 in N chunks on P3X-1416 get a small exposed Naquadah Ore cluster on the surface (0 = off)");
        p3xCrystalsPerChunk = cfg.getInt("p3xCrystalsPerChunk", sg, 3, 0, 64,
                "Naquadah Crystal placement attempts per chunk on P3X-1416 (surface + caves)");
        p3xSpireChance = cfg.getInt("p3xSpireChance", sg, 6, 0, 1000, "1 in N chunks on P3X-1416 get a rock spire (0 = off)");
        p3xObeliskChance = cfg.getInt("p3xObeliskChance", sg, 40, 0, 10000,
                "1 in N chunks on P3X-1416 get an Ancient Stone obelisk/ruin (0 = off)");
        p3xTempleChance = migrated(cfg, sg, "p3xTempleChance", 60, 150, 0, 100000,
                "1 in N chunks on P3X-1416 get a small ancient temple (0 = off)");
        p3xTempleChestChance = cfg.getInt("p3xTempleChestChance", sg, 2, 0, 1000,
                "1 in N temples contain a loot chest (0 = never)");
        droneModulatorRange = cfg.getInt("droneModulatorRange", sg, 64, 1, 1024,
                "Active Xenolith drones only work within this many blocks of a free (placed or unlocked) Quantum Field Modulator in the same dimension.");
        droneChargeTicks = cfg.getInt("droneChargeTicks", sg, 12000, 20, 1728000,
                "Ticks an active Xenolith drone keeps working away from a Quantum Field Modulator (12000 = 10 min). Near one it recharges to full in 10 s.");
        repositoryResearchTicks = cfg.getInt("repositoryResearchTicks", sg, 180000, 20, 17280000,
                "Ticks a charged Research drone near a Repository of Knowledge needs to take a planet from 0 to 100% knowledge (180000 = 2.5 h).");
        repositoryResearchRange = cfg.getInt("repositoryResearchRange", sg, 8, 1, 64,
                "A Research drone must be within this many blocks of a Repository of Knowledge to study the planet.");
        minerDroneTicksPerItem = cfg.getInt("minerDroneTicksPerItem", sg, 400, 1, 72000,
                "Ticks a Miner Drone needs per ore it puts into the adjacent storage (400 = one every 20 s). No power needed.");
        xenolithOreVeinsPerChunk = migrated(cfg, sg, "xenolithOreVeinsPerChunk", 23, new int[] { 5, 8, 10 }, 0, 64,
                "Xenolith Ore veins (size 9, like iron) per Tal'Vora chunk, from y 12 up to just under the sand (0 = off).");
        xenolithDroneSpawnWeight = cfg.getInt("xenolithDroneSpawnWeight", sg, 5, 0, 1000,
                "Spawn weight of the harmless Xenolith Drone over Tal'Vora (0 = off). At most 2 drones within 96 blocks.");
        emeraldDroneSpawnWeight = migrated(cfg, sg, "emeraldDroneSpawnWeight", 50, new int[] { 6, 20 }, 0, 1000,
                "Spawn weight of Emerald Drones on the P3X-1416 surface (vanilla zombies are 100; 0 = off). Groups of 1-2. Needs a restart");
        p3xDustStorms = cfg.getBoolean("p3xDustStorms", sg, true,
                "Dust storms on P3X-1416 (its own weather cycle; dense haze, drones more aggressive). Off = always clear");
        p3xDustStormClearTicks = cfg.getInt("p3xDustStormClearTicks", sg, 36_000, 200, 10_000_000,
                "Average ticks between P3X-1416 dust storms (actual: 50%-150% of this)");
        p3xDustStormDurationTicks = cfg.getInt("p3xDustStormDurationTicks", sg, 6_000, 200, 10_000_000,
                "Average length of a P3X-1416 dust storm in ticks (actual: 50%-150% of this)");
        p3xCrystalCaveChance = cfg.getInt("p3xCrystalCaveChance", sg, 80, 0, 100000,
                "1 in N chunks on P3X-1416 get an underground crystal cave (0 = off)");
        p3xNightPatrolIntervalTicks = cfg.getInt("p3xNightPatrolIntervalTicks", sg, 1_200, 0, 1_000_000,
                "At night, every N ticks each player on P3X-1416 has a 1 in 2 chance of an Emerald Drone patrol (2-4 drones) "
                        + "arriving 24-40 blocks away, capped at 6 drones nearby (0 = off)");
        p3xGuardianTempleChance = cfg.getInt("p3xGuardianTempleChance", sg, 400, 0, 1_000_000,
                "1 in N chunks on P3X-1416 get a guardian temple with an Emerald Sentinel (0 = off)");
        p3xPrysmianOreVeinsPerChunk = cfg.getInt("p3xPrysmianOreVeinsPerChunk", sg, 1, 0, 64,
                "Prysmian Ore veins per chunk on P3X-1416 (vanilla diamond: 1; 0 = off)");
        p3xPrysmianOreVeinSize = cfg.getInt("p3xPrysmianOreVeinSize", sg, 8, 1, 32, "Prysmian Ore vein size (vanilla diamond: 8)");
        p3xPrysmianOreMaxY = cfg.getInt("p3xPrysmianOreMaxY", sg, 16, 1, 255, "Highest Y for Prysmian Ore (lowest is 1)");

        final String minerals = "overworld_minerals";
        chromiumOreVeinsPerChunk = cfg.getInt("chromiumOreVeinsPerChunk", minerals, 6, 0, 64,
                "Chromium Ore veins per newly generated Overworld chunk (0 = only the mesa bonus remains)");
        chromiumOreVeinSize = cfg.getInt("chromiumOreVeinSize", minerals, 9, 1, 32, "Chromium Ore vein size (blocks)");
        chromiumOreMinY = cfg.getInt("chromiumOreMinY", minerals, 0, 0, 255, "Lowest Y for Chromium Ore veins");
        chromiumOreMaxY = cfg.getInt("chromiumOreMaxY", minerals, 48, 0, 255, "Highest Y for Chromium Ore veins (inclusive)");
        if (chromiumOreMaxY < chromiumOreMinY) chromiumOreMaxY = chromiumOreMinY;
        aluminumOreGenerationEnabled = cfg.getBoolean("aluminumOreGenerationEnabled", minerals, true,
                "Generate Thermal Foundation Aluminum Ore in newly generated Overworld chunks; does nothing without Thermal Foundation");
        aluminumOreVeinsPerChunk = cfg.getInt("aluminumOreVeinsPerChunk", minerals, 6, 0, 64,
                "Aluminum Ore veins per newly generated Overworld chunk (0 = off)");
        aluminumOreVeinSize = cfg.getInt("aluminumOreVeinSize", minerals, 8, 1, 32, "Aluminum Ore vein size (blocks)");
        aluminumOreMinY = cfg.getInt("aluminumOreMinY", minerals, 20, 0, 255, "Lowest Y for Aluminum Ore veins");
        aluminumOreMaxY = cfg.getInt("aluminumOreMaxY", minerals, 75, 0, 255, "Highest Y for Aluminum Ore veins (inclusive)");
        if (aluminumOreMaxY < aluminumOreMinY) aluminumOreMaxY = aluminumOreMinY;

        final String disruptor = "disruptor";
        disruptorRange = cfg.getInt("disruptorRange", disruptor, 6, 1, 16, "Range in blocks of the Disruptor's pulse");
        disruptorCooldownTicks = cfg.getInt("disruptorCooldownTicks", disruptor, 10, 0, 1200,
                "Ticks between Disruptor pulses (20 ticks = 1 s)");
        disruptorDurability = cfg.getInt("disruptorDurability", disruptor, 64, 1, 100000,
                "Durability of a new Disruptor");
        disruptorWear = cfg.getInt("disruptorWear", disruptor, 1, 0, 100000,
                "Durability used by each Disruptor pulse");

        final String pads = "wormhole_pads";
        wormholePadUpkeepRfPerTick = cfg.getInt("wormholePadUpkeepRfPerTick", pads, 50_000, 0, Integer.MAX_VALUE,
                "Wormhole Pad RF upkeep per tick while linked");
        wormholePadBuffer = cfg.getInt("wormholePadBuffer", pads, 2_000_000, 1, Integer.MAX_VALUE,
                "Wormhole Pad RF buffer");
        wormholePadMaxReceive = cfg.getInt("wormholePadMaxReceive", pads, 100_000, 0, Integer.MAX_VALUE,
                "Wormhole Pad max RF receive per tick");
        wormholePadTeleportCooldownTicks = cfg.getInt("wormholePadTeleportCooldownTicks", pads, 60, 0, Integer.MAX_VALUE,
                "Cooldown after a pad teleport in ticks");

        if (cfg.hasChanged() || refreshSyntheticComment) {
            cfg.save();
        }
    }
}
