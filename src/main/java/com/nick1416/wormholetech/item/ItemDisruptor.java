package com.nick1416.wormholetech.item;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.entity.EntityEmeraldDrone;
import com.nick1416.wormholetech.entity.EntityEmeraldSentinel;
import com.nick1416.wormholetech.entity.EntityEmeraldWisp;
import com.nick1416.wormholetech.utopis.EntityEmeraldDroid;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;

/** Handheld emerald-focused pulse that unravels the smaller emerald machines. */
public class ItemDisruptor extends Item {
    public ItemDisruptor() {
        setRegistryName(WormholeTech.MODID, "disruptor");
        setUnlocalizedName(WormholeTech.MODID + ".disruptor");
        setCreativeTab(CreativeTabs.COMBAT);
        setMaxStackSize(1);
        setMaxDamage(ModConfig.disruptorDurability);
    }

    @Override public int getMaxDamage() { return Math.max(1, ModConfig.disruptorDurability); }
    @Override public boolean isDamageable() { return true; }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.getCooldownTracker().hasCooldown(this))
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        if (!world.isRemote && world instanceof WorldServer)
            pulse((WorldServer) world, player, stack, hand);
        player.swingArm(hand);
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }

    public static void pulse(WorldServer w, EntityPlayer player, ItemStack stack, EnumHand hand) {
        int range = ModConfig.disruptorRange;
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec().normalize();
        Item item = stack.getItem();

        w.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED,
                SoundCategory.PLAYERS, 0.8F, 1.7F);
        w.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_BLAZE_SHOOT,
                SoundCategory.PLAYERS, 0.6F, 1.4F);

        Vec3d base = Math.abs(look.y) < 0.95D ? new Vec3d(0, 1, 0) : new Vec3d(1, 0, 0);
        Vec3d side = look.crossProduct(base).normalize();
        Vec3d up = side.crossProduct(look).normalize();
        for (int step = 1; step <= range; step++) {
            Vec3d center = eye.add(look.scale(step));
            RayTraceResult hit = w.rayTraceBlocks(eye, center, false, true, false);
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) break;
            double radius = 0.18D + step * 0.23D;
            int count = 8 + step * 2;
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2.0D * i / count;
                Vec3d p = center.add(side.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
                w.spawnParticle(EnumParticleTypes.REDSTONE, p.x, p.y, p.z, 0, 0.1D, 1.0D, 0.55D, 1.0D);
            }
            if (step % 2 == 0)
                w.spawnParticle(EnumParticleTypes.END_ROD, center.x, center.y, center.z, 1, 0.05, 0.05, 0.05, 0.01);
        }

        AxisAlignedBB box = player.getEntityBoundingBox().grow(range + 2.0D);
        for (EntityLivingBase e : new ArrayList<EntityLivingBase>(w.getEntitiesWithinAABB(EntityLivingBase.class, box))) {
            boolean sentinel = e instanceof EntityEmeraldSentinel;
            boolean target = !sentinel && (e instanceof EntityEmeraldDrone || e instanceof EntityEmeraldWisp
                    || e instanceof EntityEmeraldDroid);
            if ((!sentinel && !target) || !e.isEntityAlive()) continue;
            Vec3d center = new Vec3d(e.posX, e.posY + e.height * 0.5D, e.posZ);
            Vec3d delta = center.subtract(eye);
            double distance = delta.lengthVector();
            AxisAlignedBB bb = e.getEntityBoundingBox();
            double nx = Math.max(bb.minX, Math.min(eye.x, bb.maxX));
            double ny = Math.max(bb.minY, Math.min(eye.y, bb.maxY));
            double nz = Math.max(bb.minZ, Math.min(eye.z, bb.maxZ));
            if (eye.squareDistanceTo(new Vec3d(nx, ny, nz)) > (double) range * range) continue;
            double facing = distance < 0.001D ? 1.0D : delta.scale(1.0D / distance).dotProduct(look);
            if (facing < 0.75D && distance > 1.5D) continue;
            if (distance <= 1.5D && facing < 0.0D) continue;
            RayTraceResult hit = w.rayTraceBlocks(eye, center, false, true, false);
            if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) continue;

            if (sentinel) {
                w.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, center.x, center.y, center.z, 5, 0.2, 0.2, 0.2, 0.01);
                continue;
            }
            w.spawnParticle(EnumParticleTypes.SPELL_INSTANT, center.x, center.y, center.z, 16, 0.3, 0.3, 0.3, 0.1);
            w.spawnParticle(EnumParticleTypes.END_ROD, center.x, center.y, center.z, 8, 0.25, 0.25, 0.25, 0.04);
            DamageSource source = DamageSource.causePlayerDamage(player).setDamageBypassesArmor();
            e.hurtResistantTime = 0;
            e.attackEntityFrom(source, Float.MAX_VALUE);
            if (e.isEntityAlive() && !e.getIsInvulnerable()) {
                // A previous hit must not let a machine survive the pulse.
                e.hurtResistantTime = 0;
                e.setRevengeTarget(player);
                e.setLastAttackedEntity(player);
                e.onDeath(source);
            }
        }

        if (ModConfig.disruptorCooldownTicks > 0)
            player.getCooldownTracker().setCooldown(item, ModConfig.disruptorCooldownTicks);
        if (!player.capabilities.isCreativeMode && ModConfig.disruptorWear > 0 && !stack.isEmpty()) {
            int wear = stack.getItemDamage() + ModConfig.disruptorWear;
            if (wear >= stack.getMaxDamage()) {
                stack.shrink(1);
                player.renderBrokenItemStack(new ItemStack(item));
            } else stack.setItemDamage(wear);
        }
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.getItem() == com.nick1416.wormholetech.registry.Registration.TITANIUM_INGOT;
    }
}
