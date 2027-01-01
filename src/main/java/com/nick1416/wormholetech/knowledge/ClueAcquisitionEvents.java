package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.assembly.QuantumAssemblyTileEntity;
import com.nick1416.wormholetech.fluid.HydrothermalFluid;
import com.nick1416.wormholetech.stargate.GateShape;
import com.nick1416.wormholetech.stargate.TitaniumFrame;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import static com.nick1416.wormholetech.registry.Registration.*;

/** Records each player's first acquisition or discovery for the clue web. */
@Mod.EventBusSubscriber(modid=WormholeTech.MODID)
public final class ClueAcquisitionEvents {
    private ClueAcquisitionEvents() {}

    private static EntityPlayerMP player(Object o) {
        return o instanceof EntityPlayerMP && !(o instanceof FakePlayer)
            && !((EntityPlayerMP)o).world.isRemote ? (EntityPlayerMP)o : null;
    }
    private static void item(Object who,ItemStack stack,String how) {
        EntityPlayerMP p=player(who);
        if(p!=null && ClueWeb.acquireItem(p,stack,how))
            ClueWeb.syncAcquired(p,KnowledgeData.get(p.world));
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void crafted(PlayerEvent.ItemCraftedEvent e) {item(e.player,e.crafting,"crafted");}

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void smelted(PlayerEvent.ItemSmeltedEvent e) {item(e.player,e.smelting,"refined");}

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void pickedUp(PlayerEvent.ItemPickupEvent e) {
        item(e.player,e.pickedUp.getItem(),"found");
        EntityPlayerMP p=player(e.player);
        if(p!=null && e.pickedUp.getItem().getItem()==ITEM_QUANTUM_FIELD_MODULATOR) {
            KnowledgeData d=KnowledgeData.get(p.world);
            if(d.discover(p.getUniqueID(),"quantum_field_modulator")) d.unlockClue(p.getUniqueID(),"derelict_qfm");
            TabletTransmissions.checkNetwork(p,d,true);
        }
    }

    public static void machineOutput(net.minecraft.entity.player.EntityPlayer p,ItemStack stack,String how) {
        item(p,stack,how);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void mined(BlockEvent.BreakEvent e) {
        EntityPlayerMP p=player(e.getPlayer());
        if(p==null)return;
        Block b=e.getState().getBlock();
        if(b==NAQUADAH_ORE) {
            item(p,new ItemStack(REFINED_NAQUADAH),"found");
            return;
        }
        if(b==XENOLITH_ORE) {
            item(p,new ItemStack(RAW_XENOLITH),"found");
            return;
        }
        Item it=Item.getItemFromBlock(b);
        if(it==net.minecraft.init.Items.AIR)return;
        ItemStack broken=new ItemStack(it,1,b.getMetaFromState(e.getState()));
        if(b==net.minecraft.init.Blocks.EMERALD_ORE)item(p,new ItemStack(net.minecraft.init.Items.EMERALD),"mined");
        else if(b==CHROMIUM_ORE || ClueWeb.isAluminum(broken))item(p,broken,"mined");
        else item(p,new ItemStack(it),"unknown");
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        EntityPlayerMP p=player(e.player);
        if(p==null)return;
        KnowledgeData d=KnowledgeData.get(p.world);
        int here=Planets.indexOf(e.toDim);
        boolean changed=false;
        for(ClueWeb.Node n:ClueWeb.NODES) {
            if(n.planet>0 && !"hydro".equals(n.id) && n.planet==here)
                changed|=ClueWeb.acquire(d,p.getUniqueID(),n,"visited");
        }
        if(changed)ClueWeb.syncAcquired(p,d);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void placed(BlockEvent.PlaceEvent e) {
        EntityPlayerMP p=player(e.getPlayer());
        if(p==null)return;
        World w=e.getWorld();
        if(e.getPlacedBlock()==null)return;
        Block b=e.getPlacedBlock().getBlock();
        if(b==REPOSITORY) {
            KnowledgeData d=KnowledgeData.get(w);
            if(d.linkRepo(p.getUniqueID())) {
                p.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.wormholetech.tablet.repo_linked"),true);
                ClueWeb.syncAcquired(p,d);
            }
        }
        item(p,new ItemStack(Item.getItemFromBlock(b)),"built");
        if(TitaniumFrame.isTitanium(e.getPlacedBlock())
                && GateShape.findFromFrameBlock(w,e.getPos(),TitaniumFrame::isTitanium)!=null)
            ClueWeb.recordFlag(p,"built","gate");
        chamber(p,e.getPos());
    }

    private static void chamber(EntityPlayerMP p,BlockPos pos) {
        World w=p.world;
        Block placed=w.getBlockState(pos).getBlock();
        if(w.getTileEntity(pos) instanceof QuantumAssemblyTileEntity) {
            QuantumAssemblyTileEntity te=(QuantumAssemblyTileEntity)w.getTileEntity(pos);
            te.validateStructure();
            if(te.isFormed())ClueWeb.recordFlag(p,"built","assembly");
            return;
        }
        if(placed!=QUANTUM_ASSEMBLY_FRAME && placed!=net.minecraft.init.Blocks.GLASS
                && placed!=net.minecraft.init.Blocks.STAINED_GLASS)return;
        for(BlockPos at:BlockPos.getAllInBox(pos.add(-2,-2,-2),pos.add(2,2,2))) {
            if(!w.isBlockLoaded(at))continue;
            net.minecraft.tileentity.TileEntity te=w.getTileEntity(at);
            if(te instanceof QuantumAssemblyTileEntity) {
                QuantumAssemblyTileEntity a=(QuantumAssemblyTileEntity)te;
                a.validateStructure();
                if(a.isFormed()){ClueWeb.recordFlag(p,"built","assembly");return;}
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void interact(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayerMP p=player(e.getEntityPlayer());
        if(p==null)return;
        if(e.getUseBlock()==net.minecraftforge.fml.common.eventhandler.Event.Result.DENY)return;
        Block b=e.getWorld().getBlockState(e.getPos()).getBlock();
        if(b==HydrothermalFluid.block()){ClueWeb.recordFlag(p,"found","hydro");return;}
        if(b==ANCIENT_GATE_FRAME){ClueWeb.recordFlag(p,"found","gate");return;}
        if(b==UTOPIS_CONSOLE){ClueWeb.recordFlag(p,"found","utopis");return;}
        KnowledgeData knowledge=KnowledgeData.get(p.world);
        if(b==REPOSITORY)knowledge.linkRepo(p.getUniqueID());
        // Existing gates are recognised by the same frame detection when their builder touches them.
        if(!knowledge.clueWeb(p.getUniqueID()).getCompoundTag("AcquisitionFlags").getBoolean("built:gate")
                && TitaniumFrame.isTitanium(e.getWorld().getBlockState(e.getPos()))
                && GateShape.findFromFrameBlock(e.getWorld(),e.getPos(),TitaniumFrame::isTitanium)!=null)
            ClueWeb.recordFlag(p,"built","gate");
        if(b==DIALING_COMPUTER || b==GATE_NETWORK_COMPUTER || b==PRESSURIZER) {
            // Placed machines are recorded by the placement event; interaction also recognises older ones.
            item(p,new ItemStack(b),"built");
        }
        net.minecraft.tileentity.TileEntity te=e.getWorld().isBlockLoaded(e.getPos())
            ? e.getWorld().getTileEntity(e.getPos()) : null;
        if(te instanceof QuantumAssemblyTileEntity) {
            QuantumAssemblyTileEntity a=(QuantumAssemblyTileEntity)te;
            a.validateStructure();
            if(a.isFormed())ClueWeb.recordFlag(p,"built","assembly");
        }
        Item it=Item.getItemFromBlock(b);
        if(it!=net.minecraft.init.Items.AIR) {
            // Only machines count when interacted with; holding a structure block is handled separately.
            if(it==ITEM_NAQUADAH_GENERATOR || it==ITEM_NAQUADAH_REACTOR || it==ITEM_HIGH_ENERGY_REFINER
                    || it==ITEM_QUANTUM_ASSEMBLY_CONTROLLER || it==ITEM_DIALING_COMPUTER
                    || it==ITEM_GATE_NETWORK_COMPUTER || it==ITEM_RELATIVISTIC_COMPUTER
                    || it==ITEM_QUANTUM_FIELD_MODULATOR)
                item(p,new ItemStack(it),it==ITEM_QUANTUM_FIELD_MODULATOR?"found":"built");
        }
    }

    private static String planetPart(Entity target) {
        if(target instanceof com.nick1416.wormholetech.talvora.EntityAlienVillager
                || target instanceof com.nick1416.wormholetech.talvora.EntityXenolithDrone)return "vorani";
        if(target instanceof com.nick1416.wormholetech.moon.EntityVoraniMiningDrone)return "selvora";
        if(target instanceof com.nick1416.wormholetech.utopis.EntityEmeraldDroid)return "utopis";
        if(target instanceof com.nick1416.wormholetech.elyndra.EntityAncientSpirit)return "elyndra";
        return null;
    }
    private static void creature(Object who,Entity target) {
        EntityPlayerMP p=player(who);
        if(p==null || target==null)return;
        String n=planetPart(target);
        if(n==null)return;
        KnowledgeData d=KnowledgeData.get(p.world);
        if(target instanceof com.nick1416.wormholetech.talvora.EntityAlienVillager
                && !d.clueWeb(p.getUniqueID()).getCompoundTag("Nodes").getBoolean("vorani")) {
            ClueWeb.metVorani(p,d);
            return;
        }
        if(ClueWeb.acquire(d,p.getUniqueID(),ClueWeb.node(n),"encountered"))ClueWeb.syncAcquired(p,d);
    }
    static String nearbyEncounter(EntityPlayerMP p,ClueWeb.Node n) {
        if(!"vorani".equals(n.id) && !"selvora".equals(n.id) && !"utopis".equals(n.id) && !"elyndra".equals(n.id))return null;
        for(net.minecraft.entity.EntityLivingBase e:p.world.getEntitiesWithinAABB(net.minecraft.entity.EntityLivingBase.class,
                p.getEntityBoundingBox().grow(6.0D))) {
            if(n.id.equals(planetPart(e)) && e.isEntityAlive() && p.canEntityBeSeen(e))return "encountered";
        }
        return null;
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void interactEntity(PlayerInteractEvent.EntityInteract e) {creature(e.getEntityPlayer(),e.getTarget());}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void attack(LivingAttackEvent e) {creature(e.getSource().getTrueSource(),e.getEntityLiving());}
}
