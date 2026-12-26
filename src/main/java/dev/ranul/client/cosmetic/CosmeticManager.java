package dev.ranul.client.cosmetic;

import dev.ranul.client.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/**
 * Original ranuL cosmetics. All textures are generated in code, so the client ships no third-party art.
 * Cosmetics are rendered locally on your own player.
 */
public final class CosmeticManager {
    public static final String[] IDS = {"bandana", "halo", "moon", "wings"};
    public static final String[] NAMES = {"Animated Bandana", "Halo", "Orbiting Moon", "Feather Wings"};

    private static ResourceLocation bandanaTex, moonTex, wingTex;

    public static void init() {
        Minecraft mc = Minecraft.getMinecraft();
        capeDir().mkdirs();
        bandanaTex = mc.getTextureManager().getDynamicTextureLocation("ranul_bandana", new DynamicTexture(makeBandana()));
        moonTex = mc.getTextureManager().getDynamicTextureLocation("ranul_moon", new DynamicTexture(makeMoon()));
        wingTex = mc.getTextureManager().getDynamicTextureLocation("ranul_wing", new DynamicTexture(makeWing()));
        loadIndex();
    }

    // ---------------------------------------------------------------- bundled capes and bandanas

    private static final java.util.List<String[]> BUNDLED_CAPES = new java.util.ArrayList<String[]>();
    private static final java.util.List<String[]> BUNDLED_BANDANAS = new java.util.ArrayList<String[]>();

