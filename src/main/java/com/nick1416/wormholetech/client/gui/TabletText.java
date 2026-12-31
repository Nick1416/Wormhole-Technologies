package com.nick1416.wormholetech.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** Shared text layout for all Digital Tablet tabs, in GUI coordinates. */
@SideOnly(Side.CLIENT)
final class TabletText {
    private TabletText() {}
    static float screenScale = 1f;

    static List<String> wrap(FontRenderer fr, String text, int width) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        int max = Math.max(1, width);
        text = text.replace("\r\n", "\n").replace('\r', '\n');
        String format = "";
        String[] paragraphs = text.split("\n", -1);
        for (String paragraph : paragraphs) {
            String source = format + paragraph;
            if (paragraph.isEmpty()) {
                out.add("");
                continue;
            }
            for (String line : fr.listFormattedStringToWidth(source, max)) {
                String rest = line;
                while (fr.getStringWidth(rest) > max) {
                    int start = 0;
                    // Skip leading formatting inherited from the previous line.
                    while (start + 1 < rest.length() && rest.charAt(start) == '\u00a7') start += 2;
                    int end = start, space = -1;
                    while (end < rest.length()) {
                        int next = end + 1;
                        if (rest.charAt(end) == '\u00a7' && next < rest.length()) next++;
                        if (Character.isHighSurrogate(rest.charAt(end)) && next < rest.length()
                                && Character.isLowSurrogate(rest.charAt(next))) next++;
                        if (fr.getStringWidth(rest.substring(0, next)) > max && end > start) break;
                        if (rest.charAt(end) == ' ') space = end;
                        end = next;
                    }
                    if (end >= rest.length()) break;
                    int cut = space > start ? space : end;
                    String part = rest.substring(0, cut);
                    out.add(part);
                    String inherited = FontRenderer.getFormatFromString(part);
                    int resume = cut;
                    while (resume < rest.length() && rest.charAt(resume) == ' ') resume++;
                    boolean finished = resume >= rest.length();
                    rest = inherited + rest.substring(resume);
                    if (finished) break;
                }
                out.add(rest);
            }
            format = FontRenderer.getFormatFromString(source);
        }
        return out;
    }

    /** Scissoring uses framebuffer pixels, independent of the OpenGL transform. */
    static void clip(Minecraft mc, int x, int y, int w, int h) {
        double k = new ScaledResolution(mc).getScaleFactor() * (double) screenScale;
        int x0 = (int) Math.ceil(x * k), x1 = (int) Math.floor((x + Math.max(0, w)) * k);
        int y0 = (int) Math.ceil(y * k), y1 = (int) Math.floor((y + Math.max(0, h)) * k);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x0, mc.displayHeight - y1, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
    }
}
