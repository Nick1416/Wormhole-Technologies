package com.nick1416.wormholetech.world;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.loot.LootTableList;

import java.util.Random;

/**
 * Three small Ancient Stone temples for the P3X-1416 surface: an open shrine, a closed sanctum and a
 * stepped pyramid. Footprints are at most 9x9 and placed inside the chunk's population area.
 */
public final class P3XTemples {
    public static final ResourceLocation LOOT = LootTableList.register(new ResourceLocation(WormholeTech.MODID, "chests/p3x_temple"));
    public static final ResourceLocation GUARDIAN_LOOT = LootTableList.register(new ResourceLocation(WormholeTech.MODID, "chests/p3x_guardian_temple"));

    private P3XTemples() {}

    private static final IBlockState ANC = Registration.ANCIENT_STONE.getDefaultState();
    private static final IBlockState FLOOR = Registration.NAQUADRIC_STONE.getDefaultState();
    private static final IBlockState AIR = Blocks.AIR.getDefaultState();

    private static void set(World w, BlockPos p, IBlockState s) {
        if (p.getY() > 0 && p.getY() < 255) w.setBlockState(p, s, 2);
    }

    /** Solid foundation under the footprint (down to the ground, at most 10 blocks) and clear air above. */
    private static void prepare(World w, BlockPos c, int r, int height) {
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                BlockPos col = c.add(dx, -1, dz);
                for (int d = 0; d < 10; d++) {
                    BlockPos p = col.down(d);
                    IBlockState s = w.getBlockState(p);
                    if (d > 0 && s.getMaterial().blocksMovement() && s.getBlock() != Registration.NAQUADAH_CRYSTAL) break;
                    set(w, p, ANC);
                }
                for (int y = 0; y <= height; y++) set(w, c.add(dx, y, dz), AIR);
            }
    }

    private static void chest(World w, Random rand, BlockPos p, EnumFacing facing) {
        if (ModConfig.p3xTempleChestChance <= 0 || rand.nextInt(ModConfig.p3xTempleChestChance) != 0) return;
        set(w, p, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, facing));
        TileEntity te = w.getTileEntity(p);
        if (te instanceof TileEntityChest) ((TileEntityChest) te).setLootTable(LOOT, rand.nextLong());
    }

    private static void crystal(World w, BlockPos p) {
        set(w, p, Registration.NAQUADAH_CRYSTAL.getDefaultState());
    }

    public static void generate(World w, Random rand, BlockPos base) {
        switch (rand.nextInt(3)) {
            case 0: shrine(w, rand, base); break;
            case 1: sanctum(w, rand, base); break;
            default: pyramid(w, rand, base); break;
        }
    }

    /** Open shrine: arched colonnade, broken canopy, crystal altar and rows of prayer benches. */
    static void shrine(World w, Random rand, BlockPos c) {
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        int rx = 3, rz = b.r.nextInt(4) == 0 ? 2 : 3;
        int h = 4 + b.r.nextInt(3);
        b.platform(rx, rz, h + 5, true);
        for (int sx : new int[] { -1, 1 }) {
            boolean intact = sx < 0 || b.r.nextBoolean();
            for (int sz : new int[] { -1, 1 }) {
                int ph = intact ? h : 1 + b.r.nextInt(h - 1);
                b.pillar(sx * rx, sz * (rz - 1), ph, false);
                b.set(sx * rx, ph, sz * (rz - 1), intact ? b.accent : b.slab);
            }
            if (intact) {
                for (int z = -rz + 1; z <= rz - 1; z++) b.set(sx * rx, h, z, b.mix());
                for (int z = -rz + 1; z <= rz - 1; z++)
                    if (b.r.nextInt(4) != 0) b.set(sx * (rx - 1), h, z, b.archStair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
            }
        }
        if (rz == 3) b.archX(0, 3, 3);
        // Central altar and archive lecterns.
        b.set(0, 0, 0, ANC);
        crystal(w, b.at(0, 1, 0));
        for (int sx : new int[] { -1, 1 }) {
            b.set(sx * 2, 0, 1, Blocks.BOOKSHELF.getDefaultState());
            if (b.r.nextBoolean()) b.set(sx * 2, 1, 1, Blocks.BOOKSHELF.getDefaultState());
            b.set(sx, 0, 0, b.stair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
            b.lamp(sx * 2, 0, -1);
        }
        b.rubble(rx, rz, 5);
        for (int z = -rz; z < 0; z++) { b.set(0, 0, z, AIR); b.set(0, 1, z, AIR); }
        b.set(0, 0, rz, AIR);
        chest(w, rand, b.at(rz == 3 ? 0 : 1, 0, rz == 3 ? 2 : -2), b.dir(EnumFacing.NORTH));
    }

    /** Divided sanctum with a rear scriptorium, a tall broken tower and angled buttresses. */
    static void sanctum(World w, Random rand, BlockPos c) {
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        int rx = b.r.nextInt(4) == 0 ? 2 : 3, rz = 3;
        int h = 4 + b.r.nextInt(2);
        b.platform(rx, rz, h + 6, false);
        b.walls(rx, rz, h, 20);
        // Dividing wall with a central passage between the entrance hall and the archive.
        for (int x = -rx + 1; x <= rx - 1; x++) if (x != 0)
            for (int y = 0; y < 2 + b.r.nextInt(2); y++) b.set(x, y, 0, y == 0 ? b.mix() : Blocks.BOOKSHELF.getDefaultState());
        // Partial gabled roof over the rear half.
        for (int z = 0; z <= rz; z++) for (int x = -rx; x <= rx; x++) {
            int y = h + (rx - Math.abs(x)) / 2;
            if (z == 0 && b.r.nextInt(3) == 0) continue;
            b.set(x, y, z, x == 0 ? b.accent : Math.abs(x) == 1 && rx == 3
                    ? b.stair(x < 0 ? EnumFacing.EAST : EnumFacing.WEST) : b.mix());
            for (int yy = h; yy < y; yy++) if (z == rz) b.set(x, yy, z, b.mix());
        }
        int tower = b.r.nextBoolean() ? -rx : rx;
        b.pillar(tower, rz, h + 3 + b.r.nextInt(3), true);
        b.pillar(-tower, rz, h, false);
        for (int sx : new int[] { -1, 1 }) {
            b.set(sx * rx, 0, 1, b.primary);
            b.set(sx * (rx - 1), 0, -1, b.mix());
            crystal(w, b.at(sx * (rx - 1), 1, -1));
        }
        // Buttress steps at the front corners.
        for (int sx : new int[] { -1, 1 }) {
            b.set(sx * rx, 1, -rz, b.primary);
            b.set(sx * (rx - 1), 0, -rz + 1, b.r.nextBoolean() ? b.slab : AIR);
        }
        b.rubble(rx - 1, rz - 1, 4);
        for (int z = -rz; z <= 1; z++) { b.set(0, 0, z, AIR); b.set(0, 1, z, AIR); }
        b.set(0, 0, 2, ANC);
        chest(w, rand, b.at(0, 1, 2), b.dir(EnumFacing.NORTH));
        for (int sx : new int[] { -1, 1 }) b.lamp(sx, 0, 2);
        // Drifts against the outer rear wall.
        for (int x = -rx + 1; x < rx; x++) if (b.r.nextInt(3) == 0) b.set(x, 0, rz, b.earth);
    }

    /** Tall stepped pyramid with a grand stair, eroded corner and a burial chamber within. */
    static void pyramid(World w, Random rand, BlockPos c) {
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        b.platform(4, 4, 12, false);
        int brokenX = b.r.nextBoolean() ? -1 : 1, brokenZ = b.r.nextBoolean() ? -1 : 1;
        for (int step = 0; step <= 4; step++) {
            int rr = 4 - step;
            int baseY = step < 2 ? step * 2 : step + 1;
            int topY = step == 0 ? 1 : step == 1 ? 3 : baseY;
            for (int y = (step == 0 ? 0 : (step == 1 ? 2 : baseY)); y <= topY; y++) {
                for (int x = -rr; x <= rr; x++) for (int z = -rr; z <= rr; z++) {
                    if (step >= 1 && x * brokenX >= rr - 1 + (rr > 2 ? 0 : 1) && z * brokenZ >= rr - 1
                            && b.r.nextInt(4) != 0) continue;
                    boolean edge = Math.abs(x) == rr || Math.abs(z) == rr;
                    IBlockState st = b.mix();
                    if (edge && y == topY && Math.abs(x) != Math.abs(z)) {
                        EnumFacing f = z == -rr ? EnumFacing.SOUTH : z == rr ? EnumFacing.NORTH
                                : x == -rr ? EnumFacing.EAST : EnumFacing.WEST;
                        st = b.r.nextInt(4) == 0 ? b.mix() : b.stair(f);
                    }
                    b.set(x, y, z, st);
                }
            }
        }
        // Summit pedestal remains supported.
        for (int y = 0; y <= 5; y++) b.set(0, y, 2, b.mix());
        b.set(0, 6, 0, AIR);
        // Fill any gap beneath the summit marker.
        for (int y = 3; y <= 5; y++) b.set(0, y, 0, b.primary);
        b.set(0, 6, 0, Blocks.STONEBRICK.getStateFromMeta(3));
        crystal(w, b.at(0, 7, 0));

        // Burial chamber and entrance tunnel.
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < 3; y++) {
            if (y == 2 && Math.abs(z) == 1) { b.set(x, y, z, b.mix()); continue; }
            b.set(x, y, z, AIR);
        }
        for (int z = -4; z <= -2; z++) for (int y = 0; y < 2; y++) b.set(0, y, z, AIR);
        b.set(-1, 2, -4, AIR);
        b.set(1, 2, -4, AIR);
        b.set(-1, 0, -4, b.primary); b.set(1, 0, -4, b.primary);
        b.set(-1, 1, -4, b.primary); b.set(1, 1, -4, b.primary);
        b.set(-1, 2, -4, b.primary); b.set(1, 2, -4, b.primary);
        b.set(0, 2, -4, b.accent);
        b.set(-1, 3, -4, b.slab); b.set(0, 3, -4, b.primary); b.set(1, 3, -4, b.slab);

        // Sarcophagus, archive and crystal lamps.
        b.set(-1, 0, -1, AIR);
        crystal(w, b.at(-1, 0, -1));
        for (int z = -1; z <= 0; z++) {
            b.set(2, 0, z, Blocks.BOOKSHELF.getDefaultState());
            b.set(2, 1, z, Blocks.BOOKSHELF.getDefaultState());
        }
        b.set(-2, 0, 0, b.accent);
        b.set(-2, 0, 1, b.accent);
        b.set(-2, 1, 0, b.slab);
        b.set(-2, 1, 1, b.slab);
        b.lamp(1, 0, 1);
        chest(w, rand, b.at(0, 0, 1), b.dir(EnumFacing.NORTH));
        // Buried corners.
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            if (b.r.nextBoolean()) {
                b.set(sx * 4, 0, sz * 4, b.earth);
                b.set(sx * 4, 1, sz * 4, AIR);
            }
        }
    }

    /**
     * Guardian temple: an arena ringed by buttresses and uneven towers, with archive alcoves and a
     * raised altar. Centred on the chunk corner (+16); the radius-6 footprint avoids cascading chunks.
     */
    public static void guardianTemple(World w, Random rand, BlockPos c) {
        final int r = 6, h = 7;
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        b.platform(r, r, 15, false);
        b.walls(r, r, h, 18);
        IBlockState books = Blocks.BOOKSHELF.getDefaultState();

        // Corner towers of differing heights; one tower is always broken.
        int broken = b.r.nextInt(4), index = 0;
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            int th = index++ == broken ? 4 + b.r.nextInt(3) : 9 + b.r.nextInt(4);
            for (int ax = 0; ax <= 1; ax++) for (int az = 0; az <= 1; az++) {
                int x = sx * (r - ax), z = sz * (r - az);
                int local = ax + az == 0 ? th : Math.max(2, th - 2 - b.r.nextInt(2));
                for (int y = 0; y < local; y++)
                    b.set(x, y, z, y == th - 1 || y == 4 ? b.accent : b.mix());
            }
            if (th > 8) {
                b.set(sx * r, th, sz * r, b.primary);
                b.set(sx * r, th + 1, sz * r, b.primary);
                crystal(w, b.at(sx * r, th + 2, sz * r));
            } else b.set(sx * r, th, sz * r, b.slab);
        }

        // Side buttresses and arched windows.
        for (int sx : new int[] { -1, 1 }) {
            for (int z : new int[] { -3, 3 }) {
                for (int y = 0; y < h + 2; y++) b.set(sx * r, y, z, y % 3 == 2 ? b.accent : b.mix());
                b.set(sx * (r - 1), 0, z, b.primary);
                b.set(sx * (r - 1), 1, z, b.stair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
            }
            // Archive alcove.
            for (int z = -1; z <= 1; z++) for (int y = 0; y < 3; y++)
                b.set(sx * (r - 1), y, z, y == 2 && b.r.nextInt(3) == 0 ? b.slab : books);
        }

        // Monumental entrance arch.
        for (int x = -1; x <= 1; x++) for (int y = 0; y < 4; y++) b.set(x, y, -r, AIR);
        for (int sx : new int[] { -1, 1 }) {
            for (int y = 0; y <= 5; y++) b.set(sx * 2, y, -r, b.primary);
            b.set(sx, 3, -r, b.archStair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
        }
        for (int x = -2; x <= 2; x++) { b.set(x, 4, -r, x == 0 ? b.accent : b.mix()); b.set(x, 5, -r, b.mix()); }
        b.set(0, 6, -r, b.primary);
        b.set(0, 7, -r, b.slab);
        for (int x = -1; x <= 1; x++) if (x != 0) b.set(x, 6, -r, b.stair(x < 0 ? EnumFacing.EAST : EnumFacing.WEST));

        // Inner pillars and a partial vault over the arena.
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            int x = sx * 3, z = sz * 3;
            for (int y = 0; y < h; y++) b.set(x, y, z, y == 0 || y == h - 1 ? b.accent : b.mix());
            b.set(x + sx, 0, z, ANC);
            crystal(w, b.at(x + sx, 1, z));
        }
        for (int sx : new int[] { -1, 1 }) for (int z = -3; z <= 3; z++)
            if (z == -3 || z == 3 || b.r.nextInt(5) != 0) b.set(sx * 3, h, z, b.mix());
        boolean rearVault = true;
        for (int z = 1; z <= r; z++) for (int x = -3; x <= 3; x++) {
            if (z < 3 && b.r.nextInt(3) == 0) continue;
            int y = h + (3 - Math.abs(x));
            b.set(x, y, z, Math.abs(x) == 0 ? b.accent : b.mix());
            if (z == r) for (int yy = h - 1; yy < y; yy++) b.set(x, yy, z, b.mix());
            if (Math.abs(x) > 0 && b.empty(x, y - 1, z) && z == r) b.set(x, y - 1, z, b.mix());
        }
        // Cross-arch connecting the front pillars.
        for (int x = -3; x <= 3; x++) {
            int y = h + (Math.abs(x) <= 1 ? 2 : Math.abs(x) == 2 ? 1 : 0);
            b.set(x, y, -3, b.mix());
            if (Math.abs(x) == 2) b.set(x, y - 1, -3, b.mix());
            if (Math.abs(x) == 1) { b.set(x, y - 1, -3, b.mix()); }
            if (x == 0) b.set(x, y - 1, -3, b.mix());
        }

        b.rubble(r - 1, r - 1, 10);
        for (int z = -r; z <= 2; z++) for (int x = -1; x <= 1; x++)
            for (int y = 0; y < 3; y++) b.set(x, y, z, AIR);

        // Dais at the back with the chest and two crystals.
        for (int x = -2; x <= 2; x++) for (int z = 3; z <= 5; z++) {
            b.set(x, 0, z, z == 3 ? b.stair(EnumFacing.SOUTH) : FLOOR);
            b.set(x, 1, z, AIR);
            b.set(x, 2, z, AIR);
        }
        crystal(w, b.at(-2, 1, 4));
        crystal(w, b.at(2, 1, 4));
        // Altar marker behind the guardian; the Echo itself lingers in the air cell in front.
        b.set(0, 1, 5, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, b.dir(EnumFacing.NORTH)));
        TileEntity te = w.getTileEntity(b.at(0, 1, 5));
        if (te instanceof TileEntityChest) ((TileEntityChest) te).setLootTable(GUARDIAN_LOOT, rand.nextLong());
        // Crystal frame around the altar on the back wall.
        for (int sx : new int[] { -1, 1 }) {
            for (int y = 1; y <= 4; y++) b.set(sx * 2, y, r, b.primary);
            b.set(sx * 2, 3, r, Blocks.SEA_LANTERN.getDefaultState());
        }
        for (int x = -2; x <= 2; x++) b.set(x, 5, r, x == 0 ? Blocks.SEA_LANTERN.getDefaultState() : b.accent);

        // The guardian: exactly one per temple, even if this spot is ever generated again.
        if (!w.getEntitiesWithinAABB(com.nick1416.wormholetech.entity.EntityEmeraldSentinel.class,
                new net.minecraft.util.math.AxisAlignedBB(c).grow(r + 2, h + 4, r + 2)).isEmpty()) return;
        com.nick1416.wormholetech.entity.EntityEmeraldSentinel guard = new com.nick1416.wormholetech.entity.EntityEmeraldSentinel(w);
        float yaw = b.dir(EnumFacing.NORTH).getHorizontalAngle();
        guard.setLocationAndAngles(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, yaw, 0F);
        guard.onInitialSpawn(w.getDifficultyForLocation(c), null);
        guard.getEntityData().setLong("WormholeTemple", b.at(0, 1, 3).toLong());
        w.spawnEntity(guard);
    }

    /**
     * Crystal cave: a sealed underground pocket (radius 4-6) lined with Naquadric Stone, with Naquadah
     * Crystals on its floor. The centre is the chunk corner (+16), so it stays inside the population
     * area. Skipped where it would break into liquid or come within 6 blocks of the surface.
     */
    public static boolean crystalCave(World w, Random rand, BlockPos c) {
        int rx = 4 + rand.nextInt(3), ry = 3 + rand.nextInt(2), rz = 4 + rand.nextInt(3);
        if (c.getY() + ry + 6 > w.getHeight(c).getY() || c.getY() - ry - 1 < 4) return false;
        for (int dx = -rx - 1; dx <= rx + 1; dx++) for (int dy = -ry - 1; dy <= ry + 1; dy++) for (int dz = -rz - 1; dz <= rz + 1; dz++)
            if (w.getBlockState(c.add(dx, dy, dz)).getMaterial().isLiquid()) return false;
        IBlockState lining = Registration.NAQUADRIC_STONE.getDefaultState();
        for (int dx = -rx - 1; dx <= rx + 1; dx++) for (int dy = -ry - 1; dy <= ry + 1; dy++) for (int dz = -rz - 1; dz <= rz + 1; dz++) {
            double inner = sq(dx, rx) + sq(dy, ry) + sq(dz, rz);
            double outer = sq(dx, rx + 1) + sq(dy, ry + 1) + sq(dz, rz + 1);
            BlockPos p = c.add(dx, dy, dz);
            if (inner < 1.0) set(w, p, AIR);
            else if (outer < 1.0 && w.getBlockState(p).getMaterial().isSolid()) set(w, p, lining);
        }
        int crystals = 0;
        for (int i = 0; i < 40 && crystals < 14; i++) {
            BlockPos p = c.add(rand.nextInt(rx * 2 + 1) - rx, -ry, rand.nextInt(rz * 2 + 1) - rz);
            while (p.getY() < c.getY() && !w.isAirBlock(p)) p = p.up();
            while (p.getY() > c.getY() - ry - 1 && w.isAirBlock(p.down())) p = p.down();
            if (w.isAirBlock(p) && com.nick1416.wormholetech.block.NaquadahCrystalBlock.canStay(w, p)) { crystal(w, p); crystals++; }
        }
        // Mineral columns and weathered lining; the cave remains sealed as before.
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        for (int dx = -rx - 1; dx <= rx + 1; dx++) for (int dy = -ry - 1; dy <= ry + 1; dy++)
            for (int dz = -rz - 1; dz <= rz + 1; dz++) {
                BlockPos q = c.add(dx, dy, dz);
                if (w.getBlockState(q).getBlock() == Registration.NAQUADRIC_STONE) {
                    int n = b.r.nextInt(100);
                    if (n < 7) set(w, q, Blocks.STONEBRICK.getStateFromMeta(n < 3 ? 1 : 2));
                    else if (n < 12 && dy > 0) set(w, q, Blocks.STONEBRICK.getDefaultState());
                }
            }
        for (int k = 0; k < 3; k++) {
            int x = k == 0 ? -rx + 2 : k == 1 ? rx - 2 : 0;
            int z = k == 2 ? rz - 2 : (b.r.nextBoolean() ? -1 : 1);
            int floor = -ry, roof = ry;
            for (int yy = -ry; yy <= 0; yy++) if (!w.isAirBlock(b.at(x, yy, z))
                    && w.getBlockState(b.at(x, yy, z)).getBlock() != Registration.NAQUADAH_CRYSTAL) floor = yy;
            for (int yy = ry; yy >= 0; yy--) if (!w.isAirBlock(b.at(x, yy, z))) roof = yy;
            if (roof - floor < 3) continue;
            if (k < 2) {
                for (int yy = floor + 1; yy < roof; yy++) {
                    IBlockState old = b.get(x, yy, z);
                    if (old.getBlock() == Registration.NAQUADAH_CRYSTAL) {
                        // Keep existing crystals; place this column's base beside them instead.
                        break;
                    }
                    b.set(x, yy, z, yy == floor + 1 || yy == roof - 1 ? ANC : b.mix());
                }
            } else {
                // Small abandoned survey station.
                BlockPos base = b.at(x, floor + 1, z);
                if (w.isAirBlock(base)) {
                    b.set(x, floor + 1, z, ANC);
                    b.set(x, floor + 2, z, Blocks.STONE_SLAB.getStateFromMeta(5));
                    for (int sx : new int[] { -1, 1 }) {
                        BlockPos side = b.at(x + sx, floor + 1, z);
                        if (w.isAirBlock(side) && w.getBlockState(side.down()).isSideSolid(w, side.down(), EnumFacing.UP))
                            b.set(x + sx, floor + 1, z, b.stair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
                    }
                }
            }
        }
        return true;
    }

    private static double sq(int d, int r) { double v = (double) d / r; return v * v; }
}
