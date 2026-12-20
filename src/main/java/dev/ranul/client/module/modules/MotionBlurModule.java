package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.nio.ByteBuffer;

/**
 * Motion Blur V3: accumulates the previous frame under the current one. The blend weight is frame-rate independent
 * and, in adaptive mode, only rises while the camera is turning, so a still view stays perfectly sharp.
 */
public class MotionBlurModule extends Module {
    private int tex, tw, th;
    private boolean have;
    private float prevYaw, prevPitch, smooth;
    private long last;

    public MotionBlurModule() {
        super("Motion Blur", "Smooth camera blending (V3). Subtle values keep vision sharp", false, false, 0, 0);
        slider("Strength", 0.35f, 0.05f, 0.85f, 0.01f);
        toggle("Adaptive (blur only when turning)", true);
    }

    @Override public void onDisable() { release(); }

    private void release() {
        if (tex != 0) { GL11.glDeleteTextures(tex); tex = 0; }
        have = false;
        last = 0;
    }

    /** Called right after the world is drawn and before the HUD. */
    public void apply() {
        if (!enabled || mc.thePlayer == null || mc.currentScreen != null) { have = false; last = 0; return; }
        int w = mc.displayWidth, h = mc.displayHeight;
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : (now - last) / 1.0e9f;
        last = now;
        dt = Math.max(0.001f, Math.min(0.1f, dt));

        float dy = MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw - prevYaw);
        float dp = mc.thePlayer.rotationPitch - prevPitch;
        prevYaw = mc.thePlayer.rotationYaw;
        prevPitch = mc.thePlayer.rotationPitch;

        float s = f("Strength");
        if (b("Adaptive (blur only when turning)")) {
            float target = Math.min(1f, (Math.abs(dy) + Math.abs(dp)) / 3f);
            smooth += (target - smooth) * 0.35f;
            s *= smooth;
        }

        if (tex == 0 || w != tw || h != th) {
            if (tex != 0) GL11.glDeleteTextures(tex);
            tex = GL11.glGenTextures();
            GlStateManager.bindTexture(tex);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, w, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            tw = w; th = h;
            have = false;
        }

        if (have && s > 0.01f) {
            float a = (float) Math.pow(s, dt * 60f); // same look at any frame rate
            GlStateManager.matrixMode(5889);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            GlStateManager.ortho(0, w, h, 0, -1, 1);
            GlStateManager.matrixMode(5888);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            GlStateManager.disableDepth();
            GlStateManager.disableLighting();
            GlStateManager.disableAlpha();
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.bindTexture(tex);
            GlStateManager.color(1f, 1f, 1f, a);
            Tessellator t = Tessellator.getInstance();
            WorldRenderer wr = t.getWorldRenderer();
            wr.begin(7, DefaultVertexFormats.POSITION_TEX);
            wr.pos(0, h, 0).tex(0, 0).endVertex();
            wr.pos(w, h, 0).tex(1, 0).endVertex();
            wr.pos(w, 0, 0).tex(1, 1).endVertex();
            wr.pos(0, 0, 0).tex(0, 1).endVertex();
            t.draw();
            GlStateManager.matrixMode(5889);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
            GlStateManager.popMatrix();
            GlStateManager.enableDepth();
            GlStateManager.enableAlpha();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }

        GlStateManager.bindTexture(tex);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        have = true;
    }
}
