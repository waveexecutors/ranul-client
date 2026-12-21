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
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/** Second font: a line-icon font in the Icons8 style (emote, shirt, gear, eye, ...), drawn from a glyph atlas. */
public final class Icons {
    public static final String[] NAMES = {"emote", "shirt", "gear", "eye", "help", "search", "mods", "perf", "controls", "close", "check", "edit", "plus"};
    private static final int CELL = 96, COLS = 8, SIZE = 84;
    private static ResourceLocation tex;
    private static boolean ready, failed;

    private static void init() {
        if (ready || failed) return;
        try {
            InputStream in = Icons.class.getResourceAsStream("/assets/ranul/fonts/ranul_icons.ttf");
            Font f = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(Font.PLAIN, (float) SIZE);
            BufferedImage img = new BufferedImage(CELL * COLS, CELL * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setFont(f);
            g.setColor(Color.WHITE);
            for (int i = 0; i < NAMES.length; i++) {
                g.drawString(String.valueOf((char) (0xE000 + i)), (i % COLS) * CELL + 6, (i / COLS) * CELL + 6 + (int) (SIZE * 0.88f));
            }
            g.dispose();
            tex = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("ranul_icons", new DynamicTexture(img));
            ready = true;
        } catch (Throwable t) {
            failed = true;
            dev.ranul.client.RanulClient.LOG.warn("Icon font unavailable", t);
        }
    }

    /** Draws an icon centred at cx, cy with the given size in GUI units. */
    public static void draw(String name, float cx, float cy, float size, int argb) {
        init();
        if (!ready) return;
        int idx = -1;
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) idx = i;
        if (idx < 0) return;
        float q = size * CELL / (float) SIZE; // whole cell, em box is SIZE px of it
        float x = cx - q / 2f - 0f, y = cy - q / 2f;
        float tw = CELL * COLS, th = CELL * 2;
        float u0 = (idx % COLS) * CELL / tw, u1 = u0 + CELL / tw, v0 = (idx / COLS) * CELL / th, v1 = v0 + CELL / th;
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        if ((argb >>> 24) == 0) argb |= 0xFF000000;
        GlStateManager.color(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, ((argb >>> 24) & 255) / 255f);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(x, y + q, 0).tex(u0, v1).endVertex();
        wr.pos(x + q, y + q, 0).tex(u1, v1).endVertex();
        wr.pos(x + q, y, 0).tex(u1, v0).endVertex();
        wr.pos(x, y, 0).tex(u0, v0).endVertex();
        t.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private Icons() {}
}
