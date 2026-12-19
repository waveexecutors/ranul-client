package dev.ranul.client.emote;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Local emotes. They animate your own player model with whole-body transforms
 * (spins, flips, hops), so they need no server support. Other players cannot see them.
 */
public final class EmoteManager {
    public static final String[] NAMES = {"Spin", "Bounce", "Flip", "Dance", "Bow", "Wobble", "Helicopter", "Levitate"};
    private static final float[] DURATION = {1.6f, 2.0f, 1.2f, 4.0f, 1.4f, 2.5f, 2.0f, 3.0f};

    private static int current = -1;
    private static long start;
    private static int previousView;

    public static boolean active() { return current >= 0; }

    public static void play(int id) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        if (current < 0) previousView = mc.gameSettings.thirdPersonView;
        current = id;
        start = System.currentTimeMillis();
        mc.gameSettings.thirdPersonView = 2; // look at yourself from the front
    }

    public static void stop() {
        if (current < 0) return;
        current = -1;
        Minecraft.getMinecraft().gameSettings.thirdPersonView = previousView;
    }

    /** Called every client tick. */
    public static void tick() {
        if (current < 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) { current = -1; return; }
        float t = (System.currentTimeMillis() - start) / 1000f;
        boolean moved = mc.thePlayer.movementInput != null
                && (mc.thePlayer.movementInput.moveForward != 0 || mc.thePlayer.movementInput.moveStrafe != 0
                || mc.thePlayer.movementInput.jump);
        if (t > DURATION[current] || moved) stop();
    }

    /**
     * Applies the emote to the GL matrix. x, y, z are the player's feet relative to the camera.
     * The caller must push/pop the matrix around the player render.
     */
    public static void apply(EntityPlayer p, double x, double y, double z, float pt) {
        if (current < 0) return;
        float t = (System.currentTimeMillis() - start) / 1000f;
        float d = DURATION[current];
        float pr = Math.min(t / d, 1f);
        // model-forward frame: matches the rotation the player renderer applies
        float a = 180f - (p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt);
        float tau = (float) (Math.PI * 2);

        GlStateManager.translate(x, y, z);
        switch (current) {
            case 0: // Spin
                GlStateManager.rotate(pr * 720f, 0, 1, 0);
                break;
            case 1: // Bounce
                GlStateManager.translate(0, Math.abs(Math.sin(t * tau * 1.25)) * 0.6, 0);
                break;
            case 2: { // Flip
                GlStateManager.translate(0, 4 * pr * (1 - pr) * 1.3, 0);
                GlStateManager.translate(0, 0.9, 0);
                local(a, pr * 360f, 1, 0, 0);
                GlStateManager.translate(0, -0.9, 0);
                break;
            }
            case 3: // Dance
                GlStateManager.translate(0, Math.abs(Math.sin(t * tau * 1.6)) * 0.18, 0);
                GlStateManager.rotate((float) Math.sin(t * tau * 0.8) * 25f, 0, 1, 0);
                local(a, (float) Math.sin(t * tau * 1.6) * 10f, 0, 0, 1);
                break;
            case 4: { // Bow
                float s = (float) Math.sin(Math.PI * pr);
                GlStateManager.translate(0, 0.8, 0);
                local(a, -50f * Math.min(1f, s * 1.6f), 1, 0, 0);
                GlStateManager.translate(0, -0.8, 0);
                break;
            }
            case 5: // Wobble
                local(a, (float) Math.sin(t * tau * 3f) * 14f, 0, 0, 1);
                GlStateManager.rotate((float) Math.sin(t * tau * 1.5f) * 12f, 0, 1, 0);
                break;
            case 6: // Helicopter
                GlStateManager.translate(0, Math.sin(Math.PI * pr) * 0.8, 0);
                GlStateManager.rotate(pr * 1440f, 0, 1, 0);
                break;
            default: { // Levitate
                float s = (float) Math.sin(Math.PI * pr);
                GlStateManager.translate(0, 0.6 * Math.min(1f, s * 2f), 0);
                GlStateManager.rotate(pr * 180f, 0, 1, 0);
            }
        }
        GlStateManager.translate(-x, -y, -z);
    }

    /** Rotates about an axis expressed in the player's own (facing) frame. */
    private static void local(float frameYaw, float angle, float ax, float ay, float az) {
        GlStateManager.rotate(frameYaw, 0, 1, 0);
        GlStateManager.rotate(angle, ax, ay, az);
        GlStateManager.rotate(-frameYaw, 0, 1, 0);
    }

    private EmoteManager() {}
}
