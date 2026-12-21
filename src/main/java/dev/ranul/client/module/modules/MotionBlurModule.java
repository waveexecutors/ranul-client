package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.Framebuffer;

/**
 * Motion Blur V3: keeps a running average of the last frames in a GPU framebuffer (accum = accum*a + frame*(1-a)),
 * then shows the average. No pixel copies and no CPU work, the blend weight scales with frame time so it looks
 * the same at 60 or 300 FPS.
 */
public class MotionBlurModule extends Module {
    private Framebuffer accum;
    private boolean have;
    private long last;

    public MotionBlurModule() {
        super("Motion Blur", "Smooth camera blending (V3). Subtle values keep vision sharp", false, false, 0, 0);
        group = "1.7 Visuals";
        slider("Strength", 0.5f, 0.05f, 0.9f, 0.01f);
    }

    @Override public void onDisable() { release(); }

    private void release() {
        if (accum != null) { accum.deleteFramebuffer(); accum = null; }
        have = false;
        last = 0;
    }

    private void quad(int w, int h, int tex, float alpha, boolean blend) {
        GlStateManager.bindTexture(tex);
        if (blend) { GlStateManager.enableBlend(); GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0); } else GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, alpha);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(0, 0, 0).tex(0, 0).endVertex();
        wr.pos(w, 0, 0).tex(1, 0).endVertex();
        wr.pos(w, h, 0).tex(1, 1).endVertex();
        wr.pos(0, h, 0).tex(0, 1).endVertex();
        t.draw();
    }

    /** Called after the world is drawn and before the HUD. */
    public void apply() {
        if (!enabled || mc.thePlayer == null || mc.currentScreen != null) { have = false; last = 0; return; }
        Framebuffer main = mc.getFramebuffer();
        int w = main.framebufferTextureWidth, h = main.framebufferTextureHeight;
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : (now - last) / 1.0e9f;
        last = now;
        dt = Math.max(0.0005f, Math.min(0.1f, dt));

        if (accum == null || accum.framebufferTextureWidth != w || accum.framebufferTextureHeight != h) {
            if (accum != null) accum.deleteFramebuffer();
            accum = new Framebuffer(w, h, false);
            accum.setFramebufferFilter(9729);
            have = false;
        }
        float keep = (float) Math.pow(f("Strength"), dt * 60f); // weight of the history this frame

        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0, w, 0, h, -1, 1);
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();

        accum.bindFramebuffer(true);
        if (!have) { quad(w, h, main.framebufferTexture, 1f, false); have = true; }
        else quad(w, h, main.framebufferTexture, 1f - keep, true);

        main.bindFramebuffer(true);
        quad(w, h, accum.framebufferTexture, 1f, false);

        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
