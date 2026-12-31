package com.nick1416.wormholetech.stargate;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.block.StargatePortalBlock;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.world.ModDimensions;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/**
 * The always-open return gate on P3X-1416: a 2x3 portal in an Ancient Gate Frame on a small
 * stone-brick platform near (0, 0). Built on the first arrival, then reused (and repaired) via
 * {@link ReturnGateData}.
 */
public final class ReturnGates {
    private static final int HALF = 3; // platform spans -3..4 on x and z around the gate

    private ReturnGates() {}

    public static float arrivalYaw() { return 0.0F; } // facing south, away from the gate

    /** Makes sure the gate exists and returns the (safe) arrival position in front of it. */
    public static BlockPos ensure(WorldServer w) {
        ReturnGateData d = ReturnGateData.get(w);
        if (d.gate == null && com.nick1416.wormholetech.derelict.DerelictSpawner.isDerelict(w)) {
            // the ship's hub chunk already holds the gate (built by the chunk generator)
            w.getChunkFromBlockCoords(com.nick1416.wormholetech.derelict.DerelictLayout.GATE.bottomLeft);
            d.gate = com.nick1416.wormholetech.derelict.DerelictLayout.GATE;
            d.arrival = d.gate.front(1, 2);
            d.markDirty();
        }
        if (ModDimensions.isElyndra(w.provider.getDimension())) {
            // one-way: an arrival terrace beside the dead ruin of a gate, nothing that can be lit
            if (d.arrival == null) {
                int yb = surfaceY(w, 0, 0);
                buildPlatform(w, yb);
                IBlockState frame = Registration.ANCIENT_GATE_FRAME.getDefaultState();
                int[][] ruin = { { 0, 1 }, { 1, 1 }, { 2, 1 }, { -1, 1 }, { -1, 2 }, { -1, 3 }, { 3, 1 }, { 3, 2 } };
                for (int[] r : ruin) w.setBlockState(new BlockPos(r[0], yb + r[1], 0), frame, 2);
                w.setBlockState(new BlockPos(1, yb + 1, -1), Blocks.MOSSY_COBBLESTONE.getDefaultState(), 2);
                d.arrival = new BlockPos(1, yb + 1, 2);
                d.markDirty();
            }
            BlockPos a = d.arrival;
            if (!StargateTravel.isSafe(w, a)) { StargateTravel.clear(w, a); StargateTravel.clear(w, a.up()); }
            return a;
        }
        if (d.gate == null) {
            int yb = surfaceY(w, 0, 0);
            d.gate = new GateShape(new BlockPos(0, yb + 1, 0), EnumFacing.Axis.X, 2, 3);
            d.arrival = d.gate.front(1, 2);
            buildPlatform(w, yb);
            d.markDirty();
            WormholeTech.LOGGER.info("Built the return gate in dimension {} at {}", w.provider.getDimension(), d.gate.bottomLeft);
        }
        buildGate(w, d.gate);
        // keep the arrival spot usable even if someone dug/built there
        BlockPos a = d.arrival;
        if (!StargateTravel.isSafe(w, a)) {
            if (!w.getBlockState(a.down()).getMaterial().isSolid()) w.setBlockState(a.down(), Blocks.STONEBRICK.getDefaultState());
            StargateTravel.clear(w, a);
            StargateTravel.clear(w, a.up());
        }
        return a;
    }

    /** Re-light the return gate when its frame is complete again (e.g. a player repaired it). */
    public static void relightIfIntact(WorldServer w) {
        ReturnGateData d = ReturnGateData.get(w);
        GateShape g = d.gate;
        if (g == null) return;
        for (int y = -1; y <= g.height; y++) {
            for (int x = -1; x <= g.width; x++) {
                boolean corner = (x == -1 || x == g.width) && (y == -1 || y == g.height);
                boolean edge = y == -1 || y == g.height || x == -1 || x == g.width;
                BlockPos p = g.interior(x, y);
                if (corner) continue;
                if (edge && !TitaniumFrame.isAnyFrame(w.getBlockState(p))) return;
                if (!edge && !w.isAirBlock(p) && w.getBlockState(p).getBlock() != Registration.STARGATE_PORTAL) return;
            }
        }
        IBlockState portal = Registration.STARGATE_PORTAL.getDefaultState().withProperty(StargatePortalBlock.AXIS, g.axis);
        for (int y = 0; y < g.height; y++)
            for (int x = 0; x < g.width; x++) {
                BlockPos p = g.interior(x, y);
                if (w.isAirBlock(p)) w.setBlockState(p, portal, 2);
            }
    }

