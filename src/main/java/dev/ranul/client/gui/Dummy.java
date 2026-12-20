package dev.ranul.client.gui;

import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.emote.Bobj;
import dev.ranul.client.emote.EmoteManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ResourceLocation;

import java.util.UUID;

/** 3D player dummy for the Locker and emote wheel: a real BOBJ skeleton that loops emotes. Works on the main menu. */
public final class Dummy {
    public static final ResourceLocation JOLLY = new ResourceLocation("ranul", "textures/gui/jolly_bamber.png");
    public static final String JOLLY_NAME = "Jolly Bamber";

    /**
     * @param cx, feetY  screen position of the feet
     * @param scale      pixels per block
     * @param emoteId    emote to loop, or -1 for the idle pose
     * @param spin       slowly rotate the dummy
     * @param simple     use the light-weight model (for small previews)
     */
    public static void render(float cx, float feetY, float scale, int emoteId, boolean spin, boolean simple) {
        render(cx, feetY, scale, emoteId, spin, simple, false);
    }

    /** @param jolly draw the official wardrobe dummy (Jolly Bamber) instead of your own skin */
    public static void render(float cx, float feetY, float scale, int emoteId, boolean spin, boolean simple, boolean jolly) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean slim = false;
        ResourceLocation skin;
        if (mc.thePlayer != null) {
            skin = mc.thePlayer.getLocationSkin();
            slim = "slim".equals(mc.thePlayer.getSkinType());
        } else {
            UUID id = mc.getSession().getProfile() == null ? null : mc.getSession().getProfile().getId();
            skin = id == null ? DefaultPlayerSkin.getDefaultSkinLegacy() : DefaultPlayerSkin.getDefaultSkin(id);
            slim = id != null && "slim".equals(DefaultPlayerSkin.getSkinType(id));
        }
        if (jolly) { skin = JOLLY; slim = false; }
        Bobj.Rig rig = EmoteManager.rig(slim, simple);
        if (rig == null) return;

        float time = (System.currentTimeMillis() % 1000000L) / 1000f;
        if (emoteId >= 0) EmoteManager.pose(rig, emoteId, time * 20f);
        else EmoteManager.poseIdle(rig, time * 20f);
        rig.solve();

        GlStateManager.clear(256);
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, feetY, 80f);
        GlStateManager.rotate(spin ? (time * 28f) % 360f : 0f, 0f, 1f, 0f);
        GlStateManager.scale(scale * 0.9375f, -scale * 0.9375f, scale * 0.9375f); // y-up model to y-down screen
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        mc.getTextureManager().bindTexture(skin);
        GlStateManager.color(1f, 1f, 1f, 1f);
        rig.draw(1f, 1f, 1f, 1f);
        if (!simple) CosmeticManager.renderOnRig(rig, time, 0f);
        GlStateManager.popMatrix();

        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.disableDepth();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private Dummy() {}
}
