package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.assembly.QuantumAssemblyTileEntity;
import com.nick1416.wormholetech.pressurizer.PressurizerRecipe;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.stargate.GateShape;
import com.nick1416.wormholetech.stargate.StargateTravel;
import com.nick1416.wormholetech.stargate.TitaniumFrame;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.SPacketSoundEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Echoes emitted by a player's own machines and by existing structures on other worlds. */
@Mod.EventBusSubscriber(modid = WormholeTech.MODID)
public final class TabletEchoes {
    private TabletEchoes() {}

    public static NBTTagCompound clientData = new NBTTagCompound();
    private static final Map<UUID, Scan> SERVER_SCANS = new HashMap<UUID, Scan>();
    public static Scan clientScan;
    private static final Map<UUID, NBTTagCompound> LAST_SYNC = new HashMap<UUID, NBTTagCompound>();
    private static final int MAX_SOURCES = 32;
    private static final int MAX_DECODE_ROUNDS = 10;
    private static boolean combiningDecode;

    public static final class Target {
        public final String fragment;
        public final BlockPos pos;
        public final int dim;
        public final boolean remote;
        Target(String fragment, BlockPos pos, int dim) {
            this(fragment, pos, dim, false);
        }
        Target(String fragment, BlockPos pos, int dim, boolean remote) {
            this.fragment = fragment;
            this.pos = pos.toImmutable();
            this.dim = dim;
            this.remote = remote;
        }
    }

    public static final class Scan {
        public final Target target;
        public final EnumHand hand;
        public final int duration;
        public int ticks;
        public boolean done;
        Scan(Target target, EnumHand hand, int duration) {
            this.target = target;
            this.hand = hand;
            this.duration = duration;
        }
    }

    private static String builtFragment(Block b) {
        if (b == Registration.NAQUADAH_ORE || b == Registration.REFINED_NAQUADAH_BLOCK) return "p3";
        if (b == Registration.NAQUADAH_GENERATOR) return "p4";
        if (b == Registration.QUANTUM_ASSEMBLY_CONTROLLER) return "p7";
        if (b == Registration.DIALING_COMPUTER || b == Registration.GATE_NETWORK_COMPUTER) return "p0";
        if (b == Registration.PRESSURIZER) return "p11";
        if (b == Registration.RELATIVISTIC_COMPUTER) return "p10";
        return null;
    }

    public static boolean audible(NBTTagCompound data, String fragment) {
        if (data == null || data.getCompoundTag("Transmissions").getBoolean(fragment)) return false;
        NBTTagList list = data.getTagList("EchoSources", 10);
        for (int i = 0; i < list.tagCount(); i++)
            if (fragment.equals(list.getCompoundTagAt(i).getString("Fragment"))) return true;
        return data.getCompoundTag("EchoPlanets").getBoolean(fragment);
    }

    private static boolean hidden(String fragment) {
        return "p9".equals(fragment) && !PressurizerRecipe.hasAluminum();
    }

