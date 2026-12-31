package com.nick1416.wormholetech.world;

import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Deterministic, rotated procedural building kit for surface ruins. y=0 is the first block above the floor. */
public final class RuinBuilder {
    public static final int P3X = 0, VORANI = 1, MOON = 2, ELYNDRA = 3;
    public final World w;
    public final BlockPos c;
    public final Random r;
    public final int rot, theme;
    public final IBlockState primary, secondary, accent, glow, slab, wall, earth;
    private final Block stairsBlock;
    public static final IBlockState AIR = Blocks.AIR.getDefaultState();

    public RuinBuilder(World w, BlockPos c, int theme, boolean rotate) {
        this.w = w; this.c = c; this.theme = theme;
        this.r = new Random(w.getSeed() ^ c.getX() * 341873128712L ^ c.getZ() * 132897987541L
                ^ c.getY() * 42317861L ^ theme * 0x9E3779B97F4A7C15L);
        this.r.nextInt();
        this.rot = rotate ? r.nextInt(4) : 0;
        glow = Registration.NAQUADAH_CRYSTAL.getDefaultState();
        switch (theme) {
            case VORANI:
                primary = Registration.XENOLITH.getDefaultState();
                secondary = Registration.XENOLITH_TILES.getDefaultState();
                accent = Blocks.RED_SANDSTONE.getDefaultState();
                slab = Blocks.STONE_SLAB2.getDefaultState();
                wall = Blocks.COBBLESTONE_WALL.getDefaultState();
                stairsBlock = Blocks.RED_SANDSTONE_STAIRS;
                earth = Blocks.SAND.getStateFromMeta(1);
                break;
            case MOON:
                primary = Registration.XENOLITH.getDefaultState();
                secondary = Registration.XENOLITH_TILES.getDefaultState();
                accent = Blocks.PURPUR_BLOCK.getDefaultState();
                slab = Blocks.PURPUR_SLAB.getDefaultState();
                wall = Blocks.COBBLESTONE_WALL.getDefaultState();
                stairsBlock = Blocks.PURPUR_STAIRS;
                earth = Registration.MOON_REGOLITH.getDefaultState();
                break;
            case ELYNDRA:
                primary = Blocks.QUARTZ_BLOCK.getDefaultState();
                secondary = Blocks.END_BRICKS.getDefaultState();
                accent = Blocks.QUARTZ_BLOCK.getStateFromMeta(1);
                slab = Blocks.STONE_SLAB.getStateFromMeta(7);
                wall = Blocks.COBBLESTONE_WALL.getDefaultState();
                stairsBlock = Blocks.QUARTZ_STAIRS;
                earth = Blocks.GRASS.getDefaultState();
                break;
            default:
                primary = Registration.ANCIENT_STONE.getDefaultState();
                secondary = Registration.NAQUADRIC_STONE.getDefaultState();
                accent = Blocks.STONEBRICK.getDefaultState();
                slab = Blocks.STONE_SLAB.getStateFromMeta(5);
                wall = Blocks.COBBLESTONE_WALL.getDefaultState();
                stairsBlock = Blocks.STONE_BRICK_STAIRS;
                earth = Registration.ASHEN_REGOLITH.getDefaultState();
        }
    }

    public BlockPos at(int x, int y, int z) {
        switch (rot) {
            case 1: return c.add(-z, y, x);
            case 2: return c.add(-x, y, -z);
            case 3: return c.add(z, y, -x);
            default: return c.add(x, y, z);
        }
    }

    public EnumFacing dir(EnumFacing f) {
        for (int i = 0; i < rot && f.getAxis().isHorizontal(); i++) f = f.rotateY();
        return f;
    }

    public IBlockState stair(EnumFacing facing) {
        return stairsBlock.getDefaultState().withProperty(BlockStairs.FACING, dir(facing));
    }

