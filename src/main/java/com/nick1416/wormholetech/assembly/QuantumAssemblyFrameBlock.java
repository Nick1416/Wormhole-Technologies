package com.nick1416.wormholetech.assembly;

import com.nick1416.wormholetech.WormholeTech;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

/** Structural frame for the 3x3x3 Quantum Assembly Chamber multiblock. */
public class QuantumAssemblyFrameBlock extends Block {
    public QuantumAssemblyFrameBlock() {
        super(Material.IRON);
        setRegistryName(WormholeTech.MODID, "quantum_assembly_frame");
        setUnlocalizedName(WormholeTech.MODID + ".quantum_assembly_frame");
        setHardness(5.0F);
        setResistance(20.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    public boolean hasTileEntity(net.minecraft.block.state.IBlockState state) {
        return true;
    }

    @Override
    public net.minecraft.tileentity.TileEntity createTileEntity(net.minecraft.world.World world,
            net.minecraft.block.state.IBlockState state) {
        return new QuantumAssemblyFrameTileEntity();
    }
}
