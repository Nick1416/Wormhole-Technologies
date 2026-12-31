package com.nick1416.wormholetech.client.gui;

import com.nick1416.wormholetech.knowledge.TabletClues;
import com.nick1416.wormholetech.knowledge.TabletEchoes;
import com.nick1416.wormholetech.knowledge.TabletTransmissions;
import com.nick1416.wormholetech.registry.Registration;
import com.nick1416.wormholetech.util.TextArgs;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Digital Tablet GUI with 3 tabs:
 *  0 — Notes & Clues (discovery-driven field log)
 *  1 — Echoes (decoded fragments of the Builders' broadcast with JEI hover/click support)
 *  2 — Repository (portable Repository of Knowledge once linked to a Repository block)
 */
@SideOnly(Side.CLIENT)
public class GuiAncientTablet extends GuiScreen {

    private static final int W = 264, H = 196, PAD = 8, TAB_Y = 18, TAB_H = 18, GAP = 2;
    private static final int CONTENT_Y = TAB_Y + TAB_H + 5;
    private static final String[] MAIN_TABS = { "notes", "guide", "repository" };

    private static final int LINE_H = 9, PARA_GAP = 4, ICON_BLOCK = 34;
    private static final boolean JEI = Loader.isModLoaded("jei");

    private NBTTagCompound data;
    private final RepositoryPanel repoPanel;
    private int mainTab;

    // Tab 0: Notes & Clues state
    private int selectedCat;
    private int notesScroll, notesMaxScroll;

    // Tab 1: Guide state
    private int page;
    private final List<Page> pages = new ArrayList<Page>();
    private final List<Leaf> leaves = new ArrayList<Leaf>();
    private ItemStack hoveredIcon = ItemStack.EMPTY;

    public GuiAncientTablet() {
        this(new NBTTagCompound(), 0);
    }

    public GuiAncientTablet(NBTTagCompound knowledgeData, int initialTab) {
        this.data = knowledgeData != null ? knowledgeData.copy() : new NBTTagCompound();
        this.repoPanel = new RepositoryPanel(this.data);
        this.mainTab = Math.max(0, Math.min(2, initialTab));
        initGuidePages();
    }

    public void setData(NBTTagCompound knowledgeData) {
        this.data = knowledgeData != null ? knowledgeData.copy() : new NBTTagCompound();
        this.repoPanel.setData(this.data);
        if (fontRenderer != null && !leaves.isEmpty()) {
            int current = page < leaves.size() ? leaves.get(page).page : 0;
            int part = page < leaves.size() ? leaves.get(page).part : 0;
            paginate();
            int selected = -1;
            for (int i = 0; i < leaves.size(); i++) {
                if (leaves.get(i).page == current) {
                    if (selected < 0) selected = i;
                    if (leaves.get(i).part == part) { selected = i; break; }
                }
            }
            if (selected >= 0) page = selected;
        }
    }

    private void initGuidePages() {
        pages.add(new Page(
                "gui.wormholetech.tablet.intro.title",
                new String[] {
                        "gui.wormholetech.tablet.intro.l1",
                        "gui.wormholetech.tablet.intro.l2",
                        "gui.wormholetech.tablet.intro.l3",
                        "gui.wormholetech.tablet.intro.l4"
                },
                null));
        pages.add(new Page(
                "gui.wormholetech.tablet.p0.title",
                new String[] {
                        TextFormatting.OBFUSCATED + "xxxxxxxxxxxxxxxx",
                        TextFormatting.OBFUSCATED + "yyyyyyyyyyyyyyyy",
                        "",
                        "gui.wormholetech.tablet.p0.l1",
                        "gui.wormholetech.tablet.p0.l2"
                },
                null));
        pages.add(new Page(
                "gui.wormholetech.tablet.p2.title",
                new String[] {
                        TextFormatting.OBFUSCATED + "mmmmmm nnnnn",
                        "",
                        "gui.wormholetech.tablet.p2.l1",
                        "gui.wormholetech.tablet.p2.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.NAQUADAH_ORE),
                        new ItemStack(Registration.REFINED_NAQUADAH)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p3.title",
                new String[] {
                        "gui.wormholetech.tablet.p3.l1",
                        "gui.wormholetech.tablet.p3.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.ITEM_NAQUADAH_GENERATOR),
                        new ItemStack(Registration.ITEM_NAQUADAH_REACTOR),
                        new ItemStack(Registration.ITEM_RF_GENERATOR)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p4.title",
                new String[] {
                        "gui.wormholetech.tablet.p4.l1",
                        "gui.wormholetech.tablet.p4.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.ITEM_QUANTUM_ASSEMBLY_FRAME),
                        new ItemStack(Registration.ITEM_QUANTUM_ASSEMBLY_CONTROLLER),
                        new ItemStack(Registration.QUANTUM_CIRCUIT)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p9.title",
                new String[] {
                        "gui.wormholetech.tablet.p9.l1",
                        "gui.wormholetech.tablet.p9.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.SILICON),
                        new ItemStack(Registration.CHROMIUM),
                        new ItemStack(Registration.PRESSURIZER),
                        new ItemStack(net.minecraft.init.Items.EMERALD)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p6.title",
                new String[] {
                        TextFormatting.OBFUSCATED + "tttt uuuuu",
                        "",
                        "gui.wormholetech.tablet.p6.l1",
                        "gui.wormholetech.tablet.p6.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.HIGH_ENERGY_REFINER),
                        new ItemStack(Registration.AETHERIUS)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p7.title",
                new String[] {
                        "gui.wormholetech.tablet.p7.l1",
                        "gui.wormholetech.tablet.p7.l2",
                        "gui.wormholetech.tablet.p7.l3",
                        "gui.wormholetech.tablet.p7.l4",
                        "gui.wormholetech.tablet.p7.l5"
                },
                new ItemStack[] {
                        titaniumIcon(),
                        new ItemStack(Registration.DIALING_COMPUTER),
                        new ItemStack(Registration.ANCIENT_TABLET),
                        new ItemStack(Registration.GATE_LOCATOR)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p8.title",
                new String[] {
                        "gui.wormholetech.tablet.p8.l1",
                        "gui.wormholetech.tablet.p8.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.NAQUADAH_CRYSTAL),
                        new ItemStack(Registration.WORMHOLE_PAD),
                        new ItemStack(Registration.WORMHOLE_LINKER)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p10.title",
                new String[] {
                        "gui.wormholetech.tablet.p10.l1",
                        "gui.wormholetech.tablet.p10.l2",
                        "gui.wormholetech.tablet.p10.l3"
                },
                new ItemStack[] {
                        new ItemStack(Registration.TIME_DILATED_CHIP),
                        new ItemStack(Registration.GATE_NETWORK_COMPUTER),
                        new ItemStack(Registration.RELATIVISTIC_COMPUTER),
                        new ItemStack(Registration.AETHERIUS)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p11.title",
                new String[] {
                        "gui.wormholetech.tablet.p11.l1",
                        "gui.wormholetech.tablet.p11.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.ITEM_NEUTRONIUM_ORE),
                        new ItemStack(Registration.NEUTRONIUM_INGOT),
                        new ItemStack(Registration.RAW_XENOLITH)
                }));
        if (!com.nick1416.wormholetech.pressurizer.PressurizerRecipe.hasAluminum()) {
            pages.removeIf(p -> "gui.wormholetech.tablet.p9.title".equals(p.titleKey));
        }
        List<Page> ordered = new ArrayList<Page>();
        ordered.add(pages.get(0));
        for (String id : TabletTransmissions.IDS)
            for (Page candidate : pages)
                if (id.equals(TabletTransmissions.idOf(candidate.titleKey))) ordered.add(candidate);
        pages.clear();
        pages.addAll(ordered);
    }

    private Page visiblePage(Page p) {
        String id = TabletTransmissions.idOf(p.titleKey);
        if ("intro".equals(id)) {
            List<String> lines = new ArrayList<String>(java.util.Arrays.asList(p.lines));
            for (String f : TabletTransmissions.IDS) {
                if (!TabletEchoes.audible(data, f)) continue;
                lines.add(TextFormatting.AQUA + I18n.format("gui.wormholetech.tablet.echo.unidentified")
                        + TextFormatting.RESET + " — " + echoHint(f));
            }
            return new Page(p.titleKey, lines.toArray(new String[0]), null);
        }
        if (TabletTransmissions.isUnlocked(data, p.titleKey)) return p;
        if (TabletEchoes.audible(data, id)) {
            return new Page(p.titleKey, new String[] {
                TextFormatting.AQUA + I18n.format("gui.wormholetech.tablet.echo.unidentified") + TextFormatting.RESET,
                echoHint(id),
                echoScanInstruction()
            }, null);
        }
        return new Page(p.titleKey, new String[] {
            TextFormatting.DARK_GRAY + I18n.format("gui.wormholetech.tablet.echo.degraded")
        }, null);
    }

    private String echoHint(String f) {
        NBTTagList sources = data.getTagList("EchoSources", 10);
        boolean built = false;
        for (int i = 0; i < sources.tagCount(); i++)
            if (f.equals(sources.getCompoundTagAt(i).getString("Fragment"))) built = true;
        if (built) return I18n.format("gui.wormholetech.tablet.echo.built");
        if ("p11".equals(f) && mc != null && mc.player != null
                && mc.player.world.provider.getDimension() == data.getCompoundTag("EchoDims").getInteger("selvora"))
            return I18n.format("gui.wormholetech.tablet.echo.hint.selvora");
        if ("p9".equals(f)) return I18n.format("gui.wormholetech.tablet.echo.hint.derelict");
        if ("p10".equals(f) && mc != null && mc.player != null
                && mc.player.world.provider.getDimension() == data.getCompoundTag("EchoDims").getInteger("elyndra"))
            return I18n.format("gui.wormholetech.tablet.echo.hint.elyndra");
        return I18n.format("gui.wormholetech.tablet.echo.hint." + f);
    }

    private String echoScanInstruction() {
        int ticks = data.hasKey("EchoScanTicks") ? data.getInteger("EchoScanTicks") : com.nick1416.wormholetech.ModConfig.echoScanTicks;
        int range = data.hasKey("EchoScanRange") ? data.getInteger("EchoScanRange") : com.nick1416.wormholetech.ModConfig.echoScanRange;
        return I18n.format("gui.wormholetech.tablet.echo.scan", TextArgs.duration(ticks), range);
    }

    /** Any oredict blockTitanium (including this mod's Titanium Block), else the Ancient Gate Frame. */
    private static ItemStack titaniumIcon() {
        for (ItemStack s : net.minecraftforge.oredict.OreDictionary.getOres("blockTitanium", false)) {
            ItemStack c = s.copy();
            if (c.getMetadata() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
            return c;
        }
        return new ItemStack(Registration.ANCIENT_GATE_FRAME);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int contentX() { return left() + PAD; }
    private int contentY() { return top() + CONTENT_Y; }
    private int contentW() { return W - 2 * PAD; }
    private int contentH() { return H - CONTENT_Y - PAD; }
    private int tabW() { return (W - 2 * PAD - 2 * GAP) / 3; }
    private int tabX(int i) { return left() + PAD + i * (tabW() + GAP); }

    private void clickSound() {
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Wraps every guide fragment and splits it over as many leaves as needed; icons go on its last leaf. */
    private void paginate() {
        leaves.clear();
        int wrapW = contentW() - 8;
        int full = contentH() - 16 - 18 - 4; // below title, above footer
        for (int pi = 0; pi < pages.size(); pi++) {
            Page p = visiblePage(pages.get(pi));
            List<String> rows = new ArrayList<String>();
            for (int i = 0; i < p.lines.length; i++) {
                String line = p.lines[i];
                String text = line.startsWith("gui.wormholetech.") ? TextArgs.format(line) : line;
                if (i > 0) rows.add(null);
                rows.addAll(fontRenderer.listFormattedStringToWidth(text, wrapW));
            }
            boolean icons = p.icons != null && p.icons.length > 0;
            int last = icons ? full - ICON_BLOCK : full;
            List<Leaf> mine = new ArrayList<Leaf>();
            Leaf cur = new Leaf(pi);
            int h = 0;
            for (String r : rows) {
                int rh = r == null ? PARA_GAP : LINE_H;
                if (r == null && cur.rows.isEmpty()) continue;
                if (h + rh > full) { mine.add(cur); cur = new Leaf(pi); h = 0; if (r == null) continue; }
                cur.rows.add(r); h += rh;
            }
            if (icons && h > last) {
                Leaf extra = new Leaf(pi);
                while (h > last && !cur.rows.isEmpty()) {
                    String r = cur.rows.remove(cur.rows.size() - 1);
                    h -= r == null ? PARA_GAP : LINE_H;
                    if (r != null) extra.rows.add(0, r);
                }
                while (!cur.rows.isEmpty() && cur.rows.get(cur.rows.size() - 1) == null) cur.rows.remove(cur.rows.size() - 1);
                while (!extra.rows.isEmpty() && extra.rows.get(0) == null) extra.rows.remove(0);
                mine.add(cur); cur = extra;
            }
            mine.add(cur);
            for (int i = 0; i < mine.size(); i++) { mine.get(i).part = i; mine.get(i).parts = mine.size(); }
            mine.get(mine.size() - 1).icons = icons;
            leaves.addAll(mine);
        }
        if (page >= leaves.size()) page = Math.max(0, leaves.size() - 1);
    }

    @Override
    public void initGui() {
        paginate();
        buttonList.clear();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        hoveredIcon = ItemStack.EMPTY;

        int x = left(), y = top(), inner = W - 2 * PAD;
        // Sleek dark-metallic Digital Tablet bezel + glowing cyan accent border
        drawRect(x - 2, y - 2, x + W + 2, y + H + 2, 0xFF1A2530);
        drawRect(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF46C8BE);
        drawRect(x, y, x + W, y + H, 0xF20D141C);

        // Header title
        RepositoryPanel.fitCentered(fontRenderer, I18n.format("item.wormholetech.ancient_tablet.name"), x + W / 2, y + 6, inner, 0x7FF0E6);

        // 3 Top Main Tabs
        int ty = y + TAB_Y, tw = tabW();
        boolean repoLinked = data.getBoolean("RepoLinked");
        for (int i = 0; i < 3; i++) {
            int tx = tabX(i);
            boolean sel = i == mainTab;
            boolean hover = !sel && mx >= tx && mx < tx + tw && my >= ty && my < ty + TAB_H;
            drawRect(tx, ty, tx + tw, ty + TAB_H, sel ? 0xFF46C8BE : 0xFF283440);
            drawRect(tx + 1, ty + 1, tx + tw - 1, ty + TAB_H - (sel ? 0 : 1),
                    sel ? 0xFF16343B : hover ? 0xFF2E3F4E : 0xFF18222C);
            String label = I18n.format("gui.wormholetech.tablet.tab." + MAIN_TABS[i]);
            if (i == 2 && !repoLinked) label = label + " *";
            RepositoryPanel.fitCentered(fontRenderer, label, tx + tw / 2, ty + 5, tw - 6,
                    sel ? 0x7FF0E6 : (i == 2 && !repoLinked ? 0x8A9AA6 : hover ? 0xFFFFFF : 0xB4C2CC));
        }
        drawRect(x + PAD, ty + TAB_H, x + W - PAD, ty + TAB_H + 1, 0xFF46C8BE);

        int cx = contentX(), cy = contentY(), cw = contentW(), ch = contentH();
        if (mainTab == 0) {
            drawNotesTab(cx, cy, cw, ch, mx, my);
        } else if (mainTab == 1) {
            drawGuideTab(cx, cy, cw, ch, mx, my);
        } else {
            drawRepositoryTab(cx, cy, cw, ch, mx, my);
        }

        super.drawScreen(mx, my, pt);

        if (mainTab == 1 && !hoveredIcon.isEmpty()) {
            List<String> tip = getItemToolTip(hoveredIcon);
            if (JEI) tip.add(TextFormatting.GRAY + I18n.format("gui.wormholetech.tablet.jei_hint"));
            drawHoveringText(tip, mx, my);
        }
    }

    private void drawNotesTab(int cx, int cy, int cw, int ch, int mx, int my) {
        int sideW = 86;
        // Left category sidebar
        drawRect(cx, cy, cx + sideW, cy + ch, 0xFF0A1017);
        drawRect(cx + sideW, cy, cx + sideW + 1, cy + ch, 0xFF233240);

        String totalStr = I18n.format("gui.wormholetech.tablet.notes.header",
                TabletClues.totalUnlocked(data), TabletClues.totalClues());
        fontRenderer.drawString(RepositoryPanel.trim(fontRenderer, totalStr, sideW - 6), cx + 4, cy + 3, 0x70B4AE);
        drawRect(cx + 3, cy + 13, cx + sideW - 3, cy + 14, 0xFF1F2D3A);

        int rowY = cy + 17;
        int rowH = 24;
        for (int i = 0; i < TabletClues.CATEGORIES.length; i++) {
            TabletClues.Category cat = TabletClues.CATEGORIES[i];
            boolean sel = i == selectedCat;
            boolean hov = !sel && mx >= cx + 1 && mx < cx + sideW - 1 && my >= rowY && my < rowY + rowH - 2;
            if (sel) {
                drawRect(cx + 1, rowY, cx + sideW - 1, rowY + rowH - 2, 0xFF16343B);
                drawRect(cx + 1, rowY, cx + 3, rowY + rowH - 2, 0xFF46C8BE);
            } else if (hov) {
                drawRect(cx + 1, rowY, cx + sideW - 1, rowY + rowH - 2, 0xFF182430);
            }
            int unlocked = TabletClues.unlockedCount(data, cat);
            int total = cat.clues.length;
            String catName = I18n.format("gui.wormholetech.tablet.cat." + cat.id);
            fontRenderer.drawString(RepositoryPanel.trim(fontRenderer, catName, sideW - 12), cx + 6, rowY + 3,
                    sel ? 0x7FF0E6 : (unlocked > 0 ? 0xD4E0E8 : 0x7A8A96));

            String badge = unlocked + "/" + total;
            int dotColor = unlocked >= total ? 0xFF5EE88A : (unlocked > 0 ? 0xFFE0B860 : 0xFF4E5E6C);
            drawRect(cx + 6, rowY + 14, cx + 9, rowY + 17, dotColor);
            fontRenderer.drawString(badge, cx + 12, rowY + 12, unlocked >= total ? 0x7AE09A : 0x9AAAB6);
            rowY += rowH;
        }

        // Right clue feed (scrollable)
        int rx = cx + sideW + 5;
        int rw = cw - sideW - 5;
        TabletClues.Category cat = TabletClues.CATEGORIES[selectedCat];
        int unlocked = TabletClues.unlockedCount(data, cat);
        int remaining = TabletClues.remainingCount(data, cat);

        int viewTop = cy;
        int viewBottom = cy + ch;
        int viewH = viewBottom - viewTop;
        int textW = rw - 7;

        ScaledResolution sr = new ScaledResolution(mc);
        int sf = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(rx * sf, mc.displayHeight - viewBottom * sf, rw * sf, Math.max(0, viewH * sf));

        int ly = viewTop + 2 - notesScroll;
        if (unlocked == 0) {
            ly += drawWrapped(I18n.format("gui.wormholetech.tablet.notes.none"), rx + 2, ly, textW, 0x8A9AA6) + 8;
        } else {
            for (String clueId : cat.clues) {
                if (!TabletClues.isUnlocked(data, clueId)) continue;
                String cTitle = I18n.format("gui.wormholetech.tablet.clue." + clueId + ".title");
                String cBody = TextArgs.format("gui.wormholetech.tablet.clue." + clueId + ".body");
                fontRenderer.drawString(RepositoryPanel.trim(fontRenderer, cTitle, textW), rx + 2, ly, 0x7FF0E6);
                ly += 11;
                ly += drawWrapped(cBody, rx + 2, ly, textW, 0xD4E0E8) + 5;
                drawRect(rx + 2, ly, rx + textW, ly + 1, 0xFF1D2C3A);
                ly += 6;
            }
        }

        // Undiscovered / completion indicator
        if (remaining > 0) {
            String more = I18n.format("gui.wormholetech.tablet.notes.more", remaining);
            List<String> moreLines = fontRenderer.listFormattedStringToWidth(more, textW - 8);
            int boxH = moreLines.size() * LINE_H + 8;
            drawRect(rx + 1, ly, rx + textW, ly + boxH, 0xFF1E1A10);
            drawRect(rx + 1, ly, rx + 3, ly + boxH, 0xFFE0B860);
            int ty = ly + 4;
            for (String ml : moreLines) {
                fontRenderer.drawString(ml, rx + 6, ty, 0xE0B860);
                ty += LINE_H;
            }
            ly += boxH + 4;
        } else {
            String done = I18n.format("gui.wormholetech.tablet.notes.complete");
            ly += drawWrapped(done, rx + 2, ly + 2, textW, 0x7AE09A) + 4;
        }

        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        int contentTotal = (ly + notesScroll) - viewTop;
        notesMaxScroll = Math.max(0, contentTotal - viewH);
        if (notesScroll > notesMaxScroll) notesScroll = notesMaxScroll;
        if (notesMaxScroll > 0 && viewH > 0) {
            int sx = rx + rw - 3;
            int th = Math.max(12, viewH * viewH / contentTotal);
            int tp = viewTop + (viewH - th) * notesScroll / notesMaxScroll;
            drawRect(sx, viewTop, sx + 3, viewBottom, 0xFF18232E);
            drawRect(sx, tp, sx + 3, tp + th, 0xFF46C8BE);
        }
    }

    private void drawGuideTab(int cx, int cy, int cw, int ch, int mx, int my) {
        if (leaves.isEmpty()) paginate();
        Leaf leaf = leaves.get(page);
        Page p = visiblePage(pages.get(leaf.page));

        drawRect(cx, cy, cx + cw, cy + ch - 18, 0xFF0A1118);

        String head = title(p, leaf.page - 1) + (leaf.parts > 1 ? " (" + (leaf.part + 1) + "/" + leaf.parts + ")" : "");
        fontRenderer.drawString(RepositoryPanel.trim(fontRenderer, head, cw - 8), cx + 4, cy + 4, 0x7FF0E6);

        int y = cy + 16;
        for (String r : leaf.rows) {
            if (r == null) { y += PARA_GAP; continue; }
            fontRenderer.drawString(r, cx + 4, y, 0xD4E0E8);
            y += LINE_H;
        }

        if (leaf.icons) {
            int iy = cy + ch - 18 - ICON_BLOCK + 2;
            fontRenderer.drawString(I18n.format("gui.wormholetech.tablet.progression"), cx + 4, iy, 0x70B4AE);
            iy += 11;
            RenderHelper.enableGUIStandardItemLighting();
            int ix = cx + 4;
            for (int i = 0; i < p.icons.length; i++) {
                if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) hoveredIcon = p.icons[i];
                itemRender.renderItemAndEffectIntoGUI(p.icons[i], ix, iy);
                itemRender.renderItemOverlayIntoGUI(fontRenderer, p.icons[i], ix, iy, null);
                if (i < p.icons.length - 1) {
                    fontRenderer.drawString(I18n.format("gui.wormholetech.tablet.arrow"), ix + 18, iy + 4, 0x7FF0E6);
                }
                ix += 34;
            }
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
        }

        // Footer bar with Prev / Page X of Y / Next
        int fy = cy + ch - 15;
        int btnW = 54, btnH = 14;
        boolean canPrev = page > 0;
        boolean canNext = page < leaves.size() - 1;
        boolean hovPrev = canPrev && mx >= cx && mx < cx + btnW && my >= fy && my < fy + btnH;
        boolean hovNext = canNext && mx >= cx + cw - btnW && mx < cx + cw && my >= fy && my < fy + btnH;

        drawRect(cx, fy, cx + btnW, fy + btnH, hovPrev ? 0xFF2E4352 : 0xFF18242E);
        RepositoryPanel.fitCentered(fontRenderer, I18n.format("gui.wormholetech.tablet.prev"), cx + btnW / 2, fy + 3, btnW - 4,
                canPrev ? (hovPrev ? 0x7FF0E6 : 0xFFFFFF) : 0x556470);

        drawRect(cx + cw - btnW, fy, cx + cw, fy + btnH, hovNext ? 0xFF2E4352 : 0xFF18242E);
        RepositoryPanel.fitCentered(fontRenderer, I18n.format("gui.wormholetech.tablet.next"), cx + cw - btnW / 2, fy + 3, btnW - 4,
                canNext ? (hovNext ? 0x7FF0E6 : 0xFFFFFF) : 0x556470);

        String footer = I18n.format("gui.wormholetech.tablet.page", page + 1, leaves.size());
        RepositoryPanel.fitCentered(fontRenderer, footer, cx + cw / 2, fy + 3, cw - 2 * btnW - 8, 0x8AA0AE);
    }

    private void drawRepositoryTab(int cx, int cy, int cw, int ch, int mx, int my) {
        if (data.getBoolean("RepoLinked")) {
            repoPanel.draw(mc, fontRenderer, cx, cy, cw, ch, mx, my);
            return;
        }
        // Locked Uplink screen
        drawRect(cx, cy, cx + cw, cy + ch, 0xFF0A1118);
        int boxY = cy + 24;
        RepositoryPanel.fitCentered(fontRenderer, I18n.format("gui.wormholetech.tablet.repo_locked.title"),
                cx + cw / 2, boxY, cw - 16, 0xE0B860);
        int y = boxY + 18;
        y += drawWrappedCentered(I18n.format("gui.wormholetech.tablet.repo_locked.desc"), cx + 14, y, cw - 28, 0xC0CFD8) + 12;

        List<String> hintLines = fontRenderer.listFormattedStringToWidth(
                I18n.format("gui.wormholetech.tablet.repo_locked.hint"), cw - 32);
        int hBoxH = hintLines.size() * 10 + 10;
        drawRect(cx + 10, y, cx + cw - 10, y + hBoxH, 0xFF13242E);
        drawRect(cx + 10, y, cx + 12, y + hBoxH, 0xFF46C8BE);
        int hy = y + 5;
        for (String hl : hintLines) {
            fontRenderer.drawString(hl, cx + 18, hy, 0x7FF0E6);
            hy += 10;
        }
    }

    private int drawWrapped(String s, int x, int y, int maxW, int color) {
        List<String> lines = fontRenderer.listFormattedStringToWidth(s, Math.max(10, maxW));
        for (int i = 0; i < lines.size(); i++) {
            fontRenderer.drawString(lines.get(i), x, y + i * LINE_H, color);
        }
        return lines.size() * LINE_H;
    }

    private int drawWrappedCentered(String s, int x, int y, int maxW, int color) {
        List<String> lines = fontRenderer.listFormattedStringToWidth(s, Math.max(10, maxW));
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            fontRenderer.drawString(l, x + (maxW - fontRenderer.getStringWidth(l)) / 2, y + i * 10, color);
        }
        return lines.size() * 10;
    }

    /** Separate method so JEI classes are only touched when JEI is present. */
    private static void openJei(ItemStack stack, boolean uses) {
        com.nick1416.wormholetech.jei.WormholeJeiPlugin.showRecipes(stack, uses);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (mainTab == 1 && JEI && !hoveredIcon.isEmpty() && (button == 0 || button == 1)) {
            openJei(hoveredIcon, button == 1);
            return;
        }

        // Top main tabs
        if (button == 0) {
            int ty = top() + TAB_Y, tw = tabW();
            for (int i = 0; i < 3; i++) {
                int tx = tabX(i);
                if (mx >= tx && mx < tx + tw && my >= ty && my < ty + TAB_H && mainTab != i) {
                    mainTab = i;
                    clickSound();
                    return;
                }
            }
        }

        int cx = contentX(), cy = contentY(), cw = contentW(), ch = contentH();
        if (mainTab == 0 && button == 0) {
            int sideW = 86;
            int rowY = cy + 17, rowH = 24;
            for (int i = 0; i < TabletClues.CATEGORIES.length; i++) {
                if (mx >= cx + 1 && mx < cx + sideW - 1 && my >= rowY && my < rowY + rowH - 2) {
                    if (selectedCat != i) {
                        selectedCat = i;
                        notesScroll = 0;
                        clickSound();
                    }
                    return;
                }
                rowY += rowH;
            }
        } else if (mainTab == 1 && button == 0) {
            int fy = cy + ch - 15, btnW = 54, btnH = 14;
            if (page > 0 && mx >= cx && mx < cx + btnW && my >= fy && my < fy + btnH) {
                page--;
                clickSound();
                return;
            }
            if (page < leaves.size() - 1 && mx >= cx + cw - btnW && mx < cx + cw && my >= fy && my < fy + btnH) {
                page++;
                clickSound();
                return;
            }
        } else if (mainTab == 2 && data.getBoolean("RepoLinked")) {
            repoPanel.mouseClicked(mc, fontRenderer, cx, cy, cw, ch, mx, my, button);
            return;
        }

        super.mouseClicked(mx, my, button);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d == 0) return;
        if (mainTab == 0) {
            notesScroll = Math.max(0, Math.min(notesMaxScroll, notesScroll + (d > 0 ? -12 : 12)));
        } else if (mainTab == 2 && data.getBoolean("RepoLinked")) {
            repoPanel.handleWheel(d);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.player.closeScreen();
            return;
        }
        if (mainTab == 1) {
            if (JEI && !hoveredIcon.isEmpty() && (keyCode == Keyboard.KEY_R || keyCode == Keyboard.KEY_U)) {
                openJei(hoveredIcon, keyCode == Keyboard.KEY_U);
                return;
            }
            if (keyCode == Keyboard.KEY_LEFT && page > 0) { page--; clickSound(); return; }
            if (keyCode == Keyboard.KEY_RIGHT && page < leaves.size() - 1) { page++; clickSound(); return; }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};

    private String title(Page p, int index) {
        String t = I18n.format(p.titleKey);
        int dash = t.indexOf(" \u2014 ");
        if (!t.startsWith("Fragment ") || dash < 0 || index < 0 || index >= ROMAN.length) return t;
        if (!TabletTransmissions.isUnlocked(data, p.titleKey)) {
            String id = TabletTransmissions.idOf(p.titleKey);
            String hidden = I18n.format(TabletEchoes.audible(data, id)
                    ? "gui.wormholetech.tablet.echo.unidentified" : "gui.wormholetech.tablet.echo.degraded");
            return "Fragment " + ROMAN[index] + " \u2014 " + hidden;
        }
        return "Fragment " + ROMAN[index] + t.substring(dash);
    }

    private static final class Leaf {
        final int page; int part, parts; boolean icons;
        final List<String> rows = new ArrayList<String>();
        Leaf(int page) { this.page = page; }
    }

    private static final class Page {
        final String titleKey;
        final String[] lines;
        final ItemStack[] icons;
        Page(String titleKey, String[] lines, ItemStack[] icons) {
            this.titleKey = titleKey;
            this.lines = lines;
            this.icons = icons;
        }
    }
}