    public IBlockState archStair(EnumFacing facing) {
        return stair(facing).withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP);
    }

    public void set(int x, int y, int z, IBlockState s) {
        BlockPos p = at(x, y, z);
        if (p.getY() > 0 && p.getY() < 255) w.setBlockState(p, s, 2);
    }

    public IBlockState get(int x, int y, int z) { return w.getBlockState(at(x, y, z)); }
    public boolean empty(int x, int y, int z) { return get(x, y, z).getBlock() == Blocks.AIR; }
    public void airIf(int x, int y, int z, IBlockState s) { if (empty(x, y, z)) set(x, y, z, s); }

    public IBlockState mix() {
        int n = r.nextInt(100);
        if (n < 52) return primary;
        if (n < 76) return secondary;
        if (n < 88) return accent;
        if (theme == P3X) return Blocks.STONEBRICK.getStateFromMeta(n < 94 ? 1 : 2);
        if (theme == ELYNDRA) return Blocks.MOSSY_COBBLESTONE.getDefaultState();
        if (theme == VORANI) return Blocks.HARDENED_CLAY.getDefaultState();
        return Blocks.STONEBRICK.getStateFromMeta(2);
    }

    public IBlockState light() {
        switch (theme) {
            case VORANI: case MOON: return Registration.XENO_LAMP.getDefaultState();
            case ELYNDRA: return Blocks.GLOWSTONE.getDefaultState();
            default: return glow;
        }
    }

    /** Crystal lamp standing on a full block; full-block lamps are used on the Vorani worlds. */
    public void lamp(int x, int y, int z) {
        set(x, y - 1, z, primary);
        set(x, y, z, light());
    }

    public void foundation(int x, int z, IBlockState floor) {
        for (int d = 1; d <= 32; d++) {
            BlockPos p = at(x, -1 - d, z);
            if (p.getY() <= 1) break;
            IBlockState s = w.getBlockState(p);
            if (s.getMaterial().isSolid() && s.getMaterial().blocksMovement()
                    && s.getBlock() != Registration.NAQUADAH_CRYSTAL && !(s.getBlock() instanceof net.minecraft.block.BlockLeaves)
                    && !(s.getBlock() instanceof net.minecraft.block.BlockLog)) break;
            set(x, -1 - d, z, d < 3 ? secondary : theme == P3X ? Registration.NAQUADRIC_STONE.getDefaultState() : secondary);
        }
        set(x, -1, z, floor);
    }

    /** Prepare a rectangular or clipped-corner platform and clear the space above it. */
    public void platform(int rx, int rz, int height, boolean clipped) {
        for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
            for (int y = 0; y <= height; y++) if (!empty(x, y, z)) set(x, y, z, AIR);
            if (clipped && Math.abs(x) == rx && Math.abs(z) == rz) {
                foundation(x, z, earth);
                continue;
            }
            boolean edge = Math.abs(x) == rx || Math.abs(z) == rz;
            IBlockState floor = edge ? mix() : (r.nextInt(5) == 0 ? mix() : secondary);
            if (x == 0 || z == 0) floor = r.nextInt(6) == 0 ? accent : primary;
            foundation(x, z, floor);
        }
    }

    public void pillar(int x, int z, int h, boolean crowned) {
        for (int y = 0; y < h; y++) set(x, y, z, y == 0 ? accent : mix());
        if (crowned) {
            if (theme == P3X || theme == ELYNDRA) {
                if (theme == ELYNDRA) set(x, h, z, light());
                else lamp(x, h, z);
            } else set(x, h, z, light());
        } else set(x, h, z, r.nextBoolean() ? slab : wall);
    }

    /** A three-wide arch spanning local x (alongX) or local z, with upside-down stair corners. */
    public void archX(int cx, int z, int h) {
        pillar(cx - 2, z, h, false);
        pillar(cx + 2, z, h, false);
        for (int y = 0; y < h; y++) for (int x = -1; x <= 1; x++) set(cx + x, y, z, AIR);
        set(cx - 2, h, z, accent);
        set(cx + 2, h, z, accent);
        set(cx - 1, h - 1, z, archStair(EnumFacing.WEST));
        set(cx + 1, h - 1, z, archStair(EnumFacing.EAST));
        for (int x = -1; x <= 1; x++) set(cx + x, h, z, x == 0 ? accent : mix());
        set(cx, h + 1, z, slab);
    }

    public void archZ(int x, int cz, int h) {
        pillar(x, cz - 2, h, false);
        pillar(x, cz + 2, h, false);
        for (int y = 0; y < h; y++) for (int z = -1; z <= 1; z++) set(x, y, cz + z, AIR);
        for (int z = -2; z <= 2; z++) set(x, h, cz + z, z == 0 ? accent : mix());
        set(x, h - 1, cz - 1, archStair(EnumFacing.NORTH));
        set(x, h - 1, cz + 1, archStair(EnumFacing.SOUTH));
        set(x, h + 1, cz, slab);
    }

    /** Weathered enclosure with broken sections, window slits and an arched entrance to the north. */
    public void walls(int rx, int rz, int h, int ruin) {
        int collapsed = r.nextInt(4);
        for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
            if (Math.abs(x) != rx && Math.abs(z) != rz) continue;
            boolean corner = Math.abs(x) == rx && Math.abs(z) == rz;
            int side = z == -rz ? 0 : x == rx ? 1 : z == rz ? 2 : 3;
            int height = h;
            if (!corner && ruin > 0) {
                if (side == collapsed) height = Math.max(1, h - 1 - r.nextInt(Math.max(1, h - 1)));
                else if (r.nextInt(100) < ruin) height = Math.max(1, h - 1 - r.nextInt(2));
            }
            for (int y = 0; y < height; y++) {
                boolean window = !corner && y == 2 && h >= 4 && ((Math.abs(x) + Math.abs(z)) % 3 == 0);
                if (window && theme == ELYNDRA) continue;
                if (window && ruin > 0 && r.nextInt(3) != 0) {
                    set(x, y, z, Blocks.IRON_BARS.getDefaultState());
                    continue;
                }
                set(x, y, z, y == h - 1 ? accent : mix());
            }
            if (height > 0 && !corner && r.nextInt(3) == 0) set(x, height, z, slab);
            if (z == -rz && Math.abs(x) <= (rx >= 5 ? 1 : 0)) {
                for (int y = 0; y < (rx >= 5 ? 4 : 3); y++) set(x, y, z, AIR);
            }
        }
    }

    /** Rubble and drifted earth on empty floor cells, leaving the central approach clear. */
    public void rubble(int rx, int rz, int count) {
        for (int i = 0; i < count; i++) {
            int x = r.nextInt(rx * 2 + 1) - rx, z = r.nextInt(rz * 2 + 1) - rz;
            if (x == 0 || !empty(x, 0, z)) continue;
            IBlockState below = get(x, -1, z);
            if (!below.getMaterial().isSolid() || !w.isBlockLoaded(at(x, 0, z))) continue;
            int n = r.nextInt(5);
            if (n == 0) set(x, 0, z, stair(EnumFacing.HORIZONTALS[r.nextInt(4)]));
            else if (n <= 2) set(x, 0, z, slab);
            else if (Math.abs(x) >= rx - 1 || Math.abs(z) >= rz - 1) {
                // Avoid gravity blocks: use packed earth where the local regolith falls.
                set(x, 0, z, theme == VORANI ? Blocks.HARDENED_CLAY.getDefaultState() : earth);
            } else set(x, 0, z, slab);
        }
    }

    public void console(int x, int z, EnumFacing facing) {
        set(x, 0, z, primary);
        set(x, 1, z, theme == MOON || theme == VORANI ? Registration.XENO_LAMP.getDefaultState()
                : theme == ELYNDRA ? Blocks.SEA_LANTERN.getDefaultState() : Blocks.STONEBRICK.getStateFromMeta(3));
        if (empty(x + facing.getFrontOffsetX(), 0, z + facing.getFrontOffsetZ())) {
            // Seats face their console.
        }
    }

    public void bench(int x1, int x2, int z, EnumFacing facing) {
        for (int x = x1; x <= x2; x++) airIf(x, 0, z, stair(facing));
    }
}
