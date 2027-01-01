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
 * stepped pyramid. Footprints stay inside the chunk's population area.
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

    // Palette for the Builder ruins: ancient stone, naquadric stone, stone bricks and their variants,
    // chiseled accents, dark obsidian bands and purpur trim.
    static final IBlockState SB = Blocks.STONEBRICK.getDefaultState();
    static final IBlockState MOSSY = Blocks.STONEBRICK.getStateFromMeta(1);
    static final IBlockState CRACKED = Blocks.STONEBRICK.getStateFromMeta(2);
    static final IBlockState CHISEL = Blocks.STONEBRICK.getStateFromMeta(3);
    static final IBlockState OBSIDIAN = Blocks.OBSIDIAN.getDefaultState();
    static final IBlockState PURPUR = Blocks.PURPUR_BLOCK.getDefaultState();
    static final IBlockState ASH = Registration.ASHEN_REGOLITH.getDefaultState();
    static final IBlockState BOOKS = Blocks.BOOKSHELF.getDefaultState();
    static final IBlockState WALL = Blocks.COBBLESTONE_WALL.getDefaultState();

    /** Foundation column down to solid ground (at most 14 blocks). */
    static void support(RuinBuilder b, int x, int z, IBlockState s) {
        for (int d = 1; d <= 14; d++) {
            if (b.at(x, -d, z).getY() <= 1) break;
            IBlockState old = b.get(x, -d, z);
            if (d > 1 && old.getMaterial().isSolid() && old.getBlock() != Registration.NAQUADAH_CRYSTAL) break;
            b.set(x, -d, z, s);
        }
    }

    /** Column with a chiseled base, mixed shaft, optional dark band and a capital. */
    static void column(RuinBuilder b, int x, int z, int h, boolean capital) {
        support(b, x, z, FLOOR);
        for (int y = 0; y < h; y++) {
            IBlockState st = y == 0 ? CHISEL : y == h / 2 && h >= 6 ? OBSIDIAN : b.r.nextInt(5) == 0 ? CRACKED : b.mix();
            b.set(x, y, z, st);
        }
        if (capital) {
            b.set(x, h, z, CHISEL);
            b.set(x, h + 1, z, b.slab);
        }
    }

    /** Broken column: jagged top, sometimes a fallen drum beside it. */
    static void brokenColumn(RuinBuilder b, int x, int z, int h) {
        column(b, x, z, h, false);
        b.set(x, h, z, b.r.nextBoolean() ? b.slab : CRACKED);
        if (b.r.nextBoolean()) {
            int dx = b.r.nextBoolean() ? 1 : -1;
            if (b.empty(x + dx, 0, z)) b.set(x + dx, 0, z, b.r.nextBoolean() ? b.slab : b.stair(EnumFacing.HORIZONTALS[b.r.nextInt(4)]));
        }
    }

    /** Ash drifts and rubble around the rim of a footprint. */
    static void drifts(RuinBuilder b, int rx, int rz, int count) {
        for (int i = 0; i < count; i++) {
            int x = b.r.nextInt(rx * 2 + 3) - rx - 1, z = b.r.nextInt(rz * 2 + 3) - rz - 1;
            if (Math.abs(x) <= 1 && z < 0) continue; // keep the approach clear
            if (!b.empty(x, 0, z)) continue;
            IBlockState below = b.get(x, -1, z);
            if (!below.getMaterial().isSolid()) continue;
            int n = b.r.nextInt(6);
            if (n < 3) b.set(x, 0, z, ASH);
            else if (n == 3) b.set(x, 0, z, b.slab);
            else if (n == 4) b.set(x, 0, z, b.stair(EnumFacing.HORIZONTALS[b.r.nextInt(4)]));
            else {
                b.set(x, 0, z, CRACKED);
                if (b.r.nextBoolean()) b.set(x, 1, z, b.slab);
            }
        }
    }

    /**
     * Open shrine: a raised two-tier terrace reached by a broad stair, ringed by a tall colonnade,
     * with a monumental rear gateway crowned by a broken spire and a crystal altar.
     */
    static void shrine(World w, Random rand, BlockPos c) {
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        int rx = 4, rz = b.r.nextInt(4) == 0 ? 3 : 4;
        b.platform(rx, rz, 18, false);
        // Lower terrace rim: stairs facing outward all round, broken in places.
        for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
            boolean edge = Math.abs(x) == rx || Math.abs(z) == rz;
            if (!edge) { b.set(x, -1, z, b.r.nextInt(6) == 0 ? CRACKED : b.r.nextInt(3) == 0 ? ANC : FLOOR); continue; }
            if (b.r.nextInt(7) == 0) { b.set(x, -1, z, ASH); continue; }
            EnumFacing f = Math.abs(x) == rx ? (x < 0 ? EnumFacing.WEST : EnumFacing.EAST) : (z < 0 ? EnumFacing.NORTH : EnumFacing.SOUTH);
            if (z == -rz && Math.abs(x) <= 1) { b.set(x, -1, z, SB); continue; }
            b.set(x, 0, z, b.r.nextInt(4) == 0 ? b.slab : b.stair(f));
        }
        // Broad entrance stair in front, three wide, climbing onto the terrace.
        for (int x = -1; x <= 1; x++) {
            b.set(x, -1, -rz - 0, SB);
            support(b, x, -rz, FLOOR);
        }
        for (int sx : new int[] { -2, 2 }) {
            column(b, sx, -rz, 3, false);
            b.set(sx, 3, -rz, CHISEL);
            crystal(w, b.at(sx, 4, -rz));
        }
        // Colonnade along both long sides; one side is partly collapsed.
        boolean rightBroken = b.r.nextBoolean();
        for (int sx : new int[] { -1, 1 }) {
            boolean brokenSide = (sx > 0) == rightBroken;
            int idx = 0;
            for (int z = -rz + 1; z <= rz - 1; z += 2) {
                boolean broken = brokenSide && (idx++ % 2 == 0 || b.r.nextInt(3) == 0);
                if (broken) brokenColumn(b, sx * (rx - 1), z, 2 + b.r.nextInt(4));
                else column(b, sx * (rx - 1), z, 7 + b.r.nextInt(2), true);
            }
            // Architrave over the intact side, with gaps where blocks fell.
            if (!brokenSide) {
                for (int z = -rz + 1; z <= rz - 1; z++) {
                    if (b.r.nextInt(6) == 0) continue;
                    b.set(sx * (rx - 1), 9, z, z % 2 == 0 ? CHISEL : b.mix());
                }
            } else {
                // Fallen lintel lying across the floor.
                for (int k = 0; k < 2; k++) {
                    int z = -1 + k;
                    if (b.empty(sx * (rx - 2), 0, z)) b.set(sx * (rx - 2), 0, z, k == 0 ? ANC : b.slab);
                }
            }
        }
        // Rear gateway: two tall pylons and a high lintel, with a broken spire rising behind.
        for (int sx : new int[] { -1, 1 }) {
            for (int y = 0; y < 8; y++) b.set(sx * 2, y, rz - 1, y == 0 ? CHISEL : y == 4 ? OBSIDIAN : y == 7 ? PURPUR : b.mix());
            b.set(sx * 2, 8, rz - 1, CHISEL);
            b.set(sx * 3, 0, rz - 1, SB);
            b.set(sx * 3, 1, rz - 1, b.stair(sx < 0 ? EnumFacing.EAST : EnumFacing.WEST));
        }
        for (int x = -2; x <= 2; x++) b.set(x, 8, rz - 1, x == 0 ? CHISEL : b.mix());
        for (int x = -1; x <= 1; x++) b.set(x, 7, rz - 1, x == 0 ? PURPUR : b.archStair(x < 0 ? EnumFacing.WEST : EnumFacing.EAST));
        int spireTop = 12 + b.r.nextInt(4);
        boolean spireBroken = b.r.nextInt(3) == 0;
        for (int y = 9; y < spireTop; y++) b.set(0, y, rz, y % 3 == 0 ? OBSIDIAN : y % 3 == 1 ? ANC : SB);
        if (spireBroken) {
            b.set(0, spireTop, rz, b.slab);
            b.set(1, 0, rz, CRACKED);
            b.set(1, 1, rz, b.slab);
        } else {
            b.set(0, spireTop, rz, CHISEL);
            crystal(w, b.at(0, spireTop + 1, rz));
        }
        for (int y = 0; y < 9; y++) if (b.empty(0, y, rz)) b.set(0, y, rz, y == 4 ? OBSIDIAN : b.mix());
        // Crystal altar on a stepped dais, flanked by archive shelves and lamps.
        b.set(0, 0, 0, CHISEL);
        crystal(w, b.at(0, 1, 0));
        for (int sx : new int[] { -1, 1 }) {
            b.set(sx, 0, 0, b.stair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
            b.set(sx * 2, 0, 1, BOOKS);
            if (b.r.nextBoolean()) b.set(sx * 2, 1, 1, BOOKS);
            b.set(sx * 2, 0, 2, b.slab);
            b.lamp(sx * 2, 0, -1);
            b.set(sx, 0, 1, PURPUR);
        }
        drifts(b, rx, rz, 12);
        for (int z = -rz; z < 0; z++) for (int y = 0; y < 3; y++) b.set(0, y, z, AIR);
        b.set(0, 0, rz, b.empty(0, 0, rz) ? AIR : b.get(0, 0, rz));
        chest(w, rand, b.at(rz == 4 ? 0 : 1, 0, rz == 4 ? 2 : -2), b.dir(EnumFacing.NORTH));
    }

    /**
     * Sanctum: a tall archive hall with a partly collapsed vaulted roof, heavy buttresses, a broken
     * corner tower and a scriptorium of shelves around the chest.
     */
    static void sanctum(World w, Random rand, BlockPos c) {
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        int rx = 4, rz = 4;
        int h = 6 + b.r.nextInt(2);
        b.platform(rx, rz, h + 12, false);
        // Stepped plinth around the hall.
        for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
            if (Math.abs(x) != rx && Math.abs(z) != rz) continue;
            if (z == -rz && Math.abs(x) <= 1) continue;
            if (b.r.nextInt(6) == 0) { b.set(x, 0, z, ASH); continue; }
            EnumFacing f = Math.abs(x) == rx ? (x < 0 ? EnumFacing.EAST : EnumFacing.WEST) : (z < 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
            b.set(x, 0, z, b.stair(f));
        }
        // Walls: thick courses of mixed stone with a dark band, collapsed on one side.
        int collapsed = 1 + b.r.nextInt(3); // never the entrance side
        for (int x = -rx + 1; x <= rx - 1; x++) for (int z = -rz + 1; z <= rz - 1; z++) {
            if (Math.abs(x) != rx - 1 && Math.abs(z) != rz - 1) continue;
            boolean corner = Math.abs(x) == rx - 1 && Math.abs(z) == rz - 1;
            int side = z == -rz + 1 ? 0 : x == rx - 1 ? 1 : z == rz - 1 ? 2 : 3;
            int height = h;
            if (!corner && side == collapsed) height = 2 + b.r.nextInt(3);
            else if (!corner && b.r.nextInt(5) == 0) height = h - 1 - b.r.nextInt(2);
            for (int y = 0; y < height; y++) {
                boolean slit = !corner && y == 3 && (Math.abs(x) + Math.abs(z)) % 2 == 1 && side != 0;
                if (slit) { b.set(x, y, z, AIR); continue; }
                b.set(x, y, z, y == 0 ? CHISEL : y == 4 ? OBSIDIAN : y == height - 1 ? SB : b.mix());
            }
            if (height < h && b.r.nextBoolean()) b.set(x, height, z, b.slab);
            if (z == -rz + 1 && Math.abs(x) <= 1) for (int y = 0; y < 4; y++) b.set(x, y, z, AIR);
        }
        // Entrance portal: tall jambs and an arched lintel projecting forward.
        for (int sx : new int[] { -1, 1 }) {
            for (int y = 0; y < 5; y++) b.set(sx * 2, y, -rz, y == 0 ? CHISEL : b.mix());
            b.set(sx * 2, 5, -rz, PURPUR);
        }
        for (int x = -2; x <= 2; x++) b.set(x, 5, -rz, x == 0 ? CHISEL : b.mix());
        b.set(-1, 4, -rz, b.archStair(EnumFacing.WEST));
        b.set(1, 4, -rz, b.archStair(EnumFacing.EAST));
        b.set(0, 6, -rz, b.slab);
        // Buttresses on the long sides.
        for (int sx : new int[] { -1, 1 }) for (int z : new int[] { -1, 2 }) {
            for (int y = 0; y < h - 2; y++) b.set(sx * rx, y, z, y == h - 3 ? b.stair(sx < 0 ? EnumFacing.EAST : EnumFacing.WEST) : b.mix());
        }
        // Vaulted roof over the rear half, partly fallen in.
        int hole = b.r.nextInt(3) - 1;
        for (int z = 0; z <= rz - 1; z++) for (int x = -rx + 1; x <= rx - 1; x++) {
            int y = h + (rx - 1 - Math.abs(x)) / 2 + (Math.abs(x) <= 1 ? 1 : 0);
            if (Math.abs(x - hole) <= 1 && z >= 1 && z <= 2 && b.r.nextInt(4) != 0) continue;
            if (b.r.nextInt(9) == 0) continue;
            IBlockState st = Math.abs(x) == 0 ? PURPUR : Math.abs(x) == 1 ? b.stair(x < 0 ? EnumFacing.EAST : EnumFacing.WEST) : b.mix();
            b.set(x, y, z, st);
        }
        // Rubble from the fallen roof inside.
        for (int k = 0; k < 4; k++) {
            int x = hole + b.r.nextInt(3) - 1, z = 1 + b.r.nextInt(2);
            if (x != 0 && b.empty(x, 0, z)) b.set(x, 0, z, b.r.nextBoolean() ? b.slab : CRACKED);
        }
        // Corner tower at the rear, broken at the top, with a crystal if it still stands tall.
        int tower = b.r.nextBoolean() ? -(rx - 1) : rx - 1;
        int th = 10 + b.r.nextInt(4);
        boolean towerBroken = b.r.nextBoolean();
        if (towerBroken) th -= 3 + b.r.nextInt(2);
        for (int y = 0; y < th; y++) b.set(tower, y, rz - 1, y % 4 == 3 ? OBSIDIAN : y == 0 ? CHISEL : b.mix());
        for (int y = h; y < th - 1; y++) for (int[] d : new int[][] { { Integer.signum(tower), 0 }, { 0, 1 } }) {
            if (b.r.nextInt(5) == 0) continue;
            b.set(tower + d[0], y, rz - 1 + d[1], y % 4 == 3 ? CHISEL : SB);
        }
        if (towerBroken) b.set(tower, th, rz - 1, b.slab);
        else { b.set(tower, th, rz - 1, CHISEL); crystal(w, b.at(tower, th + 1, rz - 1)); }
        brokenColumn(b, -tower, rz - 1, h + 1);
        // Scriptorium: shelves along the rear wall, dividing screen of shelves, crystal lamps.
        for (int x = -2; x <= 2; x++) if (x != 0)
            for (int y = 0; y < 2 + b.r.nextInt(2); y++) b.set(x, y, 0, y == 0 ? b.mix() : BOOKS);
        for (int sx : new int[] { -1, 1 }) {
            b.set(sx * 2, 0, rz - 2, BOOKS);
            b.set(sx * 2, 1, rz - 2, b.r.nextInt(3) == 0 ? b.slab : BOOKS);
            crystal(w, b.at(sx * (rx - 2), 1, -1));
            b.set(sx * (rx - 2), 0, -1, CHISEL);
        }
        drifts(b, rx, rz, 8);
        for (int z = -rz; z <= 1; z++) { b.set(0, 0, z, AIR); b.set(0, 1, z, AIR); b.set(0, 2, z, AIR); }
        b.set(0, 0, 2, ANC);
        chest(w, rand, b.at(0, 1, 2), b.dir(EnumFacing.NORTH));
        for (int sx : new int[] { -1, 1 }) b.lamp(sx, 0, 2);
        for (int x = -rx + 1; x < rx; x++) if (b.r.nextInt(3) == 0 && b.empty(x, 0, rz)) b.set(x, 0, rz, ASH);
    }

    /** Tall stepped ziggurat with a grand stair, eroded corner, corner obelisks and a burial chamber within. */
    static void pyramid(World w, Random rand, BlockPos c) {
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        b.platform(4, 4, 20, false);
        int brokenX = b.r.nextBoolean() ? -1 : 1, brokenZ = b.r.nextBoolean() ? -1 : 1;
        int tiers = 6;
        for (int step = 0; step < tiers; step++) {
            int rr = 4 - (step * 4) / (tiers - 1 + 1) ;
            rr = step < 2 ? 4 - step : step < 4 ? 3 - (step - 2) : 1;
            int y0 = step * 2, y1 = step * 2 + 1;
            if (step == tiers - 1) rr = 1;
            for (int y = y0; y <= y1; y++) {
                for (int x = -rr; x <= rr; x++) for (int z = -rr; z <= rr; z++) {
                    if (step >= 2 && x * brokenX >= rr - 1 && z * brokenZ >= rr - 1 && b.r.nextInt(4) != 0) continue;
                    if (step >= 1 && b.r.nextInt(18) == 0 && (Math.abs(x) == rr || Math.abs(z) == rr)) continue;
                    boolean edge = Math.abs(x) == rr || Math.abs(z) == rr;
                    IBlockState st = y == y0 && step % 2 == 1 && edge ? OBSIDIAN : step % 2 == 0 ? b.mix() : (b.r.nextInt(3) == 0 ? CRACKED : SB);
                    if (edge && y == y1 && Math.abs(x) != Math.abs(z) && !(z == -rr && Math.abs(x) <= 1)) {
                        EnumFacing f = z == -rr ? EnumFacing.SOUTH : z == rr ? EnumFacing.NORTH
                                : x == -rr ? EnumFacing.EAST : EnumFacing.WEST;
                        st = b.r.nextInt(4) == 0 ? st : b.stair(f);
                    }
                    if (Math.abs(x) == rr && Math.abs(z) == rr && y == y1) st = CHISEL;
                    b.set(x, y, z, st);
                }
            }
        }
        int top = tiers * 2;
        // Summit shrine: chiseled pedestal and crystal, sometimes toppled.
        for (int y = 0; y < top; y++) b.set(0, y, 0, b.get(0, y, 0).getMaterial().isSolid() ? b.get(0, y, 0) : b.primary);
        b.set(0, top, 0, CHISEL);
        b.set(-1, top, 0, PURPUR); b.set(1, top, 0, PURPUR);
        if (b.r.nextInt(3) == 0) {
            b.set(0, top + 1, 0, b.slab);
            b.set(1, top, 1, Registration.NAQUADAH_CRYSTAL.getDefaultState());
        } else crystal(w, b.at(0, top + 1, 0));

        // Grand stair up the front face to the summit, flanked by stair cheeks.
        for (int step = 0; step < tiers - 1; step++) {
            int z = -4 + step;
            if (z > -1) break;
            int yTop = step * 2 + 1;
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y <= yTop; y++) b.set(x, y, z, y == yTop ? b.stair(EnumFacing.SOUTH) : b.mix());
                // clear above the step
                for (int y = yTop + 1; y < top + 2; y++) if (!b.empty(x, y, z)) b.set(x, y, z, AIR);
            }
            for (int sx : new int[] { -2, 2 }) {
                b.set(sx, yTop, z, SB);
                if (step % 2 == 1) b.set(sx, yTop + 1, z, WALL);
            }
        }
        // Corner obelisks on the base tier.
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            if (sx == brokenX && sz == brokenZ) { b.set(sx * 4, 2, sz * 4, ASH); continue; }
            int oh = 3 + b.r.nextInt(3);
            for (int y = 2; y < 2 + oh; y++) b.set(sx * 4, y, sz * 4, y == 2 ? CHISEL : ANC);
            if (b.r.nextInt(3) != 0) crystal(w, b.at(sx * 4, 2 + oh, sz * 4));
            else b.set(sx * 4, 2 + oh, sz * 4, b.slab);
        }

        // Burial chamber and entrance tunnel.
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < 3; y++) {
            if (y == 2 && Math.abs(z) == 1) { b.set(x, y, z, b.mix()); continue; }
            b.set(x, y, z, AIR);
        }
        for (int z = -4; z <= -2; z++) for (int y = 0; y < 2; y++) b.set(0, y, z, AIR);
        b.set(-1, 2, -4, AIR);
        b.set(1, 2, -4, AIR);
        for (int sx : new int[] { -1, 1 }) for (int y = 0; y < 3; y++) b.set(sx, y, -4, y == 0 ? CHISEL : b.primary);
        b.set(0, 2, -4, CHISEL);
        b.set(-1, 3, -4, b.slab); b.set(0, 3, -4, PURPUR); b.set(1, 3, -4, b.slab);

        // Sarcophagus, archive and crystal lamps.
        b.set(-1, 0, -1, AIR);
        crystal(w, b.at(-1, 0, -1));
        for (int z = -1; z <= 0; z++) {
            b.set(2, 0, z, BOOKS);
            b.set(2, 1, z, BOOKS);
        }
        b.set(-2, 0, 0, CHISEL);
        b.set(-2, 0, 1, CHISEL);
        b.set(-2, 1, 0, b.slab);
        b.set(-2, 1, 1, b.slab);
        b.set(0, 2, 0, PURPUR);
        b.lamp(1, 0, 1);
        chest(w, rand, b.at(0, 0, 1), b.dir(EnumFacing.NORTH));
        // Buried corners and ash drifts at the foot.
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            if (b.r.nextBoolean()) {
                b.set(sx * 4, 0, sz * 4, ASH);
                b.set(sx * 4, 1, sz * 4, ASH);
                b.set(sx * 4, 2, sz * 4, b.r.nextBoolean() ? ASH : AIR);
            }
        }
        drifts(b, 4, 4, 6);
    }

    /**
     * Guardian temple: an arena ringed by buttresses and tall uneven spires, archive alcoves and a
     * raised altar. Centred on the chunk corner (+16); the radius-6 footprint avoids cascading chunks.
     */
    public static void guardianTemple(World w, Random rand, BlockPos c) {
        final int r = 6, h = 8;
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        b.platform(r, r, 24, false);
        // Outer stepped apron.
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.abs(x) != r && Math.abs(z) != r) continue;
            if (z == -r && Math.abs(x) <= 2) continue;
            if (b.r.nextInt(7) == 0) { b.set(x, 0, z, ASH); continue; }
            EnumFacing f = Math.abs(x) == r ? (x < 0 ? EnumFacing.EAST : EnumFacing.WEST) : (z < 0 ? EnumFacing.SOUTH : EnumFacing.NORTH);
            b.set(x, 0, z, b.r.nextInt(3) == 0 ? b.slab : b.stair(f));
        }
        // Walls set one block in, tall, with a dark band and collapsed stretches.
        int collapsed = 1 + b.r.nextInt(3);
        for (int x = -r + 1; x <= r - 1; x++) for (int z = -r + 1; z <= r - 1; z++) {
            if (Math.abs(x) != r - 1 && Math.abs(z) != r - 1) continue;
            boolean corner = Math.abs(x) == r - 1 && Math.abs(z) == r - 1;
            if (corner) continue;
            int side = z == -r + 1 ? 0 : x == r - 1 ? 1 : z == r - 1 ? 2 : 3;
            int height = h;
            if (side == collapsed) height = 3 + b.r.nextInt(3);
            else if (b.r.nextInt(6) == 0) height = h - 2;
            for (int y = 0; y < height; y++) {
                boolean window = y == 4 && (Math.abs(x) + Math.abs(z)) % 3 == 0;
                if (window) { b.set(x, y, z, WALL); continue; }
                b.set(x, y, z, y == 0 ? CHISEL : y == 3 ? OBSIDIAN : y == height - 1 ? SB : b.mix());
            }
            if (height < h) b.set(x, height, z, b.slab);
            if (z == -r + 1 && Math.abs(x) <= 1) for (int y = 0; y < 5; y++) b.set(x, y, z, AIR);
        }

        // Corner spires of differing heights; one is always broken.
        int broken = b.r.nextInt(4), index = 0;
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            int th = index++ == broken ? 6 + b.r.nextInt(3) : 13 + b.r.nextInt(5);
            for (int ax = 0; ax <= 1; ax++) for (int az = 0; az <= 1; az++) {
                int x = sx * (r - ax), z = sz * (r - az);
                int local = ax + az == 0 ? th : Math.max(3, th - 3 - b.r.nextInt(2));
                support(b, x, z, FLOOR);
                for (int y = 0; y < local; y++)
                    b.set(x, y, z, y == 0 ? CHISEL : y % 4 == 3 ? OBSIDIAN : ax + az == 0 ? b.mix() : SB);
                if (ax + az > 0 && b.r.nextBoolean()) b.set(x, local, z, b.slab);
            }
            if (th > 9) {
                b.set(sx * r, th, sz * r, PURPUR);
                b.set(sx * r, th + 1, sz * r, CHISEL);
                crystal(w, b.at(sx * r, th + 2, sz * r));
            } else {
                b.set(sx * r, th, sz * r, b.slab);
                b.set(sx * (r - 1), 0, sz * (r - 2), CRACKED);
            }
        }

        // Side buttresses and archive alcoves.
        for (int sx : new int[] { -1, 1 }) {
            for (int z : new int[] { -3, 3 }) {
                for (int y = 0; y < h + 3; y++) b.set(sx * (r - 1), y, z, y % 4 == 3 ? CHISEL : b.mix());
                b.set(sx * r, 0, z, b.primary);
                b.set(sx * r, 1, z, b.stair(sx < 0 ? EnumFacing.EAST : EnumFacing.WEST));
                b.set(sx * r, h + 1, z, b.stair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
            }
            for (int z = -1; z <= 1; z++) for (int y = 0; y < 3; y++)
                b.set(sx * (r - 2), y, z, y == 2 && b.r.nextInt(3) == 0 ? b.slab : BOOKS);
            b.set(sx * (r - 2), 3, 0, b.slab);
        }

        // Monumental entrance gate: tall pylons, high arch and a broken crown.
        for (int x = -1; x <= 1; x++) for (int y = 0; y < 6; y++) b.set(x, y, -r + 1, AIR);
        for (int sx : new int[] { -1, 1 }) {
            for (int y = 0; y <= 9; y++) b.set(sx * 2, y, -r + 1, y == 0 ? CHISEL : y == 5 ? OBSIDIAN : b.primary);
            for (int y = 0; y <= 7; y++) b.set(sx * 3, y, -r + 1, y == 0 ? CHISEL : SB);
            b.set(sx * 2, 10, -r + 1, PURPUR);
            crystal(w, b.at(sx * 2, 11, -r + 1));
            b.set(sx, 5, -r + 1, b.archStair(sx < 0 ? EnumFacing.WEST : EnumFacing.EAST));
            for (int y = 0; y < 3; y++) b.set(sx * 3, y, -r, b.stair(sx < 0 ? EnumFacing.EAST : EnumFacing.WEST));
        }
        for (int x = -2; x <= 2; x++) { b.set(x, 6, -r + 1, x == 0 ? CHISEL : b.mix()); b.set(x, 7, -r + 1, b.mix()); }
        b.set(0, 8, -r + 1, PURPUR);
        b.set(0, 9, -r + 1, b.r.nextBoolean() ? CHISEL : b.slab);
        for (int x = -1; x <= 1; x++) if (x != 0) b.set(x, 8, -r + 1, b.stair(x < 0 ? EnumFacing.EAST : EnumFacing.WEST));

        // Inner colonnade around the arena, carrying a partial vault.
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            int x = sx * 3, z = sz * 3;
            boolean brokenCol = sz > 0 && sx == brokenX(b) ;
            int ch = brokenCol ? 3 + b.r.nextInt(3) : h + 1;
            for (int y = 0; y < ch; y++) b.set(x, y, z, y == 0 || y == ch - 1 ? CHISEL : y == 4 ? OBSIDIAN : b.mix());
            if (brokenCol) b.set(x, ch, z, b.slab);
            b.set(x + sx, 0, z, CHISEL);
            crystal(w, b.at(x + sx, 1, z));
        }
        for (int sx : new int[] { -1, 1 }) for (int z = -3; z <= 3; z++)
            if ((z == -3 || z == 3 || b.r.nextInt(5) != 0) && !b.empty(sx * 3, h, z)) b.set(sx * 3, h + 1, z, b.mix());
        for (int z = 1; z <= r - 1; z++) for (int x = -3; x <= 3; x++) {
            if (z < 3 && b.r.nextInt(3) == 0) continue;
            if (b.r.nextInt(8) == 0) continue;
            int y = h + 2 + (3 - Math.abs(x));
            b.set(x, y, z, Math.abs(x) == 0 ? PURPUR : Math.abs(x) == 1 ? b.mix() : b.mix());
        }
        // Cross-arch connecting the front pillars.
        for (int x = -3; x <= 3; x++) {
            int y = h + 1 + (Math.abs(x) <= 1 ? 2 : Math.abs(x) == 2 ? 1 : 0);
            if (b.empty(x, 0, -3) || true) {
                if (b.get(Math.signum(x) * 3 == 0 ? 3 : (int) Math.signum(x) * 3, h, -3).getMaterial().isSolid() || Math.abs(x) < 3)
                    b.set(x, y, -3, x == 0 ? CHISEL : b.mix());
            }
        }

        b.rubble(r - 2, r - 2, 10);
        drifts(b, r, r, 10);
        for (int z = -r; z <= 2; z++) for (int x = -1; x <= 1; x++)
            for (int y = 0; y < 4; y++) b.set(x, y, z, AIR);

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
        // Tall crystal frame around the altar on the back wall.
        for (int sx : new int[] { -1, 1 }) {
            for (int y = 1; y <= 7; y++) b.set(sx * 2, y, r - 1, y == 3 ? Blocks.SEA_LANTERN.getDefaultState() : y == 5 ? OBSIDIAN : b.primary);
            b.set(sx * 2, 8, r - 1, CHISEL);
            crystal(w, b.at(sx * 2, 9, r - 1));
        }
        for (int x = -2; x <= 2; x++) b.set(x, 8, r - 1, x == 0 ? Blocks.SEA_LANTERN.getDefaultState() : PURPUR);
        b.set(0, 9, r - 1, CHISEL);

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

    private static int brokenX(RuinBuilder b) { return b.r.nextBoolean() ? -1 : 1; }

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
        // Weathered lining: mixed ancient masonry set into the naquadric shell.
        RuinBuilder b = new RuinBuilder(w, c, RuinBuilder.P3X, true);
        for (int dx = -rx - 1; dx <= rx + 1; dx++) for (int dy = -ry - 1; dy <= ry + 1; dy++)
            for (int dz = -rz - 1; dz <= rz + 1; dz++) {
                BlockPos q = c.add(dx, dy, dz);
                if (w.getBlockState(q).getBlock() == Registration.NAQUADRIC_STONE) {
                    int n = b.r.nextInt(100);
                    if (n < 7) set(w, q, Blocks.STONEBRICK.getStateFromMeta(n < 3 ? 1 : 2));
                    else if (n < 12 && dy > 0) set(w, q, Blocks.STONEBRICK.getDefaultState());
                    else if (n < 15) set(w, q, ANC);
                    else if (n < 17) set(w, q, Blocks.OBSIDIAN.getDefaultState());
                }
            }
        // Buried Builder shrine inside the pocket: carved pillars carrying broken arches, a stepped
        // altar and hanging crystal teeth. The cave stays sealed as before.
        int[][] pillars = { { -rx + 2, -rz + 2 }, { rx - 2, -rz + 2 }, { -rx + 2, rz - 2 }, { rx - 2, rz - 2 } };
        int brokenPillar = b.r.nextInt(4);
        int[] tops = new int[4];
        for (int k = 0; k < 4; k++) {
            int x = pillars[k][0], z = pillars[k][1];
            int floor = -ry - 1, roof = ry + 1;
            for (int yy = -ry; yy <= 0; yy++) if (!w.isAirBlock(b.at(x, yy, z))
                    && w.getBlockState(b.at(x, yy, z)).getBlock() != Registration.NAQUADAH_CRYSTAL) floor = yy;
            for (int yy = ry; yy >= 0; yy--) if (!w.isAirBlock(b.at(x, yy, z))) roof = yy;
            tops[k] = roof;
            if (roof - floor < 3) { tops[k] = Integer.MIN_VALUE; continue; }
            int top = k == brokenPillar ? floor + 1 + (roof - floor - 2) / 2 : roof - 1;
            for (int yy = floor + 1; yy <= top; yy++) {
                if (b.get(x, yy, z).getBlock() == Registration.NAQUADAH_CRYSTAL) break;
                b.set(x, yy, z, yy == floor + 1 ? CHISEL : yy == top ? CHISEL : (yy - floor) % 3 == 0 ? OBSIDIAN : b.mix());
            }
            if (k == brokenPillar && b.empty(x + (x < 0 ? 1 : -1), floor + 1, z))
                b.set(x + (x < 0 ? 1 : -1), floor + 1, z, b.slab);
        }
        int[][] pairs = { { 0, 1 }, { 2, 3 }, { 0, 2 }, { 1, 3 } };
        for (int[] pr : pairs) {
            if (tops[pr[0]] == Integer.MIN_VALUE || tops[pr[1]] == Integer.MIN_VALUE) continue;
            if (pr[0] == brokenPillar || pr[1] == brokenPillar) continue;
            int y = Math.min(tops[pr[0]], tops[pr[1]]) - 1;
            int x0 = pillars[pr[0]][0], z0 = pillars[pr[0]][1], x1 = pillars[pr[1]][0], z1 = pillars[pr[1]][1];
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            for (int i = 1; i < steps; i++) {
                int x = x0 + Integer.signum(x1 - x0) * i, z = z0 + Integer.signum(z1 - z0) * i;
                if (b.r.nextInt(6) == 0) continue;
                if (b.empty(x, y, z)) b.set(x, y, z, i == steps / 2 ? PURPUR : SB);
            }
        }
        int floor = -ry - 1;
        for (int yy = -ry; yy <= 0; yy++) if (!w.isAirBlock(b.at(0, yy, 0))
                && w.getBlockState(b.at(0, yy, 0)).getBlock() != Registration.NAQUADAH_CRYSTAL) floor = yy;
        if (b.empty(0, floor + 1, 0)) {
            b.set(0, floor + 1, 0, CHISEL);
            if (b.empty(0, floor + 2, 0)) crystal(w, b.at(0, floor + 2, 0));
            for (EnumFacing f : EnumFacing.HORIZONTALS) {
                int x = f.getFrontOffsetX(), z = f.getFrontOffsetZ();
                if (b.empty(x, floor + 1, z) && b.r.nextInt(3) != 0) b.set(x, floor + 1, z, b.stair(f.getOpposite()));
            }
        }
        return true;
    }

    private static double sq(int d, int r) { double v = (double) d / r; return v * v; }
}
