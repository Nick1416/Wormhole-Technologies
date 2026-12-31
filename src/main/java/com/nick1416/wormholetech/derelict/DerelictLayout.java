package com.nick1416.wormholetech.derelict;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.block.StargatePortalBlock;
import com.nick1416.wormholetech.entity.EntityGiantEmeraldSentinel;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.stargate.GateShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.storage.loot.LootTableList;

import java.util.Random;

/**
 * The derelict vessel: an endless one-deck labyrinth between two hull layers, floating in space.
 * Everything is decided per chunk from hashes of global coordinates, so a chunk never needs its
 * neighbours (no cascading generation).
 *
 * Grid: 4-block cells; walls on every x%4==0 / z%4==0 line, 3-wide corridors. Maze chunks carve a
 * spanning tree over their 16 cells and every chunk edge has fixed doorways (see segmentOpen), so
 * the whole deck is connected. Some chunks are open rooms (walls
 * inside removed, doorways forced in the middle of each side): plain rooms with a chest, modulator
 * rooms (Quantum Field Modulator in its cradle + Giant Emerald Sentinel), and the hub at chunk 0,0
 * with the return gate.
 */
public final class DerelictLayout {
    private DerelictLayout() {}

    public static final int HULL_LOW = 63, FLOOR = 64, CEIL = 69, HULL_HIGH = 70;
    /** Modulator halls are taller: ceiling and outer hull above the normal deck. */
    public static final int HALL_CEIL = 74, HALL_HULL = 75;
    public static final int TYPE_MAZE = 0, TYPE_ROOM = 1, TYPE_MODULATOR = 2, TYPE_HUB = 3;
    /** Return gate in the hub: 2x3 opening, frame x 6..9, y 64..68 at z 8. */
    public static final GateShape GATE = new GateShape(new BlockPos(7, FLOOR + 1, 8), EnumFacing.Axis.X, 2, 3);
    public static final ResourceLocation ROOM_LOOT = LootTableList.register(new ResourceLocation(WormholeTech.MODID, "chests/derelict_room"));

    private static long mix(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ 0x5DEECE66DL;
        h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33; h *= 0xC4CEB9FE1A85EC53L; h ^= h >>> 33;
        return h;
    }

    private static int bucket(long h, int n) { return (int) ((h >>> 1) % n); }

    /**
     * Modulator halls are 3x3 chunks. The world is split into 16x16-chunk regions; each region holds
     * one hall with probability 256/N (N = derelictModulatorRoomChance, so on average one hall per N
     * chunks), at a hashed offset that keeps the hall inside the region. Any chunk can work out from
     * its own coordinates whether it is part of a hall, so no neighbour generation is needed.
     * Halls never come within 2 chunks of the hub.
     * @return the hall's minimum chunk {x, z}, or null if chunk (cx, cz) is not in a hall
     */
    public static int[] modulatorHall(int cx, int cz) {
        int n = ModConfig.derelictModulatorRoomChance;
        if (n <= 0) return null;
        int rx = cx >> 4, rz = cz >> 4;
        if (n > 256 && bucket(mix(rx, rz, 77), n) >= 256) return null;
        int ax = (rx << 4) + bucket(mix(rx, rz, 78), 14), az = (rz << 4) + bucket(mix(rx, rz, 79), 14);
        if (ax <= 2 && ax + 2 >= -2 && az <= 2 && az + 2 >= -2) return null; // hub exclusion
        if (cx < ax || cx > ax + 2 || cz < az || cz > az + 2) return null;
        return new int[] { ax, az };
    }

    /** Is chunk (cx, cz) the centre chunk of a hall (cradle, modulator, Giant Sentinel)? */
    public static boolean isHallCentre(int cx, int cz) {
        int[] h = modulatorHall(cx, cz);
        return h != null && h[0] + 1 == cx && h[1] + 1 == cz;
    }

    private static boolean sameHall(int ax, int az, int bx, int bz) {
        int[] a = modulatorHall(ax, az), b = modulatorHall(bx, bz);
        return a != null && b != null && a[0] == b[0] && a[1] == b[1];
    }

    /** Block column (x, z) lies inside a hall and off its outer boundary lines. */
    private static boolean hallInterior(int x, int z) {
        int[] h = modulatorHall(x >> 4, z >> 4);
        return h != null && x != h[0] << 4 && z != h[1] << 4;
    }

