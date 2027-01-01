package com.nick1416.wormholetech.client.gui;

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

    private static final int PAD = 8, TAB_Y = 18, TAB_H = 18, GAP = 2;
    /** Only the clue map uses the larger tablet; the Guide and Repository keep their original size. */
    private int tabletW() {
        int desired = mainTab == 0 ? Math.max(264, Math.min(480, width - 16)) : 264;
        return Math.max(1, Math.min(desired, width - 4));
    }
    private int tabletH() {
        int desired = mainTab == 0 ? Math.max(196, Math.min(280, height - 16)) : 196;
        return Math.max(1, Math.min(desired, height - 4));
    }

    private static final int CONTENT_Y = TAB_Y + TAB_H + 5;
    private static final String[] MAIN_TABS = { "notes", "guide", "repository" };

    private static final int LINE_H = 9, PARA_GAP = 4, TEXT_PAD = 5;
    private int actualW, actualH;
    private float screenScale = 1f;
    private int layoutW = -1, layoutH = -1, layoutFontH = -1;
    private boolean layoutUnicode;
    private net.minecraft.client.gui.FontRenderer layoutFont;
    private static final boolean JEI = Loader.isModLoaded("jei");

    private NBTTagCompound data;
    private final RepositoryPanel repoPanel;
    private int mainTab;

    // Tab 0: Notes & Clues state
    private final ClueWebPanel clueWeb = new ClueWebPanel();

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
        if (this.mainTab == 2 && !this.data.getBoolean("RepoLinked")) this.mainTab = 0;
        markRepositoryViewed();
        this.clueWeb.setData(this.data);
        this.clueWeb.setActive(this.mainTab == 0);
        initGuidePages();
    }

    public void setData(NBTTagCompound knowledgeData) {
        this.data = knowledgeData != null ? knowledgeData.copy() : new NBTTagCompound();
        this.repoPanel.setData(this.data);
        this.clueWeb.setData(this.data);
        if (mainTab == 2 && !this.data.getBoolean("RepoLinked")) {
            mainTab = 0;
            clueWeb.setActive(true);
        }
        markRepositoryViewed();
        if (fontRenderer != null && !leaves.isEmpty()) repaginateKeepingPage();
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
                        new ItemStack(Registration.ITEM_NAQUADAH_REACTOR)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p4.title",
                new String[] {
                        "gui.wormholetech.tablet.p4.l1"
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
                        "gui.wormholetech.tablet.p6.l3"
                },
                new ItemStack[] {
                        new ItemStack(Registration.HIGH_ENERGY_REFINER),
                        new ItemStack(Registration.SILICON),
                        new ItemStack(Registration.TITANIUM_INGOT)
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
                        "gui.wormholetech.tablet.p8.l2",
                        "gui.wormholetech.tablet.p8.l3"
                },
                new ItemStack[] {
                        new ItemStack(Registration.NAQUADAH_CRYSTAL),
                        new ItemStack(Registration.WORMHOLE_PAD),
                        new ItemStack(Registration.WORMHOLE_LINKER)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p10.title",
                new String[] {
                        "gui.wormholetech.tablet.p10.aetherius",
                        "gui.wormholetech.tablet.p10.l2",
                        "gui.wormholetech.tablet.p10.l3"
                },
                new ItemStack[] {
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
        pages.add(new Page(
                "gui.wormholetech.tablet.p12.title",
                new String[] {
                        "gui.wormholetech.tablet.p12.l1",
                        "gui.wormholetech.tablet.p12.l2"
                },
                new ItemStack[] {
                        new ItemStack(Registration.DISRUPTOR),
                        new ItemStack(net.minecraft.init.Items.EMERALD)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p13.title",
                new String[] {
                        "gui.wormholetech.tablet.p13.l1",
                        "gui.wormholetech.tablet.p13.l2",
                        "gui.wormholetech.tablet.p13.l3"
                },
                new ItemStack[] {
                        new ItemStack(Registration.TIME_DILATED_CHIP),
                        new ItemStack(Registration.GATE_NETWORK_COMPUTER),
                        new ItemStack(Registration.QUANTUM_FIELD_MODULATOR)
                }));
        pages.add(new Page(
                "gui.wormholetech.tablet.p14.title",
                new String[] {
                        "gui.wormholetech.tablet.p14.l1",
                        "gui.wormholetech.tablet.p14.l2"
                },
                new ItemStack[] {
                        new ItemStack(net.minecraft.init.Items.EMERALD),
                        new ItemStack(Registration.RAW_XENOLITH),
                        new ItemStack(Registration.REPOSITORY)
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
            List<String> hints = new ArrayList<String>();
            for (String f : TabletTransmissions.IDS) {
                if (!TabletEchoes.audible(data, f)) continue;
                String hint = echoHint(f);
                if (!hints.contains(hint)) hints.add(hint);
            }
            for (String hint : hints) {
                lines.add(TextFormatting.AQUA + I18n.format("gui.wormholetech.tablet.echo.unidentified")
                        + TextFormatting.RESET + " — " + hint);
            }
            for (String f : new String[] { TabletEchoes.VESSEL_ECHO, TabletEchoes.TALVORA_ECHO }) {
                if (TabletEchoes.audible(data, f)) {
                    String hint = echoHint(f);
                    if (!hints.contains(hint)) hints.add(hint);
                    String line = TextFormatting.AQUA + I18n.format("gui.wormholetech.tablet.echo.unidentified")
                            + TextFormatting.RESET + " — " + hint;
                    if (!lines.contains(line)) lines.add(line);
                }
            }
            if (!hints.isEmpty()) lines.add(echoScanInstruction());
            return new Page(p.titleKey, lines.toArray(new String[0]), null);
        }
        if ("p8".equals(id) && TabletTransmissions.isUnlocked(data, p.titleKey)) {
            boolean known = data.getCompoundTag("Tech").getBoolean("derelict_address")
                    || data.getCompoundTag("Clues").getBoolean("guardian_encounter")
                    || data.getCompoundTag("Clues").getBoolean("derelict_arrival");
            List<String> filtered = new ArrayList<String>();
            for (String line : p.lines) {
                if ("gui.wormholetech.tablet.p8.l3".equals(line)) {
                    if (known) filtered.add(data.getCompoundTag("Tech").getBoolean("derelict_address")
                            || data.getCompoundTag("Clues").getBoolean("derelict_arrival")
                            ? "gui.wormholetech.tablet.p8.l3" : "gui.wormholetech.tablet.p8.guardian");
                } else filtered.add(line);
            }
            return new Page(p.titleKey, filtered.toArray(new String[0]), p.icons);
        }
        if ("p13".equals(id) && TabletTransmissions.isUnlocked(data, p.titleKey)) {
            boolean known = data.getCompoundTag("Tech").getBoolean("tal_vora_address")
                    || data.getCompoundTag("Addresses").getBoolean("tal_vora")
                    || data.getCompoundTag("Transmissions").getBoolean(TabletEchoes.TALVORA_ECHO);
            if (!known) {
                List<String> filtered = new ArrayList<String>(java.util.Arrays.asList(p.lines));
                filtered.remove("gui.wormholetech.tablet.p13.l1");
                return new Page(p.titleKey, filtered.toArray(new String[0]), p.icons);
            }
        }
        return TabletTransmissions.isUnlocked(data, p.titleKey) ? p : null;
    }

    private String echoHint(String f) {
        if (TabletEchoes.VESSEL_ECHO.equals(f) || TabletEchoes.TALVORA_ECHO.equals(f)
                || TabletEchoes.DISRUPTOR_ECHO.equals(f) || "p9".equals(f)
                        && TabletEchoes.audible(data, f)) {
            NBTTagList special = data.getTagList("EchoSources", 10);
            for (int i = 0; i < special.tagCount(); i++) {
                NBTTagCompound s = special.getCompoundTagAt(i);
                if (f.equals(s.getString("Fragment")) && s.getBoolean("Lingering"))
                    return I18n.format("gui.wormholetech.tablet.echo.hint." + f);
            }
        }
        NBTTagList sources = data.getTagList("EchoSources", 10);
        boolean built = false;
        for (int i = 0; i < sources.tagCount(); i++)
            if (f.equals(sources.getCompoundTagAt(i).getString("Fragment"))
                    && !sources.getCompoundTagAt(i).getBoolean("Lingering")) built = true;
        if (built) return I18n.format("gui.wormholetech.tablet.echo.built");
        if ("p11".equals(f) && mc != null && mc.player != null
                && mc.player.world.provider.getDimension() == data.getCompoundTag("EchoDims").getInteger("selvora"))
            return I18n.format("gui.wormholetech.tablet.echo.hint.selvora");
        if ("p6".equals(f) || "p7".equals(f))
            return I18n.format("gui.wormholetech.tablet.echo.hint." + f);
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

    // The Guide always lays out for its own panel, even when opened from another tab.
    private int guideW() { return Math.max(1, Math.min(264, width - 4)); }
    private int guideH() { return Math.max(1, Math.min(196, height - 4)); }
    private int guideTextW() { return Math.max(1, guideW() - 2 * PAD - 2 * TEXT_PAD); }
    private int lineH() { return Math.max(LINE_H, fontRenderer.FONT_HEIGHT); }

    private int left() { return (width - tabletW()) / 2; }
    private int top() { return (height - tabletH()) / 2; }
    private int contentX() { return left() + PAD; }
    private int contentY() { return top() + CONTENT_Y; }
    private int contentW() { return tabletW() - 2 * PAD; }
    private int contentH() { return tabletH() - CONTENT_Y - PAD; }
    private int tabCount() { return data != null && data.getBoolean("RepoLinked") ? 3 : 2; }
    private int tabW() {
        int n = tabCount();
        return (tabletW() - 2 * PAD - (n - 1) * GAP) / n;
    }
    private void markRepositoryViewed() {
        if (mainTab == 2 && data.getBoolean("RepoNew")) {
            data.removeTag("RepoNew");
            com.nick1416.wormholetech.mode.ModeNetwork.CHANNEL.sendToServer(
                new com.nick1416.wormholetech.knowledge.ClueViewMessage("@repository"));
        }
    }
    private int tabX(int i) { return left() + PAD + i * (tabW() + GAP); }

    private void clickSound() {
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Wraps every guide fragment and splits it over as many leaves as needed; icons go on its last leaf. */
    private void paginate() {
        leaves.clear();
        int wrapW = guideTextW();
        int lh = lineH();
        int panelH = guideH() - CONTENT_Y - PAD - 18;
        layoutW = guideW();
        layoutH = guideH();
        layoutFont = fontRenderer;
        layoutFontH = fontRenderer.FONT_HEIGHT;
        layoutUnicode = fontRenderer.getUnicodeFlag();

        for (int pi = 0; pi < pages.size(); pi++) {
            Page p = visiblePage(pages.get(pi));
            if (p == null) continue;
            String head = title(p, pi - 1);
            List<String> plainHead = TabletText.wrap(fontRenderer, head, wrapW);
            List<String> numberedHead = TabletText.wrap(fontRenderer, head + " (00 / 00)", wrapW);
            // Reserve a stable header whether or not the fragment spills onto further pages.
            int headCount = Math.max(1, Math.max(plainHead.size(), numberedHead.size()));
            int full = Math.max(lh, panelH - (4 + headCount * lh + 3) - 4);

            List<String> rows = new ArrayList<String>();
            for (int i = 0; i < p.lines.length; i++) {
                String line = p.lines[i];
                String text = line.startsWith("gui.wormholetech.") ? TextArgs.format(line) : line;
                if (i > 0 && !rows.isEmpty()) rows.add(null);
                rows.addAll(TabletText.wrap(fontRenderer, text, wrapW));
            }

            boolean icons = p.icons != null && p.icons.length > 0;
            List<int[]> positions = icons ? iconPositions(p, wrapW) : new ArrayList<int[]>();
            List<String> component = icons
                    ? TabletText.wrap(fontRenderer, I18n.format("gui.wormholetech.tablet.progression"), wrapW)
                    : new ArrayList<String>();
            int iconRows = positions.isEmpty() ? 0 : positions.get(positions.size() - 1)[1] + 1;
            int iconH = icons ? 4 + component.size() * lh + 2 + iconRows * 18 : 0;

            List<Leaf> mine = new ArrayList<Leaf>();
            Leaf cur = new Leaf(pi);
            int h = 0;
            for (String r : rows) {
                int rh = r == null ? PARA_GAP : lh;
                if (r == null && (cur.rows.isEmpty() || cur.rows.get(cur.rows.size() - 1) == null)) continue;
                if (h + rh > full) {
                    trimEnd(cur.rows);
                    if (!cur.rows.isEmpty()) mine.add(cur);
                    cur = new Leaf(pi);
                    h = 0;
                    if (r == null) continue;
                }
                cur.rows.add(r);
                h += rh;
            }
            trimEnd(cur.rows);
            h = heightOf(cur.rows);

            if (icons && h + iconH > full) {
                if (iconH <= full) {
                    Leaf extra = new Leaf(pi);
                    // Keep some preceding text with the components when it fits.
                    while (h + iconH > full && !cur.rows.isEmpty()) {
                        String r = cur.rows.remove(cur.rows.size() - 1);
                        extra.rows.add(0, r);
                        h = heightOf(cur.rows);
                    }
                    while (!extra.rows.isEmpty() && extra.rows.get(0) == null) extra.rows.remove(0);
                    trimEnd(cur.rows);
                    if (!cur.rows.isEmpty()) mine.add(cur);
                    cur = extra;
                } else {
                    // Extremely small panels: put components on a separate leaf cannot add space either;
                    // split the component rows across dedicated leaves below.
                    mine.add(cur);
                    cur = new Leaf(pi);
                }
            }
            if (icons && iconH > full) {
                int per = Math.max(1, (full - component.size() * lh - 6) / 18);
                for (int start = 0; start < positions.size();) {
                    int firstRow = positions.get(start)[1];
                    int end = start;
                    List<int[]> part = new ArrayList<int[]>();
                    while (end < positions.size() && positions.get(end)[1] < firstRow + per) {
                        int[] pos = positions.get(end);
                        part.add(new int[] {pos[0], pos[1] - firstRow, pos[2], pos[3]});
                        end++;
                    }
                    Leaf iconLeaf = start == 0 ? cur : new Leaf(pi);
                    iconLeaf.icons = true;
                    iconLeaf.positions = part;
                    iconLeaf.component = component;
                    iconLeaf.iconH = 4 + component.size() * lh + 2 + (part.get(part.size() - 1)[1] + 1) * 18;
                    mine.add(iconLeaf);
                    start = end;
                }
            } else {
                if (icons) {
                    cur.icons = true;
                    cur.positions = positions;
                    cur.component = component;
                    cur.iconH = iconH;
                }
                mine.add(cur);
            }
            for (int i = 0; i < mine.size(); i++) {
                Leaf leaf = mine.get(i);
                leaf.part = i;
                leaf.parts = mine.size();
                leaf.heading = mine.size() > 1
                        ? TabletText.wrap(fontRenderer, head + " (" + (i + 1) + " / " + mine.size() + ")", wrapW)
                        : plainHead;
                leaf.headerH = 4 + headCount * lh + 3;
            }
            leaves.addAll(mine);
        }
        if (page >= leaves.size()) page = Math.max(0, leaves.size() - 1);
        if (page < 0) page = 0;
    }

    private void trimEnd(List<String> rows) {
        while (!rows.isEmpty() && rows.get(rows.size() - 1) == null) rows.remove(rows.size() - 1);
    }

    private int heightOf(List<String> rows) {
        int h = 0;
        for (String r : rows) h += r == null ? PARA_GAP : lineH();
        return h;
    }

    /** Positions relative to the inner text area: x, row, icon index, whether an arrow precedes it. */
    private List<int[]> iconPositions(Page p, int w) {
        List<int[]> out = new ArrayList<int[]>();
        int x = 0, row = 0;
        int arrow = fontRenderer.getStringWidth(I18n.format("gui.wormholetech.tablet.arrow")) + 4;
        for (int i = 0; i < p.icons.length; i++) {
            int gap = i > 0 ? arrow : 0;
            if (x > 0 && x + gap + 16 > w) {
                row++;
                x = 0;
                gap = 0;
            }
            out.add(new int[] {x + gap, row, i, i > 0 && gap > 0 ? 1 : 0});
            x += gap + 16;
        }
        return out;
    }

    private void repaginateKeepingPage() {
        int current = -1, part = 0;
        if (page >= 0 && page < leaves.size()) {
            current = leaves.get(page).page;
            part = leaves.get(page).part;
        }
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

    private void ensureGuideLayout() {
        boolean changed = leaves.isEmpty() || layoutW != guideW() || layoutH != guideH()
                || layoutFont != fontRenderer || layoutUnicode != fontRenderer.getUnicodeFlag()
                || layoutFontH != fontRenderer.FONT_HEIGHT;
        if (!changed && page >= 0 && page < leaves.size()) {
            int max = guideTextW();
            Leaf leaf = leaves.get(page);
            for (String r : leaf.rows)
                if (r != null && fontRenderer.getStringWidth(r) > max) { changed = true; break; }
        }
        if (changed) repaginateKeepingPage();
    }

    @Override
    public void setWorldAndResolution(net.minecraft.client.Minecraft minecraft, int w, int h) {
        actualW = w;
        actualH = h;
        super.setWorldAndResolution(minecraft, w, h);
    }

    @Override
    public void initGui() {
        if (actualW == 0 || actualH == 0) {
            actualW = width;
            actualH = height;
        }
        // Minecraft normally exposes at least 320x240 GUI pixels. Scale down only in smaller windows.
        screenScale = Math.min(1f, Math.min(Math.max(1, actualW) / 268f, Math.max(1, actualH) / 200f));
        if (screenScale < 1f) {
            width = Math.max(268, (int) Math.floor(actualW / screenScale));
            height = Math.max(200, (int) Math.floor(actualH / screenScale));
        } else {
            width = actualW;
            height = actualH;
        }
        repaginateKeepingPage();
        buttonList.clear();
    }

    private int virtual(int v) {
        return screenScale == 1f ? v : (int) Math.floor(v / screenScale);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        if (screenScale < 1f) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(screenScale, screenScale, 1f);
        }
        TabletText.screenScale = screenScale;
        try {
            drawTablet(virtual(mx), virtual(my), pt);
        } finally {
            TabletText.screenScale = 1f;
            if (screenScale < 1f) GlStateManager.popMatrix();
        }
    }

    private void drawTablet(int mx, int my, float pt) {
        hoveredIcon = ItemStack.EMPTY;

        int x = left(), y = top(), inner = tabletW() - 2 * PAD;
        // Sleek dark-metallic Digital Tablet bezel + glowing cyan accent border
        drawRect(x - 2, y - 2, x + tabletW() + 2, y + tabletH() + 2, 0xFF1A2530);
        drawRect(x - 1, y - 1, x + tabletW() + 1, y + tabletH() + 1, 0xFF46C8BE);
        drawRect(x, y, x + tabletW(), y + tabletH(), 0xF20D141C);

        // Header title
        RepositoryPanel.fitCentered(fontRenderer, I18n.format("item.wormholetech.ancient_tablet.name"), x + tabletW() / 2, y + 6, inner, 0x7FF0E6);

        // Repository appears only after this player has unlocked it.
        int ty = y + TAB_Y;
        int tabs = tabCount();
        for (int i = 0; i < tabs; i++) {
            int tx = tabX(i);
            int tw = i == tabs - 1 ? x + tabletW() - PAD - tx : tabW();
            boolean sel = i == mainTab;
            boolean hover = !sel && mx >= tx && mx < tx + tw && my >= ty && my < ty + TAB_H;
            drawRect(tx, ty, tx + tw, ty + TAB_H, sel ? 0xFF46C8BE : 0xFF283440);
            drawRect(tx + 1, ty + 1, tx + tw - 1, ty + TAB_H - (sel ? 0 : 1),
                    sel ? 0xFF16343B : hover ? 0xFF2E3F4E : 0xFF18222C);
            String label = I18n.format("gui.wormholetech.tablet.tab." + MAIN_TABS[i]);
            RepositoryPanel.fitCentered(fontRenderer, label, tx + tw / 2, ty + 5, tw - 6,
                    sel ? 0x7FF0E6 : (hover ? 0xFFFFFF : 0xB4C2CC));
            if (i == 2 && data.getBoolean("RepoNew")) drawRect(tx + tw - 6, ty + 3, tx + tw - 3, ty + 6, 0xFFFFD45C);
            if (i == 0 && clueWeb.hasNew()) drawRect(tx + tw - 6, ty + 3, tx + tw - 3, ty + 6, 0xFFFFD45C);
        }
        drawRect(x + PAD, ty + TAB_H, x + tabletW() - PAD, ty + TAB_H + 1, 0xFF46C8BE);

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
            List<String> tip = new ArrayList<String>();
            int max = Math.max(1, Math.min(180, tabletW() - 2 * PAD - 12));
            for (String line : getItemToolTip(hoveredIcon))
                tip.addAll(TabletText.wrap(fontRenderer, line, max));
            if (JEI) tip.addAll(TabletText.wrap(fontRenderer,
                    TextFormatting.GRAY + I18n.format("gui.wormholetech.tablet.jei_hint"), max));
            drawHoveringText(tip, mx, my);
        }
    }

    private void drawNotesTab(int cx, int cy, int cw, int ch, int mx, int my) {
        clueWeb.layout(cx, cy, cw, ch);
        clueWeb.draw(mc, fontRenderer, mx, my);
    }

    private void drawGuideTab(int cx, int cy, int cw, int ch, int mx, int my) {
        ensureGuideLayout();
        if (leaves.isEmpty()) return;
        Leaf leaf = leaves.get(page);
        Page p = pages.get(leaf.page);
        int tx = cx + TEXT_PAD;
        int tw = cw - 2 * TEXT_PAD;
        int lh = lineH();

        drawRect(cx, cy, cx + cw, cy + ch - 18, 0xFF0A1118);
        TabletText.clip(mc, cx + 1, cy + 1, cw - 2, ch - 20);
        try {
            for (int i = 0; i < leaf.heading.size(); i++)
                fontRenderer.drawString(leaf.heading.get(i), tx, cy + 4 + i * lh, 0x7FF0E6);

            int y = cy + leaf.headerH;
            for (String r : leaf.rows) {
                if (r == null) { y += PARA_GAP; continue; }
                fontRenderer.drawString(r, tx, y, 0xD4E0E8);
                y += lh;
            }

            if (leaf.icons) {
                int iy = cy + ch - 18 - 2 - leaf.iconH + 4;
                for (String c : leaf.component) {
                    fontRenderer.drawString(c, tx, iy, 0x70B4AE);
                    iy += lh;
                }
                iy += 2;
                RenderHelper.enableGUIStandardItemLighting();
                String arrow = I18n.format("gui.wormholetech.tablet.arrow");
                int arrowW = fontRenderer.getStringWidth(arrow) + 4;
                for (int[] pos : leaf.positions) {
                    int ix = tx + pos[0], yy = iy + pos[1] * 18;
                    ItemStack icon = p.icons[pos[2]];
                    if (mx >= tx && mx < tx + tw && mx >= ix && mx < ix + 16 && my >= yy && my < yy + 16)
                        hoveredIcon = icon;
                    if (pos[3] != 0) {
                        RenderHelper.disableStandardItemLighting();
                        GlStateManager.disableLighting();
                        fontRenderer.drawString(arrow, ix - arrowW + 2, yy + 4, 0x7FF0E6);
                        RenderHelper.enableGUIStandardItemLighting();
                    }
                    GlStateManager.color(1, 1, 1, 1);
                    itemRender.renderItemAndEffectIntoGUI(icon, ix, yy);
                }
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }

        // Footer bar with Prev / Page X of Y / Next
        int fy = cy + ch - 15;
        int btnW = Math.min(54, Math.max(1, cw / 3)), btnH = 14;
        boolean canPrev = leaves.size() > 1;
        boolean canNext = leaves.size() > 1;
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
        if (!data.getBoolean("RepoLinked")) return;
        // Keep the standalone Repository unchanged; inset the panel used inside the tablet.
        drawRect(cx, cy, cx + cw, cy + ch, 0xFF0A1118);
        repoPanel.draw(mc, fontRenderer, cx + 4, cy + 2, cw - 8, ch - 5, mx, my);
    }

    /** Separate method so JEI classes are only touched when JEI is present. */
    private static void openJei(ItemStack stack, boolean uses) {
        com.nick1416.wormholetech.jei.WormholeJeiPlugin.showRecipes(stack, uses);
    }

    private void turnPage(int delta) {
        if (leaves.size() > 1) page = Math.floorMod(page + delta, leaves.size());
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        mx = virtual(mx);
        my = virtual(my);
        if (mainTab == 1 && JEI && !hoveredIcon.isEmpty() && (button == 0 || button == 1)) {
            openJei(hoveredIcon, button == 1);
            return;
        }

        // Top main tabs
        if (button == 0) {
            int ty = top() + TAB_Y;
            int tabs = tabCount();
            for (int i = 0; i < tabs; i++) {
                int tx = tabX(i);
                int tw = i == tabs - 1 ? left() + tabletW() - PAD - tx : tabW();
                if (mx >= tx && mx < tx + tw && my >= ty && my < ty + TAB_H && mainTab != i) {
                    clueWeb.cancel();
                    mainTab = i;
                    markRepositoryViewed();
                    clueWeb.setActive(mainTab == 0);
                    ensureGuideLayout();
                    // Rebuild cached text for the selected tab's panel.
                    if (mainTab == 1) repaginateKeepingPage();
                    clickSound();
                    return;
                }
            }
        }

        int cx = contentX(), cy = contentY(), cw = contentW(), ch = contentH();
        if (mainTab == 0) {
            clueWeb.layout(cx, cy, cw, ch);
            if (clueWeb.click(mc, mx, my, button)) return;
        } else if (mainTab == 1 && button == 0) {
            ensureGuideLayout();
            int fy = cy + ch - 15, btnW = Math.min(54, Math.max(1, cw / 3)), btnH = 14;
            if (leaves.size() > 1 && mx >= cx && mx < cx + btnW && my >= fy && my < fy + btnH) {
                turnPage(-1);
                clickSound();
                return;
            }
            if (leaves.size() > 1 && mx >= cx + cw - btnW && mx < cx + cw && my >= fy && my < fy + btnH) {
                turnPage(1);
                clickSound();
                return;
            }
        } else if (mainTab == 2 && data.getBoolean("RepoLinked")) {
            repoPanel.mouseClicked(mc, fontRenderer, cx + 4, cy + 2, cw - 8, ch - 5, mx, my, button);
            return;
        }

        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        mx = virtual(mx);
        my = virtual(my);
        if (mainTab == 0 && button == 0) clueWeb.drag(mx, my);
        else super.mouseClickMove(mx, my, button, time);
    }

    @Override
    protected void mouseReleased(int mx, int my, int button) {
        mx = virtual(mx);
        my = virtual(my);
        if (mainTab == 0 && clueWeb.release(mx, my, button)) clickSound();
        super.mouseReleased(mx, my, button);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d == 0) return;
        if (mainTab == 0) {
            clueWeb.layout(contentX(), contentY(), contentW(), contentH());
            int mx = Mouse.getEventX() * width / Math.max(1, mc.displayWidth);
            int my = height - Mouse.getEventY() * height / Math.max(1, mc.displayHeight) - 1;
            clueWeb.wheel(d, mx, my);
        } else if (mainTab == 1) {
            ensureGuideLayout();
            turnPage(d > 0 ? -1 : 1);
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
            if (keyCode == Keyboard.KEY_LEFT && leaves.size() > 1) { turnPage(-1); clickSound(); return; }
            if (keyCode == Keyboard.KEY_RIGHT && leaves.size() > 1) { turnPage(1); clickSound(); return; }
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
        if (!TabletTransmissions.isUnlocked(data, p.titleKey)) return "";
        return "Fragment " + ROMAN[index] + t.substring(dash);
    }

    private static final class Leaf {
        final int page; int part, parts; boolean icons;
        int headerH, iconH;
        List<String> heading = new ArrayList<String>();
        List<String> component = new ArrayList<String>();
        List<int[]> positions = new ArrayList<int[]>();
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
