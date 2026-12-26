package dev.ranul.client.cosmetic;

import dev.ranul.client.Config;
import dev.ranul.client.gui.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;

/** The free ranuL+ nametag: your name with the ranuL logo badge in a colour you pick. */
public final class Nametag {
    public static final int[] COLORS = {
            0xFF14D2, 0xB04CFF, 0x4C8DFF, 0x2EE6D6, 0x3DFF7A, 0xFFE14C, 0xFF8A3D, 0xFFFFFF
    };

    /** Draws a nametag above your own head (vanilla never shows it). x, y, z are feet relative to the camera. */
    public static void renderSelf(EntityPlayer p, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        if (Config.data.cosmeticsOff || !Config.data.nametag || !Config.data.ownNametag || mc.gameSettings.thirdPersonView == 0) return;
        RenderManager rm = mc.getRenderManager();
        FontRenderer fr = mc.fontRendererObj;
        String name = p.getDisplayName().getFormattedText();
        int textW = fr.getStringWidth(name);
        int badge = 11;
        int total = badge + 3 + textW;

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + p.height + 0.5f - (p.isSneaking() ? 0.25f : 0f), (float) z);
        GL11.glNormal3f(0f, 1f, 0f);
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(rm.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-0.025f, -0.025f, 0.025f);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

        float left = -total / 2f;
        Draw.roundRect(left - 3, -2, total + 6, 13, 3, 0x60000000);
        Draw.image(Draw.LOGO, left, -1, badge, badge, 0xFF000000 | Config.data.nametagColor);
        fr.drawString(name, (int) (left + badge + 3), 1, 0xFFFFFFFF);

        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** Full nametag (badge + name) for another ranuL user whose vanilla model, and so vanilla tag, was replaced by an emote. */
    public static void renderFull(EntityPlayer p, double x, double y, double z, int color, boolean badgeOn) {
        if (Config.data.cosmeticsOff) badgeOn = false; // keep the plain name, drop the logo
        Minecraft mc = Minecraft.getMinecraft();
        if (p.isInvisible() || p.getDistanceSqToEntity(mc.getRenderViewEntity()) > 64 * 64) return;
        RenderManager rm = mc.getRenderManager();
        FontRenderer fr = mc.fontRendererObj;
        String name = p.getDisplayName().getFormattedText();
        int textW = fr.getStringWidth(name), badge = badgeOn ? 11 : 0, total = badge + (badgeOn ? 3 : 0) + textW;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + p.height + 0.5f - (p.isSneaking() ? 0.25f : 0f), (float) z);
        GL11.glNormal3f(0f, 1f, 0f);
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(rm.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-0.025f, -0.025f, 0.025f);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        float left = -total / 2f;
        Draw.roundRect(left - 3, -2, total + 6, 13, 3, 0x60000000);
        if (badgeOn) Draw.image(Draw.LOGO, left, -1, badge, badge, 0xFF000000 | color);
        fr.drawString(name, (int) (left + (badgeOn ? badge + 3 : 0)), 1, 0xFFFFFFFF);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** Small ranuL+ badge above another ranuL user's vanilla nametag. */
    public static void renderBadge(EntityPlayer p, double x, double y, double z, int color) {
        if (Config.data.cosmeticsOff) return;
        Minecraft mc = Minecraft.getMinecraft();
        RenderManager rm = mc.getRenderManager();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + p.height + 0.85f - (p.isSneaking() ? 0.25f : 0f), (float) z);
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(rm.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-0.025f, -0.025f, 0.025f);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        Draw.roundRect(-8, -2, 16, 14, 3, 0x60000000);
        Draw.image(Draw.LOGO, -5.5f, -0.5f, 11, 11, 0xFF000000 | color);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private Nametag() {}
}
