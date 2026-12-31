package com.nick1416.wormholetech.moon;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Vorani mining sites on Sel'Vora: one per region of {@code selVoraMiningSiteRegionChunks} chunks with
 * probability {@code selVoraMiningSiteChance}%. A site is a shallow open pit with exposed Neutronium Ore,
 * a tiled pad with a Neutronium Reactor on a short pillar that powers it, and a few Vorani Mining Drones
 * working the pit. The whole site (radius 7) sits inside the populate window of its chunk, so it never
 * reaches into ungenerated chunks.
 */
public final class SelVoraMiningSites {
    private SelVoraMiningSites() {}

    /** Pit centre offset from the site centre, pit radius, reactor offset. */
    public static final int PIT_DX = -2, REACTOR_DX = 4;
    public static final double PIT_R = 3.6;

    private static long mix(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ 0x4D494E45L;
        h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33; h *= 0xC4CEB9FE1A85EC53L; h ^= h >>> 33;
        return h;
    }

    private static int bucket(long h, int n) { return (int) ((h >>> 1) % n); }

    public static int regionChunks() { return Math.max(3, ModConfig.selVoraMiningSiteRegionChunks); }

    /** Chunk {cx, cz} holding the site of the region containing chunk (cx, cz), or null if none. */
    public static int[] siteChunk(int cx, int cz) {
        if (ModConfig.selVoraMiningSiteChance <= 0) return null;
        int n = regionChunks();
        int rx = Math.floorDiv(cx, n), rz = Math.floorDiv(cz, n);
        if (bucket(mix(rx, rz, 801), 100) >= ModConfig.selVoraMiningSiteChance) return null;
        int sx = rx * n + 1 + bucket(mix(rx, rz, 802), n - 2), sz = rz * n + 1 + bucket(mix(rx, rz, 803), n - 2);
        int x = sx * 16 + 16, z = sz * 16 + 16;
        if (Math.abs(x) < 80 && Math.abs(z) < 80) return null;            // keep clear of the return gate
        if (SelVoraOutposts.inside(x, z, 14)) return null;              // and of the research outposts
        return new int[] { sx, sz };
    }

    /** Site centre {x, z} of the region around block (x, z), or null. */
    public static int[] siteNear(int x, int z) {
        int[] c = siteChunk(x >> 4, z >> 4);
        return c == null ? null : new int[] { c[0] * 16 + 16, c[1] * 16 + 16 };
    }

    public static void populate(World w, int cx, int cz, Random r) {
        int[] c = siteChunk(cx, cz);
        if (c == null || c[0] != cx || c[1] != cz) return;
        int x = cx * 16 + 16, z = cz * 16 + 16;
        int g = w.getHeight(new BlockPos(x, 0, z)).getY() - 1;
        if (g < 20 || g > 200) return;
        build(w, x, g, z, r);
        spawnDrones(w, x, g, z, r);
    }

    private static void set(World w, int x, int y, int z, IBlockState s) { w.setBlockState(new BlockPos(x, y, z), s, 2); }

