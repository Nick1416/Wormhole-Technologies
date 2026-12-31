package com.nick1416.wormholetech.elyndra;

import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.world.RuinBuilder;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenBigTree;

import java.util.Random;

/**
 * What the gate builders left behind on Elyndra: glowstone-tiled plazas, crashed ships, floating islands
 * and quartz shrines where an ascended spirit lingers. Everything stays inside the populate window
 * (chunk origin + 8..23) so nothing cascades into ungenerated chunks.
 */
public final class ElyndraRuins {
    /** The first shrine, a short walk from the arrival terrace. */
    public static final int SHRINE_X = 40, SHRINE_Z = 40;
    private static final int FLAGS = 2;

    private ElyndraRuins() {}

    public static void populate(World w, int cx, int cz, Random r) {
        int ox = (cx << 4) + 16, oz = (cz << 4) + 16; // centre of the populate window
        boolean nearArrival = Math.abs(cx) <= 1 && Math.abs(cz) <= 1;
        if (cx == (SHRINE_X - 8) >> 4 && cz == (SHRINE_Z - 8) >> 4) { shrine(w, SHRINE_X, SHRINE_Z); return; }
        if (nearArrival) return;
        int roll = r.nextInt(100);
        if (roll < 14) { if (r.nextInt(5) < 2) temple(w, ox, oz, r); else plaza(w, ox, oz, r); } // ~40% of temples stand intact
        else if (roll < 22) ship(w, ox, oz, r);
        else if (roll < 23) shrine(w, ox, oz);
        if (r.nextInt(9) == 0) island(w, ox, oz, r);
    }

    /** Nature reclaiming the ruins: vines on exposed sides, flowers and tall grass on open ground. */
    private static void overgrow(World w, int x0, int z0, int rad, int y0, int y1, Random r) {
        for (int dx = -rad; dx <= rad; dx++)
            for (int dz = -rad; dz <= rad; dz++)
                for (int y = y0; y <= y1; y++) {
                    BlockPos p = new BlockPos(x0 + dx, y, z0 + dz);
                    if (!w.isAirBlock(p)) continue;
                    IBlockState below = w.getBlockState(p.down());
                    if ((below.getBlock() == Blocks.GRASS || below.getBlock() == Blocks.DIRT) && r.nextInt(3) == 0) {
                        set(w, p, r.nextInt(3) == 0 ? Blocks.RED_FLOWER.getStateFromMeta(r.nextInt(9))
                                : Blocks.TALLGRASS.getDefaultState().withProperty(net.minecraft.block.BlockTallGrass.TYPE, net.minecraft.block.BlockTallGrass.EnumType.GRASS));
                        continue;
                    }
                    if (r.nextInt(4) != 0) continue;
                    for (net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.Plane.HORIZONTAL) {
                        if (!w.getBlockState(p.offset(f)).isFullCube()) continue;
                        set(w, p, Blocks.VINE.getDefaultState().withProperty(net.minecraft.block.BlockVine.getPropertyFor(f), true));
                        break;
                    }
                }
    }

