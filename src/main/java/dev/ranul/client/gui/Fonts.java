package dev.ranul.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * Arial-style UI font. Uses the bundled Liberation Sans (metric-compatible with Arial, SIL OFL) rendered into a glyph
 * atlas at start-up. Falls back to the vanilla font if AWT fonts are unavailable.
 */
public final class Fonts {
    private static final int SIZE = 32, CELL = 40, COLS = 16, ROWS = 14, PAD = 3, BASE = 31;
    private static final float PX = 8.8f;          // em size in GUI units
    private static final float S = PX / SIZE;
    private static final float[] ADV = new float[256];
    private static ResourceLocation tex;
    private static boolean ready, failed;

    private static void init() {
        if (ready || failed) return;
        try {
            InputStream in = Fonts.class.getResourceAsStream("/assets/ranul/fonts/ranul.ttf");
            Font base = in != null ? Font.createFont(Font.TRUETYPE_FONT, in) : new Font("Arial", Font.PLAIN, SIZE);
            Font f = base.deriveFont(Font.PLAIN, (float) SIZE);
            BufferedImage img = new BufferedImage(CELL * COLS, CELL * ROWS, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(f);
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            for (int c = 32; c < 256; c++) {
                int idx = c - 32;
                g.drawString(String.valueOf((char) c), (idx % COLS) * CELL + PAD, (idx / COLS) * CELL + BASE);
                ADV[c] = fm.charWidth(c);
            }
            g.dispose();
            tex = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("ranul_font", new DynamicTexture(img));
            ready = true;
        } catch (Throwable t) {
            failed = true;
            dev.ranul.client.RanulClient.LOG.warn("Custom font unavailable, using the vanilla font", t);
        }
    }

    private static int glyph(char ch) { return (ch < 32 || ch > 255) ? '?' : ch; }

    public static float charWidth(char ch) {
        init();
        return ready ? ADV[glyph(ch)] * S : Minecraft.getMinecraft().fontRendererObj.getCharWidth(ch);
    }

    public static int width(String s) {
        init();
        if (!ready) return Minecraft.getMinecraft().fontRendererObj.getStringWidth(s);
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += ADV[glyph(s.charAt(i))] * S;
        return Math.round(w);
    }

    public static String trim(String s, int maxW) {
        init();
        if (!ready) return Minecraft.getMinecraft().fontRendererObj.trimStringToWidth(s, maxW);
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += ADV[glyph(s.charAt(i))] * S;
            if (w > maxW) return s.substring(0, i);
        }
        return s;
    }

    /** Draws text with its top at y (same placement as the vanilla font) and a soft shadow. */
    public static void draw(String s, float x, float y, int argb, boolean shadow) {
        init();
        if (!ready) {
            Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(s, x, y, argb);
            return;
        }
        if ((argb >>> 24) == 0) argb |= 0xFF000000;
        if (shadow) pass(s, x + 0.7f, y + 0.7f, (argb & 0xFF000000) | ((argb & 0xFCFCFC) >> 2));
        pass(s, x, y, argb);
    }

    private static void pass(String s, float x, float y, int c) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, ((c >>> 24) & 255) / 255f);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        float cx = x, top = y + 7.2f - BASE * S, tw = CELL * COLS, th = CELL * ROWS, inset = 0.5f;
        for (int i = 0; i < s.length(); i++) {
            int g = glyph(s.charAt(i)), idx = g - 32;
            float u0 = ((idx % COLS) * CELL + inset) / tw, u1 = ((idx % COLS) * CELL + CELL - inset) / tw;
            float v0 = ((idx / COLS) * CELL + inset) / th, v1 = ((idx / COLS) * CELL + CELL - inset) / th;
            float qx = cx - PAD * S;
            wr.pos(qx, top + CELL * S, 0).tex(u0, v1).endVertex();
            wr.pos(qx + CELL * S, top + CELL * S, 0).tex(u1, v1).endVertex();
            wr.pos(qx + CELL * S, top, 0).tex(u1, v0).endVertex();
            wr.pos(qx, top, 0).tex(u0, v0).endVertex();
            cx += ADV[g] * S;
        }
        t.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private Fonts() {}
}