    private static void loadIndex() {
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                CosmeticManager.class.getResourceAsStream("/assets/ranul/cosmetics/index.txt"), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\\|");
                if (p.length < 3) continue;
                String[] e = {"res:" + p[1], p[2]};
                if (p[0].equals("cape")) BUNDLED_CAPES.add(e); else BUNDLED_BANDANAS.add(e);
            }
        } catch (Exception ex) {
            dev.ranul.client.RanulClient.LOG.warn("Could not read cosmetics index", ex);
        }
    }

    /** {key, display name} for every selectable cape: none, the bundled set and PNGs from .minecraft/ranul/capes. */
    public static java.util.List<String[]> capeEntries() {
        java.util.List<String[]> l = new java.util.ArrayList<String[]>();
        l.add(new String[]{"", "No cape"});
        l.addAll(BUNDLED_CAPES);
        for (String f : listCapes()) l.add(new String[]{f, f.replace(".png", "")});
        return l;
    }

    public static java.util.List<String[]> bandanaEntries() {
        java.util.List<String[]> l = new java.util.ArrayList<String[]>();
        l.add(new String[]{"", "Ranul Classic"});
        l.addAll(BUNDLED_BANDANAS);
        return l;
    }

    private static BufferedImage readImage(String key, String bundledDir) throws Exception {
        if (key.startsWith("res:")) {
            java.io.InputStream in = CosmeticManager.class.getResourceAsStream("/assets/ranul/cosmetics/" + bundledDir + "/" + key.substring(4));
            if (in == null) return null;
            try { return javax.imageio.ImageIO.read(in); } finally { in.close(); }
        }
        return javax.imageio.ImageIO.read(new java.io.File(capeDir(), key));
    }

    private static final java.util.Map<String, ResourceLocation> BANDANAS = new java.util.HashMap<String, ResourceLocation>();

    /** Texture of a bundled bandana: four 5:1 rows, one per side of the head. */
    public static ResourceLocation bandanaTexture(String key) {
        if (BANDANAS.containsKey(key)) return BANDANAS.get(key);
        ResourceLocation loc = null;
        try {
            BufferedImage img = readImage(key, "bandanas");
            if (img != null) loc = Minecraft.getMinecraft().getTextureManager()
                    .getDynamicTextureLocation("ranul_bandana_" + Math.abs(key.hashCode()), new DynamicTexture(img));
        } catch (Exception ignored) { }
        BANDANAS.put(key, loc);
        return loc;
    }

    public static float[] capeFaceUV(String key) { capeTexture(key); return CAPE_UV.get(key); }
    public static ResourceLocation capeTextureOf(String key) { return key == null || key.isEmpty() ? null : capeTexture(key); }

    // while another ranuL user is drawn, their loadout replaces yours
    private static java.util.Set<String> ovrCos;
    private static String ovrCape, ovrBandana;

    public static void useLoadout(java.util.Set<String> cos, String cape, String bandana) { ovrCos = cos; ovrCape = cape; ovrBandana = bandana; }
    public static void useOwnLoadout() { ovrCos = null; ovrCape = null; ovrBandana = null; }
    private static java.util.Set<String> cosSet() { return ovrCos != null ? ovrCos : Config.data.cosmetics; }
    private static String capeKey() { return ovrCos != null ? ovrCape : Config.data.cape; }
    private static String bandanaKey() { return ovrCos != null ? ovrBandana : Config.data.bandana; }

    public static boolean enabled(String id) { return cosSet().contains(id); }

    public static void toggle(String id) {
        if (!Config.data.cosmetics.remove(id)) Config.data.cosmetics.add(id);
        Config.save();
    }

    // ---------------------------------------------------------------- textures

    private static BufferedImage makeBandana() {
        BufferedImage img = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 128; x++) {
            for (int y = 0; y < 32; y++) {
                float k = 0.5f + 0.5f * MathHelper.sin(x / 128f * (float) Math.PI * 4f);
                int r = (int) (255 * (1 - k) + 120 * k), g = (int) (20 * (1 - k) + 40 * k), b = (int) (200 * (1 - k) + 255 * k);
                if (((x + y) % 16) < 3) { r = (r + 255) / 2; g = (g + 255) / 2; b = (b + 255) / 2; }
                if (y < 2 || y > 29) { r = 255; g = 255; b = 255; }
                if ((x * 7 + y * 13) % 53 == 0) { r = 255; g = 240; b = 255; }
                img.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }
        return img;
    }

    private static BufferedImage makeMoon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(255, 150, 230), 64, 64, new Color(255, 245, 190)));
        g.fillOval(6, 6, 52, 52);
        g.setComposite(java.awt.AlphaComposite.Clear);
        g.fillOval(20, 2, 48, 52);
        g.dispose();
        return img;
    }

    private static BufferedImage makeWing() {
        BufferedImage img = new BufferedImage(128, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Path2D.Float wing = new Path2D.Float();
        wing.moveTo(0, 60);
        wing.curveTo(20, 30, 50, 6, 126, 2);
        for (int i = 0; i < 5; i++) { // scalloped feather tips
            float fx = 126 - i * 26, fy = 2 + i * 17;
            wing.curveTo(fx + 4, fy + 8, fx - 10, fy + 24, fx - 22, fy + 12);
        }
        wing.curveTo(40, 76, 14, 80, 0, 60);
        wing.closePath();
        g.setPaint(new GradientPaint(0, 60, new Color(255, 255, 255, 235), 126, 20, new Color(255, 20, 210, 220)));
        g.fill(wing);
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new java.awt.BasicStroke(1.5f));
        for (int i = 0; i < 6; i++) g.drawLine(6, 60, 120, 6 + i * 14);
        g.dispose();
        return img;
    }

    // ---------------------------------------------------------------- rendering

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    // ---------------------------------------------------------------- custom capes

    public static java.io.File capeDir() { return new java.io.File(Minecraft.getMinecraft().mcDataDir, "ranul/capes"); }

    public static java.util.List<String> listCapes() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        java.io.File[] files = capeDir().listFiles();
        if (files != null) for (java.io.File f : files) if (f.isFile() && f.getName().toLowerCase().endsWith(".png")) out.add(f.getName());
        java.util.Collections.sort(out);
        return out;
    }

    /** Cape texture with mipmaps so distant capes stay clean instead of shimmering. Pixel art keeps hard edges when close. */
    private static final class CapeTexture extends net.minecraft.client.renderer.texture.AbstractTexture {
        private final BufferedImage img;
        CapeTexture(BufferedImage img) { this.img = img; }
        @Override public void loadTexture(net.minecraft.client.resources.IResourceManager rm) {
            deleteGlTexture();
            net.minecraft.client.renderer.texture.TextureUtil.uploadTextureImageAllocate(getGlTextureId(), img, false, false);
            GlStateManager.bindTexture(getGlTextureId());
            org.lwjgl.opengl.GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, img.getWidth() <= 128 ? GL11.GL_NEAREST : GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        }
    }

    // least recently used cape textures are freed, there are hundreds of capes
    private static final java.util.Map<String, ResourceLocation> CAPES = new java.util.LinkedHashMap<String, ResourceLocation>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, ResourceLocation> e) {
            if (size() <= 96) return false;
            if (e.getValue() != null) Minecraft.getMinecraft().getTextureManager().deleteTexture(e.getValue());
            return true;
        }
    };
    private static final java.util.Map<String, float[]> CAPE_UV = new java.util.HashMap<String, float[]>();

    private static ResourceLocation capeTexture(String name) {
        if (CAPES.containsKey(name)) return CAPES.get(name);
        ResourceLocation loc = null;
        try {
            BufferedImage img = readImage(name, "capes");
            if (img != null) {
                int w = img.getWidth(), h = img.getHeight();
                // outer face of the cape: 22x17 (OptiFine) layout or the 64x32 vanilla layout
                float[] uv;
                if (w * 8 == h * 5) uv = new float[]{0f, 0f, 1f, 1f};                              // pre-cropped face (bundled HD capes)
                else if (name.startsWith("res:") && w * 17 == h * 22) uv = new float[]{16f / 352f, 0f, 186f / 352f, 1f}; // bundled atlas
                else if (w * 17 == h * 22) uv = new float[]{1f / 22, 1f / 17, 11f / 22, 1f};   // OptiFine 22x17
                else uv = new float[]{1f / 64, 1f / 32, 11f / 64, 17f / 32};                      // vanilla 64x32
                loc = new ResourceLocation("ranul", "capes/" + Math.abs(name.hashCode()));
                Minecraft.getMinecraft().getTextureManager().loadTexture(loc, new CapeTexture(img));
                CAPE_UV.put(name, uv);
            }
        } catch (Exception ignored) { }
        CAPES.put(name, loc);
        return loc;
    }

    private static void cape(float time, float speed, boolean sneaking) {
        String n = capeKey();
        if (n == null || n.isEmpty()) return;
        ResourceLocation t = capeTexture(n);
        if (t == null) return;
        float[] uv = CAPE_UV.get(n);
        Minecraft.getMinecraft().getTextureManager().bindTexture(t);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, sneaking ? 0.05f : 0.015f, 0.135f);
        GlStateManager.rotate(6f + speed * 28f + MathHelper.sin(time * 2f) * 2f, 1, 0, 0);
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        // a real 10x16 box like the vanilla cape model: outer face, inner face and four edges that reuse the border pixels
        final float hw = 0.3125f, d = 0.085f;
        float eu = (uv[2] - uv[0]) * 0.012f, ev = (uv[3] - uv[1]) * 0.008f;
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        // outer face (seen from behind)
        wr.pos(hw, 1.0, d).tex(uv[0], uv[3]).endVertex();
        wr.pos(-hw, 1.0, d).tex(uv[2], uv[3]).endVertex();
        wr.pos(-hw, 0.0, d).tex(uv[2], uv[1]).endVertex();
        wr.pos(hw, 0.0, d).tex(uv[0], uv[1]).endVertex();
        // inner face (against the back)
        wr.pos(-hw, 1.0, 0).tex(uv[2], uv[3]).endVertex();
        wr.pos(hw, 1.0, 0).tex(uv[0], uv[3]).endVertex();
        wr.pos(hw, 0.0, 0).tex(uv[0], uv[1]).endVertex();
        wr.pos(-hw, 0.0, 0).tex(uv[2], uv[1]).endVertex();
        // left and right edges
        float ul = uv[0] + eu, ur = uv[2] - eu;
        wr.pos(hw, 1.0, 0).tex(ul, uv[3]).endVertex();
        wr.pos(hw, 1.0, d).tex(ul, uv[3]).endVertex();
        wr.pos(hw, 0.0, d).tex(ul, uv[1]).endVertex();
        wr.pos(hw, 0.0, 0).tex(ul, uv[1]).endVertex();
        wr.pos(-hw, 1.0, d).tex(ur, uv[3]).endVertex();
        wr.pos(-hw, 1.0, 0).tex(ur, uv[3]).endVertex();
        wr.pos(-hw, 0.0, 0).tex(ur, uv[1]).endVertex();
        wr.pos(-hw, 0.0, d).tex(ur, uv[1]).endVertex();
        // top and bottom edges
        float vt = uv[1] + ev, vb = uv[3] - ev;
        wr.pos(hw, 0.0, 0).tex(uv[0], vt).endVertex();
        wr.pos(hw, 0.0, d).tex(uv[0], vt).endVertex();
        wr.pos(-hw, 0.0, d).tex(uv[2], vt).endVertex();
        wr.pos(-hw, 0.0, 0).tex(uv[2], vt).endVertex();
        wr.pos(hw, 1.0, d).tex(uv[0], vb).endVertex();
        wr.pos(hw, 1.0, 0).tex(uv[0], vb).endVertex();
        wr.pos(-hw, 1.0, 0).tex(uv[2], vb).endVertex();
        wr.pos(-hw, 1.0, d).tex(uv[2], vb).endVertex();
        tess.draw();
        GlStateManager.popMatrix();
    }

    // ---------------------------------------------------------------- rendering

    /** Draws all enabled cosmetics on a player. x, y, z are the player's feet relative to the camera. */
    public static void render(EntityPlayer p, double x, double y, double z, float pt) {
        if (Config.data.cosmeticsOff) return;
        if (cosSet().isEmpty() && (capeKey() == null || capeKey().isEmpty())) return;
        float time = (System.currentTimeMillis() % 100000L) / 1000f;
        float yawOff = lerp(p.prevRenderYawOffset, p.renderYawOffset, pt);
        float headYaw = MathHelper.wrapAngleTo180_float(lerp(p.prevRotationYawHead, p.rotationYawHead, pt) - yawOff);
        float pitch = lerp(p.prevRotationPitch, p.rotationPitch, pt);
        float speed = (float) Math.min(2.0, Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ) * 8.0);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        // enter the same model space the player renderer uses
        GlStateManager.rotate(180f - yawOff, 0, 1, 0);
        GlStateManager.scale(-1f, -1f, 1f);
        GlStateManager.scale(0.9375f, 0.9375f, 0.9375f); // RenderPlayer scales the model by 15/16 before drawing
        GlStateManager.translate(0f, -1.5078125f, 0f);
        renderModelSpace(time, headYaw, pitch, speed, p.isSneaking());
        GlStateManager.popMatrix();
    }

    private static void beginState() {
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void endState() {
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static boolean hasHeadCosmetics() { return enabled("bandana") || enabled("moon") || enabled("halo"); }

    private static void bodyPart(float time, float speed, boolean sneaking) {
        cape(time, speed, sneaking);
        if (enabled("wings")) wings(time);
    }

    private static void headPart(float time, float speed) {
        if (enabled("bandana")) bandana(time, speed);
        if (enabled("moon")) moon(time);
        if (enabled("halo")) halo(time);
    }

    /** Draws cosmetics in player model space (origin = neck, y down) on a vanilla model. */
    public static void renderModelSpace(float time, float headYaw, float pitch, float speed, boolean sneaking) {
        beginState();
        if (sneaking) GlStateManager.translate(0f, 0.2f, 0f); // ModelBiped lowers the whole model when sneaking
        GlStateManager.pushMatrix();
        if (sneaking) GlStateManager.rotate(28.64789f, 1, 0, 0); // body bends 0.5 rad
        bodyPart(time, speed, false);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        if (sneaking) GlStateManager.translate(0f, 0.0625f, 0f);
        GlStateManager.rotate(headYaw, 0, 1, 0);
        GlStateManager.rotate(pitch, 1, 0, 0);
        headPart(time, speed);
        GlStateManager.popMatrix();
        endState();
    }

    private static final FloatBuffer MAT = BufferUtils.createFloatBuffer(16);

    /** Multiplies the GL matrix by a row-major bone matrix. */
    private static void mult(float[] m) {
        MAT.clear();
        MAT.put(new float[]{m[0], m[4], m[8], m[12], m[1], m[5], m[9], m[13], m[2], m[6], m[10], m[14], m[3], m[7], m[11], m[15]});
        MAT.flip();
        GL11.glMultMatrix(MAT);
    }

    /**
     * Draws cosmetics attached to the bones of a BOBJ rig (emotes and the Locker dummy). The caller has set up the
     * rig's space (feet origin, y up, front +z). Cape and wings follow the body, the rest follows the head bone.
     */
    public static void renderOnRig(dev.ranul.client.emote.Bobj.Rig rig, float time, float speed) {
        if (Config.data.cosmeticsOff) return;
        boolean cape = capeKey() != null && !capeKey().isEmpty();
        if (!cape && cosSet().isEmpty()) return;
        beginState();
        if (cape || enabled("wings")) {
            GlStateManager.pushMatrix();
            mult(rig.poseOf("low_body"));
            GlStateManager.translate(0f, 1.5f, 0f);
            GlStateManager.scale(1f, -1f, -1f);
            bodyPart(time, speed, false);
            GlStateManager.popMatrix();
        }
        if (hasHeadCosmetics()) {
            GlStateManager.pushMatrix();
            mult(rig.poseOf("head"));
            GlStateManager.translate(0f, 1.5f, 0f);
            GlStateManager.scale(1f, -1f, -1f);
            headPart(time, speed);
            GlStateManager.popMatrix();
        }
        endState();
    }

    private static void bandanaSkin(ResourceLocation tex, float time, float speed) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        float h = 0.29f, y1 = -0.47f, y2 = -0.24f; // hugs the 0.28 hat layer; cell is 200x80 so 0.58 wide needs ~0.23 tall
        float[][] corners = {{-h, -h}, {h, -h}, {h, h}, {-h, h}};
        // sides: front, right, back, left -> cell rows 0, 1, 2, 1 of the left column
        int[] rowOf = {0, 1, 2, 1};
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i], b = corners[(i + 1) % 4];
            float v1 = rowOf[i] * 0.25f, v0 = v1 + 0.25f; // image top is the lower edge of the band
            float ua = i == 3 ? 0.5f : 0f, ub = i == 3 ? 0f : 0.5f;
            wr.pos(a[0], y1, a[1]).tex(ua, v0).endVertex();
            wr.pos(b[0], y1, b[1]).tex(ub, v0).endVertex();
            wr.pos(b[0], y2, b[1]).tex(ub, v1).endVertex();
            wr.pos(a[0], y2, a[1]).tex(ua, v1).endVertex();
        }
        t.draw();
        // two tails from the bottom row: left cell for the left tail, right cell for the right one
        int n = 10;
        for (int side = -1; side <= 1; side += 2) {
            float uBase = side < 0 ? 0f : 0.5f;
            wr.begin(7, DefaultVertexFormats.POSITION_TEX);
            for (int i = 0; i < n; i++) {
                float s0 = i / (float) n, s1 = (i + 1) / (float) n;
                float[] p0 = tail(side, s0, time, speed), p1 = tail(side, s1, time, speed);
                float hw = 0.085f;
                wr.pos(p0[0] - hw, p0[1], p0[2]).tex(uBase + s0 * 0.5f, 0.75f).endVertex();
                wr.pos(p0[0] + hw, p0[1], p0[2]).tex(uBase + s0 * 0.5f, 1.0f).endVertex();
                wr.pos(p1[0] + hw, p1[1], p1[2]).tex(uBase + s1 * 0.5f, 1.0f).endVertex();
                wr.pos(p1[0] - hw, p1[1], p1[2]).tex(uBase + s1 * 0.5f, 0.75f).endVertex();
            }
            t.draw();
        }
    }

    private static void bandana(float time, float speed) {
        String skin = bandanaKey();
        if (skin != null && !skin.isEmpty()) {
            ResourceLocation tex = bandanaTexture(skin);
            if (tex != null) { bandanaSkin(tex, time, speed); return; }
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(bandanaTex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        float h = 0.29f, y1 = -0.44f, y2 = -0.30f; // just outside the 0.28 hat layer
        float phase = (time * 0.35f) % 1f; // scrolling pattern = the animation
        float[][] corners = {{-h, -h}, {h, -h}, {h, h}, {-h, h}}; // x,z going around the head
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i], b = corners[(i + 1) % 4];
            float u0 = phase + i * 0.25f, u1 = u0 + 0.25f;
            wr.pos(a[0], y1, a[1]).tex(u0, 0).endVertex();
            wr.pos(b[0], y1, b[1]).tex(u1, 0).endVertex();
            wr.pos(b[0], y2, b[1]).tex(u1, 1).endVertex();
            wr.pos(a[0], y2, a[1]).tex(u0, 1).endVertex();
        }
        t.draw();
        // two flowing tails off the back of the knot
        int n = 10;
        for (int side = -1; side <= 1; side += 2) {
            wr.begin(7, DefaultVertexFormats.POSITION_TEX);
            for (int i = 0; i < n; i++) {
                float s0 = i / (float) n, s1 = (i + 1) / (float) n;
                float[] p0 = tail(side, s0, time, speed), p1 = tail(side, s1, time, speed);
                float hw = 0.05f * (1f - s0 * 0.35f), hw1 = 0.05f * (1f - s1 * 0.35f);
                wr.pos(p0[0] - hw, p0[1], p0[2]).tex(phase + s0 * 0.5f, 0).endVertex();
                wr.pos(p0[0] + hw, p0[1], p0[2]).tex(phase + s0 * 0.5f, 1).endVertex();
                wr.pos(p1[0] + hw1, p1[1], p1[2]).tex(phase + s1 * 0.5f, 1).endVertex();
                wr.pos(p1[0] - hw1, p1[1], p1[2]).tex(phase + s1 * 0.5f, 0).endVertex();
            }
            t.draw();
        }
    }

    private static float[] tail(int side, float s, float time, float speed) {
        float wave = MathHelper.sin(time * 5f - s * 6f);
        float x = side * 0.07f + wave * 0.05f * s + side * s * 0.03f;
        float y = -0.37f + s * (0.50f - speed * 0.12f) + MathHelper.cos(time * 4f - s * 5f) * 0.015f * s;
        float z = 0.29f + s * 0.10f + s * s * speed * 0.22f;
        return new float[]{x, y, z};
    }

    private static void halo(float time) {
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0); // additive glow
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        float y = -0.78f + MathHelper.sin(time * 2f) * 0.02f;
        int a = 170 + (int) (60 * MathHelper.sin(time * 3f));
        wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
        int seg = 32;
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
            wr.pos(Math.cos(a0) * 0.20, y, Math.sin(a0) * 0.20).color(255, 215, 120, a).endVertex();
            wr.pos(Math.cos(a0) * 0.27, y, Math.sin(a0) * 0.27).color(255, 60, 200, a).endVertex();
            wr.pos(Math.cos(a1) * 0.27, y, Math.sin(a1) * 0.27).color(255, 60, 200, a).endVertex();
            wr.pos(Math.cos(a1) * 0.20, y, Math.sin(a1) * 0.20).color(255, 215, 120, a).endVertex();
        }
        t.draw();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableTexture2D();
    }

    private static void moon(float time) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(moonTex);
        double ang = time * 0.9;
        GlStateManager.pushMatrix();
        GlStateManager.translate(Math.cos(ang) * 0.65, -0.62 + MathHelper.sin(time * 2f) * 0.04, Math.sin(ang) * 0.65);
        GlStateManager.rotate(-(float) Math.toDegrees(ang) + 90f, 0, 1, 0);
        quad(-0.14f, -0.14f, 0.14f, 0.14f, false);
        GlStateManager.popMatrix();
    }

    private static void wings(float time) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(wingTex);
        float flap = MathHelper.sin(time * 3f) * 18f;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.07f, 0.12f, 0.17f);
            GlStateManager.rotate(-side * (42f + flap), 0, 1, 0); // negative = swept back in model space
            float w = 0.9f, h = 0.68f;
            quad(side > 0 ? 0 : -w, -h * 0.62f, side > 0 ? w : 0, h * 0.38f, side < 0);
            GlStateManager.popMatrix();
        }
    }

    private static void quad(float x0, float y0, float x1, float y1, boolean flipU) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        float ua = flipU ? 1 : 0, ub = flipU ? 0 : 1;
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(x0, y1, 0).tex(ua, 1).endVertex();
        wr.pos(x1, y1, 0).tex(ub, 1).endVertex();
        wr.pos(x1, y0, 0).tex(ub, 0).endVertex();
        wr.pos(x0, y0, 0).tex(ua, 0).endVertex();
        t.draw();
    }

    private CosmeticManager() {}
}
