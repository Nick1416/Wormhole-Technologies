package com.nick1416.wormholetech.client.gui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

/**
 * Repository of Knowledge block GUI: wraps the shared {@link RepositoryPanel}.
 */
@SideOnly(Side.CLIENT)
public class GuiRepository extends GuiScreen {
    private static final int W = 248, H = 180, PAD = 8, CONTENT_Y = 18;
    private final RepositoryPanel panel;

    public GuiRepository(NBTTagCompound d) {
        this.panel = new RepositoryPanel(d);
    }

    public void setData(NBTTagCompound d) {
        this.panel.setData(d);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws java.io.IOException {
        super.mouseClicked(mx, my, button);
        panel.mouseClicked(mc, fontRenderer, left() + PAD, top() + CONTENT_Y, W - 2 * PAD, H - CONTENT_Y - PAD, mx, my, button);
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) panel.handleWheel(d);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        int x = left(), y = top(), inner = W - 2 * PAD;
        drawRect(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF46C8BE);
        drawRect(x, y, x + W, y + H, 0xF0101820);
        RepositoryPanel.fitCentered(fontRenderer, I18n.format("tile.wormholetech.repository_of_knowledge.name"), x + W / 2, y + 6, inner, 0x7FF0E6);
        panel.draw(mc, fontRenderer, x + PAD, y + CONTENT_Y, inner, H - CONTENT_Y - PAD, mx, my);
        super.drawScreen(mx, my, pt);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
