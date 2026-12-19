package dev.ranul.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** 2D drawing helpers: rounded rectangles, glass panels, logos. */
public final class Draw {
    public static final ResourceLocation LOGO = new ResourceLocation("ranul", "textures/gui/logo.png");
    public static final ResourceLocation LOGO_PLUS = new ResourceLocation("ranul", "textures/gui/logo_plus.png");
    public static final ResourceLocation BG = new ResourceLocation("ranul", "textures/gui/background.png");
    public static final int ACCENT = 0xFF14D2;

    private static final int SEG = 8;

    private Draw() {}

    private static void color(int c) {
        GlStateManager.color(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, ((c >>> 24) & 255) / 255f);
    }

    private static void begin() {
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha(); // vanilla alpha test would discard very faint glass
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    private static void end() {
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static void rect(float x, float y, float w, float h, int c) {
        begin();
        color(c);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y + h);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x, y);
        GL11.glEnd();
        end();
    }

    public static void gradient(float x, float y, float w, float h, int top, int bottom) {
        begin();
        GlStateManager.shadeModel(7425);
        GL11.glBegin(GL11.GL_QUADS);
        vcolor(bottom);
        GL11.glVertex2f(x, y + h);
        GL11.glVertex2f(x + w, y + h);
        vcolor(top);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x, y);
        GL11.glEnd();
        GlStateManager.shadeModel(7424);
        end();
    }

    private static void vcolor(int c) {
        GL11.glColor4f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, ((c >>> 24) & 255) / 255f);
    }

    private static void shape(float x, float y, float w, float h, float r, int mode) {
        r = Math.max(0f, Math.min(r, Math.min(w, h) / 2f));
        float[][] corners = {
                {x + w - r, y + r, -90}, {x + w - r, y + h - r, 0}, {x + r, y + h - r, 90}, {x + r, y + r, 180}
        };
        GL11.glBegin(mode);
        if (mode == GL11.GL_TRIANGLE_FAN) GL11.glVertex2f(x + w / 2f, y + h / 2f);
        for (float[] c : corners) {
            for (int i = 0; i <= SEG; i++) {
                double a = Math.toRadians(c[2] + 90.0 * i / SEG);
                GL11.glVertex2f((float) (c[0] + Math.cos(a) * r), (float) (c[1] + Math.sin(a) * r));
            }
        }
        if (mode == GL11.GL_TRIANGLE_FAN) {
            GL11.glVertex2f(corners[0][0], corners[0][1] - r);
        }
        GL11.glEnd();
    }

    public static void roundRect(float x, float y, float w, float h, float r, int c) {
        begin();
        color(c);
        shape(x, y, w, h, r, GL11.GL_TRIANGLE_FAN);
        end();
    }

    public static void roundOutline(float x, float y, float w, float h, float r, int c, float lw) {
        begin();
        color(c);
        GL11.glLineWidth(lw);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        shape(x, y, w, h, r, GL11.GL_LINE_LOOP);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        end();
    }

    public static void circle(float cx, float cy, float r, int c) {
        roundRect(cx - r, cy - r, r * 2, r * 2, r, c);
    }

    /** Frosted-glass panel. hover is 0..1, accent is 0 for none or an RGB tint. */
    public static void glass(float x, float y, float w, float h, float r, float hover, int accent) {
        int a = 0x26 + (int) (0x22 * hover);
        roundRect(x, y, w, h, r, (a << 24) | 0xFFFFFF);
        if (accent != 0) roundRect(x, y, w, h, r, (0x66 << 24) | (accent & 0xFFFFFF));
        roundRect(x + 1, y + 1, w - 2, h * 0.45f, Math.max(1f, r - 1), 0x14FFFFFF);
        roundOutline(x, y, w, h, r, ((0x70 + (int) (0x60 * hover)) << 24) | 0xFFFFFF, 1.2f);
    }

    /** Four-point sparkle, matches the stars in the logo. */
    public static void sparkle(float cx, float cy, float size, int c) {
        begin();
        color(c);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(cx, cy);
        for (int i = 0; i <= 8; i++) {
            double a = Math.toRadians(i * 45.0 - 90.0);
            float rad = (i % 2 == 0) ? size : size * 0.28f;
            GL11.glVertex2f((float) (cx + Math.cos(a) * rad), (float) (cy + Math.sin(a) * rad));
        }
        GL11.glEnd();
        end();
    }

    /** Ring sector between radii r0 and r1, angles in degrees (0 = +x, clockwise on screen). */
    public static void ringSector(float cx, float cy, float r0, float r1, float a0, float a1, int c) {
        begin();
        color(c);
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(a0 + (a1 - a0) * i / steps);
            GL11.glVertex2f((float) (cx + Math.cos(a) * r0), (float) (cy + Math.sin(a) * r0));
            GL11.glVertex2f((float) (cx + Math.cos(a) * r1), (float) (cy + Math.sin(a) * r1));
        }
        GL11.glEnd();
        end();
    }

    public static void smiley(float cx, float cy, float r, int c) {
        circle(cx, cy, r, c);
        circle(cx - r * 0.35f, cy - r * 0.2f, r * 0.12f, 0xFF140A1E);
        circle(cx + r * 0.35f, cy - r * 0.2f, r * 0.12f, 0xFF140A1E);
        begin();
        color(0xFF140A1E);
        GL11.glLineWidth(2f);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (int i = 0; i <= 10; i++) {
            double a = Math.toRadians(25 + 130.0 * i / 10);
            GL11.glVertex2f((float) (cx + Math.cos(a) * r * 0.55), (float) (cy + Math.sin(a) * r * 0.5 + r * 0.05));
        }
        GL11.glEnd();
        end();
    }

    private static void quad(float x, float y, float w, float h) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(x, y + h, 0).tex(0, 1).endVertex();
        wr.pos(x + w, y + h, 0).tex(1, 1).endVertex();
        wr.pos(x + w, y, 0).tex(1, 0).endVertex();
        wr.pos(x, y, 0).tex(0, 0).endVertex();
        t.draw();
    }

    public static void image(ResourceLocation tex, float x, float y, float w, float h, int argb) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        color(argb);
        quad(x, y, w, h);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** Blurred night-sky menu background with a tiny mouse parallax and a dark vignette. */
    public static void background(int w, int h, int mx, int my) {
        float px = -(mx - w / 2f) / w * 14f, py = -(my - h / 2f) / h * 8f;
        image(BG, -16 + px, -9 + py, w + 32, h + 18, 0xFFFFFFFF);
        rect(0, 0, w, h, 0x59000000);
        gradient(0, 0, w, h, 0x00000000, 0xB0000000);
    }

    public static void text(String s, float x, float y, int c) {
        Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(s, x, y, (c >>> 24) == 0 ? (c | 0xFF000000) : c);
    }

    public static void centered(String s, float cx, float y, int c) {
        FontRenderer fr = Minecraft.getMinecraft().fontRendererObj;
        fr.drawStringWithShadow(s, cx - fr.getStringWidth(s) / 2f, y, c | 0xFF000000);
    }

    /** Upper-case, letter-spaced text like Lunar's buttons. */
    public static void spaced(String s, float cx, float y, int c) {
        FontRenderer fr = Minecraft.getMinecraft().fontRendererObj;
        s = s.toUpperCase();
        float w = -1;
        for (char ch : s.toCharArray()) w += fr.getCharWidth(ch) + 1;
        float x = cx - w / 2f;
        for (char ch : s.toCharArray()) {
            fr.drawStringWithShadow(String.valueOf(ch), x, y, c | 0xFF000000);
            x += fr.getCharWidth(ch) + 1;
        }
    }

    public static void scissor(float x, float y, float w, float h) {
        Minecraft mc = Minecraft.getMinecraft();
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (x * f), (int) (mc.displayHeight - (y + h) * f), Math.max(0, (int) (w * f)), Math.max(0, (int) (h * f)));
    }

    public static void scissorOff() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }

    public static void panel(float x, float y, float w, float h) {
        roundRect(x, y, w, h, 6, 0xF2121216);
        roundOutline(x, y, w, h, 6, 0xFF2A2A30, 1f);
    }

    public static void flat(float x, float y, float w, float h, int fill) {
        roundRect(x, y, w, h, 3, fill);
        roundOutline(x, y, w, h, 3, 0xFF3C3C44, 1f);
    }

    public static void centeredScaled(String s, float cx, float y, float scale, int c) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, y, 0);
        GlStateManager.scale(scale, scale, 1f);
        centered(s, 0, 0, c);
        GlStateManager.popMatrix();
    }
}