    private static int surface(World w, int x, int z) { return w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z)).getY() - 1; }

    private static void set(World w, BlockPos p, IBlockState s) { w.setBlockState(p, s, FLAGS); }

    /** Quartz sanctuary with twin towers, a domed nave, a fountain court and surrounding gardens. */
    private static void temple(World w, int x0, int z0, Random r) {
        int y = surface(w, x0, z0);
        if (w.getBlockState(new BlockPos(x0, y, z0)).getMaterial().isLiquid()) return;
        // Preserve the original crystal chance.
        boolean crystal = r.nextInt(3) == 0;
        RuinBuilder b = new RuinBuilder(w, new BlockPos(x0, y + 1, z0), RuinBuilder.ELYNDRA, true);
        IBlockState quartz = Blocks.QUARTZ_BLOCK.getDefaultState(), glow = Blocks.GLOWSTONE.getDefaultState(), gold = Blocks.GOLD_BLOCK.getDefaultState();
        IBlockState chisel = quartz.withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.CHISELED);
        IBlockState pillar = quartz.withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.LINES_Y);
        b.platform(7, 7, 18, false);
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            int m = Math.max(Math.abs(x), Math.abs(z));
            if (m >= 6) {
                if (x == 0 || z == 0) { b.set(x, -1, z, b.mix()); continue; }
                b.set(x, -1, z, Blocks.GRASS.getDefaultState());
                if (Math.abs(x) == 7 && Math.abs(z) == 7) {
                    b.set(x, 0, z, quartz);
                    b.set(x, 1, z, pillar);
                    b.set(x, 2, z, glow);
                } else if (b.r.nextInt(4) == 0) {
                    b.set(x, 0, z, Blocks.LEAVES.getDefaultState()
                            .withProperty(net.minecraft.block.BlockLeaves.DECAYABLE, false)
                            .withProperty(net.minecraft.block.BlockLeaves.CHECK_DECAY, false));
                } else {
                    b.set(x, 0, z, b.r.nextInt(3) == 0 ? Blocks.YELLOW_FLOWER.getDefaultState()
                            : Blocks.RED_FLOWER.getStateFromMeta(b.r.nextInt(9)));
                }
                continue;
            }
            boolean inlay = x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
            b.set(x, -1, z, m == 5 ? chisel : inlay && m > 2 && b.r.nextInt(3) != 0 ? glow : b.mix());
        }
        int h = 5 + b.r.nextInt(2);
        // Colonnade with arches between the pillars and four open entrances.
        for (int side = 0; side < 4; side++) for (int k = -5; k <= 5; k++) {
            int x = side == 0 || side == 1 ? k : side == 2 ? -5 : 5;
            int z = side == 0 ? -5 : side == 1 ? 5 : k;
            if (Math.abs(k) == 5 || Math.abs(k) == 2) {
                for (int yy = 0; yy < h; yy++) b.set(x, yy, z, yy == 0 ? gold : yy == h - 1 ? chisel : pillar);
            } else if (Math.abs(k) == 3 || Math.abs(k) == 4) {
                b.set(x, 0, z, b.r.nextInt(4) == 0 ? b.slab : Blocks.END_BRICKS.getDefaultState());
                b.set(x, h - 1, z, quartz);
                if (Math.abs(k) == 3) b.set(x, h - 2, z, b.mix());
            } else {
                b.set(x, h - 1, z, Math.abs(k) == 0 ? gold : quartz);
            }
            b.set(x, h, z, b.slab);
        }
        // Stepped dome over the nave, open in places where age has worn it away.
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            int m = Math.max(Math.abs(x), Math.abs(z));
            double d = Math.sqrt(x * x + z * z);
            int yy = h + (d <= 1.5 ? 4 : d <= 2.5 ? 3 : d <= 3.5 ? 2 : d <= 4.5 ? 1 : 0);
            b.set(x, yy, z, (x == 0 || z == 0) && m == 3 ? glow : b.mix());
            if (d > 1.5) {
                for (int lower = Math.max(h, yy - 1); lower < yy; lower++)
                    if (m < 4) b.set(x, lower, z, b.mix());
            }
        }
        for (int yy = h + 5; yy <= h + 7; yy++) b.set(0, yy, 0, yy == h + 7 ? glow : chisel);
        b.set(0, h + 5, 0, chisel);

        // Twin front towers; the rear has low buttressing pylons.
        for (int sx : new int[] { -1, 1 }) {
            int th = h + 5 + b.r.nextInt(4);
            for (int ax = 4; ax <= 5; ax++) for (int az = 4; az <= 5; az++) {
                for (int yy = 0; yy < th; yy++) {
                    boolean win = yy == th - 3 && ax == 5 && az == 4;
                    b.set(sx * ax, yy, -az, win ? glow : ax == 5 && az == 5 ? chisel : b.mix());
                }
            }
            // Connect the tower interior is unnecessary: it is a solid spire.
            for (int yy = th; yy < th + 2; yy++) b.set(sx * 5, yy, -5, yy == th + 1 ? glow : pillar);
            for (int ax = 4; ax <= 5; ax++) for (int az = 4; az <= 5; az++)
                if (!(ax == 5 && az == 5)) b.set(sx * ax, th, -az, b.slab);
            for (int yy = 0; yy < h + 2; yy++) b.set(sx * 5, yy, 5, yy == h + 1 ? gold : b.mix());
            b.set(sx * 5, h + 2, 5, glow);
        }

        // Side entrances remain clear at ground level.
        for (int k = -5; k <= 5; k++) for (int yy = 0; yy < 3; yy++) {
            if (Math.abs(k) == 5) {
                b.set(0, yy, k, Blocks.AIR.getDefaultState());
                b.set(k, yy, 0, Blocks.AIR.getDefaultState());
            }
        }

        // Fountain: contained 5x5 basin and a crystal spout.
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) == 2 || Math.abs(z) == 2) b.set(x, 0, z, quartz);
            else { b.set(x, -1, z, quartz); w.setBlockState(b.at(x, 0, z), Blocks.WATER.getDefaultState(), 3); }
        }
        for (int yy = 0; yy < 3; yy++) b.set(0, yy, 0, yy == 2 ? chisel : pillar);
        w.setBlockState(b.at(0, 3, 0), Blocks.WATER.getDefaultState(), 3);
        for (int sx : new int[] { -1, 1 }) {
            for (int z = -1; z <= 1; z++) b.set(sx * 4, 0, 2 + (z == 0 ? 1 : 0), z == 0 ? Blocks.BOOKSHELF.getDefaultState() : b.slab);
            b.set(sx * 3, 0, 4, b.stair(EnumFacing.SOUTH));
            b.set(sx * 4, 0, -1, glow);
        }
        if (crystal) b.set(-4, 0, -4, Registration.NAQUADAH_CRYSTAL.getDefaultState());
        // Crystal needs a solid support.
        if (crystal) { b.set(-4, -1, -4, quartz); }
        b.rubble(3, 3, 0);
        overgrow(w, x0, z0, 7, y - 1, y + 8, r);
    }

    /** A ruined memorial plaza with a broken arc of pillars, covered benches and a sunken memorial. */
    private static void plaza(World w, int x0, int z0, Random r) {
        int y = surface(w, x0, z0);
        if (w.getBlockState(new BlockPos(x0, y, z0)).getMaterial().isLiquid()) return;
        boolean crystal = r.nextInt(3) == 0;
        RuinBuilder b = new RuinBuilder(w, new BlockPos(x0, y + 1, z0), RuinBuilder.ELYNDRA, true);
        IBlockState glow = Blocks.GLOWSTONE.getDefaultState(), quartz = Blocks.QUARTZ_BLOCK.getDefaultState();
        int rad = b.r.nextInt(3) == 0 ? 4 : 5;
        for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > rad + 0.6) continue;
            IBlockState floor;
            if (b.r.nextInt(12) == 0) floor = Blocks.GRASS.getDefaultState();
            else if ((Math.abs(x) == Math.abs(z) || x == 0 || z == 0) && d > 2) floor = b.r.nextInt(3) == 0 ? glow : quartz;
            else floor = b.mix();
            b.foundation(x, z, floor);
            for (int yy = 0; yy <= 10; yy++) {
                IBlockState st = b.get(x, yy, z);
                if (st.getBlock() != Blocks.AIR && st.getBlock() != Blocks.LEAVES && st.getBlock() != Blocks.LOG
                        || yy <= 6) b.set(x, yy, z, Blocks.AIR.getDefaultState());
            }
        }
        // Memorial: a stepped circular plinth.
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) b.set(x, 0, z, quartz);
        b.set(-2, 0, 0, b.stair(EnumFacing.EAST));
        b.set(2, 0, 0, b.stair(EnumFacing.WEST));
        b.set(0, 0, -2, b.stair(EnumFacing.SOUTH));
        b.set(0, 0, 2, b.stair(EnumFacing.NORTH));
        for (int yy = 1; yy <= 3; yy++) b.set(0, yy, 0, yy == 3 ? Blocks.QUARTZ_BLOCK.getStateFromMeta(1) : quartz);
        if (crystal) b.set(0, 4, 0, Registration.NAQUADAH_CRYSTAL.getDefaultState());
        else b.set(0, 3, 0, glow);
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) b.set(sx, 1, sz, glow);

        int count = 8;
        for (int k = 0; k < count; k++) {
            double a = k * Math.PI * 2 / count;
            int x = (int) Math.round(Math.cos(a) * rad), z = (int) Math.round(Math.sin(a) * rad);
            boolean whole = k >= 2 && k <= 5 || b.r.nextInt(3) == 0;
            int h = whole ? 5 : 1 + b.r.nextInt(4);
            for (int yy = 0; yy < h; yy++) b.set(x, yy, z, yy == h - 1 ? Blocks.QUARTZ_BLOCK.getStateFromMeta(1)
                    : Blocks.QUARTZ_BLOCK.getStateFromMeta(2));
            if (whole) b.set(x, h, z, k % 2 == 0 ? glow : quartz);
        }
        // Surviving rear arcade.
        for (int x = -3; x <= 3; x++) {
            int z = (int) Math.round(Math.sqrt(Math.max(0, rad * rad - x * x)));
            if (Math.abs(x) <= 1 || b.r.nextInt(4) != 0) {
                b.set(x, 4, z, b.mix());
            }
        }
        b.archX(0, 0 - rad, 3);
        for (int sx : new int[] { -1, 1 }) {
            for (int z = -1; z <= 1; z++) b.airIf(sx * 3, 0, z, sx < 0
                    ? b.stair(EnumFacing.WEST) : b.stair(EnumFacing.EAST));
        }
        // Fallen column.
        int side = b.r.nextBoolean() ? -1 : 1;
        for (int z = -3; z <= -2; z++) b.airIf(side * 2, 0, z, Blocks.QUARTZ_BLOCK.getStateFromMeta(4));
        b.rubble(rad - 1, rad - 1, 8);
        overgrow(w, x0, z0, 7, y - 1, y + 8, r);
    }

    /** A long-dead ship, nose buried in the ground, with torn wings, an exposed cockpit and a raised tail. */
    private static void ship(World w, int x0, int z0, Random r) {
        int y = surface(w, x0, z0);
        boolean alongX = r.nextBoolean();
        // Preserve the original reward roll independently of the decorative variation.
        boolean reward = r.nextInt(2) == 0;
        int flip = 0;
        RuinBuilder b = new RuinBuilder(w, new BlockPos(x0, y + 1, z0), RuinBuilder.ELYNDRA, false);
        IBlockState hull = Registration.HULL_PLATING.getDefaultState(), window = Registration.HULL_WINDOW.getDefaultState();
        IBlockState lamp = Registration.HULL_LAMP.getDefaultState(), air = Blocks.AIR.getDefaultState();
        IBlockState bulk = Registration.HULL_BULKHEAD.getDefaultState();
        int tear = b.r.nextBoolean() ? -1 : 1;

        for (int l = -7; l <= 7; l++) {
            int dy = y - 2 + (l + 7) / 3;
            int width = l <= -6 ? 1 : l == -5 ? 2 : l >= 6 ? 2 : 3;
            int height = l <= -6 ? 2 : l == -5 ? 4 : 5;
            for (int a = -width; a <= width; a++) {
                BlockPos base = shipPos(x0, z0, alongX, flip, l, dy, a);
                // Supports beneath the raised hull prevent a floating wreck.
                if (Math.abs(a) <= 1 || Math.abs(l) % 4 == 0) {
                    for (int d = 1; d <= 24; d++) {
                        BlockPos q = base.down(d);
                        if (q.getY() <= 1) break;
                        IBlockState st = w.getBlockState(q);
                        if (st.getMaterial().isSolid() && st.getBlock() != Blocks.LEAVES && st.getBlock() != Blocks.LOG) break;
                        boolean central = d == 1 || Math.abs(a) == 0 && (l % 3 == 0) || l >= 5;
                        if (central) set(w, q, l < 0 ? Blocks.DIRT.getDefaultState() : bulk);
                        else if (d > 1) break;
                    }
                }
                for (int k = 0; k <= height; k++) {
                    BlockPos q = base.up(k);
                    boolean rounded = Math.abs(a) == width && (k == 0 || k == height);
                    if (rounded) {
                        if (!w.isAirBlock(q)) set(w, q, air);
                        continue;
                    }
                    boolean shell = Math.abs(a) == width || k == 0 || k == height || Math.abs(l) == 7
                            || (Math.abs(a) == width - 1 && (k == 1 || k == height - 1) && width >= 3);
                    if (!shell) { set(w, q, air); continue; }
                    boolean breach = a * tear >= width - 1 && l >= -2 && l <= 3 && k >= 1 && k <= 3;
                    boolean tornRoof = k == height && l >= -1 && l <= 2 && a * tear >= 0;
                    boolean rib = Math.floorMod(l + 7, 4) == 0;
                    if ((breach || tornRoof) && !(rib && k == 0)) { set(w, q, air); continue; }
                    if (k > 0 && k < height && !rib && b.r.nextInt(12) == 0) { set(w, q, air); continue; }
                    boolean win = (k == 2 || k == 3) && Math.abs(a) >= width - 1 && Math.abs(a) == width && (l & 1) == 0;
                    if (l <= -5 && k >= 1 && k >= height - 1) win = true;
                    IBlockState st = win ? window : (k == height && l % 4 == 0 && a == 0) ? lamp
                            : rib ? bulk : b.r.nextInt(6) == 0 ? Blocks.END_BRICKS.getDefaultState() : hull;
                    set(w, q, st);
                }
            }
            // Wings swept back from the middle of the hull.
            if (l >= -1 && l <= 5) {
                for (int side : new int[] { -1, 1 }) {
                    int reach = 7 - Math.abs(l - 2);
                    for (int a = width + 1; a <= Math.min(7, reach); a++) {
                        BlockPos q = shipPos(x0, z0, alongX, flip, l, dy + 1, side * a);
                        if (side == tear && a > width + 2 && b.r.nextInt(3) != 0) continue;
                        IBlockState st = a == Math.min(7, reach) ? lamp
                                : l == -1 || a == 5 ? hull : Blocks.STONE_SLAB.getStateFromMeta(7);
                        if (st.getBlock() == Blocks.STONE_SLAB && a <= 5) st = bulk;
                        set(w, q, st);
                    }
                }
            }
        }
        // Tail fin and engines.
        for (int l = 3; l <= 7; l++) {
            int dy = y - 2 + (l + 7) / 3;
            int fin = l - 2;
            for (int k = 1; k <= fin; k++)
                set(w, shipPos(x0, z0, alongX, flip, l, dy + 5 + k, 0), l == 7 && k == fin ? Registration.HULL_LAMP_GOLD.getDefaultState() : bulk);
        }
        for (int side : new int[] { -1, 1 }) for (int l = 5; l <= 7; l++) {
            int dy = y - 2 + (l + 7) / 3;
            for (int k = 1; k <= 2; k++) {
                set(w, shipPos(x0, z0, alongX, flip, l, dy + k, side * 3), l == 7 ? lamp : bulk);
            }
        }
        // Cockpit controls and cabin benches.
        for (int a = -1; a <= 1; a++) {
            int l = -4, dy = y - 2 + (l + 7) / 3;
            set(w, shipPos(x0, z0, alongX, flip, l, dy + 1, a), a == 0 ? lamp : bulk);
        }
        for (int l : new int[] { -1, 1 }) for (int a : new int[] { -1, 1 }) {
            if (a == tear) continue;
            int dy = y - 2 + (l + 7) / 3;
            net.minecraft.util.EnumFacing f = alongX ? net.minecraft.util.EnumFacing.EAST : net.minecraft.util.EnumFacing.SOUTH;
            set(w, shipPos(x0, z0, alongX, flip, l, dy + 1, a), Blocks.QUARTZ_STAIRS.getDefaultState()
                    .withProperty(net.minecraft.block.BlockStairs.FACING, f));
        }
        BlockPos loot = alongX ? new BlockPos(x0 + 3, y + 1 + 10 / 3, z0) : new BlockPos(x0, y + 1 + 10 / 3, z0 + 3);
        // The original reward sits above the original hull floor; keep the same location.
        if (reward) {
            for (int d = 1; d <= 3; d++) {
                BlockPos q = loot.down(d);
                if (w.getBlockState(q).getMaterial().isSolid()) break;
                set(w, q, hull);
            }
            set(w, loot, Blocks.DIAMOND_BLOCK.getDefaultState());
        }
        for (int k = 0; k < 14; k++) { // moss and leaves on the hull
            BlockPos q = new BlockPos(x0 + r.nextInt(11) - 5, 0, z0 + r.nextInt(11) - 5);
            q = w.getHeight(q);
            if (w.getBlockState(q.down()).getBlock() == Registration.HULL_PLATING) set(w, q, Blocks.LEAVES.getDefaultState()
                    .withProperty(net.minecraft.block.BlockLeaves.CHECK_DECAY, false).withProperty(net.minecraft.block.BlockLeaves.DECAYABLE, false));
        }
        // Earth thrown up around the buried nose.
        for (int l = -7; l <= -3; l++) for (int side : new int[] { -1, 1 }) {
            BlockPos q = shipPos(x0, z0, alongX, flip, l, y, side * 4);
            BlockPos top = w.getHeight(new BlockPos(q.getX(), 0, q.getZ()));
            if (Math.abs(top.getY() - (y + 1)) <= 2 && b.r.nextInt(3) != 0) set(w, top, Blocks.DIRT.getDefaultState());
        }
        overgrow(w, x0, z0, 7, y - 3, y + 9, r);
    }

    private static BlockPos shipPos(int x0, int z0, boolean alongX, int flip, int l, int y, int a) {
        if (flip != 0) l = -l;
        return alongX ? new BlockPos(x0 + l, y, z0 + a) : new BlockPos(x0 + a, y, z0 + l);
    }

    /** A floating island: a grassy top over a rocky, ore-studded cone, sometimes with a tree. */
    private static void island(World w, int x0, int z0, Random r) {
        int y0 = 110 + r.nextInt(41), rad = 4 + r.nextInt(4);
        for (int dx = -rad; dx <= rad; dx++)
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > rad) continue;
                int depth = (int) ((rad - d) * 1.6) + 1;
                for (int k = 0; k < depth; k++) {
                    BlockPos p = new BlockPos(x0 + dx, y0 - k, z0 + dz);
                    IBlockState s = k == 0 ? Blocks.GRASS.getDefaultState() : k < 3 ? Blocks.DIRT.getDefaultState()
                            : r.nextInt(14) == 0 ? Registration.ELYNDRA_NAQUADAH_ORE.getDefaultState()
                            : r.nextInt(30) == 0 ? Blocks.DIAMOND_ORE.getDefaultState() : Blocks.STONE.getDefaultState();
                    set(w, p, s);
                }
                if (d < rad - 1 && r.nextInt(6) == 0) set(w, new BlockPos(x0 + dx, y0 + 1, z0 + dz), Blocks.RED_FLOWER.getDefaultState());
            }
        if (r.nextInt(2) == 0) { // a spring pours off the rim as a waterfall
            BlockPos s = new BlockPos(x0 + rad - 1, y0, z0);
            set(w, s, Blocks.STONE.getDefaultState());
            w.setBlockState(new BlockPos(x0 + rad, y0, z0), Blocks.WATER.getDefaultState(), 3);
        }
        if (r.nextInt(5) == 0) set(w, new BlockPos(x0, y0, z0), Blocks.GLOWSTONE.getDefaultState());
        else if (rad >= 6 && r.nextBoolean()) new WorldGenBigTree(false).generate(w, r, new BlockPos(x0, y0 + 1, z0));
    }

    /** Arched quartz sanctuary around a glowstone dais; an ascended spirit waits at its centre. */
    public static void shrine(World w, int x0, int z0) {
        int y = surface(w, x0, z0);
        if (w.getBlockState(new BlockPos(x0, y, z0)).getMaterial().isLiquid()) y = w.getSeaLevel();
        RuinBuilder b = new RuinBuilder(w, new BlockPos(x0, y + 1, z0), RuinBuilder.ELYNDRA, true);
        IBlockState chisel = Blocks.QUARTZ_BLOCK.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.CHISELED);
        IBlockState pillar = Blocks.QUARTZ_BLOCK.getDefaultState().withProperty(BlockQuartz.VARIANT, BlockQuartz.EnumType.LINES_Y);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            for (int k = 0; k <= 10; k++) if (!b.empty(x, k, z)) b.set(x, k, z, Blocks.AIR.getDefaultState());
            if (x * x + z * z > 20) {
                // Corner steps soften the circular platform.
                if (Math.abs(x) <= 3 && Math.abs(z) <= 3) {
                    b.foundation(x, z, b.mix());
                    b.set(x, 0, z, b.slab);
                }
                continue;
            }
            BlockPos fl = b.at(x, -1, z);
            b.foundation(x, z, Math.abs(x) <= 1 && Math.abs(z) <= 1 ? Blocks.GLOWSTONE.getDefaultState() : b.mix());
        }
        int[][] ring = { { 4, 0 }, { -4, 0 }, { 0, 4 }, { 0, -4 }, { 3, 3 }, { -3, 3 }, { 3, -3 }, { -3, -3 } };
        for (int[] c : ring) {
            int h = Math.abs(c[0]) == 3 ? 4 : 5;
            if ((c[0] == 4 || c[1] == -4) && b.r.nextInt(4) == 0) h = 2 + b.r.nextInt(2);
            for (int k = 0; k < h; k++) b.set(c[0], k, c[1], k == h - 1 ? chisel : pillar);
            if (h >= 4) b.set(c[0], h, c[1], Blocks.GLOWSTONE.getDefaultState());
            else b.set(c[0], h, c[1], b.stair(EnumFacing.NORTH));
        }
        // Two crossing arches crown the shrine.
        for (int k = -4; k <= 4; k++) {
            int yy = Math.abs(k) <= 1 ? 8 : Math.abs(k) <= 2 ? 7 : Math.abs(k) == 3 ? 6 : 5;
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? k : 0, z = side == 0 ? 0 : k;
                if (side == 1 && k >= 3 && b.r.nextInt(3) == 0) continue;
                // Leave cardinal entrances open below the arch supports.
                if (Math.abs(k) == 4) {
                    // The cardinal pillars already carry the lamps; span inward from them.
                    continue;
                }
                b.set(x, yy, z, k == 0 ? Blocks.GOLD_BLOCK.getDefaultState() : b.mix());
                if (Math.abs(k) < 4) {
                    int next = Math.abs(k) + 1;
                    int ny = next <= 1 ? 8 : next <= 2 ? 7 : next == 3 ? 6 : 5;
                    for (int down = ny; down < yy; down++) b.set(x, down, z, b.mix());
                }
            }
        }
        for (int side = 0; side < 2; side++) for (int sg : new int[] { -1, 1 }) {
            int x = side == 0 ? sg * 4 : 0, z = side == 0 ? 0 : sg * 4;
            // Connect each axial arch to its cardinal pillar where that pillar survives.
            if (b.get(x, 4, z).getBlock() != Blocks.AIR) {
                if (side == 0 || sg < 0 || !b.empty(0, 6, sg * 3)) {
                    for (int yy = 5; yy <= 5; yy++) {
                        if (b.empty(x, yy, z)) b.set(x, yy, z, Blocks.GLOWSTONE.getDefaultState());
                        b.set(x, yy + 1, z, chisel);
                    }
                    int ix = side == 0 ? sg * 3 : 0, iz = side == 0 ? 0 : sg * 3;
                    if (!b.empty(ix, 6, iz) || side == 0) b.set(ix, 6, iz, chisel);
                }
            }
        }
        b.set(0, 9, 0, chisel);
        b.set(0, 10, 0, Blocks.GLOWSTONE.getDefaultState());
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            b.set(sx * 2, 0, sz * 2, sx == sz ? b.slab : Blocks.QUARTZ_BLOCK.getStateFromMeta(1));
        }
        EntityAncientSpirit s = new EntityAncientSpirit(w);
        s.setLocationAndAngles(x0 + 0.5, y + 1.2, z0 + 0.5, 180F, 0F);
        w.spawnEntity(s);
    }
}
