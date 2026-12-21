package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

/** FOV Changer and Fire Height: a fixed view under speed/slowness effects and a lower first-person fire overlay. */
public class FovChangerModule extends Module {
    private float savedFov;
    private boolean applied;

    public FovChangerModule() {
        super("FOV Changer & Fire Height", "Consistent FOV under speed/slowness and a lower first-person fire", false, false, 0, 0);
        group = "1.7 Visuals";
        slider("FOV", 70f, 30f, 150f, 1f);
        toggle("Ignore speed/slowness effects", true);
        slider("Fire height", 0.5f, 0.1f, 1.0f, 0.05f);
    }

    @Override public void onEnable() {
        savedFov = mc.gameSettings.fovSetting;
        applied = true;
        mc.gameSettings.fovSetting = f("FOV");
    }

    @Override public void onDisable() {
        if (applied) mc.gameSettings.fovSetting = savedFov;
        applied = false;
    }

    @Override public void tick() {
        if (mc.gameSettings.fovSetting != f("FOV")) mc.gameSettings.fovSetting = f("FOV");
    }

    /** World pass FOV with speed/slowness/sprint effects removed. The hand pass (exactly 70 or 60) is left alone. */
    public float modify(float fov, boolean liquid) {
        if (!enabled || !b("Ignore speed/slowness effects")) return fov;
        if (Math.abs(fov - 70f) < 0.001f || Math.abs(fov - 60f) < 0.001f) return fov;
        return mc.gameSettings.fovSetting * (liquid ? 60f / 70f : 1f);
    }

    /** Replaces the vanilla first-person fire overlay with one drawn lower. */
    public void renderFire() {
        float lower = (1f - f("Fire height")) * 0.7f;
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        GlStateManager.color(1f, 1f, 1f, 0.9f);
        GlStateManager.depthFunc(519);
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        TextureAtlasSprite s = mc.getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_1");
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        float u0 = s.getMinU(), u1 = s.getMaxU(), v0 = s.getMinV(), v1 = s.getMaxV();
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(-(i * 2 - 1) * 0.24f, -0.3f - lower, 0f);
            GlStateManager.rotate((i * 2 - 1) * 10f, 0f, 1f, 0f);
            wr.begin(7, DefaultVertexFormats.POSITION_TEX);
            wr.pos(-0.5, -0.5, -0.5).tex(u1, v1).endVertex();
            wr.pos(0.5, -0.5, -0.5).tex(u0, v1).endVertex();
            wr.pos(0.5, 0.5, -0.5).tex(u0, v0).endVertex();
            wr.pos(-0.5, 0.5, -0.5).tex(u1, v0).endVertex();
            t.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(515);
    }
}
