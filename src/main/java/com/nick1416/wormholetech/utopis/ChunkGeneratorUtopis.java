package com.nick1416.wormholetech.utopis;

import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.BlockColored;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;

import java.util.List;
import java.util.Random;

/**
 * A fully artificial world: a concrete crust, a street grid every 32 blocks, and on each city block one tower of
 * white concrete and glass, many of them broken. Everything is decided per column, so there is no populate step,
 * no ores and nothing natural.
 */
public class ChunkGeneratorUtopis implements IChunkGenerator {
    public static final int GROUND = 60, CELL = 32;
    /** Towers with a guarded modulator lab in the lobby (about 9% of chunks; the vessel has about 3%). */
    public static final int LAB_PERCENT = 35;
    public static final net.minecraft.util.ResourceLocation LAB_LOOT = new net.minecraft.util.ResourceLocation(
            com.nick1416.wormholetech.WormholeTech.MODID, "chests/utopis_lab");
    private final World world;
    private final long seed;
    private static final IBlockState BEDROCK = Blocks.BEDROCK.getDefaultState();
    private static final IBlockState CRUST = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.GRAY);
    private static final IBlockState ROAD = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.BLACK);
    private static final IBlockState LINE = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.LIME);
    private static final IBlockState PLAZA = Blocks.QUARTZ_BLOCK.getDefaultState();
    private static final IBlockState WALL = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.WHITE);
    private static final IBlockState GLASS = Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.LIGHT_BLUE);
    private static final IBlockState FLOOR = Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.SILVER);

    public ChunkGeneratorUtopis(World world) {
        this.world = world;
        this.seed = world.getSeed() ^ 0x0710915L;
    }

    /** Tower on a city block: {x0, z0, x1, z1, height, damage%, accent}. */
    private int[] tower(int cx, int cz) {
        Random r = new Random(seed ^ (cx * 341873128712L + cz * 132897987541L));
        if (Math.abs(cx) <= 0 && Math.abs(cz) <= 0) return null; // the arrival square stays open
        if (r.nextInt(8) == 0) return null;                        // an empty plaza
        int inset = 6 + r.nextInt(5);
        int x0 = cx * CELL + inset, z0 = cz * CELL + inset, x1 = cx * CELL + CELL - inset - r.nextInt(3), z1 = cz * CELL + CELL - inset - r.nextInt(3);
        int h = 10 + r.nextInt(r.nextInt(4) == 0 ? 120 : 50);
        int damage = r.nextInt(3) == 0 ? 0 : 5 + r.nextInt(30);
        boolean lab = r.nextInt(100) < LAB_PERCENT;
        return new int[] { x0, z0, x1, z1, Math.min(250 - GROUND, h), damage, r.nextInt(3), lab ? 1 : 0 };
    }

    private net.minecraft.block.state.IBlockState towerStone(int x, int y, int z, int[] t) {
        int n = hash(seed ^ 0x51L, x, y, z);
        if (t[5] > 0 && n < 6) return Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.GRAY);
        if (n < 20) return Blocks.CONCRETE.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.SILVER);
        if (t[6] == 1 && n < 32) return Blocks.QUARTZ_BLOCK.getDefaultState();
        return WALL;
    }

    private static net.minecraft.block.state.IBlockState stair(net.minecraft.util.EnumFacing f, boolean top) {
        net.minecraft.block.state.IBlockState s = Blocks.QUARTZ_STAIRS.getDefaultState()
                .withProperty(net.minecraft.block.BlockStairs.FACING, f);
        return top ? s.withProperty(net.minecraft.block.BlockStairs.HALF, net.minecraft.block.BlockStairs.EnumHalf.TOP) : s;
    }

    /** Buttresses, collapsed debris and light posts in the yard around a tower. */
    private void yard(ChunkPrimer p, int lx, int lz, int x, int z, int[] t) {
        if (x == 7 && z == 7) return;
        net.minecraft.util.EnumFacing f = null;
        int dist = 99, along = 0;
        boolean insideX = x >= t[0] && x <= t[2], insideZ = z >= t[1] && z <= t[3];
        if (insideZ && x < t[0]) { f = net.minecraft.util.EnumFacing.EAST; dist = t[0] - x; along = z - t[1]; }
        else if (insideZ && x > t[2]) { f = net.minecraft.util.EnumFacing.WEST; dist = x - t[2]; along = z - t[1]; }
        else if (insideX && z < t[1]) { f = net.minecraft.util.EnumFacing.SOUTH; dist = t[1] - z; along = x - t[0]; }
        else if (insideX && z > t[3]) { f = net.minecraft.util.EnumFacing.NORTH; dist = z - t[3]; along = x - t[0]; }
        else {
            int dx = x < t[0] ? t[0] - x : x > t[2] ? x - t[2] : 0;
            int dz = z < t[1] ? t[1] - z : z > t[3] ? z - t[3] : 0;
            dist = Math.max(dx, dz);
        }
        int mxc = (t[0] + t[2]) / 2, mzc = (t[1] + t[3]) / 2;
        if (Math.abs(x - mxc) <= 1 || Math.abs(z - mzc) <= 1) {
            if (dist <= 2 && (x == mxc || z == mzc))
                p.setBlockState(lx, GROUND, lz, dist == 1 ? Blocks.SEA_LANTERN.getDefaultState() : FLOOR);
            return;
        }
        if (f != null && dist <= 2 && along % 5 == 0) {
            int bh = dist == 1 ? 5 + hash(seed, t[0], 3, t[1]) % 4 : 2;
            for (int y = 1; y <= bh; y++) p.setBlockState(lx, GROUND + y, lz, towerStone(x, y, z, t));
            p.setBlockState(lx, GROUND + bh + 1, lz, stair(f, false));
            return;
        }
        int n = hash(seed ^ 0xA7L, x, 2, z);
        if (dist <= 3 && n < (t[5] > 0 ? 12 : 3)) {
            p.setBlockState(lx, GROUND, lz, FLOOR);
            p.setBlockState(lx, GROUND + 1, lz, n % 3 == 0 ? stair(net.minecraft.util.EnumFacing.HORIZONTALS[n % 4], false)
                    : n % 3 == 1 ? Blocks.STONE_SLAB.getStateFromMeta(7) : FLOOR);
            if (n % 6 == 5) p.setBlockState(lx, GROUND + 2, lz, Blocks.STONE_SLAB.getStateFromMeta(7));
        } else if (dist == 4 && n == 98) {
            p.setBlockState(lx, GROUND + 1, lz, Blocks.COBBLESTONE_WALL.getDefaultState());
            p.setBlockState(lx, GROUND + 2, lz, Blocks.COBBLESTONE_WALL.getDefaultState());
            p.setBlockState(lx, GROUND + 3, lz, Blocks.SEA_LANTERN.getDefaultState());
        }
    }

    private void towerColumn(ChunkPrimer p, int lx, int lz, int x, int z, int[] t) {
        int mxc = (t[0] + t[2]) / 2, mzc = (t[1] + t[3]) / 2;
        int style = hash(seed ^ 0x1234L, t[0], 7, t[1]) % 4;
        int top = Math.min(245, GROUND + t[4]);
        int dx = x - mxc, dz = z - mzc;
        boolean corner = (x == t[0] || x == t[2]) && (z == t[1] || z == t[3]);
        boolean edge0 = x == t[0] || x == t[2] || z == t[1] || z == t[3];
        // Coherent erosion slopes down toward one side of the tower.
        int collapse = hash(seed, t[0], 9, t[1]) % 4;
        int bias = collapse == 0 ? dx : collapse == 1 ? -dx : collapse == 2 ? dz : -dz;
        int broken = top;
        if (t[5] > 0) {
            int loss = Math.max(0, bias + 8) * t[5] / 35 + hash(seed, x, 0, z) * t[5] / 400;
            broken = Math.max(GROUND + 5, top - loss);
        }
        for (int y = GROUND + 1; y <= broken; y++) {
            int level = y - GROUND;
            int inset = 0;
            if (t[4] >= 20) {
                if (style != 0 && level > t[4] * 2 / 3) inset = 2;
                if (style == 2 && level > t[4] / 3 && level <= t[4] * 2 / 3) inset = 1;
                if (style == 2 && level > t[4] * 2 / 3) inset = 3;
            }
            int x0 = t[0] + inset, x1 = t[2] - inset, z0 = t[1] + inset, z1 = t[3] - inset;
            if (x < x0 || x > x1 || z < z0 || z > z1) {
                // Parapets on the terrace left by a setback.
                if (x == t[0] || x == t[2] || z == t[1] || z == t[3]) {
                    int prevLevel = level - 1;
                    int prevInset = 0;
                    if (t[4] >= 20) {
                        if (style != 0 && prevLevel > t[4] * 2 / 3) prevInset = 2;
                        if (style == 2 && prevLevel > t[4] / 3 && prevLevel <= t[4] * 2 / 3) prevInset = 1;
                        if (style == 2 && prevLevel > t[4] * 2 / 3) prevInset = 3;
                    }
                    if (prevInset < inset && hash(seed, x, y, z) >= t[5])
                        p.setBlockState(lx, y, lz, Blocks.STONE_SLAB.getStateFromMeta(7));
                }
                continue;
            }
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            boolean cor = (x == x0 || x == x1) && (z == z0 || z == z1);
            net.minecraft.block.state.IBlockState s = null;
            boolean rib = (x == x0 || x == x1) ? Math.floorMod(z - z0, 4) == 0 : Math.floorMod(x - x0, 4) == 0;
            if (edge) {
                boolean door = level <= 3 && (Math.abs(x - mxc) <= 0 || Math.abs(z - mzc) <= 0);
                if (!door) {
                    if (cor || level % 5 == 0 || (rib && style != 3))
                        s = t[6] == 0 && cor ? Blocks.IRON_BLOCK.getDefaultState() : towerStone(x, y, z, t);
                    else s = GLASS;
                    if (level == 4 && (Math.abs(x - mxc) <= 1 && (z == z0 || z == z1)
                            || Math.abs(z - mzc) <= 1 && (x == x0 || x == x1)))
                        s = Blocks.SEA_LANTERN.getDefaultState();
                }
            } else if (level % 5 == 0) {
                s = (Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) ? Blocks.SEA_LANTERN.getDefaultState() : FLOOR;
            } else {
                int floor = level % 5;
                int ax = Math.floorMod(x - x0, 6), az = Math.floorMod(z - z0, 6);
                // Office and laboratory partitions, with wide central aisles.
                boolean aisle = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                if (!aisle && level > 3) {
                    if (ax == 3 && az != 3 && az != 4 && floor <= 3) s = az == 0 ? towerStone(x, y, z, t)
                            : floor == 3 ? towerStone(x, y, z, t) : GLASS;
                    else if (az == 1 && (ax == 1 || ax == 5)) {
                        if (floor == 1) s = ax == 1 ? Blocks.END_BRICKS.getDefaultState() : WALL;
                        else if (floor == 2 && ax == 1) s = Blocks.STAINED_GLASS_PANE.getDefaultState()
                                .withProperty(net.minecraft.block.BlockStainedGlassPane.COLOR, EnumDyeColor.CYAN);
                        else if (floor == 2 && ax == 5) s = Blocks.SEA_LANTERN.getDefaultState();
                    }
                } else if (level == 1 && !aisle && t[7] == 0) {
                    // Lobby reception desks.
                    if ((ax == 1 || ax == 2) && az == 1) s = ax == 1 ? Blocks.QUARTZ_BLOCK.getDefaultState()
                            : Blocks.STONE_SLAB.getStateFromMeta(7);
                }
            }
            // Projecting floor bands are added below; keep structural corners through minor damage.
            if (s != null && t[5] > 0 && y > GROUND + 4 && !cor && hash(seed, x, y, z) < t[5] / 2) s = null;
            if (s != null) p.setBlockState(lx, y, lz, s);
            else if (y <= top) p.setBlockState(lx, y, lz, Blocks.AIR.getDefaultState());
        }
        if (broken == top) {
            int inset = 0;
            if (t[4] >= 20) {
                if (style != 0) inset = 2;
                if (style == 2) inset = 3;
            }
            if (x >= t[0] + inset && x <= t[2] - inset && z >= t[1] + inset && z <= t[3] - inset) {
                boolean rim = x == t[0] + inset || x == t[2] - inset || z == t[1] + inset || z == t[3] - inset;
                p.setBlockState(lx, top, lz, rim ? towerStone(x, top, z, t) : FLOOR);
                if (rim) p.setBlockState(lx, top + 1, lz, Blocks.STONE_SLAB.getStateFromMeta(7));
            }
        }
        if (x == mxc && z == mzc && broken >= top - 2) {
            int antenna = 3 + hash(seed, x, 11, z) % 5;
            for (int y = broken + 1; y <= Math.min(252, broken + antenna); y++)
                p.setBlockState(lx, y, lz, y == Math.min(252, broken + antenna)
                        ? Blocks.SEA_LANTERN.getDefaultState() : Blocks.IRON_BARS.getDefaultState());
            if (p.getBlockState(lx, broken, lz).getBlock() == Blocks.AIR)
                p.setBlockState(lx, broken, lz, FLOOR);
        }
    }

    private static int hash(long s, int x, int y, int z) {
        long h = s ^ (x * 73856093L) ^ (y * 19349663L) ^ (z * 83492791L);
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return (int) ((h & 0x7fffffff) % 100);
    }

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        ChunkPrimer p = new ChunkPrimer();
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int x = (chunkX << 4) + lx, z = (chunkZ << 4) + lz;
                int mx = Math.floorMod(x, CELL), mz = Math.floorMod(z, CELL);
                p.setBlockState(lx, 0, lz, BEDROCK);
                for (int y = 1; y < GROUND; y++) p.setBlockState(lx, y, lz, CRUST);
                boolean road = mx < 5 || mz < 5;
                p.setBlockState(lx, GROUND, lz, road ? ((mx == 2 || mz == 2) && (x + z & 3) == 0 ? LINE : ROAD) : PLAZA);
                if (x == 7 && z == 7) p.setBlockState(lx, GROUND + 1, lz, Registration.UTOPIS_CONSOLE.getDefaultState()); // by the arrival gate
                if (road) continue;
                int[] t = tower(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
                if (t == null || x < t[0] || x > t[2] || z < t[1] || z > t[3]) {
                    if ((mx == 8 || mz == 8) && (x * 31 + z * 17 & 15) == 0) p.setBlockState(lx, GROUND + 1, lz, Blocks.SEA_LANTERN.getDefaultState());
                    if (t != null) yard(p, lx, lz, x, z, t);
                    continue;
                }
                towerColumn(p, lx, lz, x, z, t);
                int mxc = (t[0] + t[2]) / 2, mzc = (t[1] + t[3]) / 2;
                int off = t[7] == 1 ? 3 : 1;
                if (x == mxc + off && z == mzc + off && (t[7] == 1 || hash(seed, x, 1, z) < 70)) // a console in the lobby
                    p.setBlockState(lx, GROUND + 1, lz, Registration.UTOPIS_CONSOLE.getDefaultState());
                if (t[7] == 1 && Math.abs(x - mxc) <= 1 && Math.abs(z - mzc) <= 1) { // modulator cradle, like the vessel's halls
                    IBlockState cradle = Registration.MODULATOR_CRADLE.getDefaultState();
                    p.setBlockState(lx, GROUND + 1, lz, cradle);
                    if (x != mxc && z != mzc) { p.setBlockState(lx, GROUND + 2, lz, cradle); p.setBlockState(lx, GROUND + 3, lz, cradle); }
                    else { p.setBlockState(lx, GROUND + 2, lz, Blocks.AIR.getDefaultState()); p.setBlockState(lx, GROUND + 3, lz, Blocks.AIR.getDefaultState()); }
                    if (x == mxc && z == mzc) p.setBlockState(lx, GROUND + 2, lz, Registration.QUANTUM_FIELD_MODULATOR.getDefaultState()
                            .withProperty(com.nick1416.wormholetech.derelict.QuantumFieldModulatorBlock.LOCKED, true));
                }
            }
        Chunk c = new Chunk(world, p, chunkX, chunkZ);
        byte[] biomes = c.getBiomeArray();
        byte id = (byte) Biome.getIdForBiome(Registration.UTOPIS_BIOME);
        for (int i = 0; i < biomes.length; i++) biomes[i] = id;
        c.generateSkylightMap();
        return c;
    }

    /** Guards and loot for labs whose centre lies in this chunk. */
    @Override
    public void populate(int chunkX, int chunkZ) {
        int bx = chunkX << 4, bz = chunkZ << 4;
        for (int cx = Math.floorDiv(bx, CELL) - 1; cx <= Math.floorDiv(bx + 15, CELL); cx++)
            for (int cz = Math.floorDiv(bz, CELL) - 1; cz <= Math.floorDiv(bz + 15, CELL); cz++) {
                int[] t = tower(cx, cz);
                if (t == null || t[7] != 1) continue;
                int mx = (t[0] + t[2]) / 2, mz = (t[1] + t[3]) / 2;
                if (mx >> 4 != chunkX || mz >> 4 != chunkZ) continue;
                Random r = new Random(seed ^ (mx * 31L + mz));
                BlockPos home = new BlockPos(mx, GROUND + 1, mz);
                com.nick1416.wormholetech.entity.EntityGiantEmeraldSentinel g = new com.nick1416.wormholetech.entity.EntityGiantEmeraldSentinel(world);
                g.setLocationAndAngles(mx + 3.5, GROUND + 1, mz + 0.5, r.nextFloat() * 360F, 0F);
                g.setHome(home);
                g.onInitialSpawn(world.getDifficultyForLocation(home), null);
                world.spawnEntity(g);
                for (int i = 0; i < 2; i++) {
                    EntityEmeraldDroid d = new EntityEmeraldDroid(world);
                    d.setLocationAndAngles(mx + 0.5 + i, GROUND + 1, mz + 3.5, r.nextFloat() * 360F, 0F);
                    d.enablePersistence();
                    d.onInitialSpawn(world.getDifficultyForLocation(home), null);
                    world.spawnEntity(d);
                }
                BlockPos chest = new BlockPos(mx + 2, GROUND + 1, mz + 3); // stay on the +x/+z side: those chunks are loaded during populate
                world.setBlockState(chest, Blocks.CHEST.getDefaultState(), 2);
                net.minecraft.tileentity.TileEntity te = world.getTileEntity(chest);
                if (te instanceof net.minecraft.tileentity.TileEntityChest) ((net.minecraft.tileentity.TileEntityChest) te).setLootTable(LAB_LOOT, r.nextLong());
            }
    }
    @Override public boolean generateStructures(Chunk chunkIn, int x, int z) { return false; }
    @Override public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return Registration.UTOPIS_BIOME.getSpawnableList(type);
    }
    @Override public BlockPos getNearestStructurePos(World w, String name, BlockPos pos, boolean find) { return null; }
    @Override public void recreateStructures(Chunk chunkIn, int x, int z) {}
    @Override public boolean isInsideStructure(World w, String name, BlockPos pos) { return false; }
}
