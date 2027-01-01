package com.nick1416.wormholetech.talvora;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Rare, huge alien villages on Tal'Vora. The world is split into square regions of
 * {@code talVoraVillageRegionChunks} chunks; each region holds one village with probability
 * {@code talVoraVillageChance}% at a hashed spot well inside the region. Every column of a village
 * is a pure function of its offset from the centre, so each chunk's population builds its own
 * part without loading neighbours. Layout (radius ~46): a tiled plaza, a central spire with a dome,
 * eight domed huts on a ring, and twelve glowing obelisks around the edge.
 */
public final class AlienVillages {
    private AlienVillages() {}

    public static final int RADIUS = 46, FLOOR_Y = 70;
    private static final int HUTS = 8, HUT_RING = 28, OBELISKS = 12, OBELISK_RING = 39;
    private static final double HUT_R = 6.5;
    /** Height of the glowing landmark needle above the plaza. */
    private static final int NEEDLE = 100;

    private static long mix(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ 0x5DEECE66DL;
        h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33; h *= 0xC4CEB9FE1A85EC53L; h ^= h >>> 33;
        return h;
    }

    private static int bucket(long h, int n) { return (int) ((h >>> 1) % n); }

    /** Village centre {x, z} of the region containing block (x, z), or null. */
    public static int[] villageFor(int x, int z) {
        int size = Math.max(8, ModConfig.talVoraVillageRegionChunks) * 16;
        int rx = Math.floorDiv(x, size), rz = Math.floorDiv(z, size);
        if (bucket(mix(rx, rz, 501), 100) >= ModConfig.talVoraVillageChance) return null;
        int margin = RADIUS + 8, span = size - 2 * margin;
        int vx = rx * size + margin + bucket(mix(rx, rz, 502), span), vz = rz * size + margin + bucket(mix(rx, rz, 503), span);
        if (Math.abs(vx) < 96 && Math.abs(vz) < 96) return null; // keep clear of the return gate
        return new int[] { vx, vz };
    }

    /** Nearest village centre to (x, z), searching r regions around, or null. */
    public static int[] nearest(int x, int z, int r) {
        int size = Math.max(8, ModConfig.talVoraVillageRegionChunks) * 16;
        int[] best = null;
        long bd = Long.MAX_VALUE;
        for (int i = -r; i <= r; i++)
            for (int j = -r; j <= r; j++) {
                int[] v = villageFor(x + i * size, z + j * size);
                if (v == null) continue;
                long d = (long) (v[0] - x) * (v[0] - x) + (long) (v[1] - z) * (v[1] - z);
                if (d < bd) { bd = d; best = v; }
            }
        return best;
    }

    /** The generated city containing this position, or null. */
    public static int[] cityAt(net.minecraft.util.math.BlockPos p) {
        int[] v = villageFor(p.getX(), p.getZ());
        if (v == null || p.getY() < FLOOR_Y - 8) return null;
        long dx = p.getX() - v[0], dz = p.getZ() - v[1];
        return dx * dx + dz * dz <= RADIUS * RADIUS ? v : null;
    }

    public static boolean isCentralSpire(net.minecraft.util.math.BlockPos p) {
        int[] v = cityAt(p);
        if (v == null || p.getY() <= FLOOR_Y) return false;
        long dx = p.getX() - v[0], dz = p.getZ() - v[1];
        return dx * dx + dz * dz <= 9.2 * 9.2;
    }

    private static double hutAngle(int vx, int vz, int k) { return k * Math.PI * 2 / HUTS + bucket(mix(vx, vz, 504), 360) * Math.PI / 180; }

