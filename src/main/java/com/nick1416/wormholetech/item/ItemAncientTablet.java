package com.nick1416.wormholetech.item;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.knowledge.KnowledgeData;
import com.nick1416.wormholetech.knowledge.TabletEchoes;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.EnumAction;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import com.nick1416.wormholetech.knowledge.KnowledgeEvents;
import com.nick1416.wormholetech.knowledge.KnowledgeMessage;
import com.nick1416.wormholetech.mode.ModeNetwork;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class ItemAncientTablet extends Item {

    public ItemAncientTablet() {
        setRegistryName(WormholeTech.MODID, "ancient_tablet");
        setUnlocalizedName(WormholeTech.MODID + ".ancient_tablet");
        setCreativeTab(CreativeTabs.MISC);
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!player.isSneaking() && TabletEchoes.start(player, hand)) {
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
        }
        if (!player.isSneaking() && !player.isSpectator()) nothingToScan(world, player);
        return open(world, player, hand);
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side,
                                           float hitX, float hitY, float hitZ, EnumHand hand) {
        // Preserve linking the Digital Tablet to an existing Repository of Knowledge.
        if (world.getBlockState(pos).getBlock() == com.nick1416.wormholetech.registry.Registration.REPOSITORY && !player.isSneaking())
            return EnumActionResult.PASS;
        if (player.isSneaking()) {
            open(world, player, hand);
            return EnumActionResult.SUCCESS;
        }
        if (TabletEchoes.start(player, hand)) return EnumActionResult.SUCCESS;
        if (!TabletEchoes.faintMessage(player, pos) && !player.isSpectator()) nothingToScan(world, player);
        return EnumActionResult.PASS;
    }

    private void nothingToScan(World world, EntityPlayer player) {
        if (!world.isRemote)
            player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.wormholetech.echo.none"), true);
    }

    @Override public int getMaxItemUseDuration(ItemStack stack) { return 72000; }
    @Override public EnumAction getItemUseAction(ItemStack stack) { return EnumAction.NONE; }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) {
        if (entity instanceof EntityPlayer) TabletEchoes.stop((EntityPlayer) entity);
    }

    private ActionResult<ItemStack> open(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            KnowledgeData data = KnowledgeData.get(world);
            KnowledgeEvents.scanPlayer(mp, data);
            KnowledgeEvents.checkUnlocks(mp, data);
            ModeNetwork.CHANNEL.sendTo(
                    new KnowledgeMessage(data.clientView(mp.getUniqueID()), KnowledgeMessage.MODE_OPEN_TABLET),
                    mp);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