    private static void build(World w, int cx, int g, int cz, Random r) {
        IBlockState air = Blocks.AIR.getDefaultState(), stone = Blocks.STONE.getDefaultState();
        IBlockState regolith = Registration.MOON_REGOLITH.getDefaultState(), ore = Registration.NEUTRONIUM_ORE.getDefaultState();
        IBlockState xeno = Registration.XENOLITH.getDefaultState(), tiles = Registration.XENOLITH_TILES.getDefaultState();
        IBlockState lamp = Registration.XENO_LAMP.getDefaultState();
        int px = cx + PIT_DX;
        for (int dx = -7; dx <= 7; dx++)
            for (int dz = -7; dz <= 7; dz++) {
                int x = cx + dx, z = cz + dz;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 7.2) continue;
                // level the ground to g: fill below, clear above
                for (int y = g; y > g - 24 && y > 1; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (w.getBlockState(p).isOpaqueCube()) break;
                    w.setBlockState(p, y == g ? regolith : stone, 2);
                }
                for (int y = g + 1; y <= g + 14; y++) if (!w.isAirBlock(new BlockPos(x, y, z))) set(w, x, y, z, air);
                double pd = Math.sqrt((x - px) * (x - px) + dz * dz);
                if (pd <= PIT_R) {
                    // open pit: a bowl up to 4 deep, Neutronium Ore showing in the floor and walls
                    int depth = 1 + (int) Math.round(3 * (1 - (pd / PIT_R) * (pd / PIT_R)));
                    for (int k = 0; k < depth; k++) set(w, x, g - k, z, air);
                    int fy = g - depth;
                    set(w, x, fy, z, r.nextInt(3) == 0 ? ore : stone);
                    if (r.nextInt(4) == 0) set(w, x, fy - 1, z, ore);
                } else if (pd <= PIT_R + 1.1) {
                    // rim of loose regolith and spoil, now and then a lump of ore
                    set(w, x, g, z, r.nextInt(7) == 0 ? ore : regolith);
                    if (r.nextInt(3) == 0) set(w, x, g + 1, z, regolith);
                }
            }
        // reactor pad (3x3 tiles), lamps on the corners, xenolith pillar, the reactor on top
        int rx = cx + REACTOR_DX;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                set(w, rx + dx, g, cz + dz, tiles);
                if (dx != 0 && dz != 0) set(w, rx + dx, g + 1, cz + dz, lamp);
            }
        set(w, rx, g + 1, cz, xeno);
        set(w, rx, g + 2, cz, Registration.NEUTRONIUM_REACTOR.getDefaultState());
        // conduit of tiles from the pad to the pit rim
        for (int x = px + (int) Math.ceil(PIT_R) + 1; x < rx - 1; x++) set(w, x, g, cz, tiles);

        // The working pit stays open to the sky for the drones; gantries and a control shelter flank it.
        Random q = new Random(w == null ? 0 : w.getSeed() ^ cx * 341873128712L ^ cz * 132897987541L);
        int sign = q.nextBoolean() ? 1 : -1;
        int gantry = 8 + q.nextInt(3);
        IBlockState slab = Blocks.PURPUR_SLAB.getDefaultState();
        IBlockState purpur = Blocks.PURPUR_BLOCK.getDefaultState();
        int stretch = 3;
        for (int side : new int[] { -1, 1 }) {
            int z = cz + side * 5;
            for (int xx : new int[] { cx - 4, cx }) {
                int h = side == sign || xx == cx - 4 ? gantry : Math.max(3, gantry - 3 - q.nextInt(2));
                for (int dx = 0; dx <= 0; dx++) {
                    for (int y = 1; y <= h; y++) set(w, xx, g + y, z, y % 3 == 0 ? purpur : q.nextInt(5) == 0 ? tiles : xeno);
                    set(w, xx, g + 1, z + side, xeno);
                    set(w, xx, g + 2, z + side, Blocks.PURPUR_STAIRS.getDefaultState().withProperty(
                            net.minecraft.block.BlockStairs.FACING,
                            side > 0 ? net.minecraft.util.EnumFacing.NORTH : net.minecraft.util.EnumFacing.SOUTH));
                }
            }
        }
        // Crossbeam along the intact side.
        int gz = cz + sign * 5;
        for (int xx = cx - 5; xx <= cx + 1; xx++) {
            set(w, xx, g + gantry + 1, gz, xx == cx - 2 ? lamp : tiles);
            if (xx % 2 == 0) set(w, xx, g + gantry + 2, gz, slab);
        }
        // A crane arm reaches over the rim from the rear post, leaving the pit centre clear.
        for (int k = 0; k < stretch; k++) {
            set(w, cx - 4, g + gantry + 1, gz - sign * k, k == stretch - 1 ? lamp : xeno);
        }
        // Reactor canopy supported by four corner posts.
        for (int dx : new int[] { -1, 1 }) for (int dz : new int[] { -1, 1 }) {
            int xx = rx + dx * 2, zz = cz + dz * 2;
            for (int y = 1; y <= 4; y++) set(w, xx, g + y, zz, y == 1 ? tiles : xeno);
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int m = Math.max(Math.abs(dx), Math.abs(dz));
            if (m == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) { set(w, rx + dx, g + 5, cz + dz, tiles); continue; }
            if (m == 2 && q.nextInt(4) == 0) continue;
            set(w, rx + dx, g + 5, cz + dz, lampAt(dx, dz) ? lamp : m == 2 ? purpur : slab);
        }
        set(w, rx, g + 5, cz, tiles);
        for (int y = 6; y <= 7; y++) set(w, rx, g + y, cz, xeno);
        set(w, rx, g + 8, cz, lamp);

        // Control shelter and ore sorting station.
        int sz = -sign;
        for (int dx = 2; dx <= 5; dx++) for (int k = 3; k <= 5; k++) {
            int xx = cx + dx, zz = cz + sz * k;
            set(w, xx, g, zz, q.nextInt(4) == 0 ? xeno : tiles);
            set(w, xx, g + 1, zz, air(state(w, xx, g + 1, zz)));
            if (k == 5 || dx == 5) {
                int h = 3 - (q.nextInt(6) == 0 ? 1 : 0);
                for (int y = 1; y <= h; y++) set(w, xx, g + y, zz,
                        y == 2 && (dx == 3 || dx == 4) && k == 5 ? Blocks.STAINED_GLASS.getStateFromMeta(3)
                                : q.nextInt(3) == 0 ? purpur : xeno);
            }
            if (q.nextInt(7) != 0) set(w, xx, g + 4, zz, k == 3 || dx == 2 ? slab : tiles);
        }
        for (int y = 1; y <= 3; y++) {
            set(w, cx + 2, g + y, cz + sz * 3, xeno);
            set(w, cx + 2, g + y, cz + sz * 5, xeno);
        }
        set(w, cx + 4, g + 1, cz + sz * 4, tiles);
        set(w, cx + 4, g + 2, cz + sz * 4, lamp);
        set(w, cx + 3, g + 1, cz + sz * 4, Blocks.PURPUR_STAIRS.getDefaultState().withProperty(
                net.minecraft.block.BlockStairs.FACING, net.minecraft.util.EnumFacing.WEST));

        // Scattered ore spoil near the outer edge.
        for (int i = 0; i < 12; i++) {
            int dx = q.nextInt(13) - 6, dz = q.nextInt(13) - 6;
            double pd = Math.sqrt((dx - PIT_DX) * (dx - PIT_DX) + dz * dz);
            if (pd <= PIT_R + 1.2 || dx * dx + dz * dz > 49) continue;
            BlockPos at = new BlockPos(cx + dx, g + 1, cz + dz);
            if (w.isAirBlock(at) && w.getBlockState(at.down()).isFullCube())
                w.setBlockState(at, q.nextInt(3) == 0 ? purpur : slab, 2);
        }
    }

    private static boolean lampAt(int dx, int dz) { return Math.abs(dx) == 1 && dz == 0; }

    private static IBlockState state(World w, int x, int y, int z) { return w.getBlockState(new BlockPos(x, y, z)); }
    private static IBlockState air(IBlockState ignored) { return Blocks.AIR.getDefaultState(); }

    public static BlockPos reactorPos(int cx, int g, int cz) { return new BlockPos(cx + REACTOR_DX, g + 2, cz); }
    public static BlockPos pitPos(int cx, int g, int cz) { return new BlockPos(cx + PIT_DX, g, cz); }

    private static void spawnDrones(World w, int cx, int g, int cz, Random r) {
        BlockPos pit = pitPos(cx, g, cz), reactor = reactorPos(cx, g, cz);
        for (int k = 0; k < Math.max(0, ModConfig.voraniMiningDronesPerSite); k++) {
            EntityVoraniMiningDrone d = new EntityVoraniMiningDrone(w);
            d.setLocationAndAngles(pit.getX() + 0.5 + r.nextInt(5) - 2, g + 3 + r.nextInt(2), pit.getZ() + 0.5 + r.nextInt(5) - 2, r.nextFloat() * 360F, 0F);
            d.setSite(pit, reactor);
            d.enablePersistence();
            w.spawnEntity(d);
        }
    }
}
