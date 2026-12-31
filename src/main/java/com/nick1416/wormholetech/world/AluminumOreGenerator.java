package com.nick1416.wormholetech.world;

import com.nick1416.wormholetech.ModConfig;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockMatcher;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Random;

/** Optional Thermal Foundation Aluminum Ore; no hard dependency on Thermal Foundation. */
public class AluminumOreGenerator implements IWorldGenerator {
    private static final ResourceLocation TF_ORE = new ResourceLocation("thermalfoundation", "ore");

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static IBlockState aluminumState() {
        if (!ForgeRegistries.BLOCKS.containsKey(TF_ORE)) return null;
        Block block = ForgeRegistries.BLOCKS.getValue(TF_ORE);
        if (block == null || block == Blocks.AIR) return null;
        IBlockState state = block.getDefaultState();
        for (IProperty property : state.getPropertyKeys()) {
            if ("type".equals(property.getName())) {
                for (Object value : property.getAllowedValues()) {
                    if ("aluminum".equals(property.getName((Comparable) value)))
                        return state.withProperty(property, (Comparable) value);
                }
            }
        }
        return null;
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator gen, IChunkProvider prov) {
        if (world.provider.getDimension() != 0 || !ModConfig.aluminumOreGenerationEnabled
                || ModConfig.aluminumOreVeinsPerChunk <= 0) return;
        IBlockState ore = aluminumState();
        if (ore == null) return;
        WorldGenMinable vein = new WorldGenMinable(ore, ModConfig.aluminumOreVeinSize, BlockMatcher.forBlock(Blocks.STONE));
        int min = ModConfig.aluminumOreMinY;
        int max = Math.max(min, ModConfig.aluminumOreMaxY);
        for (int i = 0; i < ModConfig.aluminumOreVeinsPerChunk; i++)
            vein.generate(world, random, new BlockPos(chunkX * 16 + random.nextInt(16),
                    min + random.nextInt(max - min + 1), chunkZ * 16 + random.nextInt(16)));
    }
}
