package com.nick1416.wormholetech.gui;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.tile.NaquadahReactorTileEntity;
import com.nick1416.wormholetech.util.TextArgs;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import java.util.Collections;

/** Procedural vanilla-style GUI for the fuelable Naquadah Reactor. */
public class GuiNaquadahReactor extends GuiContainer {
    private static final ItemStack GHOST_FUEL = new ItemStack(Registration.REFINED_NAQUADAH);
    private static final int BURN_X = 56, BURN_Y = 55, BURN_W = 64, BURN_H = 5;
    private static final int RF_X = 8, RF_Y = 66, RF_W = 160, RF_H = 8;

    private final ContainerNaquadahReactor c;

    public GuiNaquadahReactor(InventoryPlayer inv, NaquadahReactorTileEntity te) {
        super(new ContainerNaquadahReactor(inv, te));
        this.c = (ContainerNaquadahReactor) inventorySlots;
        this.xSize = ContainerNaquadahReactor.GUI_W;
        this.ySize = ContainerNaquadahReactor.GUI_H;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        int x = guiLeft, y = guiTop;
        drawRect(x, y, x + xSize, y + ySize, 0xFF373737);
        drawRect(x + 1, y + 1, x + xSize - 1, y + ySize - 1, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + xSize - 2, y + 2, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 2, y + ySize - 2, 0xFFFFFFFF);

        for (Slot s : inventorySlots.inventorySlots) {
            drawRect(x + s.xPos - 1, y + s.yPos - 1, x + s.xPos + 17, y + s.yPos + 17, 0xFF555555);
            drawRect(x + s.xPos, y + s.yPos, x + s.xPos + 17, y + s.yPos + 17, 0xFFFFFFFF);
            drawRect(x + s.xPos, y + s.yPos, x + s.xPos + 16, y + s.yPos + 16, 0xFF8B8B8B);
        }

        // Fuel burn bar
        drawRect(x + BURN_X, y + BURN_Y, x + BURN_X + BURN_W, y + BURN_Y + BURN_H, 0xFF373737);
        drawRect(x + BURN_X + 1, y + BURN_Y + 1, x + BURN_X + BURN_W - 1, y + BURN_Y + BURN_H - 1, 0xFF1A221A);
        int bFill = (int) ((BURN_W - 2) * c.getBurnFraction());
        if (bFill > 0) {
            drawRect(x + BURN_X + 1, y + BURN_Y + 1, x + BURN_X + 1 + bFill, y + BURN_Y + BURN_H - 1, 0xFF42E07A);
        }

        // RF bar
        drawRect(x + RF_X, y + RF_Y, x + RF_X + RF_W, y + RF_Y + RF_H, 0xFF373737);
        drawRect(x + RF_X + 1, y + RF_Y + 1, x + RF_X + RF_W - 1, y + RF_Y + RF_H - 1, 0xFF221414);
        int maxE = Math.max(1, c.getMaxEnergy());
        int eFill = (int) ((RF_W - 2) * Math.min(1.0, c.getEnergy() / (double) maxE));
        if (eFill > 0) {
            drawRect(x + RF_X + 1, y + RF_Y + 1, x + RF_X + 1 + eFill, y + RF_Y + RF_H - 1, 0xFFD03030);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRenderer.drawString(I18n.format("container.wormholetech.naquadah_reactor"), 8, 6, 0x404040);

        boolean burning = c.getBurnLeft() > 0;
        String status = burning
                ? I18n.format("gui.wormholetech.naquadah_reactor.active", TextArgs.rf(ModConfig.naquadahReactorRfPerTick))
                : I18n.format("gui.wormholetech.status.idle");
        fontRenderer.drawString(status, 8, 18, burning ? 0x206020 : 0x505050);

        if (burning) {
            String left = TextArgs.duration(c.getBurnLeft());
            fontRenderer.drawString(left, xSize - 8 - fontRenderer.getStringWidth(left), 18, 0x206020);
        }

        // Ghost fuel icon when slot is empty
        if (!inventorySlots.getSlot(0).getHasStack()) {
            int sx = ContainerNaquadahReactor.FUEL_X, sy = ContainerNaquadahReactor.FUEL_Y;
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(GHOST_FUEL, sx, sy);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableDepth();
            drawRect(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
            GlStateManager.enableDepth();
        }

        String rf = I18n.format("gui.wormholetech.rf_stored",
                String.format("%,d / %,d", c.getEnergy(), c.getMaxEnergy()));
        fontRenderer.drawString(rf, 8, 78, 0x404040);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, ySize - 94, 0x404040);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        super.drawScreen(mx, my, pt);
        renderHoveredToolTip(mx, my);
        int rx = mx - guiLeft, ry = my - guiTop;
        boolean overFuel = rx >= ContainerNaquadahReactor.FUEL_X && rx < ContainerNaquadahReactor.FUEL_X + 16
                && ry >= ContainerNaquadahReactor.FUEL_Y && ry < ContainerNaquadahReactor.FUEL_Y + 16
                && !inventorySlots.getSlot(0).getHasStack();
        boolean overBurn = rx >= BURN_X && rx <= BURN_X + BURN_W && ry >= BURN_Y && ry <= BURN_Y + BURN_H;
        if (overFuel) {
            drawHoveringText(Collections.singletonList(
                    I18n.format("gui.wormholetech.naquadah_reactor.slot.fuel",
                            TextArgs.duration(ModConfig.naquadahReactorBurnTicks))), mx, my);
        } else if (overBurn && c.getBurnLeft() > 0) {
            drawHoveringText(Collections.singletonList(
                    I18n.format("gui.wormholetech.naquadah_reactor.burn_left",
                            TextArgs.duration(c.getBurnLeft()))), mx, my);
        }
    }
}
