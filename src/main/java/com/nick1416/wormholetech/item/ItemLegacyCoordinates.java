package com.nick1416.wormholetech.item;

import com.nick1416.wormholetech.knowledge.ClueWeb;
import com.nick1416.wormholetech.knowledge.KnowledgeData;
import com.nick1416.wormholetech.knowledge.KnownAddresses;
import com.nick1416.wormholetech.knowledge.TabletTransmissions;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Saved coordinate items from older versions. Using one records its address for the player. */
public class ItemLegacyCoordinates extends Item {
    private final int destination;

    public ItemLegacyCoordinates(int destination) {
        this.destination = destination;
        setMaxStackSize(1);
    }

    private void learn(World world, EntityPlayer player, EnumHand hand) {
        if (world.isRemote || !(player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) player;
        KnowledgeData d = KnowledgeData.get(world);
        boolean added = KnownAddresses.unlock(d, p.getUniqueID(), destination);
        if (added || d.addresses(p.getUniqueID()).getBoolean(
                com.nick1416.wormholetech.stargate.GateNetwork.KEYS[destination])) {
            KnownAddresses.announce(p, destination);
            p.getHeldItem(hand).shrink(1);
            ClueWeb.update(p, d);
            TabletTransmissions.sync(p, d);
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        learn(world, player, hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side,
                                           float hitX, float hitY, float hitZ, EnumHand hand) {
        learn(world, player, hand);
        return EnumActionResult.SUCCESS;
    }
}
