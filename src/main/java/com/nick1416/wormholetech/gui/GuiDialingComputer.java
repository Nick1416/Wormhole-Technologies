package com.nick1416.wormholetech.gui;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.tile.DialingComputerTileEntity;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

public class GuiDialingComputer extends GuiContainer {

    private static final ResourceLocation BG =
            new ResourceLocation("wormholetech", "textures/gui/dialing_computer.png");

    /** Width of the dialing panel (subclasses may add panels to the right). */
    protected static final int PANEL_W = 176;

    protected final ContainerDialingComputer container;
    private GuiButton button;
    private static final int LIST_X = 8, LIST_Y = 59, LIST_W = 160, ROW_H = 11, ROWS = 6;
    private int scroll;
    private int checkedUnreachable = -1;

    private boolean unreachable(int i) {
        return i >= 0 && (container.getClientUnreachable() & (1 << i)) != 0;
    }

    private java.util.List<Integer> addresses() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        int mask = container.getClientAddresses() | container.getClientUnreachable();
        for (int i = 0; i < com.nick1416.wormholetech.stargate.GateNetwork.count(); i++)
            if ((mask & (1 << i)) != 0) out.add(i);
        return out;
    }

    protected boolean overAddressList(int mx, int my) {
        int x = mx - guiLeft, y = my - guiTop;
        return x >= LIST_X && x < LIST_X + LIST_W && y >= LIST_Y && y < LIST_Y + ROWS * ROW_H + 2;
    }

    private int addressAt(int mx, int my) {
        if (!overAddressList(mx, my)) return -1;
        int row = (my - guiTop - LIST_Y - 1) / ROW_H;
        java.util.List<Integer> list = addresses();
        int i = row + scroll;
        return row >= 0 && row < ROWS && i >= 0 && i < list.size() ? list.get(i) : -1;
    }

    private static String destinationName(int i) {
        return I18n.format("gui.wormholetech.network.dest." + com.nick1416.wormholetech.stargate.GateNetwork.KEYS[i]);
    }

    public GuiDialingComputer(InventoryPlayer inv, DialingComputerTileEntity te) { this(new ContainerDialingComputer(inv, te)); }

    protected GuiDialingComputer(ContainerDialingComputer c) {
        super(c);
        this.container = c;
        this.xSize = 176;
        this.ySize = ContainerDialingComputer.GUI_HEIGHT;
    }

    @Override
    public void initGui() {
        super.initGui();
        button = addButton(new GuiButton(0, guiLeft + 53, guiTop + 128, 70, 17, ""));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, addresses().size() - ROWS)));
        int s = container.getClientStatus();
        boolean open = container.isClientOpen();
        button.displayString = I18n.format(open ? "gui.wormholetech.dialing.close" : "gui.wormholetech.dialing.dial");
        button.enabled = open || s == DialingComputerTileEntity.STATUS_READY || s == DialingComputerTileEntity.STATUS_UNREACHABLE;
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 0) mc.playerController.sendEnchantPacket(container.windowId, ContainerDialingComputer.BUTTON_ID);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc.getTextureManager().bindTexture(BG);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, PANEL_W, 28);
        drawRect(guiLeft, guiTop + 28, guiLeft + PANEL_W, guiTop + ySize - 96, 0xFFC6C6C6);
        drawRect(guiLeft, guiTop + 28, guiLeft + 1, guiTop + ySize - 96, 0xFF000000);
        drawRect(guiLeft + 1, guiTop + 28, guiLeft + 3, guiTop + ySize - 96, 0xFFFFFFFF);
        drawRect(guiLeft + PANEL_W - 2, guiTop + 28, guiLeft + PANEL_W - 1, guiTop + ySize - 96, 0xFF555555);
        drawRect(guiLeft + PANEL_W - 1, guiTop + 28, guiLeft + PANEL_W, guiTop + ySize - 96, 0xFF000000);
        mc.getTextureManager().bindTexture(BG);
        GlStateManager.color(1f, 1f, 1f, 1f);
        drawTexturedModalRect(guiLeft, guiTop + ySize - 96, 0, 88, PANEL_W, 96);
        slotFrame(ContainerDialingComputer.UPGRADE_X, ContainerDialingComputer.SLOT_Y, 0xFF7A5FB0);
    }

    /** Vanilla-style 18x18 slot box around an item position, with a thin coloured accent. */
    protected void slotFrame(int x, int y, int accent) {
        int l = guiLeft + x - 1, t = guiTop + y - 1;
        drawRect(l - 1, t - 1, l + 19, t + 19, accent);
        drawRect(l, t, l + 18, t + 18, 0xFFFFFFFF);
        drawRect(l, t, l + 17, t + 17, 0xFF373737);
        drawRect(l + 1, t + 1, l + 17, t + 17, 0xFF8B8B8B);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format(titleKey()), 8, 6, 0x404040);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, ySize - 94, 0x404040);

        String rf = I18n.format("gui.wormholetech.rf_stored", container.getClientEnergy());
        fontRenderer.drawString(rf, 8, 18, 0x404040);
        String rate = I18n.format("gui.wormholetech.dialing.rate", String.format("%,d", ModConfig.dialingComputerRfPerTick()));
        fontRenderer.drawString(rate, PANEL_W - 8 - fontRenderer.getStringWidth(rate), 18, 0x404040);

        int s = container.getClientStatus();
        if (s < 0 || s >= DialingComputerTileEntity.STATUS_KEYS.length) s = 0;
        String status = I18n.format("gui.wormholetech.dialing.status." + DialingComputerTileEntity.STATUS_KEYS[s]);
        int col = s == DialingComputerTileEntity.STATUS_OPEN ? 0x1C7A72
                : s == DialingComputerTileEntity.STATUS_READY ? 0x206020 : 0x803020;
        int hovered = addressAt(mouseX, mouseY);
        int blocked = unreachable(hovered) ? hovered : checkedUnreachable;
        if (unreachable(blocked)) {
            status = I18n.format(com.nick1416.wormholetech.knowledge.KnownAddresses.reachKey(blocked));
            col = 0x505050;
        }
        java.util.List<String> lines = fontRenderer.listFormattedStringToWidth(status, 118);
        if (lines.size() <= 2) {
            int y = lines.size() == 1 ? 34 : 29;
            for (String l : lines) {
                fontRenderer.drawString(l, (PANEL_W - fontRenderer.getStringWidth(l)) / 2, y, col);
                y += 10;
            }
        } else {
            float k = Math.min(1f, 118f / Math.max(1, fontRenderer.getStringWidth(status)));
            // Use two balanced lines before scaling unusually long status text.
            k = Math.max(k, 0.5f);
            java.util.List<String> wrapped = fontRenderer.listFormattedStringToWidth(status, (int) (118 / k));
            while (wrapped.size() > 2 && k > 0.2f) {
                k -= 0.05f;
                wrapped = fontRenderer.listFormattedStringToWidth(status, (int) (118 / k));
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(PANEL_W / 2f, 30, 0);
            GlStateManager.scale(k, k, 1);
            int y = 0;
            for (String l : wrapped) {
                fontRenderer.drawString(l, -fontRenderer.getStringWidth(l) / 2, y, col);
                y += 10;
            }
            GlStateManager.popMatrix();
        }

        java.util.List<Integer> list = addresses();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - ROWS)));
        fontRenderer.drawString(I18n.format("gui.wormholetech.dialing.addresses"), LIST_X, 49, 0x404040);
        if (list.size() > ROWS) {
            String more = (scroll + 1) + "-" + Math.min(list.size(), scroll + ROWS) + "/" + list.size();
            fontRenderer.drawString(more, LIST_X + LIST_W - fontRenderer.getStringWidth(more), 49, 0x404040);
        }
        drawRect(LIST_X, LIST_Y, LIST_X + LIST_W, LIST_Y + ROWS * ROW_H + 2, 0xFF17232D);
        if (list.isEmpty()) {
            String hint = I18n.format("gui.wormholetech.dialing.no_addresses");
            java.util.List<String> hintLines = fontRenderer.listFormattedStringToWidth(hint, LIST_W - 10);
            int y = LIST_Y + 8;
            for (String l : hintLines) {
                fontRenderer.drawString(l, LIST_X + 5, y, 0xB4C2CC);
                y += 10;
            }
        }
        for (int row = 0; row < ROWS && row + scroll < list.size(); row++) {
            int i = list.get(row + scroll);
            int y = LIST_Y + 1 + row * ROW_H;
            boolean disabled = unreachable(i);
            boolean selected = !disabled && container.getClientSelected() == i;
            boolean hover = addressAt(mouseX, mouseY) == i;
            if (selected || hover)
                drawRect(LIST_X + 1, y, LIST_X + LIST_W - 1, y + ROW_H, selected ? 0xFF285B60 : 0xFF2B3C49);
            String name = destinationName(i);
            fontRenderer.drawString(fontRenderer.trimStringToWidth(name, LIST_W - 16), LIST_X + 5, y + 2,
                    disabled ? 0x6E6E6E : selected ? 0x7FF0E6 : 0xE0EAF0);
            if (mc.world != null && com.nick1416.wormholetech.stargate.GateNetwork.dimension(i) == mc.world.provider.getDimension()) {
                int dx = LIST_X + LIST_W - 8;
                drawRect(dx, y + 4, dx + 3, y + 7, 0xFFFFD45C);
            }
        }
    }

    protected String titleKey() { return "container.wormholetech.dialing_computer"; }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        // empty-slot hints
        net.minecraft.inventory.Slot h = getSlotUnderMouse();
        if (h != null && !h.getHasStack() && h.slotNumber >= 0 && h.slotNumber < container.teSlots) {
            String key = "gui.wormholetech.dialing.slot.upgrade";
            drawHoveringText(java.util.Collections.singletonList(I18n.format(key)), mouseX, mouseY);
        }
        int i = addressAt(mouseX, mouseY);
        if (i >= 0) {
            java.util.List<String> tip = new java.util.ArrayList<>();
            tip.add(destinationName(i));
            if (unreachable(i)) {
                tip.add(net.minecraft.util.text.TextFormatting.GRAY + I18n.format(
                        com.nick1416.wormholetech.knowledge.KnownAddresses.reachKey(i)));
            } else if (mc.world != null && com.nick1416.wormholetech.stargate.GateNetwork.dimension(i) == mc.world.provider.getDimension())
                tip.add(I18n.format("gui.wormholetech.network.here"));
            else if (container.getClientSelected() != i)
                tip.add(I18n.format("gui.wormholetech.network.select"));
            drawHoveringText(tip, mouseX, mouseY);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws java.io.IOException {
        if (button == 0 && overAddressList(mouseX, mouseY)) {
            if (mc.player.inventory.getItemStack().isEmpty()) {
                int i = addressAt(mouseX, mouseY);
                if (unreachable(i)) {
                    checkedUnreachable = i;
                    mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(
                            net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                } else if (i >= 0) {
                    checkedUnreachable = -1;
                    mc.playerController.sendEnchantPacket(container.windowId, ContainerDialingComputer.SELECT_BASE + i);
                    mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(
                            net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }
            }
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        scrollAddressesFromMouse();
    }

    protected boolean scrollAddressesFromMouse() {
        int w = org.lwjgl.input.Mouse.getEventDWheel();
        int mx = org.lwjgl.input.Mouse.getEventX() * width / Math.max(1, mc.displayWidth);
        int my = height - org.lwjgl.input.Mouse.getEventY() * height / Math.max(1, mc.displayHeight) - 1;
        if (!overAddressList(mx, my)) return false;
        if (w != 0) scroll = Math.max(0, Math.min(Math.max(0, addresses().size() - ROWS), scroll + (w < 0 ? 1 : -1)));
        return true;
    }
}
