package com.nick1416.wormholetech.fluid;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.world.ModDimensions;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/**
 * Hydrothermal springs on the naquadah world: in about 1 of p3xHydrothermalSpringChance chunks a small,
 * roughly round pool (radius 1-3, 1-2 deep) of Hydrothermal Fluid sits in the ash, lined with
 * Naquadric Stone and a few exposed Naquadah Crystals at the rim.
 */
public class HydrothermalSprings implements IWorldGenerator {
    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator gen, IChunkProvider prov) {
        if (ModConfig.p3xHydrothermalSpringChance <= 0) return;
        if (!ModDimensions.isRegistered() || world.provider.getDimension() != ModDimensions.id()) return;
        if (random.nextInt(ModConfig.p3xHydrothermalSpringChance) != 0) return;
        // centre inside the populated area (+8) so the pool never reaches ungenerated chunks
        int cx = chunkX * 16 + 8 + 4 + random.nextInt(8), cz = chunkZ * 16 + 8 + 4 + random.nextInt(8);
        int r = 1 + random.nextInt(3);
        BlockPos top = world.getHeight(new BlockPos(cx, 0, cz)).down();
        if (top.getY() < 40 || !surface(world.getBlockState(top))) return;
        // the rim must be roughly flat ground
        int y = top.getY();
        for (int dx = -r - 1; dx <= r + 1; dx++)
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                int h = world.getHeight(new BlockPos(cx + dx, 0, cz + dz)).getY() - 1;
                if (Math.abs(h - y) > 1) return;
            }
        IBlockState fluid = HydrothermalFluid.block().getDefaultState();
        IBlockState rim = Registration.NAQUADRIC_STONE.getDefaultState();
        int depth = 1 + random.nextInt(2);
        for (int dx = -r - 1; dx <= r + 1; dx++)
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) + random.nextDouble() * 0.4;
                BlockPos col = new BlockPos(cx + dx, y, cz + dz);
                if (d <= r) {
                    int deep = d <= r - 1 ? depth : 1;
                    for (int k = 1; k <= 3; k++) world.setBlockState(col.up(k), Blocks.AIR.getDefaultState(), 2);
                    for (int k = 0; k < deep; k++) world.setBlockState(col.down(k), fluid, 2);
                    world.setBlockState(col.down(deep), rim, 2);
                } else if (d <= r + 1.2) {
                    for (int k = 1; k <= 3; k++) world.setBlockState(col.up(k), Blocks.AIR.getDefaultState(), 2);
                    for (int k = 0; k <= depth; k++) {
                        IBlockState s = world.getBlockState(col.down(k));
                        if (!s.getMaterial().isSolid() || s.getMaterial() == Material.SAND) world.setBlockState(col.down(k), rim, 2);
                    }
                    world.setBlockState(col, rim, 2);
                    if (random.nextInt(9) == 0 && world.isAirBlock(col.up()))
                        world.setBlockState(col.up(), Registration.NAQUADAH_CRYSTAL.getDefaultState(), 2);
                }
            }
        // every fluid cell must be enclosed so the spring never spills
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int k = 0; k < depth; k++) {
                    BlockPos p = new BlockPos(cx + dx, y - k, cz + dz);
                    if (world.getBlockState(p).getBlock() != fluid.getBlock()) continue;
                    for (net.minecraft.util.EnumFacing f : net.minecraft.util.EnumFacing.HORIZONTALS) {
                        BlockPos n = p.offset(f);
                        IBlockState s = world.getBlockState(n);
                        if (s.getBlock() != fluid.getBlock() && !s.getMaterial().isSolid()) world.setBlockState(n, rim, 2);
                    }
                    BlockPos below = p.down();
                    IBlockState sb = world.getBlockState(below);
                    if (sb.getBlock() != fluid.getBlock() && !sb.getMaterial().isSolid()) world.setBlockState(below, rim, 2);
                }
        // Weathered rim and small mineral vents above the sealed basin.
        bath(world, cx, y, cz, r, new RuinDecor(world, cx, cz));
        RuinDecor spring = new RuinDecor(world, cx, cz);
        for (int dx = -r - 1; dx <= r + 1; dx++) for (int dz = -r - 1; dz <= r + 1; dz++) {
            BlockPos col = new BlockPos(cx + dx, y, cz + dz);
            if (world.getBlockState(col).getBlock() != Registration.NAQUADRIC_STONE) continue;
            int n = spring.next(100);
            if (n < 30) world.setBlockState(col, Registration.ANCIENT_STONE.getDefaultState(), 2);
            else if (n < 45) world.setBlockState(col, Blocks.STONEBRICK.getStateFromMeta(2), 2);
            else if (n < 55) world.setBlockState(col, Blocks.STONEBRICK.getStateFromMeta(1), 2);
            boolean outer = Math.abs(dx) == r + 1 || Math.abs(dz) == r + 1;
            if (outer && r >= 2 && (dx == dz || dx == -dz) && world.isAirBlock(col.up())) {
                world.setBlockState(col.up(), Blocks.STONE_SLAB.getStateFromMeta(5), 2);
            } else if (outer && n >= 55 && n < 70 && world.isAirBlock(col.up())) {
                net.minecraft.util.EnumFacing f = Math.abs(dx) > Math.abs(dz)
                        ? (dx > 0 ? net.minecraft.util.EnumFacing.WEST : net.minecraft.util.EnumFacing.EAST)
                        : (dz > 0 ? net.minecraft.util.EnumFacing.NORTH : net.minecraft.util.EnumFacing.SOUTH);
                world.setBlockState(col.up(), Blocks.STONE_BRICK_STAIRS.getDefaultState()
                        .withProperty(net.minecraft.block.BlockStairs.FACING, f), 2);
            }
        }
    }

    /**
     * Ruined Builder bath around the spring: a stepped rim of mixed masonry, broken columns and crystal
     * pylons. Only decoration above the sealed basin changes; the fluid stays enclosed.
     */
    private static void bath(World world, int cx, int y, int cz, int r, RuinDecor d) {
        IBlockState anc = Registration.ANCIENT_STONE.getDefaultState();
        IBlockState chisel = Blocks.STONEBRICK.getStateFromMeta(3);
        IBlockState obs = Blocks.OBSIDIAN.getDefaultState();
        IBlockState purpur = Blocks.PURPUR_BLOCK.getDefaultState();
        IBlockState ash = Registration.ASHEN_REGOLITH.getDefaultState();
        IBlockState crystal = Registration.NAQUADAH_CRYSTAL.getDefaultState();
        int R = r + 1; // outer terrace, at most 4 from the centre (population area)
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > R + 0.3 || dist <= r + 1.2) continue;
            BlockPos col = new BlockPos(cx + dx, y, cz + dz);
            int h = world.getHeight(col).getY() - 1;
            if (Math.abs(h - y) > 2) continue;
            // level the terrace to the rim height
            for (int yy = y + 1; yy <= y + 8; yy++) if (!world.isAirBlock(new BlockPos(cx + dx, yy, cz + dz)))
                world.setBlockState(new BlockPos(cx + dx, yy, cz + dz), Blocks.AIR.getDefaultState(), 2);
            for (int yy = h; yy < y; yy++) world.setBlockState(new BlockPos(cx + dx, yy + 1, cz + dz), Registration.NAQUADRIC_STONE.getDefaultState(), 2);
            int n = d.next(10);
            IBlockState st = n < 3 ? anc : n < 5 ? Blocks.STONEBRICK.getDefaultState() : n < 6 ? Blocks.STONEBRICK.getStateFromMeta(2)
                    : n < 7 ? obs : Registration.NAQUADRIC_STONE.getDefaultState();
            boolean outer = dist > R - 0.8;
            if (outer && n == 9) st = ash;
            world.setBlockState(col, st, 2);
            if (outer && world.isAirBlock(col.up())) {
                if (n < 4) {
                    net.minecraft.util.EnumFacing f = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? net.minecraft.util.EnumFacing.WEST : net.minecraft.util.EnumFacing.EAST)
                            : (dz > 0 ? net.minecraft.util.EnumFacing.NORTH : net.minecraft.util.EnumFacing.SOUTH);
                    world.setBlockState(col.up(), Blocks.STONE_BRICK_STAIRS.getDefaultState()
                            .withProperty(net.minecraft.block.BlockStairs.FACING, f), 2);
                } else if (n < 6) world.setBlockState(col.up(), Blocks.STONE_SLAB.getStateFromMeta(5), 2);
            }
        }
        // Four columns on the diagonals of the terrace: tall crystal pylons or broken stumps.
        int[][] diag = { { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, 1 } };
        int brokenOne = d.next(4);
        int k = Math.max(2, R - 1);
        for (int i = 0; i < 4; i++) {
            int dx = diag[i][0] * k, dz = diag[i][1] * k;
            BlockPos base = new BlockPos(cx + dx, y, cz + dz);
            if (!world.getBlockState(base).getMaterial().isSolid()) continue;
            boolean broken = i == brokenOne;
            int h = broken ? 1 + d.next(2) : 5 + d.next(3);
            for (int yy = 1; yy <= h; yy++)
                world.setBlockState(base.up(yy), yy == 1 ? chisel : yy == 3 ? obs : d.next(3) == 0 ? Blocks.STONEBRICK.getDefaultState() : anc, 2);
            if (broken) {
                world.setBlockState(base.up(h + 1), Blocks.STONE_SLAB.getStateFromMeta(5), 2);
                BlockPos fall = base.add(diag[i][0], 1, 0);
                if (world.isAirBlock(fall) && world.getBlockState(fall.down()).isSideSolid(world, fall.down(), net.minecraft.util.EnumFacing.UP))
                    world.setBlockState(fall, anc, 2);
            } else {
                world.setBlockState(base.up(h + 1), purpur, 2);
                world.setBlockState(base.up(h + 2), crystal, 2);
            }
        }
        // A broken arch over the back rim between two columns, if both stand.
        if (brokenOne != 0 && brokenOne != 1) {
            int dz = -k;
            for (int dx = -k + 1; dx <= k - 1; dx++) {
                BlockPos q = new BlockPos(cx + dx, y + 6, cz + dz);
                if (d.next(5) == 0) continue;
                if (world.isAirBlock(q)) world.setBlockState(q, dx == 0 ? purpur : anc, 2);
            }
        }
    }

    private static final class RuinDecor {
        final Random random;
        RuinDecor(World w, int x, int z) {
            random = new Random(w.getSeed() ^ x * 341873128712L ^ z * 132897987541L);
        }
        int next(int n) { return random.nextInt(n); }
    }

    private static boolean surface(IBlockState s) {
        return s.getBlock() == Registration.ASHEN_REGOLITH || s.getBlock() == Registration.NAQUADRIC_STONE
                || s.getBlock() == Blocks.GRAVEL || s.getBlock() == Blocks.STONE;
    }
}