    /** Column touches a hall from its boundary (outer wall line, owned by either side). */
    private static boolean hallBoundary(int x, int z) {
        if (hallInterior(x, z)) return false;
        return modulatorHall(x >> 4, z >> 4) != null || modulatorHall((x - 1) >> 4, z >> 4) != null
                || modulatorHall(x >> 4, (z - 1) >> 4) != null || modulatorHall((x - 1) >> 4, (z - 1) >> 4) != null;
    }

    public static int chunkType(int cx, int cz) {
        if (cx == 0 && cz == 0) return TYPE_HUB;
        if (modulatorHall(cx, cz) != null) return TYPE_MODULATOR;
        int roomChance = ModConfig.derelictRoomChance;
        if (roomChance > 0 && bucket(mix(cx, cz, 31), roomChance) == 0) return TYPE_ROOM;
        return TYPE_MAZE;
    }

    private static boolean isRoom(int cx, int cz) { return chunkType(cx, cz) != TYPE_MAZE; }

    /**
     * Connectivity guarantee. Every chunk is a 4x4 grid of cells. Inside a maze chunk the open wall
     * segments always contain a spanning tree of all 16 cells (randomised Kruskal seeded by the chunk
     * coordinates), plus a few extra openings for loops. Room chunks are fully open inside. On every
     * chunk edge, the segments at cell positions 1 and 2 along the edge are ALWAYS open (fixed
     * doorways), for every chunk type. So each chunk is internally connected and joined to all 4
     * neighbours: the whole deck is one connected region and nothing can be sealed off.
     */
    private static final ThreadLocal<long[]> TREE_CACHE = new ThreadLocal<>();

    /** Bits 0..11: segment between cell (i, j) and (i+1, j), index j*3+i. Bits 12..23: between (i, j) and (i, j+1), index 12+i*3+j. */
    static long mazeMask(int cx, int cz) {
        long[] c = TREE_CACHE.get();
        if (c != null && c[0] == cx && c[1] == cz) return c[2];
        int[] parent = new int[16];
        for (int i = 0; i < 16; i++) parent[i] = i;
        int[] order = new int[24];
        for (int i = 0; i < 24; i++) order[i] = i;
        Random r = new Random(mix(cx, cz, 99));
        for (int i = 23; i > 0; i--) { int k = r.nextInt(i + 1); int t = order[i]; order[i] = order[k]; order[k] = t; }
        long mask = 0;
        for (int e : order) {
            int a, b;
            if (e < 12) { int j = e / 3, i = e % 3; a = j * 4 + i; b = a + 1; }
            else { int i = (e - 12) / 3, j = (e - 12) % 3; a = j * 4 + i; b = a + 4; }
            int ra = find(parent, a), rb = find(parent, b);
            if (ra != rb) { parent[ra] = rb; mask |= 1L << e; }
            else if (r.nextInt(100) < 25) mask |= 1L << e; // extra loops
        }
        TREE_CACHE.set(new long[] { cx, cz, mask });
        return mask;
    }

    private static int find(int[] p, int x) { while (p[x] != x) { p[x] = p[p[x]]; x = p[x]; } return x; }

    /** Is the wall segment on {@code line} (a multiple of 4) at {@code cell} open? axis 0 = x line, 1 = z line. */
    private static boolean segmentOpen(int line, int cell, int axis) {
        int cellA = (line >> 2) - 1, cellB = line >> 2;
        int chA = cellA >> 2, chB = cellB >> 2, chO = cell >> 2;
        int along = cell & 3;
        int cx = axis == 0 ? chA : chO, cz = axis == 0 ? chO : chA;
        if (chA != chB) {
            if (axis == 0 ? sameHall(chA, chO, chB, chO) : sameHall(chO, chA, chO, chB)) return true; // inside a hall
            return along == 1 || along == 2;   // fixed doorways on every chunk edge
        }
        if (isRoom(cx, cz)) return true;
        int i = cellA & 3;                                   // cell index across the line (0..2)
        int bit = axis == 0 ? along * 3 + i : 12 + along * 3 + i;
        return (mazeMask(cx, cz) >> bit & 1) != 0;
    }

    /** Post at the corner (x, z), both multiples of 4: solid unless all four cells are inside one room chunk. */
    private static boolean postOpen(int x, int z) {
        int cx = x >> 4, cz = z >> 4;
        if ((x & 15) == 0 || (z & 15) == 0)
            return sameHall((x - 1) >> 4, (z - 1) >> 4, cx, cz) && sameHall(cx, (z - 1) >> 4, (x - 1) >> 4, cz) && sameHall(cx, cz, cx, (z - 1) >> 4);
        return isRoom(cx, cz);
    }

