package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

/** Hit Boxes, aim and projectiles: custom entity outlines with reach based colour cues. */
public class HitBoxesModule extends Module {
    public HitBoxesModule() {
        super("Hit Boxes", "Custom entity boxes with range colour cues, aim line and projectiles", false, false, 0, 0);
        toggle("Players", true);
        toggle("Mobs", false);
        toggle("Projectiles", true);
        toggle("Include collision border", true);
        toggle("Range colours", true);
        slider("Reach", 3.0f, 2.0f, 6.0f, 0.1f);
        color("In reach colour", 3);
        color("Out of reach colour", 7);
        color("Projectile colour", 1);
        slider("Line width", 2.0f, 1.0f, 5.0f, 0.5f);
        slider("Max distance", 32f, 8f, 64f, 1f);
        toggle("Eye height line", false);
        toggle("Look line", false);
        toggle("See through walls", false);
    }

    private static boolean isProjectile(Entity e) {
        return e instanceof IProjectile || e instanceof EntityFireball || e instanceof EntityFishHook;
    }

    public void render(float pt) {
        if (!enabled || mc.theWorld == null) return;
        Entity view = mc.getRenderViewEntity();
        if (view == null) return;
        double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        Vec3 eyes = view.getPositionEyes(pt);
        double maxD = f("Max distance");
        double reach = f("Reach");
        boolean players = b("Players"), mobs = b("Mobs"), proj = b("Projectiles");
        boolean border = b("Include collision border"), ranged = b("Range colours");

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        if (b("See through walls")) GlStateManager.disableDepth();
        GL11.glLineWidth(f("Line width"));

        for (Entity e : mc.theWorld.loadedEntityList) {
            if (e == view || e.isInvisible() && !(e instanceof EntityPlayer)) continue;
            boolean isProj = isProjectile(e);
            boolean isPlayer = e instanceof EntityPlayer;
            boolean isMob = e instanceof EntityLivingBase && !isPlayer;
            if (isProj ? !proj : (isPlayer ? !players : (!isMob || !mobs))) continue;
            if (e.getDistanceToEntity(view) > maxD) continue;

            double ox = e.lastTickPosX + (e.posX - e.lastTickPosX) * pt - e.posX;
            double oy = e.lastTickPosY + (e.posY - e.lastTickPosY) * pt - e.posY;
            double oz = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt - e.posZ;
            AxisAlignedBB bb = e.getEntityBoundingBox();
            if (border) { float c = e.getCollisionBorderSize(); bb = bb.expand(c, c, c); }
            bb = bb.offset(ox, oy, oz);

            int rgb;
            if (isProj) rgb = PALETTE[Math.max(0, Math.min(PALETTE.length - 1, i("Projectile colour")))];
            else if (ranged) {
                double cx = Math.max(bb.minX, Math.min(eyes.xCoord, bb.maxX));
                double cy = Math.max(bb.minY, Math.min(eyes.yCoord, bb.maxY));
                double cz = Math.max(bb.minZ, Math.min(eyes.zCoord, bb.maxZ));
                double dx = cx - eyes.xCoord, dy = cy - eyes.yCoord, dz = cz - eyes.zCoord;
                boolean in = dx * dx + dy * dy + dz * dz <= reach * reach;
                rgb = in ? rgb("In reach colour") : rgb("Out of reach colour");
            } else rgb = rgb("Out of reach colour");
            int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;

            AxisAlignedBB rel = bb.offset(-vx, -vy, -vz);
            RenderGlobal.drawOutlinedBoundingBox(rel, r, g, bl, 255);

            if (b("Eye height line") && e instanceof EntityLivingBase) {
                double ey = e.posY + oy + e.getEyeHeight() - vy;
                RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(rel.minX, ey - 0.01, rel.minZ, rel.maxX, ey + 0.01, rel.maxZ), 255, 0, 0, 255);
            }
            if (b("Look line") && e instanceof EntityLivingBase) {
                Vec3 look = e.getLook(pt);
                double ex = (e.lastTickPosX + (e.posX - e.lastTickPosX) * pt) - vx;
                double ey = (e.lastTickPosY + (e.posY - e.lastTickPosY) * pt) + e.getEyeHeight() - vy;
                double ez = (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt) - vz;
                Tessellator t = Tessellator.getInstance();
                WorldRenderer wr = t.getWorldRenderer();
                wr.begin(1, DefaultVertexFormats.POSITION_COLOR);
                wr.pos(ex, ey, ez).color(0, 120, 255, 255).endVertex();
                wr.pos(ex + look.xCoord * 2.0, ey + look.yCoord * 2.0, ez + look.zCoord * 2.0).color(0, 120, 255, 255).endVertex();
                t.draw();
            }
        }

        GL11.glLineWidth(1f);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }
}