    static void writeClient(KnowledgeData d, UUID id, NBTTagCompound out) {
        NBTTagCompound e = d.echoData(id);
        NBTTagCompound decoded = d.transmissions(id);
        NBTTagList list = e.getTagList("Sources", 10), active = new NBTTagList();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            String f = s.getString("Fragment");
            if (s.getBoolean("Active") && !decoded.getBoolean(f) && !hidden(f)) active.appendTag(s.copy());
        }
        out.setTag("EchoSources", active);
        NBTTagCompound planets = new NBTTagCompound();
        for (String f : new String[] {"p8", "p9", "p11", "p10"}) {
            if (!decoded.getBoolean(f) && !hidden(f) && planetReady(d, id, f) && visitedPlanet(d, id, f))
                planets.setBoolean(f, true);
        }
        if (!decoded.getBoolean("p14") && d.hasClue(id, "talvora_city")) planets.setBoolean("p14", true);
        for (String f : new String[] {VESSEL_ECHO, TALVORA_ECHO}) {
            int address = VESSEL_ECHO.equals(f) ? 1 : com.nick1416.wormholetech.stargate.GateNetwork.TAL_VORA;
            if (e.getBoolean(addressEchoFlag(f)) && !decoded.getBoolean(f)
                    && !d.addresses(id).getBoolean(com.nick1416.wormholetech.stargate.GateNetwork.KEYS[address]))
                planets.setBoolean(f, true);
        }
        out.setTag("EchoPlanets", planets);
        NBTTagCompound dims = new NBTTagCompound();
        dims.setInteger("p3x", ModConfig.p3xDimensionId);
        dims.setInteger("derelict", ModConfig.derelictDimensionId);
        dims.setInteger("talvora", ModConfig.talVoraDimensionId);
        dims.setInteger("selvora", ModConfig.selVoraDimensionId);
        dims.setInteger("utopis", ModConfig.utopisDimensionId);
        dims.setInteger("elyndra", ModConfig.elyndraDimensionId);
        out.setTag("EchoDims", dims);
        out.setInteger("EchoScanTicks", ModConfig.echoScanTicks);
        out.setInteger("EchoScanRange", ModConfig.echoScanRange);
    }

    /** Planet Echoes require an earlier step: reaching gate technology, and for distant worlds, visiting P3X-1416 or reaching that step. */
    private static boolean planetReady(KnowledgeData d, UUID id, String fragment) {
        NBTTagCompound e = d.echoData(id);
        NBTTagCompound t = d.transmissions(id);
        boolean gateway = e.getBoolean("Gateway") || t.getBoolean("p7") || t.getBoolean("p0");
        if ("p8".equals(fragment)) return gateway;
        return gateway || e.getBoolean("VisitedP3X") || t.getBoolean("p8");
    }

    /** Do not reveal a planet's Echo before the player has been to a world that carries it. */
    private static boolean visitedPlanet(KnowledgeData d, UUID id, String f) {
        switch (f) {
            case "p8": return d.hasClue(id, "p3x_arrival");
            case "p9": return d.hasClue(id, "derelict_arrival");
            case "p11": return d.hasClue(id, "talvora_arrival") || d.hasClue(id, "selvora_arrival");
            case "p10": return d.hasClue(id, "utopis_arrival") || d.hasClue(id, "elyndra_arrival");
            default: return false;
        }
    }

    /** Fragment carried by an existing planetary structure, regardless of whether the player can hear it yet. */
    public static String planetFragment(int dim, IBlockState state, NBTTagCompound data) {
        if (dim == 0 || data == null || !data.hasKey("EchoDims")) return null;
        NBTTagCompound ds = data.getCompoundTag("EchoDims");
        Block b = state.getBlock();
        if (b == Blocks.AIR) return null;
        if (dim == ds.getInteger("p3x")) {
            if (b == Registration.ANCIENT_GATE_FRAME || b == Registration.ANCIENT_STONE) return "p8";
        } else if (dim == ds.getInteger("derelict")) {
            // Vessel addresses and the Disruptor are carried only by their own lingering Echoes.
        } else if (dim == ds.getInteger("talvora")) {
            if (b == Registration.NEUTRONIUM_REACTOR || b == Registration.VORANI_MODULATOR
                    || b == Registration.XENO_LAMP) return "p11";
        } else if (dim == ds.getInteger("selvora")) {
            if (b == Registration.NEUTRONIUM_REACTOR || b == Registration.NEUTRONIUM_ORE
                    || b == Registration.RESEARCH_CONSOLE) return "p11";
        } else if (dim == ds.getInteger("utopis")) {
            if (b == Registration.UTOPIS_CONSOLE) return "p10";
        } else if (dim == ds.getInteger("elyndra")) {
            if (b == Registration.ANCIENT_GATE_FRAME || b == Blocks.QUARTZ_BLOCK) return "p10";
        }
        return null;
    }

    /** Every city's central spire carries the city Echo, including cities generated before this update. */
    private static String cityFragment(int dim, BlockPos pos, IBlockState state, NBTTagCompound data) {
        if (dim == 0 || data == null || !data.hasKey("EchoDims")
                || dim != data.getCompoundTag("EchoDims").getInteger("talvora")) return null;
        if (data.getCompoundTag("Transmissions").getBoolean("p14")) return null;
        Block b = state.getBlock();
        if (b != Registration.XENOLITH && b != Registration.XENOLITH_TILES && b != Registration.XENO_LAMP
                && b != Registration.MODULATOR_CRADLE && b != Registration.NEUTRONIUM_REACTOR
                && b != Registration.VORANI_MODULATOR && b != Blocks.STAINED_HARDENED_CLAY
                && b != Blocks.HARDENED_CLAY && b != Blocks.RED_SANDSTONE && b != Blocks.STAINED_GLASS) return null;
        return com.nick1416.wormholetech.talvora.AlienVillages.isCentralSpire(pos) ? "p14" : null;
    }

    private static String name(Block b) {
        ResourceLocation r = b.getRegistryName();
        return r == null ? "" : r.toString();
    }

    private static boolean sameBlock(NBTTagCompound s, Block current) {
        String stored = s.getString("Block");
        if (stored.equals(name(current))) return true;
        return stored.equals(name(Registration.DIALING_COMPUTER)) && current == Registration.GATE_NETWORK_COMPUTER;
    }

    private static boolean structureComplete(World w, BlockPos pos) {
        Block b = w.getBlockState(pos).getBlock();
        if (b == Registration.QUANTUM_ASSEMBLY_CONTROLLER) {
            if (!w.isAreaLoaded(pos, 3)) return false;
            TileEntity te = w.getTileEntity(pos);
            return te instanceof QuantumAssemblyTileEntity && ((QuantumAssemblyTileEntity) te).validateStructure();
        }
        if (b == Registration.DIALING_COMPUTER || b == Registration.GATE_NETWORK_COMPUTER) {
            for (EnumFacing f : EnumFacing.VALUES) {
                BlockPos n = pos.offset(f);
                if (!w.isAreaLoaded(n, 1)) continue;
                if (TitaniumFrame.isTitanium(w.getBlockState(n))) {
                    GateShape g = GateShape.findFromFrameBlock(w, n, TitaniumFrame::isTitanium);
                    if (g != null) return true;
                }
            }
            return false;
        }
        return true;
    }

    private static NBTTagCompound view(EntityPlayer p) {
        if (p.world.isRemote) return clientData;
        return KnowledgeData.get(p.world).clientView(p.getUniqueID());
    }

    public static String fragmentAt(World w, BlockPos pos, NBTTagCompound data) {
        if (data == null || pos == null || !w.isBlockLoaded(pos)) return null;
        int dim = w.provider.getDimension();
        IBlockState state = w.getBlockState(pos);
        Block b = state.getBlock();
        NBTTagList list = data.getTagList("EchoSources", 10);
        long packed = pos.toLong();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            if (s.getBoolean("Lingering") && s.getInteger("Dim") == dim && s.getLong("Pos") == packed) {
                String f = s.getString("Fragment");
                if (!data.getCompoundTag("Transmissions").getBoolean(f)) return f;
            }
        }
        if (b == Blocks.AIR) return null;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            if (!s.getBoolean("Lingering") && s.getInteger("Dim") == dim && s.getLong("Pos") == packed && sameBlock(s, b)) {
                String f = s.getString("Fragment");
                if (data.getCompoundTag("Transmissions").getBoolean(f)) continue;
                if (w.isRemote) return f;
                if (structureComplete(w, pos)) return f;
            }
        }
        String city = cityFragment(dim, pos, state, data);
        if (city != null) return city;
        String planet = planetFragment(dim, state, data);
        if (planet != null && data.getCompoundTag("EchoPlanets").getBoolean(planet)
                && !data.getCompoundTag("Transmissions").getBoolean(planet)) return planet;
        if (data.hasKey("Addresses") && !data.getCompoundTag("Addresses").getBoolean("p3x")
                && addressSource(w, pos)) return "p0";
        return null;
    }

    /** A completed gate with an adjacent computer, or that computer itself, carries the Discovery Echo. */
    private static boolean addressSource(World w, BlockPos pos) {
        Block b = w.getBlockState(pos).getBlock();
        if (b == Registration.DIALING_COMPUTER || b == Registration.GATE_NETWORK_COMPUTER)
            return structureComplete(w, pos);
        if (!TitaniumFrame.isTitanium(w.getBlockState(pos))) return false;
        for (EnumFacing d : EnumFacing.VALUES) {
            BlockPos n = pos.offset(d);
            if (!w.isBlockLoaded(n)) continue;
            Block nb = w.getBlockState(n).getBlock();
            if ((nb == Registration.DIALING_COMPUTER || nb == Registration.GATE_NETWORK_COMPUTER)
                    && structureComplete(w, n)) return true;
        }
        GateShape g = GateShape.findFromFrameBlock(w, pos, TitaniumFrame::isTitanium);
        if (g == null) return false;
        for (int y = -1; y <= g.height; y++) {
            for (int x = -1; x <= g.width; x++) {
                if (!(y == -1 || y == g.height || x == -1 || x == g.width)) continue;
                BlockPos frame = g.interior(x, y);
                for (EnumFacing d : EnumFacing.VALUES) {
                    BlockPos n = frame.offset(d);
                    if (!w.isBlockLoaded(n)) continue;
                    Block nb = w.getBlockState(n).getBlock();
                    if (nb == Registration.DIALING_COMPUTER || nb == Registration.GATE_NETWORK_COMPUTER) return true;
                }
            }
        }
        return false;
    }

    private static int range(NBTTagCompound data) {
        return data != null && data.hasKey("EchoScanRange") ? Math.max(1, data.getInteger("EchoScanRange")) : ModConfig.echoScanRange;
    }

    private static double boxDistSq(double x, double y, double z, BlockPos b) {
        double dx = Math.max(b.getX() - x, Math.max(0, x - (b.getX() + 1)));
        double dy = Math.max(b.getY() - y, Math.max(0, y - (b.getY() + 1)));
        double dz = Math.max(b.getZ() - z, Math.max(0, z - (b.getZ() + 1)));
        return dx * dx + dy * dy + dz * dz;
    }

    public static double distanceSq(EntityPlayer p, BlockPos b) {
        return Math.min(boxDistSq(p.posX, p.posY, p.posZ, b),
                boxDistSq(p.posX, p.posY + p.getEyeHeight(), p.posZ, b));
    }

    public static boolean inRange(EntityPlayer p, BlockPos b, NBTTagCompound data) {
        int r = range(data);
        return distanceSq(p, b) <= (double) r * r;
    }

    public static BlockPos lookingAt(EntityPlayer p) {
        Vec3d eyes = p.getPositionEyes(1.0F);
        Vec3d look = p.getLook(1.0F);
        RayTraceResult hit = p.world.rayTraceBlocks(eyes, eyes.addVector(look.x * 6.0D, look.y * 6.0D, look.z * 6.0D));
        return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK ? hit.getBlockPos() : null;
    }

    /** Nearest audible Echo, preferring the block under the crosshair. */
    public static Target find(EntityPlayer p, NBTTagCompound data) {
        World w = p.world;
        int dim = w.provider.getDimension();
        BlockPos look = lookingAt(p);
        if (look != null) {
            String f = fragmentAt(w, look, data);
            if (f != null && (inRange(p, look, data) || p.getPositionEyes(1.0F).squareDistanceTo(
                    new Vec3d(look.getX() + 0.5, look.getY() + 0.5, look.getZ() + 0.5)) <= 49.0D))
                return new Target(f, look, dim);
        }
        Target best = null;
        double bestD = Double.MAX_VALUE;
        for (Target t : nearby(p, data, range(data) + 2)) {
            if (!inRange(p, t.pos, data)) continue;
            double d = distanceSq(p, t.pos);
            if (d < bestD) { bestD = d; best = t; }
        }
        return best;
    }

    public static List<Target> nearby(EntityPlayer p, NBTTagCompound data, int radius) {
        List<Target> out = new ArrayList<Target>();
        if (data == null) return out;
        World w = p.world;
        int dim = w.provider.getDimension();
        NBTTagList list = data.getTagList("EchoSources", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            if (s.getInteger("Dim") != dim) continue;
            BlockPos pos = BlockPos.fromLong(s.getLong("Pos"));
            if (distanceSq(p, pos) > (double) radius * radius) continue;
            String f = fragmentAt(w, pos, data);
            if (f != null) out.add(new Target(f, pos, dim));
        }
        if (!data.getCompoundTag("EchoPlanets").hasNoTags() && dim != 0) {
            BlockPos c = p.getPosition();
            Target planet = null, cityTarget = null;
            double best = Double.MAX_VALUE, cityBest = Double.MAX_VALUE;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = -radius; x <= radius; x++)
                for (int y = -radius; y <= radius; y++)
                    for (int z = -radius; z <= radius; z++) {
                        m.setPos(c.getX() + x, c.getY() + y, c.getZ() + z);
                        double d = distanceSq(p, m);
                        if (d >= best || d > (double) radius * radius || !w.isBlockLoaded(m)) continue;
                        IBlockState state = w.getBlockState(m);
                        String city = cityFragment(dim, m, state, data);
                        if (city != null && d < cityBest) {
                            cityBest = d;
                            cityTarget = new Target(city, m.toImmutable(), dim);
                        }
                        String f = planetFragment(dim, state, data);
                        if (f != null && data.getCompoundTag("EchoPlanets").getBoolean(f)
                                && !data.getCompoundTag("Transmissions").getBoolean(f)) {
                            best = d;
                            planet = new Target(f, m.toImmutable(), dim);
                        }
                    }
            if (planet != null) out.add(planet);
            if (cityTarget != null) out.add(cityTarget);
        }
        return out;
    }

    private static void sound(EntityPlayerMP p, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        if (p.connection != null)
            p.connection.sendPacket(new SPacketSoundEffect(sound, SoundCategory.BLOCKS,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, volume, pitch));
    }

    /** Any pending Echo belonging to this player, regardless of where its source is. */
    private static String pendingFragment(NBTTagCompound data) {
        if (data == null) return null;
        for (String f : TabletTransmissions.IDS)
            if (!hidden(f) && audible(data, f)) return f;
        for (String f : new String[] {VESSEL_ECHO, TALVORA_ECHO})
            if (audible(data, f)) return f;
        NBTTagList list = data.getTagList("EchoSources", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            String f = list.getCompoundTagAt(i).getString("Fragment");
            if (!f.isEmpty() && !hidden(f) && audible(data, f)) return f;
        }
        return null;
    }

    /** Starts a scan at a nearby Echo, or anywhere if this player has a pending Echo. */
    public static boolean start(EntityPlayer p, EnumHand hand) {
        if (p.isSpectator()) return false;
        if (!p.world.isRemote && p instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) p;
            KnowledgeData d = KnowledgeData.get(p.world);
            updateProgress(mp, d);
            syncIfChanged(mp, d);
        }
        NBTTagCompound data = view(p);
        Target target = find(p, data);
        if (target == null) {
            String pending = pendingFragment(data);
            if (pending != null)
                target = new Target(pending, p.getPosition(), p.world.provider.getDimension(), true);
        }
        if (target == null) return false;
        int duration = data.hasKey("EchoScanTicks") ? Math.max(1, data.getInteger("EchoScanTicks")) : ModConfig.echoScanTicks;
        Scan scan = new Scan(target, hand, duration);
        if (p.world.isRemote) clientScan = scan;
        else SERVER_SCANS.put(p.getUniqueID(), scan);
        p.setActiveHand(hand);
        return true;
    }

    public static void stop(EntityPlayer p) {
        if (p.world.isRemote) clientScan = null;
        else SERVER_SCANS.remove(p.getUniqueID());
    }

    /** Show a faint-Echo message when directly clicking an as-yet inaudible planetary source. */
    public static void faint(EntityPlayer p, BlockPos pos) {
        faintMessage(p, pos);
    }

    public static boolean faintMessage(EntityPlayer p, BlockPos pos) {
        if (p.world.isRemote || pos == null || !p.world.isBlockLoaded(pos)) return false;
        NBTTagCompound data = view(p);
        String f = planetFragment(p.world.provider.getDimension(), p.world.getBlockState(pos), data);
        if (f != null && !hidden(f) && !data.getCompoundTag("Transmissions").getBoolean(f)
                && !data.getCompoundTag("EchoPlanets").getBoolean(f)) {
            p.sendStatusMessage(new TextComponentTranslation("message.wormholetech.echo.faint"), true);
            return true;
        }
        return false;
    }

    private static void updateProgress(EntityPlayerMP p, KnowledgeData d, java.util.Set<String> decoded,
                                       List<net.minecraft.util.text.ITextComponent> results) {
        UUID id = p.getUniqueID();
        NBTTagCompound before = d.transmissions(id).copy();
        updateProgress(p, d);
        // Include fragments unlocked automatically while re-evaluating progress.
        for (String f : TabletTransmissions.IDS) {
            if ("p13".equals(f) && !before.getBoolean(f) && d.transmissions(id).getBoolean(f) && decoded.add(f))
                results.add(new TextComponentTranslation("gui.wormholetech.tablet." + f + ".title"));
        }
    }

    /** Record the player's current world and inventory before looking for audible Echoes. */
    private static void updateProgress(EntityPlayerMP p, KnowledgeData d) {
        KnowledgeEvents.scanPlayer(p, d);
        KnowledgeEvents.checkUnlocks(p, d);
        refresh(p, d, false);
    }

    public static void recordArrival(EntityPlayerMP p) {
        if (p == null || p instanceof FakePlayer || p.world.isRemote) return;
        KnowledgeData d = KnowledgeData.get(p.world);
        updateProgress(p, d);
        TabletTransmissions.sync(p, d);
    }

    static boolean combining() {
        return combiningDecode;
    }

    private static void complete(EntityPlayerMP p, Scan scan) {
        KnowledgeData d = KnowledgeData.get(p.world);
        UUID id = p.getUniqueID();
        NBTTagCompound t = d.transmissions(id);
        NBTTagCompound beforeClues = d.clueWeb(id).getCompoundTag("Facts").copy();
        java.util.Set<String> decoded = new java.util.HashSet<String>();
        List<net.minecraft.util.text.ITextComponent> results = new ArrayList<net.minecraft.util.text.ITextComponent>();
        boolean talVoraDecoded = false;
        boolean previous = combiningDecode;
        combiningDecode = true;
        try {
            updateProgress(p, d, decoded, results);
            for (int round = 0; round < MAX_DECODE_ROUNDS; round++) {
                boolean first = round == 0;
                refresh(p, d, false);
                int countBefore = decoded.size();
                // Snapshot this player's audible Echoes before decoding, wherever their sources are.
                NBTTagCompound data = d.clientView(id);
                java.util.LinkedHashSet<String> pending = new java.util.LinkedHashSet<String>();
                if (first) pending.add(scan.target.fragment);
                for (String f : TabletTransmissions.IDS)
                    if (!hidden(f) && audible(data, f)) pending.add(f);
                for (int i = 0; i < data.getTagList("EchoSources", 10).tagCount(); i++) {
                    String f = data.getTagList("EchoSources", 10).getCompoundTagAt(i).getString("Fragment");
                    if (!f.isEmpty() && !hidden(f) && audible(data, f)) pending.add(f);
                }

                discoverCity(p, d);
                data = d.clientView(id);
                if (audible(data, "p14")) pending.add("p14");

                for (String f : pending) {
                    int address = -1;
                    if ("p0".equals(f)) {
                        if (!f.equals(scan.target.fragment) || addressSource(p.world, scan.target.pos)
                                || audible(data, "p0")) address = 0;
                    } else if (VESSEL_ECHO.equals(f)) address = 1;
                    else if (TALVORA_ECHO.equals(f)) address = com.nick1416.wormholetech.stargate.GateNetwork.TAL_VORA;

                    boolean decodedAddress = address >= 0 && KnownAddresses.unlock(d, id, address);
                    boolean decodedFragment = !t.getBoolean(f);
                    if (!decodedFragment && !decodedAddress) continue;
                    t.setBoolean(f, true);
                    decoded.add(f);
                    boolean addressOnly = VESSEL_ECHO.equals(f) || TALVORA_ECHO.equals(f);
                    if (decodedFragment && !addressOnly)
                        results.add(new TextComponentTranslation("gui.wormholetech.tablet." + f + ".title"));
                    if (decodedAddress && address == com.nick1416.wormholetech.stargate.GateNetwork.TAL_VORA)
                        talVoraDecoded = true;
                    if (decodedAddress)
                        results.add(new TextComponentTranslation("message.wormholetech.echo.address",
                                new TextComponentTranslation("gui.wormholetech.network.dest."
                                        + com.nick1416.wormholetech.stargate.GateNetwork.KEYS[address])));

                    int dim = scan.target.dim;
                    String c = clue(f, dim);
                    if ((scan.target.remote || !f.equals(scan.target.fragment)) && ("p11".equals(f) || "p10".equals(f))) {
                        // A remote scan grants the clues of the worlds where this Echo could be found.
                        boolean granted = false;
                        if ("p11".equals(f)) {
                            if (d.hasClue(id, "talvora_arrival")) granted = true;
                            if (d.hasClue(id, "selvora_arrival")) {
                                d.unlockClue(id, "selvora_superconductor");
                                granted = true;
                            }
                        } else {
                            if (d.hasClue(id, "utopis_arrival")) {
                                d.unlockClue(id, "utopis_console");
                                granted = true;
                            }
                            if (d.hasClue(id, "elyndra_arrival")) granted = true;
                        }
                        c = granted ? null : c;
                    }
                    if (c != null) d.unlockClue(id, c);
                }
                if (TabletTransmissions.unlockNetwork(p, d)) {
                    decoded.add("p13");
                    results.add(new TextComponentTranslation("gui.wormholetech.tablet.p13.title"));
                }

                if (decoded.size() == countBefore) break;
                NBTTagCompound e = d.echoData(id);
                NBTTagList old = e.getTagList("Sources", 10), keep = new NBTTagList();
                for (int i = 0; i < old.tagCount(); i++)
                    if (!decoded.contains(old.getCompoundTagAt(i).getString("Fragment"))) keep.appendTag(old.getCompoundTagAt(i));
                e.setTag("Sources", keep);
                ClueWeb.update(p, d);
                d.markDirty();
                updateProgress(p, d, decoded, results);
            }
        } finally {
            combiningDecode = previous;
        }
        if (decoded.isEmpty()) {
            refresh(p, d, false);
            return;
        }

        if (talVoraDecoded) {
            if (TabletTransmissions.unlockNetwork(p, d))
                results.add(new TextComponentTranslation("gui.wormholetech.tablet.p13.title"));
            ClueWeb.revealTalVoraCities(d, id);
            // Include the final nodes and their links in the snapshot sent after decoding.
            ClueWeb.update(p, d);
        }
        sortResults(results);
        StargateTravel.grant(p, new ResourceLocation(WormholeTech.MODID, "first_echo"));
        TabletTransmissions.sync(p, d);

        NBTTagCompound afterClues = d.clueWeb(id).getCompoundTag("Facts");
        java.util.LinkedHashSet<String> clueNodes = new java.util.LinkedHashSet<String>();
        for (ClueWeb.Fact fact : ClueWeb.FACTS)
            if (afterClues.getBoolean(fact.id) && !beforeClues.getBoolean(fact.id)) clueNodes.add(fact.node);

        if (!results.isEmpty() || !clueNodes.isEmpty()) {
            net.minecraft.util.text.TextComponentString message = new net.minecraft.util.text.TextComponentString("");
            if (!results.isEmpty()) {
                message.appendSibling(new TextComponentTranslation("message.wormholetech.echo.decoded", join(results)));
            }
            if (!clueNodes.isEmpty()) {
                List<net.minecraft.util.text.ITextComponent> clues = new ArrayList<net.minecraft.util.text.ITextComponent>();
                for (String n : clueNodes)
                    clues.add(new TextComponentTranslation("gui.wormholetech.tablet.web.node." + n));
                if (!results.isEmpty()) message.appendText("; ");
                message.appendSibling(new TextComponentTranslation("message.wormholetech.echo.clues", join(clues)));
            }
            boolean chat = talVoraDecoded || results.size() > 1 || (!clueNodes.isEmpty() && results.size() + clueNodes.size() > 2);
            if (talVoraDecoded) {
                message.appendText(". ");
                message.appendSibling(new TextComponentTranslation("message.wormholetech.echo.talvora_cities"));
            }
            if (chat) p.sendMessage(message);
            else p.sendStatusMessage(message, true);
        }
        if (talVoraDecoded) {
            if (results.isEmpty() && clueNodes.isEmpty())
                p.sendMessage(new TextComponentTranslation("message.wormholetech.echo.talvora_cities"));
            p.sendMessage(new TextComponentTranslation("message.wormholetech.dialing.talvora_decoded"));
        }
        sound(p, scan.target.pos, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, 0.7F, 1.2F);
        particles(p, scan.target.pos, 20);
    }

    /** List decoded fragments in Guide order, keeping each address beside its fragment. */
    private static void sortResults(List<net.minecraft.util.text.ITextComponent> results) {
        List<String> ids = java.util.Arrays.asList(TabletTransmissions.IDS);
        List<java.util.Map.Entry<Integer, net.minecraft.util.text.ITextComponent>> ordered =
                new ArrayList<java.util.Map.Entry<Integer, net.minecraft.util.text.ITextComponent>>();
        int order = ids.size();
        for (net.minecraft.util.text.ITextComponent result : results) {
            if (result instanceof TextComponentTranslation) {
                String f = TabletTransmissions.idOf(((TextComponentTranslation) result).getKey());
                if (ids.contains(f)) order = ids.indexOf(f);
            }
            ordered.add(new java.util.AbstractMap.SimpleEntry<Integer, net.minecraft.util.text.ITextComponent>(order, result));
        }
        java.util.Collections.sort(ordered,
                new java.util.Comparator<java.util.Map.Entry<Integer, net.minecraft.util.text.ITextComponent>>() {
                    @Override
                    public int compare(java.util.Map.Entry<Integer, net.minecraft.util.text.ITextComponent> a,
                                       java.util.Map.Entry<Integer, net.minecraft.util.text.ITextComponent> b) {
                        return Integer.compare(a.getKey(), b.getKey());
                    }
                });
        results.clear();
        for (java.util.Map.Entry<Integer, net.minecraft.util.text.ITextComponent> entry : ordered)
            results.add(entry.getValue());
    }

    private static net.minecraft.util.text.ITextComponent join(List<net.minecraft.util.text.ITextComponent> parts) {
        net.minecraft.util.text.TextComponentString out = new net.minecraft.util.text.TextComponentString("");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) out.appendText(", ");
            out.appendSibling(parts.get(i));
        }
        return out;
    }

    private static String clue(String f, int dim) {
        switch (f) {
            case "p3": return "ow_naquadah";
            case "p4": return "ow_chamber";
            case "p6": return "ow_aetherius";
            case "p7": return "ow_aetherius";
            case "p0": return "ow_aetherius";
            case "p8": return "p3x_hydrothermal";
            case "p11": return dim == ModConfig.selVoraDimensionId ? "selvora_superconductor" : "talvora_arrival";
            case "p10": return dim == ModConfig.elyndraDimensionId ? "elyndra_arrival" : "utopis_console";
            default: return null;
        }
    }

    private static void particles(EntityPlayerMP p, BlockPos pos, int count) {
        if (p.world instanceof WorldServer)
            ((WorldServer) p.world).spawnParticle(p, EnumParticleTypes.END_ROD, false,
                    pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, count, 0.35, 0.3, 0.35, 0.01);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.PlaceEvent event) {
        World w = event.getWorld();
        if (w.isRemote || !(event.getPlayer() instanceof EntityPlayerMP) || event.getPlayer() instanceof FakePlayer) return;
        EntityPlayerMP p = (EntityPlayerMP) event.getPlayer();
        BlockPos pos = event.getPos().toImmutable();
        // Read the actual world block; a cancelled placement never reaches this LOWEST-priority handler.
        Block b = w.getBlockState(pos).getBlock();
        if (b == Blocks.AIR) b = event.getPlacedBlock().getBlock();
        KnowledgeData d = KnowledgeData.get(w);
        UUID id = p.getUniqueID();
        if (!d.transmissionsInitialized(id)) KnowledgeEvents.scanPlayer(p, d);
        String f = builtFragment(b);
        if ("p11".equals(f) && !visitedPlanet(d, p.getUniqueID(), "p11")) f = null;
        NBTTagCompound e = d.echoData(id);
        if (b == Registration.HIGH_ENERGY_REFINER) {
            e.setBoolean("Gateway", true);
            d.markDirty();
        }
        migrateRefining(p, d);
        NBTTagList list = e.getTagList("Sources", 10);
        if (f != null && !d.transmissions(id).getBoolean(f) && !hidden(f)) {
            int dim = w.provider.getDimension();
            boolean exists = false;
            for (int i = list.tagCount() - 1; i >= 0; i--) {
                NBTTagCompound s = list.getCompoundTagAt(i);
                if (s.getInteger("Dim") == dim && s.getLong("Pos") == pos.toLong()) {
                    String existing = s.getString("Fragment");
                    if (s.getBoolean("Lingering") && ("p6".equals(existing) || "p7".equals(existing)
                            || "p8".equals(existing) || "p10".equals(existing) || "p11".equals(existing)
                            || "p12".equals(existing))) {
                        s.setLong("Pos", safePos(pos.up(3)).toLong());
                    } else {
                        exists = true;
                    }
                }
            }
            if (!exists) {
                // The first source for each fragment is the one that emits.
                boolean firstExists = false;
                for (int i = 0; i < list.tagCount(); i++) {
                    NBTTagCompound s = list.getCompoundTagAt(i);
                    if (f.equals(s.getString("Fragment")) && s.getBoolean("Active")) firstExists = true;
                }
                NBTTagCompound s = new NBTTagCompound();
                s.setString("Fragment", f);
                s.setInteger("Dim", dim);
                s.setLong("Pos", pos.toLong());
                s.setString("Block", name(b));
                s.setBoolean("Active", false);
                if (!firstExists || f.equals("p7") || f.equals("p0")) {
                    if (list.tagCount() >= MAX_SOURCES) removeExcess(list, f);
                    list.appendTag(s);
                }
                e.setTag("Sources", list);
                d.markDirty();
            }
        }
        refresh(p, d, true);
        if (b == Registration.REFINED_NAQUADAH_BLOCK || b == Registration.NAQUADAH_GENERATOR
                || b == Registration.HIGH_ENERGY_REFINER || b == Registration.TITANIUM_BLOCK
                || b == Registration.REINFORCED_GATE_FRAME || b == Registration.QUANTUM_ASSEMBLY_CONTROLLER
                || b == Registration.QUANTUM_ASSEMBLY_FRAME) {
            if (b == Registration.REFINED_NAQUADAH_BLOCK || b == Registration.NAQUADAH_GENERATOR
                    || b == Registration.HIGH_ENERGY_REFINER || b == Registration.TITANIUM_BLOCK
                    || b == Registration.REINFORCED_GATE_FRAME) {
                e.setBoolean("RefiningReady", true);
                d.markDirty();
            }
            earlyProgression(p, d);
        }
    }

    public static final String VESSEL_ECHO = "vessel_echo";
    public static final String TALVORA_ECHO = "talvora_echo";
    public static final String DISRUPTOR_ECHO = "p12";

    private static boolean isLingeringAddressOrEvent(String f) {
        return VESSEL_ECHO.equals(f) || TALVORA_ECHO.equals(f) || DISRUPTOR_ECHO.equals(f);
    }

    private static BlockPos safePos(BlockPos pos) {
        return new BlockPos(pos.getX(), Math.max(1, Math.min(254, pos.getY())), pos.getZ());
    }

    /** An Echo that remains at its location, even in air, until the player decodes it. */
    static boolean linger(EntityPlayerMP p, String f, BlockPos at) {
        if (p == null || p instanceof FakePlayer || p.world.isRemote) return false;
        KnowledgeData d = KnowledgeData.get(p.world);
        UUID id = p.getUniqueID();
        if (!d.transmissionsInitialized(id)) KnowledgeEvents.scanPlayer(p, d);
        if (d.transmissions(id).getBoolean(f) || hidden(f)) return false;
        World w = p.world;
        BlockPos pos = safePos(at);
        NBTTagCompound e = d.echoData(id);
        NBTTagList list = e.getTagList("Sources", 10);
        int dim = w.provider.getDimension();
        int count = 0;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            if (f.equals(s.getString("Fragment"))) {
                count++;
                if (s.getBoolean("Lingering") && s.getInteger("Dim") == dim && s.getLong("Pos") == pos.toLong()) return false;
            }
        }
        NBTTagCompound s = new NBTTagCompound();
        s.setString("Fragment", f);
        s.setInteger("Dim", dim);
        s.setLong("Pos", pos.toLong());
        s.setString("Block", w.isBlockLoaded(pos) ? name(w.getBlockState(pos).getBlock()) : "minecraft:air");
        s.setBoolean("Lingering", true);
        s.setBoolean("Active", false);
        if (VESSEL_ECHO.equals(f) || TALVORA_ECHO.equals(f)) {
            e.setBoolean(addressEchoFlag(f), true);
        }
        // Keep a death site and an altar; replace the oldest extra source of the same kind.
        if (count >= 4) {
            for (int i = 0; i < list.tagCount(); i++)
                if (f.equals(list.getCompoundTagAt(i).getString("Fragment"))) { list.removeTag(i); break; }
        } else if (list.tagCount() >= MAX_SOURCES) removeExcess(list, f);
        list.appendTag(s);
        e.setTag("Sources", list);
        d.markDirty();
        refresh(p, d, !combiningDecode);
        if (!combiningDecode) syncIfChanged(p, d);
        return true;
    }

    private static void moveAddressEcho(EntityPlayerMP p, String f, BlockPos at) {
        KnowledgeData d = KnowledgeData.get(p.world);
        UUID id = p.getUniqueID();
        NBTTagCompound e = d.echoData(id);
        e.setBoolean(addressEchoFlag(f), true);
        NBTTagList old = e.getTagList("Sources", 10), keep = new NBTTagList();
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound source = old.getCompoundTagAt(i);
            if (!f.equals(source.getString("Fragment"))) keep.appendTag(source);
        }
        e.setTag("Sources", keep);
        // Handle older saves in which the address remains unknown although its Echo was marked decoded.
        d.transmissions(id).removeTag(f);
        d.markDirty();
        linger(p, f, at);
        if (!inRange(p, safePos(at), d.clientView(id))) linger(p, f, p.getPosition());
    }

    public static void sentinelDefeated(EntityPlayer player, com.nick1416.wormholetech.entity.EntityEmeraldSentinel sentinel) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer || sentinel.world.isRemote) return;
        EntityPlayerMP p = (EntityPlayerMP) player;
        UUID id = p.getUniqueID();
        KnowledgeData d = KnowledgeData.get(p.world);
        d.unlockClue(id, "guardian_encounter");
        d.echoData(id).setBoolean("VesselEchoTriggered", true);
        d.markDirty();
        KnownAddresses.update(p, d);
        recoverAddressEchoes(p, d);
        BlockPos death = sentinel.getPosition();
        if (sentinel.posY < 1 || p.world != sentinel.world) death = p.getPosition();
        NBTTagCompound addresses = d.addresses(id);
        boolean vessel = !addresses.getBoolean(com.nick1416.wormholetech.stargate.GateNetwork.KEYS[1]);
        if (vessel) {
            moveAddressEcho(p, VESSEL_ECHO, death);
            NBTTagCompound data = sentinel.getEntityData();
            if (data.hasKey("WormholeTemple") && p.world == sentinel.world) {
                BlockPos altar = BlockPos.fromLong(data.getLong("WormholeTemple"));
                if (!altar.equals(death)) linger(p, VESSEL_ECHO, altar);
            }
        }
        if (!addresses.getBoolean("tal_vora") && d.echoData(id).getBoolean("TalVoraEchoTriggered"))
            moveAddressEcho(p, TALVORA_ECHO, death);
        ClueWeb.update(p, d);
        TabletTransmissions.sync(p, d);
    }

    private static final class PendingRemoval {
        final EntityPlayerMP player;
        final World world;
        final BlockPos pos;
        PendingRemoval(EntityPlayerMP player, BlockPos pos) {
            this.player = player; this.world = player.world; this.pos = pos.toImmutable();
        }
    }
    private static final List<PendingRemoval> PENDING_REMOVALS = new ArrayList<PendingRemoval>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onModulatorBreak(BlockEvent.BreakEvent event) {
        World w = event.getWorld();
        if (w.isRemote || !(event.getPlayer() instanceof EntityPlayerMP) || event.getPlayer() instanceof FakePlayer) return;
        if (event.getState().getBlock() != Registration.QUANTUM_FIELD_MODULATOR
                || !com.nick1416.wormholetech.derelict.DerelictSpawner.isDerelict(w)) return;
        BlockPos pos = event.getPos();
        for (EnumFacing dir : EnumFacing.VALUES) {
            if (w.getBlockState(pos.offset(dir)).getBlock() == Registration.MODULATOR_CRADLE) {
                // Check after the actual removal so cancelled breaks never release an Echo.
                PENDING_REMOVALS.add(new PendingRemoval((EntityPlayerMP) event.getPlayer(), pos));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING_REMOVALS.isEmpty()) return;
        List<PendingRemoval> pending = new ArrayList<PendingRemoval>(PENDING_REMOVALS);
        PENDING_REMOVALS.clear();
        for (PendingRemoval r : pending) {
            if (r.world.getBlockState(r.pos).getBlock() == Registration.QUANTUM_FIELD_MODULATOR) continue;
            EntityPlayerMP p = r.player;
            KnowledgeData d = KnowledgeData.get(p.world);
            KnownAddresses.update(p, d);
            if (!d.addresses(p.getUniqueID()).getBoolean(
                    com.nick1416.wormholetech.stargate.GateNetwork.KEYS[com.nick1416.wormholetech.stargate.GateNetwork.TAL_VORA]))
                moveAddressEcho(p, TALVORA_ECHO, p.world == r.world ? r.pos : p.getPosition());
        }
    }

    /** Record arrival in a Tal'Vora city and let the client show its spire's Echo. */
    private static boolean refiningItem(ItemStack st) {
        if (st == null || st.isEmpty()) return false;
        net.minecraft.item.Item it = st.getItem();
        if (it == Registration.REFINED_NAQUADAH || it == Registration.ITEM_REFINED_NAQUADAH_BLOCK
                || it == Registration.ITEM_NAQUADAH_GENERATOR || it == Registration.ITEM_NAQUADAH_REACTOR
                || it == Registration.ITEM_HIGH_ENERGY_REFINER || it == Registration.SILICON
                || it == Registration.TITANIUM_INGOT || it == Registration.ITEM_TITANIUM_BLOCK
                || it == Registration.ITEM_REINFORCED_GATE_FRAME || it == Registration.QUANTUM_CIRCUIT
                || it == Registration.ITEM_DIALING_COMPUTER || it == Registration.ITEM_GATE_NETWORK_COMPUTER)
            return true;
        int naquadah = net.minecraftforge.oredict.OreDictionary.getOreID("ingotNaquadah");
        for (int ore : net.minecraftforge.oredict.OreDictionary.getOreIDs(st))
            if (ore == naquadah) return true;
        return false;
    }

    private static void acquired(net.minecraft.entity.player.EntityPlayer player, ItemStack stack) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer || player.world.isRemote) return;
        if (!refiningItem(stack)) return;
        EntityPlayerMP p = (EntityPlayerMP) player;
        KnowledgeData d = KnowledgeData.get(p.world);
        if (!d.transmissionsInitialized(p.getUniqueID())) KnowledgeEvents.scanPlayer(p, d);
        d.echoData(p.getUniqueID()).setBoolean("RefiningReady", true);
        d.markDirty();
        progression(p, d);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPickup(PlayerEvent.ItemPickupEvent event) {
        acquired(event.player, event.pickedUp.getItem());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        acquired(event.player, event.crafting);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSmelt(PlayerEvent.ItemSmeltedEvent event) {
        acquired(event.player, event.smelting);
    }

    /** Preserve decoded fragments by their original IDs while moving pending Echoes to the new machines. */
    private static void migrateRefining(EntityPlayerMP p, KnowledgeData d) {
        UUID id = p.getUniqueID();
        NBTTagCompound e = d.echoData(id);
        if (e.getBoolean("RefiningMigrated")) return;
        NBTTagCompound t = d.transmissions(id);
        NBTTagList list = e.getTagList("Sources", 10), keep = new NBTTagList();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound source = list.getCompoundTagAt(i);
            String f = source.getString("Fragment");
            String block = source.getString("Block");
            if ("p7".equals(f) && block.equals(name(Registration.HIGH_ENERGY_REFINER))) {
                e.setBoolean("RefiningReady", true);
                continue;
            }
            if ("p6".equals(f) && block.equals(name(Registration.QUANTUM_ASSEMBLY_CONTROLLER))
                    && !source.getBoolean("Lingering")) {
                e.setBoolean("RefiningReady", true);
                if (t.getBoolean("p7")) continue;
                source.setString("Fragment", "p7");
            }
            keep.appendTag(source);
        }
        e.setTag("Sources", keep);
        e.setBoolean("RefiningMigrated", true);
        d.markDirty();
    }

    /** Ensure a player who earned an Echo has a nearby place to scan it. */
    private static void ensureNearbyEcho(EntityPlayerMP p, KnowledgeData d, String f) {
        UUID id = p.getUniqueID();
        if (d.transmissions(id).getBoolean(f) || hidden(f)) return;
        NBTTagCompound e = d.echoData(id);
        NBTTagList list = e.getTagList("Sources", 10);
        int dim = p.world.provider.getDimension();
        Scan activeScan = SERVER_SCANS.get(id);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound source = list.getCompoundTagAt(i);
            if (!f.equals(source.getString("Fragment")) || source.getInteger("Dim") != dim) continue;
            BlockPos pos = BlockPos.fromLong(source.getLong("Pos"));
            if (source.getBoolean("Active") && p.getDistanceSq(pos) <= 64 * 64) return;
        }
        if (activeScan != null && f.equals(activeScan.target.fragment)) return;

        NBTTagList keep = new NBTTagList();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound source = list.getCompoundTagAt(i);
            if (!(f.equals(source.getString("Fragment")) && source.getBoolean("Lingering")))
                keep.appendTag(source);
        }
        e.setTag("Sources", keep);

        BlockPos at = p.getPosition();
        EnumFacing[] candidates = {p.getHorizontalFacing(), p.getHorizontalFacing().rotateY(),
                p.getHorizontalFacing().rotateYCCW(), p.getHorizontalFacing().getOpposite()};
        for (EnumFacing dir : candidates) {
            BlockPos candidate = p.getPosition().offset(dir);
            if (!p.world.isBlockLoaded(candidate)
                    || p.world.getBlockState(candidate).getMaterial().blocksMovement()) continue;
            boolean occupied = false;
            for (int i = 0; i < keep.tagCount(); i++) {
                NBTTagCompound source = keep.getCompoundTagAt(i);
                if (source.getInteger("Dim") == dim && source.getLong("Pos") == candidate.toLong()) occupied = true;
            }
            if (!occupied) { at = candidate; break; }
        }
        linger(p, f, at);
    }

    private static void earlyProgression(EntityPlayerMP p, KnowledgeData d) {
        UUID id = p.getUniqueID();
        migrateRefining(p, d);
        NBTTagCompound e = d.echoData(id);
        NBTTagCompound t = d.transmissions(id);
        NBTTagCompound web = d.clueWeb(id);
        NBTTagCompound seen = web.getCompoundTag("Seen");

        boolean refining = e.getBoolean("RefiningReady") || e.getBoolean("Gateway")
                || KnownAddresses.adv(p, "refined_naquadah")
                || t.getBoolean("p4") || t.getBoolean("p6") || t.getBoolean("p7") || t.getBoolean("p0");
        boolean chamber = web.getCompoundTag("AcquisitionFlags").getBoolean("built:assembly")
                || t.getBoolean("p0") || e.getBoolean("GateReady");

        List<ItemStack> stacks = new ArrayList<ItemStack>();
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) stacks.add(p.inventory.getStackInSlot(i));
        stacks.add(p.inventory.getItemStack());
        for (ItemStack st : stacks) {
            if (st.isEmpty()) continue;
            if (!refining && refiningItem(st)) refining = true;
            net.minecraft.item.Item it = st.getItem();
            if (it == Registration.QUANTUM_CIRCUIT || it == Registration.ITEM_PRYSMIAN_LOGIC_FRAME
                    || it == Registration.ITEM_DIALING_COMPUTER || it == Registration.ITEM_GATE_NETWORK_COMPUTER)
                chamber = true;
        }
        for (net.minecraft.item.Item it : new net.minecraft.item.Item[] {Registration.REFINED_NAQUADAH,
                Registration.ITEM_REFINED_NAQUADAH_BLOCK, Registration.ITEM_HIGH_ENERGY_REFINER}) {
            if (it != null && it.getRegistryName() != null && seen.getBoolean("item:" + it.getRegistryName()))
                refining = true;
        }
        for (net.minecraft.item.Item it : new net.minecraft.item.Item[] {Registration.QUANTUM_CIRCUIT,
                Registration.ITEM_PRYSMIAN_LOGIC_FRAME, Registration.ITEM_DIALING_COMPUTER,
                Registration.ITEM_GATE_NETWORK_COMPUTER}) {
            if (it != null && it.getRegistryName() != null && seen.getBoolean("item:" + it.getRegistryName()))
                chamber = true;
        }
        NBTTagList sources = e.getTagList("Sources", 10);
        for (int i = 0; i < sources.tagCount(); i++) {
            NBTTagCompound source = sources.getCompoundTagAt(i);
            String f = source.getString("Fragment");
            if (("p4".equals(f) || "p7".equals(f)) && source.getBoolean("Active")) refining = true;
            if ("p7".equals(f) && source.getBoolean("Active")) chamber = true;
            if ("p0".equals(f) && source.getBoolean("Active")) {
                refining = true;
                chamber = true;
            }
        }
        if (refining && !e.getBoolean("RefiningReady")) {
            e.setBoolean("RefiningReady", true);
            d.markDirty();
        }
        if (chamber && !e.getBoolean("GateReady")) {
            e.setBoolean("GateReady", true);
            d.markDirty();
        }
        if (refining) {
            ensureNearbyEcho(p, d, "p6");
            if (!hidden("p9") && !t.getBoolean("p9")) {
                // Pressure follows Trajectories, which explains how to make silicon and titanium.
                if (t.getBoolean("p6") || chamber) {
                    if (!e.getBoolean("PressureReady")) {
                        e.setBoolean("PressureReady", true);
                        d.markDirty();
                    }
                }
            }
        }
        if (chamber) ensureNearbyEcho(p, d, "p7");
    }

    static boolean discoverCity(EntityPlayerMP p, KnowledgeData d) {
        if (p == null || p instanceof FakePlayer || p.world.isRemote) return false;
        if (p.world.provider.getDimension() == 0
                || p.world.provider.getDimension() != ModConfig.talVoraDimensionId) return false;
        if (!com.nick1416.wormholetech.world.ModDimensions.isTalVoraRegistered()) return false;
        if (com.nick1416.wormholetech.talvora.AlienVillages.cityAt(p.getPosition()) == null) return false;
        return d.unlockClue(p.getUniqueID(), "talvora_city");
    }

    /** Called by the periodic knowledge scan; existing worlds receive any newly applicable Echo here. */
    static void progression(EntityPlayerMP p, KnowledgeData d) {
        if (p == null || p instanceof FakePlayer || p.world.isRemote) return;
        UUID id = p.getUniqueID();
        NBTTagCompound e = d.echoData(id);
        World w = p.world;

        // Retain pending Pressure Echoes created by the previous progression.
        if (!e.getBoolean("PressureMigrated")) {
            NBTTagList list = e.getTagList("Sources", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound s = list.getCompoundTagAt(i);
                if ("p9".equals(s.getString("Fragment"))) s.setBoolean("Lingering", true);
            }
            e.setBoolean("PressureMigrated", true);
            d.markDirty();
        }

        if (d.transmissionsInitialized(id)) earlyProgression(p, d);
        recoverAddressEchoes(p, d);
        if (d.addresses(id).getBoolean("tal_vora")) ClueWeb.revealTalVoraCities(d, id);

        boolean need = false;
        for (int i = 0; i < p.inventory.getSizeInventory() && !need; i++) {
            ItemStack st = p.inventory.getStackInSlot(i);
            if (st.isEmpty()) continue;
            net.minecraft.item.Item it = st.getItem();
            need = it == Registration.QUANTUM_CIRCUIT || it == Registration.PRYSMIAN
                    || it == Registration.ITEM_PRYSMIAN_ORE || it == Registration.ITEM_PRYSMIAN_BLOCK
                    || it == Registration.ITEM_PRYSMIAN_LOGIC_FRAME || it == Registration.NANITE_CLUSTER
                    || it == Registration.NANITE_CORE;
        }
        need |= d.hasTech(id, "nanite_core");
        if (need && !e.getBoolean("PressureReady")) {
            e.setBoolean("PressureReady", true);
            d.markDirty();
        }
        if (e.getBoolean("PressureReady") && !d.transmissions(id).getBoolean("p9") && !hidden("p9")) {
            boolean existing = false;
            NBTTagList list = e.getTagList("Sources", 10);
            for (int i = 0; i < list.tagCount(); i++)
                if ("p9".equals(list.getCompoundTagAt(i).getString("Fragment"))) existing = true;
            if (!existing) {
                BlockPos at = p.getPosition();
                // Prefer the chamber that introduced the circuits used by Prysmian and Nanite assemblies.
                BlockPos best = null;
                double bestD = Double.MAX_VALUE;
                net.minecraft.world.chunk.Chunk center = w.getChunkFromBlockCoords(p.getPosition());
                for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) {
                    net.minecraft.world.chunk.Chunk ch = (cx == 0 && cz == 0) ? center : null;
                    BlockPos probe = p.getPosition().add(cx * 16, 0, cz * 16);
                    if (ch == null && w.isBlockLoaded(probe)) ch = w.getChunkFromBlockCoords(probe);
                    if (ch == null) continue;
                    for (TileEntity te : ch.getTileEntityMap().values()) {
                        if (te instanceof QuantumAssemblyTileEntity && ((QuantumAssemblyTileEntity) te).isFormed()) {
                            double dist = p.getDistanceSq(te.getPos());
                            if (dist < bestD && dist <= 32 * 32) { bestD = dist; best = te.getPos(); }
                        }
                    }
                }
                if (best != null) {
                    IBlockState st = w.getBlockState(best);
                    if (st.getBlock() instanceof com.nick1416.wormholetech.assembly.QuantumAssemblyControllerBlock)
                        at = best.offset(st.getValue(com.nick1416.wormholetech.assembly.QuantumAssemblyControllerBlock.FACING));
                    else at = best;
                }
                linger(p, "p9", at);
            } else {
                // A Pressure Echo should not become impossible to recover after the player moves far away.
                // It returns near the player only when it is in another dimension or beyond a long distance.
                boolean near = false;
                for (int i = 0; i < list.tagCount(); i++) {
                    NBTTagCompound s = list.getCompoundTagAt(i);
                    if ("p9".equals(s.getString("Fragment")) && s.getInteger("Dim") == w.provider.getDimension()
                            && p.getDistanceSq(BlockPos.fromLong(s.getLong("Pos"))) <= 64 * 64) near = true;
                }
                if (!near) {
                    NBTTagList keep = new NBTTagList();
                    for (int i = 0; i < list.tagCount(); i++)
                        if (!"p9".equals(list.getCompoundTagAt(i).getString("Fragment")))
                            keep.appendTag(list.getCompoundTagAt(i));
                    e.setTag("Sources", keep);
                    linger(p, "p9", p.getPosition());
                }
            }
        }

        if (com.nick1416.wormholetech.derelict.DerelictSpawner.isDerelict(w)) {
            if (!e.getBoolean("VesselArrivalEcho")) {
                e.setBoolean("VesselArrivalEcho", true);
                d.markDirty();
            }
            // Restore the warning Echo if an earlier visit did not leave a reachable source.
            ensureNearbyEcho(p, d, DISRUPTOR_ECHO);
        }

        // Every visited world makes its arrival Echo pending at once, with a source near the player.
        int planet = Planets.indexOf(w.provider.getDimension());
        String arrival = null;
        if (planet == Planets.P3X) arrival = "p8";
        else if (planet == Planets.DERELICT) arrival = "p9";
        else if (planet == Planets.TAL_VORA || planet == Planets.SEL_VORA) arrival = "p11";
        else if (planet == Planets.UTOPIS || planet == Planets.ELYNDRA) arrival = "p10";
        if (arrival != null && !d.transmissions(id).getBoolean(arrival) && !hidden(arrival)
                && planetReady(d, id, arrival) && visitedPlanet(d, id, arrival)) {
            ensureNearbyEcho(p, d, arrival);
        }

        // Visiting an existing guardian area is recorded without changing the world.
        if (w.provider.getDimension() == ModConfig.p3xDimensionId && !d.hasClue(id, "guardian_encounter")) {
            net.minecraft.util.math.AxisAlignedBB box = p.getEntityBoundingBox().grow(12, 6, 12);
            for (com.nick1416.wormholetech.entity.EntityEmeraldSentinel guardian :
                    w.getEntitiesWithinAABB(com.nick1416.wormholetech.entity.EntityEmeraldSentinel.class, box)) {
                if (!(guardian instanceof com.nick1416.wormholetech.entity.EntityGiantEmeraldSentinel)) {
                    d.unlockClue(id, "guardian_encounter");
                    break;
                }
            }
        }
    }

    private static String addressEchoFlag(String f) {
        return VESSEL_ECHO.equals(f) ? "VesselEchoTriggered" : "TalVoraEchoTriggered";
    }

    /** Keep triggered address Echoes pending across dimensions and restore them in older saves. */
    private static void recoverAddressEchoes(EntityPlayerMP p, KnowledgeData d) {
        if (p == null || p instanceof FakePlayer || p.world.isRemote) return;
        UUID id = p.getUniqueID();
        NBTTagCompound e = d.echoData(id);
        NBTTagCompound t = d.transmissions(id);
        NBTTagList list = e.getTagList("Sources", 10);
        NBTTagCompound announced = e.getCompoundTag("Announced");

        boolean vessel = e.getBoolean("VesselEchoTriggered") || announced.getBoolean(VESSEL_ECHO)
                || KnownAddresses.adv(p, "guardian_sentinel");
        boolean talVora = e.getBoolean("TalVoraEchoTriggered") || announced.getBoolean(TALVORA_ECHO)
                || d.hasClue(id, "derelict_qfm") || d.hasTech(id, "quantum_field_modulator")
                || KnownAddresses.adv(p, "quantum_field_modulator");
        ResourceLocation qfmName = Registration.ITEM_QUANTUM_FIELD_MODULATOR.getRegistryName();
        if (qfmName != null && d.clueWeb(id).getCompoundTag("Seen").getBoolean("item:" + qfmName))
            talVora = true;
        if (!talVora) {
            for (int i = 0; i < p.inventory.getSizeInventory() && !talVora; i++)
                talVora = p.inventory.getStackInSlot(i).getItem() == Registration.ITEM_QUANTUM_FIELD_MODULATOR;
            talVora |= p.inventory.getItemStack().getItem() == Registration.ITEM_QUANTUM_FIELD_MODULATOR;
        }

        boolean changed = false;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound source = list.getCompoundTagAt(i);
            String f = source.getString("Fragment");
            if (!source.getBoolean("Lingering") || t.getBoolean(f) || hidden(f)) continue;
            if (!source.getBoolean("Active")) {
                source.setBoolean("Active", true);
                changed = true;
            }
            if (VESSEL_ECHO.equals(f)) vessel = true;
            if (TALVORA_ECHO.equals(f)) talVora = true;
        }

        for (String f : new String[] {VESSEL_ECHO, TALVORA_ECHO}) {
            boolean triggered = VESSEL_ECHO.equals(f) ? vessel : talVora;
            if (!triggered) continue;
            String flag = addressEchoFlag(f);
            if (!e.getBoolean(flag)) {
                e.setBoolean(flag, true);
                changed = true;
            }
            int address = VESSEL_ECHO.equals(f) ? 1 : com.nick1416.wormholetech.stargate.GateNetwork.TAL_VORA;
            if (t.getBoolean(f) || d.addresses(id).getBoolean(
                    com.nick1416.wormholetech.stargate.GateNetwork.KEYS[address])) continue;
            boolean exists = false;
            list = e.getTagList("Sources", 10);
            for (int i = 0; i < list.tagCount(); i++)
                if (f.equals(list.getCompoundTagAt(i).getString("Fragment"))) exists = true;
            if (!exists) {
                NBTTagCompound source = new NBTTagCompound();
                source.setString("Fragment", f);
                source.setInteger("Dim", p.world.provider.getDimension());
                source.setLong("Pos", safePos(p.getPosition()).toLong());
                source.setString("Block", "minecraft:air");
                source.setBoolean("Lingering", true);
                source.setBoolean("Active", true);
                if (list.tagCount() >= MAX_SOURCES) removeExcess(list, f);
                list.appendTag(source);
                e.setTag("Sources", list);
                changed = true;
            }
        }
        if (changed) d.markDirty();
    }

    private static void removeExcess(NBTTagList list, String fragment) {
        for (int i = 0; i < list.tagCount(); i++) {
            if (!list.getCompoundTagAt(i).getBoolean("Active")
                    && !list.getCompoundTagAt(i).getBoolean("Lingering")) { list.removeTag(i); return; }
        }
        for (int i = 0; i < list.tagCount(); i++) {
            if (!list.getCompoundTagAt(i).getBoolean("Lingering")) { list.removeTag(i); return; }
        }
        for (int i = 0; i < list.tagCount(); i++) {
            if (!list.getCompoundTagAt(i).getBoolean("Active")) { list.removeTag(i); return; }
        }
        list.removeTag(0);
    }

    /** Remove destroyed sources and activate completed structures. */
    static void refresh(EntityPlayerMP p, KnowledgeData d, boolean notify) {
        World w = p.world;
        UUID id = p.getUniqueID();
        int dim = w.provider.getDimension();
        NBTTagCompound e = d.echoData(id);
        NBTTagList list = e.getTagList("Sources", 10);
        NBTTagList keep = new NBTTagList();
        NBTTagCompound active = new NBTTagCompound();
        boolean changed = list.tagCount() > 0;

        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            String f = s.getString("Fragment");
            if (d.transmissions(id).getBoolean(f)) continue;
            if ("p11".equals(f) && !visitedPlanet(d, id, "p11")) {
                s.setBoolean("Active", false);
                keep.appendTag(s);
                continue;
            }
            if (s.getInteger("Dim") == dim) {
                BlockPos pos = BlockPos.fromLong(s.getLong("Pos"));
                if (w.isBlockLoaded(pos)) {
                    Block b = w.getBlockState(pos).getBlock();
                    boolean lingering = s.getBoolean("Lingering");
                    if (!lingering && !sameBlock(s, b)) continue;
                    boolean complete = true;
                    if (lingering) {
                        complete = true;
                    } else if (b == Registration.QUANTUM_ASSEMBLY_CONTROLLER || b == Registration.DIALING_COMPUTER
                            || b == Registration.GATE_NETWORK_COMPUTER) {
                        // Avoid repeatedly loading or checking distant gates.
                        if (p.getDistanceSq(pos) <= 64 * 64) complete = structureComplete(w, pos);
                        else complete = s.getBoolean("Active");
                    }
                    if (b == Registration.DIALING_COMPUTER || b == Registration.GATE_NETWORK_COMPUTER) {
                        if (complete && !e.getBoolean("Gateway")) e.setBoolean("Gateway", true);
                    }
                    if (!complete) s.setBoolean("Active", false);
                    else if (lingering) {
                        if (!s.getBoolean("Active") && notify && !e.getCompoundTag("Announced").getBoolean(f)) {
                            NBTTagCompound ann = e.getCompoundTag("Announced");
                            ann.setBoolean(f, true);
                            e.setTag("Announced", ann);
                            p.sendStatusMessage(new TextComponentTranslation(isLingeringAddressOrEvent(f)
                                    ? "message.wormholetech.echo.lingering" : "message.wormholetech.echo.found"), true);
                        }
                        s.setBoolean("Active", true);
                    }
                    else if (!active.getBoolean(f) && !hasLoadedPrimary(list, s, w, p)) {
                        if (!s.getBoolean("Active") && notify && !e.getCompoundTag("Announced").getBoolean(f)) {
                            NBTTagCompound ann = e.getCompoundTag("Announced");
                            ann.setBoolean(f, true);
                            e.setTag("Announced", ann);
                            p.sendStatusMessage(new TextComponentTranslation("message.wormholetech.echo.found"), true);
                        }
                        s.setBoolean("Active", true);
                    } else if (!s.getBoolean("Active")) {
                        // Promote only one source per fragment.
                    }
                    if (b == Registration.DIALING_COMPUTER && s.getBoolean("Active")) {
                        // Keep the stored type current if the computer was upgraded.
                    }
                    if (b == Registration.GATE_NETWORK_COMPUTER) s.setString("Block", name(b));
                }
            }
            if (s.getBoolean("Active")) {
                if (active.getBoolean(f) && !s.getBoolean("Lingering")) s.setBoolean("Active", false);
                else active.setBoolean(f, true);
            }
            keep.appendTag(s);
        }
        if (changed) {
            if (!keep.equals(list)) d.markDirty();
            e.setTag("Sources", keep);
        }
        // A lingering Echo is pending as soon as it is created, including in an unloaded location.
        for (int i = 0; i < keep.tagCount(); i++) {
            NBTTagCompound source = keep.getCompoundTagAt(i);
            String f = source.getString("Fragment");
            if (source.getBoolean("Lingering") && !source.getBoolean("Active") && !hidden(f)
                    && !("p11".equals(f) && !visitedPlanet(d, id, "p11"))) {
                source.setBoolean("Active", true);
                d.markDirty();
            }
        }
        // NB: individual tag mutations above are saved with the world; mark dirty to persist activation changes.
        if (changed) d.markDirty();
        if (notify) syncIfChanged(p, d);
    }

    /** Prefer an already active primary source over an earlier inactive candidate. */
    private static boolean hasLoadedPrimary(NBTTagList list, NBTTagCompound candidate, World w, EntityPlayerMP p) {
        String f = candidate.getString("Fragment");
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound other = list.getCompoundTagAt(i);
            if (other == candidate || !f.equals(other.getString("Fragment")) || !other.getBoolean("Active")) continue;
            if (other.getInteger("Dim") != w.provider.getDimension()) return true;
            BlockPos pos = BlockPos.fromLong(other.getLong("Pos"));
            if (!w.isBlockLoaded(pos)) return true;
            if (sameBlock(other, w.getBlockState(pos).getBlock())) return true;
        }
        return false;
    }

    static void rememberSync(EntityPlayerMP p, NBTTagCompound data) {
        LAST_SYNC.put(p.getUniqueID(), data.copy());
    }

    public static void syncIfChanged(EntityPlayerMP p, KnowledgeData d) {
        if (p instanceof FakePlayer) return;
        NBTTagCompound now = d.clientView(p.getUniqueID());
        NBTTagCompound last = LAST_SYNC.get(p.getUniqueID());
        if (last == null || !echoRelevant(last).equals(echoRelevant(now))) TabletTransmissions.sync(p, d);
    }

    private static NBTTagCompound echoRelevant(NBTTagCompound d) {
        NBTTagCompound out = new NBTTagCompound();
        for (String k : new String[] {"Transmissions", "EchoSources", "EchoPlanets", "ClueWeb", "Addresses", "RepoLinked", "RepoNew"}) {
            if (d.hasKey(k)) out.setTag(k, d.getTag(k));
        }
        return out;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP) || e.player instanceof FakePlayer) return;
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        LAST_SYNC.remove(p.getUniqueID());
        KnowledgeData d = KnowledgeData.get(p.world);
        KnowledgeEvents.scanPlayer(p, d);
        refresh(p, d, false);
        TabletTransmissions.sync(p, d);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.player instanceof EntityPlayerMP) || e.player instanceof FakePlayer) return;
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        SERVER_SCANS.remove(p.getUniqueID());
        KnowledgeData d = KnowledgeData.get(p.world);
        KnowledgeEvents.scanPlayer(p, d);
        refresh(p, d, false);
        TabletTransmissions.sync(p, d);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        SERVER_SCANS.remove(e.player.getUniqueID());
        LAST_SYNC.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        EntityPlayer p = e.player;
        if (p.world.isRemote) return;
        if (!(p instanceof EntityPlayerMP) || p instanceof FakePlayer) return;
        EntityPlayerMP mp = (EntityPlayerMP) p;
        Scan scan = SERVER_SCANS.get(p.getUniqueID());
        if (scan != null) tickScan(p, scan);
        if (p.ticksExisted % 20 == 0) {
            KnowledgeData cityData = KnowledgeData.get(p.world);
            boolean city = discoverCity(mp, cityData);
            boolean vorani = ClueWeb.discoverVorani(mp, cityData);
            if (city || vorani) {
                ClueWeb.update(mp, cityData);
                KnowledgeEvents.notifyNewNote(mp, cityData);
            }
        }
        if (p.ticksExisted % 20 == 0 && (!(KnowledgeData.get(p.world).echoData(p.getUniqueID()).getTagList("Sources", 10).tagCount() == 0))) {
            KnowledgeData d = KnowledgeData.get(p.world);
            NBTTagCompound before = d.clientView(p.getUniqueID());
            refresh(mp, d, true);
        }
    }

    public static void tickClient(EntityPlayer p) {
        if (clientScan != null) tickScan(p, clientScan);
    }

    private static void tickScan(EntityPlayer p, Scan scan) {
        ItemStack active = p.getActiveItemStack();
        if (!p.isEntityAlive() || !p.isHandActive() || active.isEmpty() || active.getItem() != Registration.ANCIENT_TABLET) {
            stop(p);
            return;
        }
        if (scan.done) return;
        NBTTagCompound data = view(p);
        Target t = scan.target;
        boolean valid = p.world.provider.getDimension() == t.dim;
        if (valid) {
            boolean nearbySource = !t.remote
                    && t.fragment.equals(fragmentAt(p.world, t.pos, data))
                    && (inRange(p, t.pos, data)
                        || (t.pos.equals(lookingAt(p)) && p.getPositionEyes(1.0F).squareDistanceTo(
                            new Vec3d(t.pos.getX() + 0.5, t.pos.getY() + 0.5, t.pos.getZ() + 0.5)) <= 49.0D));
            valid = nearbySource || pendingFragment(data) != null;
        }
        if (!valid) {
            stop(p);
            p.resetActiveHand();
            return;
        }
        scan.ticks++;
        if (!p.world.isRemote) {
            EntityPlayerMP mp = (EntityPlayerMP) p;
            if (scan.ticks % 5 == 1) particles(mp, t.pos, 3);
            if (scan.ticks % 10 == 1)
                sound(mp, t.pos, SoundEvents.BLOCK_NOTE_CHIME, 0.35F, 0.8F + 0.8F * scan.ticks / (float) scan.duration);
        }
        if (scan.ticks >= scan.duration) {
            scan.done = true;
            if (!p.world.isRemote) complete((EntityPlayerMP) p, scan);
            // Remain in use until the button is released, so holding it neither rescans nor opens the tablet.
        }
    }
}