    /** Bulkhead column at (x, z)? Package-visible for the connectivity check. */
    static boolean wallAt(int x, int z) {
        boolean lx = (x & 3) == 0, lz = (z & 3) == 0;
        if (lx && lz) return !postOpen(x, z);
        if (lx) return !segmentOpen(x, z >> 2, 0);
        if (lz) return !segmentOpen(z, x >> 2, 1);
        return false;
    }

    public static void fill(ChunkPrimer p, int cx, int cz) {
        IBlockState plating = Registration.HULL_PLATING.getDefaultState();
        IBlockState wall = Registration.HULL_BULKHEAD.getDefaultState();
        IBlockState window = Registration.HULL_WINDOW.getDefaultState();
        IBlockState lamp = Registration.HULL_LAMP.getDefaultState();
        int type = chunkType(cx, cz);
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = (cx << 4) + lx, z = (cz << 4) + lz;
                int cellX = x >> 2, cellZ = z >> 2;
                boolean centre = (x & 3) == 2 && (z & 3) == 2;
                boolean cellInner = (x & 3) != 0 && (z & 3) != 0;
                long ch = mix(cellX, cellZ, 5);
                boolean skylight = cellInner && bucket(ch, 11) == 0;     // ceiling viewport over this cell
                boolean floorView = cellInner && bucket(ch, 23) == 1;    // floor viewport
                p.setBlockState(lx, HULL_LOW, lz, plating);
                p.setBlockState(lx, FLOOR, lz, floorView ? window : plating);
                p.setBlockState(lx, CEIL, lz, skylight ? window : (centre && ((cellX + cellZ) & 1) == 0 ? lamp : plating));
                p.setBlockState(lx, HULL_HIGH, lz, skylight ? window : plating);
                if (floorView) p.setBlockState(lx, HULL_LOW, lz, window);
                if (wallAt(x, z)) for (int y = FLOOR + 1; y < CEIL; y++) p.setBlockState(lx, y, lz, wall);
                if (hallInterior(x, z)) {
                    // tall open hall: lamps in the floor and the high ceiling, nothing at the normal deck height
                    p.setBlockState(lx, FLOOR, lz, centre && ((cellX + cellZ) & 1) == 1 ? lamp : plating);
                    p.setBlockState(lx, HULL_LOW, lz, plating);
                    p.setBlockState(lx, CEIL, lz, Blocks.AIR.getDefaultState());
                    p.setBlockState(lx, HULL_HIGH, lz, Blocks.AIR.getDefaultState());
                    p.setBlockState(lx, HALL_CEIL, lz, centre ? lamp : plating);
                    p.setBlockState(lx, HALL_HULL, lz, plating);
                } else if (hallBoundary(x, z)) {
                    // outer hall wall continues up to the high ceiling, sealed on top
                    boolean wallLamp = wallAt(x, z) && (((x & 3) == 2) || ((z & 3) == 2));
                    if (wallLamp) p.setBlockState(lx, FLOOR + 3, lz, lamp);
                    for (int y = CEIL; y <= HALL_CEIL; y++) p.setBlockState(lx, y, lz, wall);
                    p.setBlockState(lx, HALL_HULL, lz, plating);
                }
            }
        }
        decorate(p, cx, cz, type);
        if (type == TYPE_ROOM || type == TYPE_HUB) {
            for (int[] c : new int[][] { { 3, 3 }, { 12, 3 }, { 3, 12 }, { 12, 12 } }) p.setBlockState(c[0], CEIL, c[1], lamp);
        }
        placeGuideLamps(p, cx, cz, type);
        if (isHallCentre(cx, cz)) {
            IBlockState cradle = Registration.MODULATOR_CRADLE.getDefaultState();
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    p.setBlockState(8 + dx, FLOOR + 1, 8 + dz, cradle);
                    if (dx != 0 && dz != 0) {
                        p.setBlockState(8 + dx, FLOOR + 2, 8 + dz, cradle);
                        p.setBlockState(8 + dx, FLOOR + 3, 8 + dz, cradle);
                    }
                }
            p.setBlockState(8, FLOOR + 2, 8, Registration.QUANTUM_FIELD_MODULATOR.getDefaultState()
                    .withProperty(QuantumFieldModulatorBlock.LOCKED, true));
        }
        if (type == TYPE_HUB) {
            IBlockState frame = Registration.ANCIENT_GATE_FRAME.getDefaultState();
            IBlockState portal = Registration.STARGATE_PORTAL.getDefaultState().withProperty(StargatePortalBlock.AXIS, GATE.axis);
            for (int y = -1; y <= GATE.height; y++)
                for (int x = -1; x <= GATE.width; x++) {
                    BlockPos q = GATE.interior(x, y);
                    boolean edge = y == -1 || y == GATE.height || x == -1 || x == GATE.width;
                    p.setBlockState(q.getX(), q.getY(), q.getZ(), edge ? frame : portal);
                }
        }
    }

    /**
     * Exterior hull structures, weathered interior panels and furnished rooms. Walkable corridors keep
     * at least three blocks of headroom, and every room furnishing stays in the outer corners.
     */
    private static void decorate(ChunkPrimer p, int cx, int cz, int type) {
        IBlockState plating = Registration.HULL_PLATING.getDefaultState();
        IBlockState bulk = Registration.HULL_BULKHEAD.getDefaultState();
        IBlockState window = Registration.HULL_WINDOW.getDefaultState();
        IBlockState lamp = Registration.HULL_LAMP.getDefaultState();
        IBlockState gold = Registration.HULL_LAMP_GOLD.getDefaultState();
        IBlockState dark = Blocks.CONCRETE.getDefaultState().withProperty(net.minecraft.block.BlockColored.COLOR,
                net.minecraft.item.EnumDyeColor.GRAY);
        IBlockState slab = Blocks.STONE_SLAB.getStateFromMeta(0);
        int variant = bucket(mix(cx, cz, 2100), 4);
        int rot = bucket(mix(cx, cz, 2101), 4);

        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = (cx << 4) + lx, z = (cz << 4) + lz;
            int n = bucket(mix(x, z, 2102), 100);
            boolean hall = type == TYPE_MODULATOR;
            int roof = hall ? HALL_HULL : HULL_HIGH;

            // Underside: transverse ribs, a central keel and tapered engine housings.
            int dx = Math.abs(lx * 2 - 15), dz = Math.abs(lz * 2 - 15);
            if (p.getBlockState(lx, HULL_LOW, lz).getBlock() != Registration.HULL_WINDOW) {
                if (lx % 4 == 0 || lz == 0) {
                    p.setBlockState(lx, HULL_LOW - 1, lz, bulk);
                    if (lx == 0 || lx == 8) p.setBlockState(lx, HULL_LOW - 2, lz, plating);
                }
                if (dz <= 3 && lx > 0 && lx < 15) {
                    int depth = dz <= 1 ? 3 + variant % 2 : 2;
                    for (int d = 1; d <= depth; d++)
                        p.setBlockState(lx, HULL_LOW - d, lz, d == depth && lx % 4 == 2 ? lamp : bulk);
                }
                if (variant == 1 && (dx >= 9 && dx <= 13) && (dz >= 9 && dz <= 13)) {
                    for (int d = 1; d <= 3; d++) p.setBlockState(lx, HULL_LOW - d, lz,
                            d == 3 && (dx == 11 || dz == 11) ? lamp : plating);
                }
            }

            // Upper hull: ribs, raised service housings and antenna masts.
            boolean sky = p.getBlockState(lx, roof, lz).getBlock() == Registration.HULL_WINDOW;
            if (!sky) {
                if (hall) {
                    int[] h = modulatorHall(cx, cz);
                    int hx = Math.abs(x - (h[0] * 16 + 24)), hz = Math.abs(z - (h[1] * 16 + 24));
                    int m = Math.max(hx, hz);
                    if (m < 18) {
                        int rise = (18 - m) / 3;
                        for (int d = 1; d <= rise; d++) {
                            boolean shell = d >= rise - 1 || hx % 6 == 0 || hz % 6 == 0;
                            if (shell) p.setBlockState(lx, roof + d, lz,
                                    (hx % 6 == 0 || hz % 6 == 0) ? bulk : d == rise && hx < 3 && hz < 3 ? window : plating);
                        }
                    }
                    if (hx == 0 && hz == 0) {
                        int baseY = roof + 6;
                        for (int d = 0; d < 8; d++) p.setBlockState(lx, baseY + d, lz, d == 7 ? gold : bulk);
                    }
                } else if (type == TYPE_HUB) {
                    int m = Math.max(dx, dz) / 2;
                    int rise = m <= 2 ? 5 : m <= 4 ? 3 : m <= 6 ? 1 : 0;
                    for (int d = 1; d <= rise; d++)
                        p.setBlockState(lx, roof + d, lz, d == rise ? (m == 2 ? lamp : bulk) : plating);
                } else if (type == TYPE_ROOM) {
                    int m = Math.max(dx, dz);
                    int rise = m <= 7 ? 2 + variant % 2 : m <= 11 ? 1 : 0;
                    for (int d = 1; d <= rise; d++) {
                        boolean edge = (m >= 7 && d == 2) || d == rise;
                        if (edge || m >= 9)
                            p.setBlockState(lx, roof + d, lz, d == rise && variant == 2 && m <= 3 ? window : plating);
                        else p.setBlockState(lx, roof + d, lz, plating);
                    }
                    if ((lx == 3 || lx == 12) && lz == 3) {
                        int mast = 3 + variant;
                        for (int d = 1; d <= mast; d++) p.setBlockState(lx, roof + 3 + d - 1, lz,
                                d == mast ? lamp : bulk);
                        // Ensure the mast meets the housing below.
                        for (int d = 1; d <= 3; d++) if (p.getBlockState(lx, roof + d, lz).getBlock() == Blocks.AIR)
                            p.setBlockState(lx, roof + d, lz, bulk);
                    }
                } else if (wallAt(x, z) && ((x & 3) == 0) && ((z & 3) == 0)) {
                    for (int d = 1; d <= 1 + (n % 2); d++) p.setBlockState(lx, roof + d, lz, bulk);
                } else if (lx == 8 && variant != 3) {
                    p.setBlockState(lx, roof + 1, lz, lz % 4 == 2 ? lamp : bulk);
                }
            }

            // Weathered interior walls and inset viewports; solid columns remain solid.
            if (wallAt(x, z)) {
                boolean post = (x & 3) == 0 && (z & 3) == 0;
                for (int y = FLOOR + 1; y < CEIL; y++) {
                    IBlockState cur = p.getBlockState(lx, y, lz);
                    if (cur != bulk) continue;
                    if (post) {
                        if (y == FLOOR + 3 && n % 3 == 0) p.setBlockState(lx, y, lz, lamp);
                        else if (y == FLOOR + 1) p.setBlockState(lx, y, lz, plating);
                    } else if (y == FLOOR + 2 && n < 14) p.setBlockState(lx, y, lz, window);
                    else if (y == FLOOR + 2 && n < 18) p.setBlockState(lx, y, lz, lamp);
                    else if ((y == FLOOR + 1 && n < 55) || n > 88) p.setBlockState(lx, y, lz, plating);
                    else if (n >= 80 && y == FLOOR + 1) p.setBlockState(lx, y, lz, bulk);
                }
            } else if (((x & 3) == 0 || (z & 3) == 0) && !hall) {
                // Overhead ribs across doorways leave the lower three blocks open.
                int along = (x & 3) == 0 ? (z & 3) : (x & 3);
                if (along == 1 || along == 3) {
                    net.minecraft.util.EnumFacing f;
                    if ((x & 3) == 0) f = along == 1 ? EnumFacing.NORTH : EnumFacing.SOUTH;
                    else f = along == 1 ? EnumFacing.WEST : EnumFacing.EAST;
                    p.setBlockState(lx, CEIL - 1, lz, Blocks.STONE_BRICK_STAIRS.getDefaultState()
                            .withProperty(net.minecraft.block.BlockStairs.FACING, f)
                            .withProperty(net.minecraft.block.BlockStairs.HALF, net.minecraft.block.BlockStairs.EnumHalf.TOP));
                }
            }

            // Floor inlays indicate each room's purpose.
            if (!wallAt(x, z) && p.getBlockState(lx, FLOOR, lz) == plating) {
                if ((type == TYPE_ROOM || type == TYPE_HUB) && (lx == 7 || lx == 8 || lz == 7 || lz == 8))
                    p.setBlockState(lx, FLOOR, lz, (lx + lz) % 4 == 0 ? lamp : bulk);
                else if (type == TYPE_MAZE && (x & 3) == 2 && (z & 3) == 2 && n < 30)
                    p.setBlockState(lx, FLOOR, lz, bulk);
            }
        }

        if (type == TYPE_ROOM || type == TYPE_HUB) {
            // Four corner installations, rotated between rooms.
            for (int corner = 0; corner < 4; corner++) {
                int kind = (variant + corner + (type == TYPE_HUB ? 1 : 0)) % 4;
                for (int a = 1; a <= 4; a++) for (int b = 1; b <= 4; b++) {
                    if (a + b > 6) continue;
                    int c = (corner + rot) & 3;
                    int lx = (c == 1 || c == 2) ? 16 - a : a;
                    int lz = (c == 2 || c == 3) ? 16 - b : b;
                    int y = FLOOR + 1;
                    if (kind == 0) { // storage bays
                        if (a == 1 || b == 1) {
                            p.setBlockState(lx, y, lz, bulk);
                            if ((a + b) % 2 == 0) p.setBlockState(lx, y + 1, lz, plating);
                            if (a == 1 && b == 1) {
                                p.setBlockState(lx, y + 1, lz, bulk);
                                p.setBlockState(lx, y + 2, lz, bulk);
                                p.setBlockState(lx, y + 3, lz, lamp);
                            }
                        }
                    } else if (kind == 1) { // crew quarters
                        if (a == 1) {
                            p.setBlockState(lx, y, lz, plating);
                            p.setBlockState(lx, y + 2, lz, plating);
                            if (b == 1 || b == 4) {
                                p.setBlockState(lx, y + 1, lz, bulk);
                                p.setBlockState(lx, y + 3, lz, lamp);
                            }
                        } else if (b == 1) {
                            p.setBlockState(lx, y, lz, Blocks.BOOKSHELF.getDefaultState());
                            p.setBlockState(lx, y + 1, lz, Blocks.BOOKSHELF.getDefaultState());
                        }
                    } else if (kind == 2) { // control stations
                        if (a + b == 4 || a + b == 5) {
                            if (a <= 3 && b <= 3) {
                                p.setBlockState(lx, y, lz, dark);
                                if ((a + b) % 2 == 0) p.setBlockState(lx, y + 1, lz, lamp);
                                else p.setBlockState(lx, y + 1, lz, slab);
                            }
                        } else if (a == 1 && b == 1) {
                            for (int h = 0; h < 4; h++) p.setBlockState(lx, y + h, lz, h == 2 ? window : bulk);
                        }
                    } else { // collapsed machinery and debris
                        int n = bucket(mix((cx << 4) + lx, (cz << 4) + lz, 2200), 100);
                        if (a == 1 && b == 1) {
                            p.setBlockState(lx, y, lz, bulk);
                            p.setBlockState(lx, y + 1, lz, bulk);
                            p.setBlockState(lx, y + 2, lz, plating);
                        } else if (a + b <= 3) p.setBlockState(lx, y, lz, n < 50 ? plating : dark);
                        else if (n < 45) p.setBlockState(lx, y, lz, slab);
                    }
                }
            }
        }

        if (type == TYPE_MODULATOR) {
            int[] h = modulatorHall(cx, cz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = (cx << 4) + lx, z = (cz << 4) + lz;
                if (!hallInterior(x, z)) continue;
                int hx = x - (h[0] * 16 + 24), hz = z - (h[1] * 16 + 24);
                int ax = Math.abs(hx), az = Math.abs(hz);
                // Tall ribbed columns away from the central cradle and its guardian.
                boolean column = (ax == 16 || ax == 8) && (az == 16) || (az == 16 || az == 8) && ax == 16;
                if (column) {
                    for (int y = FLOOR + 1; y < HALL_CEIL; y++)
                        p.setBlockState(lx, y, lz, y == FLOOR + 4 || y == HALL_CEIL - 2 ? lamp : y % 3 == 0 ? plating : bulk);
                } else if ((ax == 15 || ax == 17) && az == 16 || (az == 15 || az == 17) && ax == 16) {
                    p.setBlockState(lx, FLOOR + 1, lz, plating);
                } else if (ax == 20 && az >= 3 && az <= 10 && az % 7 != 0) {
                    p.setBlockState(lx, FLOOR + 1, lz, dark);
                    p.setBlockState(lx, FLOOR + 2, lz, az % 3 == 0 ? lamp : slab);
                } else if (Math.max(ax, az) == 4) {
                    p.setBlockState(lx, FLOOR, lz, (hx + hz) % 2 == 0 ? gold : bulk);
                }
                // High crossbeams below the ceiling.
                if ((ax == 16 || az == 16) && ax <= 20 && az <= 20)
                    p.setBlockState(lx, HALL_CEIL - 1, lz, bulk);
            }
        }
    }

    /**
     * Gold Hull Lamps in the ceiling over the cells leading to each modulator room doorway: three cells
     * deep into each neighbouring chunk plus the doorway cells inside the room. Ceiling only, so no
     * path is ever blocked. Decided from chunk types alone (no neighbour generation needed).
     */
    private static void placeGuideLamps(ChunkPrimer p, int cx, int cz, int type) {
        IBlockState gold = Registration.HULL_LAMP_GOLD.getDefaultState();
        int[][] dirs = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
        for (int[] d : dirs) {
            boolean sameHallSide = sameHall(cx, cz, cx + d[0], cz + d[1]);
            boolean towardRoom = !sameHallSide && chunkType(cx + d[0], cz + d[1]) == TYPE_MODULATOR;
            boolean hallEdge = type == TYPE_MODULATOR && !sameHallSide;
            int depthMax = towardRoom ? 4 : (hallEdge ? 1 : 0);
            for (int depth = 0; depth < depthMax; depth++)
                for (int along = 1; along <= 2; along++) {
                    // cell index across: 0 is the cell touching the edge in direction d
                    int across = d[0] + d[1] < 0 ? depth : 3 - depth;
                    int cellX = d[0] != 0 ? across : along, cellZ = d[0] != 0 ? along : across;
                    p.setBlockState(cellX * 4 + 2, hallEdge && !towardRoom ? HALL_CEIL : CEIL, cellZ * 4 + 2, gold);
                }
        }
    }

    /** Called from the chunk generator's populate: blocks/entities inside this chunk only. */
    public static void populate(World w, int cx, int cz, Random rand) {
        int type = chunkType(cx, cz);
        int bx = cx << 4, bz = cz << 4;
        if (type == TYPE_ROOM && rand.nextInt(2) == 0) {
            BlockPos c = new BlockPos(bx + 2 + rand.nextInt(12), FLOOR + 1, bz + 2 + rand.nextInt(12));
            if (w.isAirBlock(c) || !wallAt(c.getX(), c.getZ()) && w.getTileEntity(c) == null) {
                w.setBlockState(c, Blocks.CHEST.getDefaultState(), 2);
                BlockPos above = c.up();
                if (!w.isAirBlock(above) && !wallAt(above.getX(), above.getZ()) && w.getTileEntity(above) == null)
                    w.setBlockState(above, Blocks.AIR.getDefaultState(), 2);
                TileEntity te = w.getTileEntity(c);
                if (te instanceof TileEntityChest) ((TileEntityChest) te).setLootTable(ROOM_LOOT, rand.nextLong());
            }
        }
        if (isHallCentre(cx, cz)) {
            BlockPos home = new BlockPos(bx + 8, FLOOR + 1, bz + 8);
            if (w.getEntitiesWithinAABB(EntityGiantEmeraldSentinel.class, new AxisAlignedBB(home).grow(16)).isEmpty()) {
                EntityGiantEmeraldSentinel g = new EntityGiantEmeraldSentinel(w);
                g.setLocationAndAngles(bx + 3.5, FLOOR + 1, bz + 3.5, rand.nextFloat() * 360F, 0F);
                g.setHome(home);
                g.onInitialSpawn(w.getDifficultyForLocation(home), null);
                w.spawnEntity(g);
            }
        }
    }

    /** Centre chunk of the nearest modulator hall to the hub (search radius in chunks), or null. */
    public static int[] findModulatorRoom(int r) { return findModulatorRoom(0, 0, r); }

    /** Centre chunk of the nearest modulator hall to chunk (cx, cz), searching out to r chunks, or null. */
    public static int[] findModulatorRoom(int cx, int cz, int r) {
        int[] best = null;
        long bestD = Long.MAX_VALUE;
        for (int d = 0; d <= r; d++) {
            if (best != null && (long) (d - 2) * (d - 2) > bestD) break;
            for (int x = -d; x <= d; x++)
                for (int z = -d; z <= d; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != d || !isHallCentre(cx + x, cz + z)) continue;
                    long dd = (long) x * x + (long) z * z;
                    if (dd < bestD) { bestD = dd; best = new int[] { cx + x, cz + z }; }
                }
        }
        return best;
    }
}
