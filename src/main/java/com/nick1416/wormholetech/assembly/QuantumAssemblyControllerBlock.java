package com.nick1416.wormholetech.assembly;

import com.nick1416.wormholetech.WormholeTech;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;

/** Controller block for the 3x3x3 Quantum Assembly Chamber multiblock. */
public class QuantumAssemblyControllerBlock extends BlockHorizontal {
    public static final PropertyBool ACTIVE = PropertyBool.create("active");

    public QuantumAssemblyControllerBlock() {
        super(Material.IRON);
        setRegistryName(WormholeTech.MODID, "quantum_assembly_controller");
        setUnlocalizedName(WormholeTech.MODID + ".quantum_assembly_controller");
        setHardness(5.0F);
        setResistance(20.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 2);
        setDefaultState(blockState.getBaseState()
                .withProperty(FACING, EnumFacing.NORTH)
                .withProperty(ACTIVE, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, ACTIVE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState()
                .withProperty(FACING, EnumFacing.getHorizontal(meta & 3))
                .withProperty(ACTIVE, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(ACTIVE) ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return getDefaultState()
                .withProperty(FACING, placer.getHorizontalFacing().getOpposite())
                .withProperty(ACTIVE, false);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(ACTIVE) ? 10 : 0;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new QuantumAssemblyTileEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof QuantumAssemblyTileEntity)) return true;
        QuantumAssemblyTileEntity asm = (QuantumAssemblyTileEntity) te;
        asm.validateStructure();
        if (asm.isFormed()) {
            com.nick1416.wormholetech.knowledge.KnowledgeEvents.unlockClue(player, "ow_chamber");
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP && !(player instanceof net.minecraftforge.common.util.FakePlayer))
                com.nick1416.wormholetech.knowledge.ClueWeb.recordFlag((net.minecraft.entity.player.EntityPlayerMP) player, "built", "assembly");
            player.openGui(WormholeTech.INSTANCE, WormholeTech.GUI_QUANTUM_ASSEMBLY,
                    world, pos.getX(), pos.getY(), pos.getZ());
        } else {
            asm.sendStructureHint(player);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof QuantumAssemblyTileEntity) {
            ItemStackHandler inv = ((QuantumAssemblyTileEntity) te).getInventory();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (!s.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), s);
            }
        }
        super.breakBlock(world, pos, state);
    }
}
