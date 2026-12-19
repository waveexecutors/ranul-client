package dev.ranul.client.gui;

import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.emote.EmoteModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ResourceLocation;

import java.util.UUID;

/** Spinning 3D player dummy for the Locker. Works on the main menu (no world needed). */
public final class Dummy {
    private static EmoteModel model;

    /** poseId >= 8 previews a bone emote on the dummy, otherwise it just idles. */
    public static void render(float cx, float cy, float scale, int poseId) {
        Minecraft mc = Minecraft.getMinecraft();
        if (model == null) model = new EmoteModel(false);
        float time = (System.currentTimeMillis() % 1000000L) / 1000f;
        ResourceLocation skin;
        if (mc.thePlayer != null) {
            skin = mc.thePlayer.getLocationSkin();
        } else {
            UUID id = mc.getSession().getProfile() == null ? null : mc.getSession().getProfile().getId();
            skin = id == null ? DefaultPlayerSkin.getDefaultSkinLegacy() : DefaultPlayerSkin.getDefaultSkin(id);
        }

        GlStateManager.clear(256);
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 80f);
        GlStateManager.scale(-scale, scale, scale);
        GlStateManager.rotate(180f, 0f, 0f, 1f);
        GlStateManager.rotate(135f, 0f, 1f, 0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135f, 0f, 1f, 0f);
        GlStateManager.rotate(180f - (time * 28f) % 360f, 0f, 1f, 0f);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.scale(-1f, -1f, 1f);
        GlStateManager.translate(0f, -1.5078125f, 0f);

        mc.getTextureManager().bindTexture(skin);
        model.forced = poseId >= 8 ? poseId : -2;
        model.forcedTime = time;
        model.render(null, 0f, 0f, time * 20f, 0f, 0f, 0.0625f);

        CosmeticManager.renderModelSpace(time, 0f, 0f, 0f, false);

        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.disableDepth();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private Dummy() {}
}