    public static void populate(World w, int cx, int cz) {
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                int[] v = villageFor(x, z);
                if (v != null) column(w, x, z, v[0], v[1]);
            }
        int[] v = villageFor(x0 + 8, z0 + 8);
        if (v != null && v[0] >= x0 && v[0] < x0 + 16 && v[1] >= z0 && v[1] < z0 + 16) spawnVillagers(w, v[0], v[1]);
    }

    private static void set(World w, int x, int y, int z, IBlockState s) { w.setBlockState(new BlockPos(x, y, z), s, 2); }

    private static void column(World w, int x, int z, int vx, int vz) {
        double dx = x - vx, dz = z - vz, r = Math.sqrt(dx * dx + dz * dz);
        if (r > RADIUS) return;
        IBlockState stone = Registration.XENOLITH.getDefaultState(), tiles = Registration.XENOLITH_TILES.getDefaultState();
        IBlockState lamp = Registration.XENO_LAMP.getDefaultState(), air = Blocks.AIR.getDefaultState();
        IBlockState base = Blocks.RED_SANDSTONE.getStateFromMeta(2);
        int y0 = FLOOR_Y;
        // foundation down to solid ground, clear the sky above
        for (int y = y0 - 1, n = 0; y > 0 && n < 30; y--, n++) {
            BlockPos p = new BlockPos(x, y, z);
            if (w.getBlockState(p).isOpaqueCube() && w.getBlockState(p).getBlock() != Blocks.SAND) break;
            w.setBlockState(p, base, 2);
        }
        for (int y = y0 + 1; y <= y0 + 48; y++) if (!w.isAirBlock(new BlockPos(x, y, z))) set(w, x, y, z, air);
        // floor: tiled plaza, xenolith spokes and rings
        double ax = Math.abs(dx), az = Math.abs(dz);
        boolean spoke = ax <= 1 || az <= 1 || Math.abs(ax - az) <= 1.0;
        boolean ring = (r >= 17 && r < 19) || (r >= 34 && r < 36);
        IBlockState floor = r < 20 ? tiles : (spoke || ring ? stone : base);
        if ((int) r == 10 || ((int) r == 35 && ((x + z) & 3) == 0)) floor = lamp;
        set(w, x, y0, z, floor);

        long localHash = mix(x, z, 731);
        int weather = bucket(localHash, 100);
        IBlockState clay = Blocks.HARDENED_CLAY.getDefaultState();
        IBlockState red = Blocks.STAINED_HARDENED_CLAY.getStateFromMeta(1);
        IBlockState sandSlab = Blocks.STONE_SLAB2.getDefaultState();
        if (floor != lamp && weather < 9) set(w, x, y0, z, r < 20 ? stone : (weather < 4 ? red : clay));

        // central spire
        if (r <= 9.2) {
            boolean door = (ax <= 1.2 || az <= 1.2);
            double angle = Math.atan2(dz, dx);
            double rib = Math.abs(Math.cos(angle * 4));
            if (r >= 8) {
                for (int y = y0 + 1; y <= y0 + 30; y++) {
                    int ly = y - y0;
                    // Arched doorways rise to five blocks at their centre.
                    if (door && (ly <= 3 || (ly <= 5 && (ax <= 0 || az <= 0)))) continue;
                    boolean window = rib < 0.35 && ly > 6 && ly < 28 && (ly % 8 == 2 || ly % 8 == 3 || ly % 8 == 4);
                    IBlockState st;
                    if (ly % 6 == 0) st = rib > 0.6 ? lamp : tiles;
                    else if (window) st = Blocks.STAINED_GLASS.getStateFromMeta(3);
                    else if (rib > 0.82) st = ly % 3 == 0 ? base : tiles;
                    else st = weatherMix(weather, ly, stone, tiles, base);
                    set(w, x, y, z, st);
                }
            }
            // Vaulted dome with raised ribs.
            double top = Math.sqrt(Math.max(0, 9.2 * 9.2 - r * r)) * 0.9;
            int ty = y0 + 30 + (int) Math.round(top);
            set(w, x, ty, z, r < 1.5 ? lamp : rib > 0.9 ? tiles : weatherMix(weather, 31, stone, tiles, base));
            if (ty - 1 > y0 + 30) set(w, x, ty - 1, z, stone);
            if (r > 8.2) set(w, x, y0 + 30, z, tiles);
            // Balcony inside the spire: a ring reached by ladders, leaving the hall open below.
            if (r >= 5.5 && r < 8) {
                set(w, x, y0 + 12, z, r < 6.5 ? tiles : stone);
                if (r < 6.3) set(w, x, y0 + 13, z, Blocks.IRON_BARS.getDefaultState());
            }
            // The central hall: meditation circles and consoles around the sacred modulator.
            if (r >= 4 && r <= 5.2 && !door && ax > 1 && az > 1) {
                set(w, x, y0 + 1, z, sandSlab);
            }
            if ((x - vx == 6 && z - vz == 2) || (x - vx == -6 && z - vz == -2)
                    || (x - vx == 2 && z - vz == -6) || (x - vx == -2 && z - vz == 6)) {
                set(w, x, y0 + 1, z, tiles);
                set(w, x, y0 + 2, z, lamp);
            }
            // sacred modulator on a gold cradle at the spire's heart
            if (ax <= 1 && az <= 1) {
                IBlockState cradle = Registration.MODULATOR_CRADLE.getDefaultState();
                set(w, x, y0 + 1, z, cradle);
                if (ax == 1 && az == 1) { set(w, x, y0 + 2, z, cradle); set(w, x, y0 + 3, z, cradle); }
                else if (ax + az == 0) set(w, x, y0 + 2, z, Registration.NEUTRONIUM_REACTOR.getDefaultState());
            }
            // landmark: a glowing needle rising high above the dome, visible across the dunes
            if (ax + az <= 1) {
                int topY = Math.min(250, y0 + NEEDLE);
                for (int y = ty + 1; y <= topY; y++) {
                    if (ax + az == 0) set(w, x, y, z, lamp);
                    else if (y > topY - 3 || y <= ty + 10 || ((y - y0) >= 60 && (y - y0) <= 62))
                        set(w, x, y, z, y > topY - 3 ? lamp : tiles);
                }
            }
            if (ax <= 2 && az <= 2 && ax + az == 2) {
                for (int y = ty + 1; y <= ty + 3; y++) set(w, x, y, z, stone);
            }
            return;
        }

        // Flying-buttress ring around the central spire.
        if (r < 14.5) {
            int idx = (int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4));
            double ba = idx * Math.PI / 4;
            // Buttresses stand on the diagonals, leaving the four axial doorways open.
            if ((idx & 1) != 0) {
                double along = dx * Math.cos(ba) + dz * Math.sin(ba);
                double perp = Math.abs(-dx * Math.sin(ba) + dz * Math.cos(ba));
                if (perp <= 0.85 && along > 9) {
                    int bh = (int) Math.round(22 - (along - 9.2) * 4.2);
                    for (int y = 1; y <= bh; y++) {
                        if (y >= bh - 2 || along > 13.2 || y <= 2)
                            set(w, x, y0 + y, z, y == bh ? tiles : weatherMix(weather, y, stone, tiles, base));
                    }
                    if (bh > 0) set(w, x, y0 + bh + 1, z, along > 13.2 ? lamp : sandSlab);
                    return;
                }
            }
        }

        // huts
        for (int k = 0; k < HUTS; k++) {
            double a = hutAngle(vx, vz, k);
            double hx = Math.cos(a) * HUT_RING, hz = Math.sin(a) * HUT_RING;
            double px = dx - hx, pz = dz - hz, hr = Math.sqrt(px * px + pz * pz);
            if (hr > HUT_R) continue;
            int variant = bucket(mix(vx + k, vz - k, 905), 4);
            double radius = variant == 3 ? 5.7 : HUT_R;
            double ux = -hx / HUT_RING, uz = -hz / HUT_RING;            // towards the centre
            double along = px * ux + pz * uz, side = px * uz - pz * ux, perp = Math.abs(side);
            if (hr > radius) {
                if (weather < 28 && along < 2) set(w, x, y0 + 1, z, weather < 12 ? clay : sandSlab);
                return;
            }
            double scale = variant == 0 ? 1.25 : variant == 1 ? 1.65 : variant == 2 ? 1.05 : 1.45;
            double outer = Math.sqrt(Math.max(0, radius * radius - hr * hr)) * scale;
            double inner = hr < radius - 1 ? Math.sqrt(Math.max(0, (radius - 1) * (radius - 1) - hr * hr)) * scale : -1;
            boolean doorCol = along > 3.5 && perp < 1.3;
            int top = (int) Math.round(outer);
            int in = inner < 0 ? -1 : (int) Math.floor(inner);
            boolean ruined = variant == 2 && along < -3.5;
            double rib = Math.abs(Math.cos(Math.atan2(pz, px) * 3));
            for (int y = 1; y <= Math.max(top, 1); y++) {
                if (y <= in) continue;
                if (doorCol && (y <= 2 || (y == 3 && perp < 0.8) || (y == 4 && perp < 0.5))) continue;
                if (ruined && y >= 2) continue;
                IBlockState st;
                if (hr < 1.0 && y == top) st = lamp;
                else if (y >= 2 && y <= 3 && Math.abs(along) < 1.1 && hr > radius - 1.6)
                    st = Blocks.STAINED_GLASS.getStateFromMeta(3);
                else if (rib > 0.88) st = tiles;
                else st = weatherMix(weather, y, stone, tiles, base);
                set(w, x, y0 + y, z, st);
            }
            if (hr < 1.0) set(w, x, y0, z, lamp);
            if (hr < 0.8 && !ruined) {
                int spire = 1 + variant % 3;
                for (int y = 1; y <= spire; y++) set(w, x, y0 + top + y, z, y == spire ? lamp : tiles);
            }

            // Interior furnishings along the back and sides; the meditating resident's place stays clear.
            if (hr < radius - 1.7 && !(along > 0 && perp < 2.0) && !(along > 0.5 && along < 2.5 && perp < 2.0)) {
                if (along < -2.5 && along > -4.5 && perp < 2.2) {
                    if (variant == 1) { // library
                        set(w, x, y0 + 1, z, Blocks.BOOKSHELF.getDefaultState());
                        if (perp < 1) set(w, x, y0 + 2, z, Blocks.BOOKSHELF.getDefaultState());
                    } else if (variant == 3) { // garden dwelling
                        set(w, x, y0 + 1, z, Math.abs(side) < 1 ? lamp : clay);
                    } else { // workbench
                        set(w, x, y0 + 1, z, perp < 0.8 ? tiles : Blocks.HARDENED_CLAY.getDefaultState());
                        if (perp < 0.8) set(w, x, y0 + 2, z, lamp);
                        else if (weather < 45) set(w, x, y0 + 2, z, sandSlab);
                    }
                } else if (perp > 2.8 && perp < 4.0 && Math.abs(along) < 1.8) {
                    set(w, x, y0 + 1, z, side < 0 ? Blocks.CARPET.getStateFromMeta(14) : Blocks.CARPET.getStateFromMeta(9));
                } else if (ruined && weather < 25) set(w, x, y0 + 1, z, sandSlab);
            }
            return;
        }
        // obelisks
        for (int k = 0; k < OBELISKS; k++) {
            double a = k * Math.PI * 2 / OBELISKS;
            double ox = dx - Math.cos(a) * OBELISK_RING, oz = dz - Math.sin(a) * OBELISK_RING;
            if (Math.abs(ox) <= 1.0 && Math.abs(oz) <= 1.0) {
                int kind = bucket(mix(vx, vz, 1200 + k), 5);
                int h = kind == 0 ? 5 + bucket(mix(vx, k, 91), 4) : 10 + bucket(mix(vz, k, 92), 7);
                double e = Math.abs(ox) + Math.abs(oz);
                boolean center = Math.abs(ox) < 0.75 && Math.abs(oz) < 0.75;
                for (int y = 1; y <= h; y++) {
                    int limit = center ? h : e < 1.1 ? Math.max(2, h / 2) : Math.max(1, h / 4);
                    if (y > limit) break;
                    set(w, x, y0 + y, z, y % 5 == 0 ? base : weatherMix(weather, y, stone, tiles, base));
                }
                int top = 0;
                for (int y = 1; y <= h; y++) if (!w.isAirBlock(new BlockPos(x, y0 + y, z))) top = y;
                if (top > 0) set(w, x, y0 + top + 1, z, center || top == h ? lamp : sandSlab);
                return;
            }
        }
        // Plaza shrines between the central hall and the houses.
        if (r >= 20 && r <= 21.2) {
            double ang = Math.atan2(dz, dx);
            if (!spoke) {
                int seg = (int) Math.floor((ang + Math.PI) / (Math.PI / 8));
                if (seg % 4 == 1) {
                    set(w, x, y0 + 1, z, r < 20.6 ? tiles : sandSlab);
                    return;
                }
            }
        }
        // Low ruined boundary segments on the outer rim.
        if (r >= 43 && r < 44.5 && !spoke) {
            double ang = Math.atan2(dz, dx);
            int seg = (int) Math.floor((ang + Math.PI) / (Math.PI / 6));
            if (bucket(mix(vx + seg, vz, 1400), 3) != 0) {
                int h = 1 + bucket(mix(x, z, 1401), 3) / 2;
                for (int y = 1; y <= h; y++) set(w, x, y0 + y, z, weatherMix(weather, y, stone, tiles, base));
                if (weather < 18) set(w, x, y0 + h + 1, z, sandSlab);
            }
            return;
        }
        if (!spoke && !ring && r > 36 && weather < 5) set(w, x, y0 + 1, z, weather < 2 ? clay : sandSlab);
    }

    private static IBlockState weatherMix(int weather, int y, IBlockState stone, IBlockState tiles, IBlockState base) {
        int n = (weather + y * 17) % 100;
        if (n < 64) return stone;
        if (n < 82) return tiles;
        if (n < 94) return base;
        return Blocks.STAINED_HARDENED_CLAY.getStateFromMeta(1);
    }

    private static void spawnVillagers(World w, int vx, int vz) {
        // nine wanderers around the plaza
        for (int k = 0; k < 9; k++) {
            double a = k * Math.PI * 2 / 9 + 0.4;
            double x = vx + 0.5 + Math.cos(a) * 14, z = vz + 0.5 + Math.sin(a) * 14;
            EntityAlienVillager v = new EntityAlienVillager(w);
            v.setLocationAndAngles(x, FLOOR_Y + 1, z, (float) (k * 40), 0F);
            v.enablePersistence();
            w.spawnEntity(v);
        }
        // three meditate in huts, facing the spire
        for (int k = 0; k < HUTS; k += 3) {
            double a = hutAngle(vx, vz, k);
            double x = vx + 0.5 + Math.cos(a) * (HUT_RING - 1.5), z = vz + 0.5 + Math.sin(a) * (HUT_RING - 1.5);
            EntityAlienVillager v = new EntityAlienVillager(w);
            float yaw = (float) Math.toDegrees(Math.atan2(-(vx - x), vz - z));
            v.setLocationAndAngles(x, FLOOR_Y + 1, z, yaw, 0F);
            v.rotationYawHead = yaw; v.renderYawOffset = yaw;
            v.setMeditating(true);
            v.enablePersistence();
            w.spawnEntity(v);
        }
        // two resident survey drones
        for (int k = 0; k < 2; k++) {
            EntityXenolithDrone d = new EntityXenolithDrone(w);
            d.setLocationAndAngles(vx + 0.5 + (k == 0 ? 20 : -20), FLOOR_Y + 12, vz + 0.5, 0F, 0F);
            d.enablePersistence();
            w.spawnEntity(d);
        }
    }
}
