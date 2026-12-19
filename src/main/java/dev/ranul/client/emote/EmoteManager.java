package dev.ranul.client.emote;

import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/**
 * Plays the Emoticons animations on your own player. The emote is drawn with the BOBJ skeleton, so every
 * bone animates; while you walk, the legs blend into the running animation and the rest of the body keeps emoting.
 */
public final class EmoteManager {
    private static final Bobj.Rig[] RIGS = new Bobj.Rig[4];

    private static int current = -1;
    private static long start;
    private static int previousView = -1;
    private static int lastLoop;
    private static ISound sound;

    private static final class EmoteSound implements ISound {
        private final ResourceLocation loc;
        EmoteSound(ResourceLocation loc) { this.loc = loc; }
        @Override public ResourceLocation getSoundLocation() { return loc; }
        @Override public boolean canRepeat() { return false; }
        @Override public int getRepeatDelay() { return 0; }
        @Override public float getVolume() { return 0.7f; }
        @Override public float getPitch() { return 1f; }
        @Override public float getXPosF() { return 0f; }
        @Override public float getYPosF() { return 0f; }
        @Override public float getZPosF() { return 0f; }
        @Override public ISound.AttenuationType getAttenuationType() { return ISound.AttenuationType.NONE; }
    }

    /** Shared skeleton for a model variant. Poses are recomputed on every draw, so one rig serves every caller. */
    public static Bobj.Rig rig(boolean slim, boolean simple) {
        if (!Emotes.ready) return null;
        int i = (slim ? 1 : 0) + (simple ? 2 : 0);
        if (RIGS[i] == null) {
            Bobj.Model m = simple ? (slim ? Emotes.alexSimple : Emotes.steveSimple) : (slim ? Emotes.alex : Emotes.steve);
            RIGS[i] = new Bobj.Rig(m);
        }
        return RIGS[i];
    }

    public static int current() { return current; }
    public static boolean active() { return current >= 0 && Emotes.ready; }
    public static float elapsedTicks() { return (System.currentTimeMillis() - start) / 50f; }

    /** Frame of an emote at the given tick time: loops for looping emotes, otherwise clamps at the end. */
    public static float frame(Emotes.Emote e, float ticks) {
        if (e.looping) return ticks % e.duration;
        return Math.min(ticks, e.duration);
    }

    /** Resets the rig and poses it with an emote. */
    public static void pose(Bobj.Rig rig, int id, float ticks) {
        rig.reset();
        Emotes.Emote e = Emotes.get(id);
        if (e == null) return;
        rig.apply(Emotes.action(e.action), frame(e, ticks));
    }

    /** Resets the rig and poses it with the standing idle animation. */
    public static void poseIdle(Bobj.Rig rig, float ticks) {
        rig.reset();
        Bobj.Action a = Emotes.action("idle");
        if (a != null && a.duration > 0) rig.apply(a, ticks % a.duration);
    }

    public static void play(int id) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !Emotes.ready || Emotes.get(id) == null) return;
        stopSound();
        if (current < 0 && mc.gameSettings.thirdPersonView == 0) {
            previousView = 0;
            mc.gameSettings.thirdPersonView = 2; // look at yourself from the front
        }
        current = id;
        start = System.currentTimeMillis();
        lastLoop = 0;
        startSound();
    }

    public static void stop() {
        if (current < 0) return;
        current = -1;
        stopSound();
        if (previousView >= 0) {
            Minecraft.getMinecraft().gameSettings.thirdPersonView = previousView;
            previousView = -1;
        }
    }

    private static void startSound() {
        Emotes.Emote e = Emotes.get(current);
        if (e == null || !e.sound) return;
        sound = new EmoteSound(new ResourceLocation("ranul", "emote." + e.id));
        Minecraft.getMinecraft().getSoundHandler().playSound(sound);
    }

    private static void stopSound() {
        if (sound != null) {
            Minecraft.getMinecraft().getSoundHandler().stopSound(sound);
            sound = null;
        }
    }

    /** Called every client tick. Walking does not cancel emotes; sneaking does. */
    public static void tick() {
        if (current < 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) { current = -1; sound = null; previousView = -1; return; }
        Emotes.Emote e = Emotes.get(current);
        if (e == null || mc.thePlayer.isSneaking() || mc.gameSettings.keyBindSneak.isKeyDown()) { stop(); return; }
        float t = elapsedTicks();
        if (!e.looping && t > e.duration + 8) { stop(); return; }
        if (e.looping && e.sound) {
            int loop = (int) (t / e.duration);
            if (loop != lastLoop) { lastLoop = loop; stopSound(); startSound(); }
        }
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    /**
     * Draws the local player as the emoting skeleton. x, y, z are the player's feet relative to the camera.
     * Replaces the vanilla player model for the frame.
     */
    public static void renderOwn(EntityPlayer p, double x, double y, double z, float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean slim = p instanceof AbstractClientPlayer && "slim".equals(((AbstractClientPlayer) p).getSkinType());
        Bobj.Rig rig = rig(slim, false);
        if (rig == null) return;
        float ticks = elapsedTicks();
        pose(rig, current, ticks);

        // keep walking: legs follow the running animation, the rest of the body keeps emoting
        float amt = lerp(p.prevLimbSwingAmount, p.limbSwingAmount, pt);
        float k = Math.min(1f, amt * 2.4f);
        if (k > 0.02f) {
            Bobj.Action run = Emotes.action("running");
            if (run != null && run.duration > 0) {
                float swing = p.limbSwing - p.limbSwingAmount * (1f - pt);
                float cyc = (swing / 9.4248f) % 1f;
                if (cyc < 0) cyc += 1f;
                rig.blend(run, cyc * run.duration, k, "right_leg", "low_leg_right", "left_leg", "low_left_leg");
            }
        }
        rig.solve();

        float yaw = lerp(p.prevRenderYawOffset, p.renderYawOffset, pt);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.scale(0.9375f, 0.9375f, 0.9375f);
        int br = p.getBrightnessForRender(pt);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, br % 65536, br / 65536);
        mc.getTextureManager().bindTexture(((AbstractClientPlayer) p).getLocationSkin());
        GlStateManager.color(1f, 1f, 1f, 1f);
        rig.draw(1f, 1f, 1f, 1f);
        float time = (System.currentTimeMillis() % 100000L) / 1000f;
        CosmeticManager.renderOnRig(rig, time, Math.min(2f, amt * 2f));
        GlStateManager.popMatrix();

        if (mc.currentScreen == null) Nametag.renderSelf(p, x, y, z);
    }

    private EmoteManager() {}
}