    private static int surfaceY(WorldServer w, int x, int z) {
        w.getChunkFromBlockCoords(new BlockPos(x, 0, z)); // generate/load
        int y = 255;
        while (y > 1) {
            Material m = w.getBlockState(new BlockPos(x, y, z)).getMaterial();
            if (m.blocksMovement() && m != Material.LEAVES && m != Material.WOOD || m.isLiquid()) break;
            y--;
        }
        return Math.min(200, Math.max(8, Math.max(y, w.getSeaLevel())));
    }

    private static void buildPlatform(WorldServer w, int yb) {
        IBlockState floor = Blocks.STONEBRICK.getDefaultState();
        IBlockState support = Blocks.STONE.getDefaultState();
        IBlockState air = Blocks.AIR.getDefaultState();
        for (int x = -HALF; x <= HALF + 1; x++) {
            for (int z = -HALF; z <= HALF + 1; z++) {
                w.setBlockState(new BlockPos(x, yb, z), floor, 2);
                for (int y = yb + 1; y <= yb + 6; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!w.isAirBlock(p)) w.setBlockState(p, air, 2);
                }
                for (int y = yb - 1, n = 0; y > 0 && n < 24; y--, n++) {
                    BlockPos p = new BlockPos(x, y, z);
                    IBlockState s = w.getBlockState(p);
                    if (s.getMaterial().isSolid() && s.getBlock() != Blocks.SAND && s.getBlock() != Blocks.GRAVEL) break;
                    w.setBlockState(p, support, 2);
                }
            }
        }

        // Weathered rim and crystal pylons; keep the gate, portal and arrival path unchanged.
        java.util.Random decor = new java.util.Random(w.getSeed() ^ yb * 31L ^ w.provider.getDimension());
        int[] corners = { -HALF, HALF + 1 };
        for (int x = -HALF; x <= HALF + 1; x++) for (int z = -HALF; z <= HALF + 1; z++) {
            if (z == 0 && x >= -1 && x <= 2) continue;
            boolean edge = x == -HALF || x == HALF + 1 || z == -HALF || z == HALF + 1;
            if (edge) {
                int n = decor.nextInt(4);
                if (n == 1) w.setBlockState(new BlockPos(x, yb, z), Blocks.STONEBRICK.getStateFromMeta(1), 2);
                else if (n == 2) w.setBlockState(new BlockPos(x, yb, z), Blocks.STONEBRICK.getStateFromMeta(2), 2);
                else if (n == 3) w.setBlockState(new BlockPos(x, yb, z), Registration.ANCIENT_STONE.getDefaultState(), 2);
            }
        }
        for (int x : corners) for (int z : corners) {
            BlockPos base = new BlockPos(x, yb + 1, z);
            int h = z < 0 ? 3 : 1;
            for (int y = 0; y < h; y++)
                w.setBlockState(base.up(y), y == 0 ? Blocks.STONEBRICK.getStateFromMeta(3)
                        : Registration.ANCIENT_STONE.getDefaultState(), 2);
            w.setBlockState(base.up(h), Registration.NAQUADAH_CRYSTAL.getDefaultState(), 2);
        }
        for (int x = -HALF + 1; x <= HALF; x++) {
            if (decor.nextInt(3) != 0)
                w.setBlockState(new BlockPos(x, yb + 1, -HALF), Blocks.STONE_BRICK_STAIRS.getDefaultState()
                        .withProperty(net.minecraft.block.BlockStairs.FACING, net.minecraft.util.EnumFacing.NORTH), 2);
        }
        for (int z = -HALF + 1; z <= HALF; z++) {
            w.setBlockState(new BlockPos(-HALF, yb + 1, z), Blocks.STONE_SLAB.getStateFromMeta(5), 2);
            if (decor.nextBoolean())
                w.setBlockState(new BlockPos(HALF + 1, yb + 1, z), Blocks.STONE_SLAB.getStateFromMeta(5), 2);
        }
}

    private static void buildGate(WorldServer w, GateShape g) {
        IBlockState frame = Registration.ANCIENT_GATE_FRAME.getDefaultState();
        for (int y = -1; y <= g.height; y++) {
            for (int x = -1; x <= g.width; x++) {
                boolean edge = y == -1 || y == g.height || x == -1 || x == g.width;
                BlockPos p = g.interior(x, y);
                if (edge && w.getBlockState(p).getBlock() != Registration.ANCIENT_GATE_FRAME) w.setBlockState(p, frame, 2);
            }
        }
        IBlockState portal = Registration.STARGATE_PORTAL.getDefaultState().withProperty(StargatePortalBlock.AXIS, g.axis);
        for (int y = 0; y < g.height; y++) {
            for (int x = 0; x < g.width; x++) {
                BlockPos p = g.interior(x, y);
                if (w.getBlockState(p) != portal) w.setBlockState(p, portal, 2);
            }
        }
    }
}
