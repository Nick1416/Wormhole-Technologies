package com.nick1416.wormholetech.client.gui;

import com.nick1416.wormholetech.knowledge.KnowledgeEvents;
import com.nick1416.wormholetech.knowledge.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable Repository of Knowledge panel (Planets / Ancient Tech / Ascension), shared between
 * the physical Repository block GUI and the Digital Tablet's Repository tab.
 */
@SideOnly(Side.CLIENT)
public class RepositoryPanel {
    private static final int TAB_H = 16, GAP = 2;
    private static final String[] TABS = { "planets", "tech", "ascension" };
    private static final String[] FIELDS = { "gravity", "cycle", "galaxy", "ores", "mobs", "structures" };
    private static final boolean[] AT_HALF = { true, true, false, true, false, false };

    private NBTTagCompound data;
    private int tab;
    private int info = -1;
    private final List<int[]> rows = new ArrayList<>();
    private int scroll, maxScroll, scrollFor = -1, listScroll, listMax;

    public RepositoryPanel(NBTTagCompound d) {
        this.data = d != null ? d : new NBTTagCompound();
    }

    public void setData(NBTTagCompound d) {
        this.data = d != null ? d : new NBTTagCompound();
    }

    private int tabW(int w) { return (w - 2 * GAP) / 3; }
    private int tabX(int x, int w, int i) { return x + i * (tabW(w) + GAP); }

