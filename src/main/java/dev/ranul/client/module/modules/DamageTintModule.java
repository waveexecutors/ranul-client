package dev.ranul.client.module.modules;

import dev.ranul.client.RanulClient;
import dev.ranul.client.module.Module;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Field;
import java.nio.FloatBuffer;
import java.util.HashSet;
import java.util.Set;

/** Damage Tint: coloured screen flash when you are hurt. Hit Color: custom flash colour on hurt players. */
public class DamageTintModule extends Module {
    private final Set<Object> installed = new HashSet<Object>();
    private final FloatBuffer buf = BufferUtils.createFloatBuffer(4);

    public DamageTintModule() {
        super("Damage Tint & Hit Color", "Screen tint when hurt and a custom hit flash colour on players", false, false, 0, 0);
        group = "1.7 Visuals";
        toggle("Screen tint", true);
        color("Tint colour", 0);
        slider("Tint opacity", 0.45f, 0.1f, 0.9f, 0.05f);
        choice("Tint style", 0, "Vignette", "Full screen");
        toggle("Custom hit colour", true);
        color("Hit colour", 0);
        slider("Hit opacity", 0.3f, 0.1f, 0.9f, 0.05f);
    }

    // ---------------------------------------------------------------- screen tint

    public void renderTint(float pt) {
        if (!enabled || !b("Screen tint") || mc.thePlayer == null) return;
        float max = Math.max(1, mc.thePlayer.maxHurtTime);
        float k = Math.max(0f, Math.min(1f, (mc.thePlayer.hurtTime - pt) / max));
        if (k <= 0f) return;
        int rgb = rgb("Tint colour");
        int a = (int) (255f * f("Tint opacity") * k);
        ScaledResolution sr = new ScaledResolution(mc);
        int w = sr.getScaledWidth(), h = sr.getScaledHeight();
        if (i("Tint style") == 1) {
            Gui.drawRect(0, 0, w, h, (a << 24) | rgb);
            return;
        }
        float d = Math.min(w, h) * 0.28f;
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
        // top, bottom, left, right strips fading inwards
        wr.pos(0, d, 0).color(r, g, b, 0).endVertex(); wr.pos(w, d, 0).color(r, g, b, 0).endVertex();
        wr.pos(w, 0, 0).color(r, g, b, a).endVertex(); wr.pos(0, 0, 0).color(r, g, b, a).endVertex();
        wr.pos(0, h, 0).color(r, g, b, a).endVertex(); wr.pos(w, h, 0).color(r, g, b, a).endVertex();
        wr.pos(w, h - d, 0).color(r, g, b, 0).endVertex(); wr.pos(0, h - d, 0).color(r, g, b, 0).endVertex();
        wr.pos(0, h, 0).color(r, g, b, a).endVertex(); wr.pos(d, h, 0).color(r, g, b, 0).endVertex();
        wr.pos(d, 0, 0).color(r, g, b, 0).endVertex(); wr.pos(0, 0, 0).color(r, g, b, a).endVertex();
        wr.pos(w - d, h, 0).color(r, g, b, 0).endVertex(); wr.pos(w, h, 0).color(r, g, b, a).endVertex();
        wr.pos(w, 0, 0).color(r, g, b, a).endVertex(); wr.pos(w - d, 0, 0).color(r, g, b, 0).endVertex();
        t.draw();
        GL11.glShadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    // ---------------------------------------------------------------- hit colour on players

    /** Swaps the player model of a renderer for one that sets the hit flash colour. Done once per renderer. */
    public void install(RenderPlayer r) {
        if (!enabled || installed.contains(r)) return;
        installed.add(r);
        try {
            boolean slim = r == mc.getRenderManager().getSkinMap().get("slim");
            for (Field f : RendererLivingEntity.class.getDeclaredFields()) {
                if (ModelBase.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    f.set(r, new HitColorModel(slim));
                    break;
                }
            }
        } catch (Throwable t) {
            RanulClient.LOG.warn("Hit colour unavailable", t);
        }
    }

    private void applyHitColor() {
        int rgb = rgb("Hit colour");
        buf.clear();
        buf.put(((rgb >> 16) & 255) / 255f).put(((rgb >> 8) & 255) / 255f).put((rgb & 255) / 255f).put(f("Hit opacity"));
        buf.flip();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glTexEnv(8960, 8705, buf);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    private static final class HitColorModel extends ModelPlayer {
        HitColorModel(boolean slim) { super(0.0F, slim); }

        @Override
        public void render(Entity e, float a, float b, float c, float d, float f, float scale) {
            DamageTintModule m = dev.ranul.client.module.ModuleManager.get(DamageTintModule.class);
            if (m != null && m.enabled && m.b("Custom hit colour") && e instanceof EntityLivingBase) {
                EntityLivingBase l = (EntityLivingBase) e;
                if (l.hurtTime > 0 || l.deathTime > 0) m.applyHitColor();
            }
            super.render(e, a, b, c, d, f, scale);
        }
    }
}
