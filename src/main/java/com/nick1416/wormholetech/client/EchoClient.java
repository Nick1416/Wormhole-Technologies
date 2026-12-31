package com.nick1416.wormholetech.client;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.knowledge.TabletEchoes;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/** Per-player particles, faint humming and the scanning progress bar. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = WormholeTech.MODID, value = Side.CLIENT)
public final class EchoClient {
    private EchoClient() {}
    private static List<TabletEchoes.Target> nearby = new ArrayList<TabletEchoes.Target>();
    private static int ticks;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (p == null || mc.world == null) {
            nearby.clear();
            TabletEchoes.clientScan = null;
            return;
        }
        if (mc.isGamePaused()) return;
        ticks++;
        if (TabletEchoes.clientScan != null) TabletEchoes.tickClient(p);
        if (ticks % 20 == 0 || ticks % 20 == 10 && TabletEchoes.clientScan != null) {
            nearby = TabletEchoes.nearby(p, TabletEchoes.clientData, 12);
        }
        for (TabletEchoes.Target t : nearby) {
            if (t.dim != p.world.provider.getDimension() || !TabletEchoes.audible(TabletEchoes.clientData, t.fragment)) continue;
            BlockPos b = t.pos;
            if (!t.fragment.equals(TabletEchoes.fragmentAt(p.world, b, TabletEchoes.clientData))) continue;
            if (ticks % 12 == 0) {
                mc.world.spawnParticle(EnumParticleTypes.END_ROD,
                        b.getX() + 0.2 + p.world.rand.nextDouble() * 0.6,
                        b.getY() + 1.05,
                        b.getZ() + 0.2 + p.world.rand.nextDouble() * 0.6,
                        0, 0.012, 0);
            }
        }
        if (ticks % 100 == 0) {
            TabletEchoes.Target nearest = null;
            double best = Double.MAX_VALUE;
            for (TabletEchoes.Target t : nearby) {
                if (t.dim != p.world.provider.getDimension() || !TabletEchoes.audible(TabletEchoes.clientData, t.fragment)) continue;
                double d = TabletEchoes.distanceSq(p, t.pos);
                if (d < best) { best = d; nearest = t; }
            }
            if (nearest != null) {
                mc.getSoundHandler().playSound(new PositionedSoundRecord(SoundEvents.BLOCK_NOTE_BASS,
                        SoundCategory.AMBIENT, 0.18F, 0.5F, nearest.pos));
            }
        }
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        TabletEchoes.Scan scan = TabletEchoes.clientScan;
        if (mc.player == null || scan == null || scan.done || mc.gameSettings.hideGUI) return;
        if (!mc.player.isHandActive() || mc.player.getActiveItemStack().getItem() != Registration.ANCIENT_TABLET) return;
        int w = 100, h = 5;
        int x = (e.getResolution().getScaledWidth() - w) / 2;
        int y = e.getResolution().getScaledHeight() / 2 + 18;
        float progress = Math.min(1F, (scan.ticks + e.getPartialTicks()) / (float) scan.duration);
        Gui.drawRect(x - 4, y - 13, x + w + 4, y + h + 4, 0xC00D141C);
        String label = I18n.format("gui.wormholetech.tablet.echo.scanning");
        mc.fontRenderer.drawStringWithShadow(label, x + (w - mc.fontRenderer.getStringWidth(label)) / 2, y - 10, 0x7FF0E6);
        Gui.drawRect(x, y, x + w, y + h, 0xFF283440);
        Gui.drawRect(x, y, x + (int) (w * progress), y + h, 0xFF46C8BE);
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        TabletEchoes.clientData = new NBTTagCompound();
        TabletEchoes.clientScan = null;
    }
}