    private void click(Minecraft mc) {
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private int backW(FontRenderer fr) {
        return fr.getStringWidth("< " + I18n.format("gui.wormholetech.repository.back")) + 8;
    }

    private boolean overBack(FontRenderer fr, int x, int y, int w, int mx, int my) {
        int bw = backW(fr);
        int bx = x + w - bw, by = y + TAB_H + 5;
        return info >= 0 && tab == 0 && mx >= bx && mx < bx + bw && my >= by && my < by + 12;
    }

    public void mouseClicked(Minecraft mc, FontRenderer fr, int x, int y, int w, int h, int mx, int my, int button) {
        if (button != 0) return;
        if (tab == 0) {
            if (info >= 0) {
                if (overBack(fr, x, y, w, mx, my)) { info = -1; click(mc); return; }
            } else {
                for (int[] r : rows) {
                    if (mx >= r[1] && mx < r[3] && my >= r[2] && my < r[4]) {
                        info = r[0];
                        click(mc);
                        return;
                    }
                }
            }
        }
        int tw = tabW(w);
        for (int i = 0; i < 3; i++) {
            int tx = tabX(x, w, i);
            if (mx >= tx && mx < tx + tw && my >= y && my < y + TAB_H && tab != i) {
                tab = i;
                info = -1;
                click(mc);
                return;
            }
        }
    }

    public void handleWheel(int d) {
        if (d == 0 || tab != 0) return;
        if (info >= 0) scroll = Math.max(0, Math.min(maxScroll, scroll + (d > 0 ? -10 : 10)));
        else listScroll = Math.max(0, Math.min(listMax, listScroll + (d > 0 ? -11 : 11)));
    }

    private int pct(int planet) {
        return Math.max(0, Math.min(100, data.getCompoundTag("Planets").getInteger(Planets.KEYS[planet])));
    }

    public void draw(Minecraft mc, FontRenderer fr, int x, int y, int w, int h, int mx, int my) {
        int tw = tabW(w);
        for (int i = 0; i < 3; i++) {
            int tx = tabX(x, w, i);
            boolean sel = i == tab, hover = !sel && mx >= tx && mx < tx + tw && my >= y && my < y + TAB_H;
            Gui.drawRect(tx, y, tx + tw, y + TAB_H, sel ? 0xFF46C8BE : 0xFF2A3440);
            Gui.drawRect(tx + 1, y + 1, tx + tw - 1, y + TAB_H - (sel ? 0 : 1), sel ? 0xFF1C3A40 : hover ? 0xFF3A4A58 : 0xFF202A34);
            fitCentered(fr, I18n.format("gui.wormholetech.repository.tab." + TABS[i]), tx + tw / 2, y + 4, tw - 6, sel ? 0x7FF0E6 : hover ? 0xFFFFFF : 0xAAAAAA);
        }
        Gui.drawRect(x, y + TAB_H, x + w, y + TAB_H + 1, 0xFF46C8BE);

        int ly = y + TAB_H + 7;
        int bottom = y + h;
        int inner = w;
        rows.clear();

        if (tab == 0 && info >= 0) {
            drawInfo(mc, fr, x, y, w, ly, inner, bottom, mx, my);
        } else if (tab == 0) {
            String hint = I18n.format("gui.wormholetech.repository.planets_hint");
            int hintH = fr.listFormattedStringToWidth(hint, inner).size() * 10;
            int listEnd = Math.max(ly, bottom - hintH - 4), listTop = ly - 2;
            NBTTagCompound pl = data.getCompoundTag("Planets");
            boolean any = false;
            int count = 0;
            for (String k : Planets.KEYS) if (pl.hasKey(k)) count++;
            listMax = Math.max(0, count * 22 - (listEnd - listTop) + 2);
            if (listScroll > listMax) listScroll = listMax;
            ly -= listScroll;
            ScaledResolution sr = new ScaledResolution(mc);
            int sf = sr.getScaleFactor();
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(x * sf, mc.displayHeight - listEnd * sf, w * sf, Math.max(0, (listEnd - listTop) * sf));
            int drawW = listMax > 0 ? inner - 6 : inner;
            for (int i = 0; i < Planets.KEYS.length; i++) {
                String k = Planets.KEYS[i];
                if (!pl.hasKey(k)) continue;
                any = true;
                int pct = Math.max(0, Math.min(100, pl.getInteger(k)));
                String p = pct + "%";
                int pw = fr.getStringWidth(p);
                boolean open = pct >= 50;
                boolean hov = open && mx >= x && mx < x + drawW && my >= ly - 2 && my < ly + 16 && my >= listTop && my < listEnd;
                if (open && ly + 16 > listTop && ly - 2 < listEnd)
                    rows.add(new int[] { i, x, Math.max(listTop, ly - 2), x + drawW, Math.min(listEnd, ly + 16) });
                if (hov) Gui.drawRect(x - 1, ly - 2, x + drawW + 1, ly + 16, 0xFF24323E);
                fr.drawString(trim(fr, I18n.format("dimension.wormholetech." + k) + (open ? " >" : ""), drawW - pw - 6), x, ly, open ? (hov ? 0x7FF0E6 : 0xFFFFFF) : 0xAAAAAA);
                fr.drawString(p, x + drawW - pw, ly, pct >= 100 ? 0x7FFF7F : 0xCCCCCC);
                Gui.drawRect(x, ly + 10, x + drawW, ly + 14, 0xFF2A3440);
                Gui.drawRect(x, ly + 10, x + drawW * pct / 100, ly + 14, 0xFF46C8BE);
                ly += 22;
            }
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            if (listMax > 0 && listEnd > listTop) {
                int view = listEnd - listTop, th = Math.max(10, view * view / (view + listMax));
                int sx = x + w - 3, tp = listTop + (view - th) * listScroll / listMax;
                Gui.drawRect(sx, listTop, sx + 3, listEnd, 0xFF202A34);
                Gui.drawRect(sx, tp, sx + 3, tp + th, 0xFF46C8BE);
            }
            if (!any) wrap(fr, I18n.format("gui.wormholetech.repository.no_planets"), x, ly, inner, 2, 0xAAAAAA);
            wrap(fr, hint, x, bottom - hintH, inner, 99, 0x888888);
        } else if (tab == 1) {
            NBTTagCompound t = data.getCompoundTag("Tech");
            for (String k : KnowledgeEvents.TECH) {
                boolean have = t.hasKey(k);
                fr.drawString(trim(fr, have ? I18n.format("gui.wormholetech.repository.tech." + k) : "???", inner), x, ly, have ? 0xFFFFFF : 0x666666);
                ly += 10;
                ly += wrap(fr, I18n.format(have ? "gui.wormholetech.repository.tech." + k + ".desc" : "gui.wormholetech.repository.undiscovered"),
                        x + 6, ly, inner - 6, 3, 0x999999) + 6;
            }
        } else if (data.getInteger("Ascension") > 0) {
            int asc = Math.min(100, data.getInteger("Ascension"));
            fitCentered(fr, I18n.format("gui.wormholetech.repository.ascension.level", asc), x + w / 2, ly + 4, inner, 0xE0B0FF);
            int bw = inner - 20, bx = x + 10, byy = ly + 18;
            Gui.drawRect(bx, byy, bx + bw, byy + 6, 0xFF202A34);
            Gui.drawRect(bx, byy, bx + Math.max(1, bw * asc / 100), byy + 6, 0xFFC890FF);
            wrap(fr, I18n.format("gui.wormholetech.repository.ascension.desc"), x, byy + 14, inner, 6, 0xAAAAAA);
        } else {
            fitCentered(fr, I18n.format("gui.wormholetech.repository.locked"), x + w / 2, (ly + bottom) / 2 - 4, inner, 0xFF7F7F);
        }
    }

    private void drawInfo(Minecraft mc, FontRenderer fr, int x, int panelY, int w, int ly, int inner, int bottom, int mx, int my) {
        String k = Planets.KEYS[info];
        int pct = pct(info);
        boolean full = pct >= 100;
        String back = "< " + I18n.format("gui.wormholetech.repository.back");
        int bw = backW(fr);
        int bx = x + w - bw, by = ly - 2;
        Gui.drawRect(bx, by, bx + bw, by + 12, overBack(fr, x, panelY, w, mx, my) ? 0xFF3A4A58 : 0xFF202A34);
        fr.drawString(back, bx + 4, by + 2, 0xFFFFFF);
        fr.drawString(trim(fr, I18n.format("dimension.wormholetech." + k) + "  " + pct + "%", inner - bw - 4), x, ly, 0x7FF0E6);
        ly += 16;

        int top = ly, viewBottom = Math.max(top, bottom - (full ? 2 : 12));
        if (info != scrollFor) { scroll = 0; scrollFor = info; }
        ly -= scroll;
        ScaledResolution sr = new ScaledResolution(mc);
        int sf = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * sf, mc.displayHeight - viewBottom * sf, w * sf, Math.max(0, (viewBottom - top) * sf));
        int drawW = inner - 6;
        int labelW = 0;
        for (String f : FIELDS) labelW = Math.max(labelW, fr.getStringWidth(I18n.format("gui.wormholetech.repository.info." + f)));
        labelW += 6;
        for (int i = 0; i < FIELDS.length; i++) {
            String f = FIELDS[i];
            String v = full ? com.nick1416.wormholetech.util.TextArgs.format("gui.wormholetech.repository.info." + k + "." + f)
                    : !AT_HALF[i] ? "???"
                    : f.equals("ores") ? I18n.format("gui.wormholetech.repository.info." + k + ".ores_partial")
                    : com.nick1416.wormholetech.util.TextArgs.format("gui.wormholetech.repository.info." + k + "." + f);
            fr.drawString(I18n.format("gui.wormholetech.repository.info." + f), x, ly, 0xAAAAAA);
            ly += wrap(fr, v, x + labelW, ly, drawW - labelW, 99, "???".equals(v) ? 0x666666 : 0xFFFFFF) + 3;
        }
        String nk = "gui.wormholetech.repository.info." + k + ".notes";
        if (I18n.hasKey(nk)) ly += wrap(fr, I18n.format(nk), x, ly + 2, drawW, 99, 0xE0C080) + 2;
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        int content = ly + scroll - top, view = viewBottom - top;
        maxScroll = Math.max(0, content - view);
        if (scroll > maxScroll) scroll = maxScroll;
        if (maxScroll > 0 && view > 0) {
            int sx = x + w - 3, th = Math.max(10, view * view / content), tp = top + (view - th) * scroll / maxScroll;
            Gui.drawRect(sx, top, sx + 3, viewBottom, 0xFF202A34);
            Gui.drawRect(sx, tp, sx + 3, tp + th, 0xFF46C8BE);
        }
        if (!full) wrap(fr, I18n.format("gui.wormholetech.repository.info.more"), x, bottom - 10, inner, 1, 0x888888);
    }

    static void fitCentered(FontRenderer fr, String s, int cx, int y, int max, int color) {
        int w = fr.getStringWidth(s);
        if (w <= max || max <= 0) { fr.drawString(s, cx - w / 2, y, color); return; }
        float k = (float) max / w;
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx - max / 2f, y + (fr.FONT_HEIGHT * (1 - k)) / 2f, 0);
        GlStateManager.scale(k, k, 1);
        fr.drawString(s, 0, 0, color);
        GlStateManager.popMatrix();
    }

    static String trim(FontRenderer fr, String s, int max) {
        if (fr.getStringWidth(s) <= max) return s;
        return fr.trimStringToWidth(s, Math.max(0, max - fr.getStringWidth("..."))) + "...";
    }

    static int wrap(FontRenderer fr, String s, int x, int y, int max, int maxLines, int color) {
        List<String> lines = fr.listFormattedStringToWidth(s, Math.max(10, max));
        int n = Math.min(maxLines, lines.size());
        for (int i = 0; i < n; i++) {
            String l = lines.get(i);
            if (i == n - 1 && lines.size() > n) l = trim(fr, l + "...", max);
            fr.drawString(l, x, y + i * 10, color);
        }
        return n * 10;
    }
}
