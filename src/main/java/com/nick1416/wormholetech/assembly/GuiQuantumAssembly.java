package com.nick1416.wormholetech.assembly;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.util.TextArgs;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;

import java.util.Collections;

/** Procedural vanilla-style GUI for the 3x3x3 Quantum Assembly Chamber. */
public class GuiQuantumAssembly extends GuiContainer {
    private static final String[] STATUS_KEYS = { "idle", "running", "need_rf", "output_full", "incomplete" };
    private static final int PROG_X = 72, PROG_Y = 46, PROG_W = 52, PROG_H = 10;
    private static final int RF_X = 8, RF_Y = 78, RF_W = 160, RF_H = 8;

    private final ContainerQuantumAssembly c;

    public GuiQuantumAssembly(InventoryPlayer inv, QuantumAssemblyTileEntity te) {
        super(new ContainerQuantumAssembly(inv, te));
        this.c = (ContainerQuantumAssembly) inventorySlots;
        this.xSize = ContainerQuantumAssembly.GUI_W;
        this.ySize = ContainerQuantumAssembly.GUI_H;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        int x = guiLeft, y = guiTop;
        // Panel border + body
        drawRect(x, y, x + xSize, y + ySize, 0xFF373737);
        drawRect(x + 1, y + 1, x + xSize - 1, y + ySize - 1, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + xSize - 2, y + 2, 0xFFFFFFFF);
        drawRect(x + 1, y + 1, x + 2, y + ySize - 2, 0xFFFFFFFF);

        // Slot wells
        for (Slot s : inventorySlots.inventorySlots) {
            drawRect(x + s.xPos - 1, y + s.yPos - 1, x + s.xPos + 17, y + s.yPos + 17, 0xFF555555);
            drawRect(x + s.xPos, y + s.yPos, x + s.xPos + 17, y + s.yPos + 17, 0xFFFFFFFF);
            drawRect(x + s.xPos, y + s.yPos, x + s.xPos + 16, y + s.yPos + 16, 0xFF8B8B8B);
        }

        // Progress bar
        drawRect(x + PROG_X, y + PROG_Y, x + PROG_X + PROG_W, y + PROG_Y + PROG_H, 0xFF373737);
        drawRect(x + PROG_X + 1, y + PROG_Y + 1, x + PROG_X + PROG_W - 1, y + PROG_Y + PROG_H - 1, 0xFF1E262A);
        int fill = (int) ((PROG_W - 2) * c.getProgressFraction());
        if (fill > 0) {
            drawRect(x + PROG_X + 1, y + PROG_Y + 1, x + PROG_X + 1 + fill, y + PROG_Y + PROG_H - 1, 0xFF35D2C5);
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
        fontRenderer.drawString(I18n.format("container.wormholetech.quantum_assembly"), 8, 6, 0x404040);

        int st = Math.max(0, Math.min(STATUS_KEYS.length - 1, c.getStatus()));
        String statusText = I18n.format("gui.wormholetech.quantum_assembly." + STATUS_KEYS[st]);
        int col = st == QuantumAssemblyTileEntity.RUNNING ? 0x206020
                : (st == QuantumAssemblyTileEntity.IDLE ? 0x505050 : 0x902020);
        if (st == QuantumAssemblyTileEntity.INCOMPLETE) {
            int problem = c.getStructureProblem();
            if (problem >= 1 && problem <= 4) {
                String[] problems = {"", "frame", "face", "center", "glass"};
                statusText = I18n.format("gui.wormholetech.quantum_assembly.incomplete." + problems[problem]);
            }
        }
        int statusWidth = fontRenderer.getStringWidth(statusText);
        if (statusWidth > xSize - 16) {
            float scale = (xSize - 16) / (float) statusWidth;
            net.minecraft.client.renderer.GlStateManager.pushMatrix();
            net.minecraft.client.renderer.GlStateManager.translate(8, 18 + (1 - scale) * 4, 0);
            net.minecraft.client.renderer.GlStateManager.scale(scale, scale, 1);
            fontRenderer.drawString(statusText, 0, 0, col);
            net.minecraft.client.renderer.GlStateManager.popMatrix();
        } else {
            fontRenderer.drawString(statusText, 8, 18, col);
        }

        String rate = TextArgs.rf(ModConfig.quantumAssemblyRfPerTick) + " RF/t";
        fontRenderer.drawString(I18n.format("container.inventory"), 8, ySize - 94, 0x404040);
        fontRenderer.drawString(rate, xSize - 8 - fontRenderer.getStringWidth(rate), ySize - 94, 0x505050);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        super.drawScreen(mx, my, pt);
        renderHoveredToolTip(mx, my);
        int rx = mx - guiLeft, ry = my - guiTop;
        if (rx >= RF_X && rx <= RF_X + RF_W && ry >= RF_Y && ry <= RF_Y + RF_H) {
            drawHoveringText(Collections.singletonList(
                    I18n.format("gui.wormholetech.rf_stored",
                            String.format("%,d / %,d", c.getEnergy(), c.getMaxEnergy()))), mx, my);
        } else if (c.getStatus() == QuantumAssemblyTileEntity.INCOMPLETE
                && rx >= 8 && rx < xSize - 8 && ry >= 16 && ry < 29) {
            java.util.List<String> tip = new java.util.ArrayList<>();
            tip.add(I18n.format("tooltip.wormholetech.quantum_assembly_controller.summary"));
            for (int i = 1; i <= 2; i++)
                tip.add(I18n.format("tooltip.wormholetech.quantum_assembly_controller.detail." + i));
            drawHoveringText(tip, mx, my);
        }
    }
}
