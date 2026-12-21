package dev.ranul.client.module.modules;

import dev.ranul.client.RanulClient;
import dev.ranul.client.module.Module;
import net.minecraft.client.entity.EntityPlayerSP;
import org.lwjgl.input.Mouse;

/**
 * Freelook (hold the key): the camera orbits you while your player keeps facing forward.
 * Snaplook (hold the key): snaps to another perspective and returns when released.
 */
public class FreelookModule extends Module {
    private boolean freeActive, snapActive, swapped;
    private int prevView = -1;
    private float camYaw, camPitch, sYaw, sPYaw, sPitch, sPPitch;

    public FreelookModule() {
        super("Snaplook / Freelook", "Hold a key to look around freely or snap to another perspective", false, false, 0, 0);
        group = "1.7 Visuals";
        choice("Freelook view", 0, "Back", "Front");
        choice("Snaplook view", 1, "Back", "Front");
        toggle("Invert freelook pitch", false);
    }

    public boolean freelooking() { return enabled && freeActive; }

    @Override public void onDisable() {
        freeActive = false;
        snapActive = false;
        restoreView();
    }

    private void restoreView() {
        if (prevView >= 0) { mc.gameSettings.thirdPersonView = prevView; prevView = -1; }
    }

    private void setView(int v) {
        if (prevView < 0) prevView = mc.gameSettings.thirdPersonView;
        mc.gameSettings.thirdPersonView = v;
    }

    @Override public void tick() {
        EntityPlayerSP p = mc.thePlayer;
        boolean inGame = p != null && mc.currentScreen == null;
        boolean free = inGame && RanulClient.FREELOOK.isKeyDown();
        boolean snap = inGame && !free && RanulClient.SNAPLOOK.isKeyDown();
        if (free && !freeActive) {
            camYaw = p.rotationYaw;
            camPitch = p.rotationPitch;
            setView(i("Freelook view") == 1 ? 2 : 1);
        }
        if (snap && !snapActive) setView(i("Snaplook view") == 1 ? 2 : 1);
        boolean was = freeActive || snapActive;
        freeActive = free;
        snapActive = snap;
        if (was && !free && !snap) restoreView();
    }

    /** Start of a render frame: take the mouse for the camera and show the camera angles to the renderer. */
    public void renderStart() {
        EntityPlayerSP p = mc.thePlayer;
        if (!enabled || !freeActive || p == null || mc.currentScreen != null) return;
        if (Mouse.isGrabbed()) {
            float sens = mc.gameSettings.mouseSensitivity * 0.6f + 0.2f;
            float k = sens * sens * sens * 8f;
            float dx = Mouse.getDX() * k, dy = Mouse.getDY() * k;
            if (mc.gameSettings.invertMouse) dy = -dy;
            if (b("Invert freelook pitch")) dy = -dy;
            camYaw += dx * 0.15f;
            camPitch = Math.max(-90f, Math.min(90f, camPitch - dy * 0.15f));
        }
        sYaw = p.rotationYaw; sPYaw = p.prevRotationYaw; sPitch = p.rotationPitch; sPPitch = p.prevRotationPitch;
        p.rotationYaw = camYaw; p.prevRotationYaw = camYaw;
        p.rotationPitch = camPitch; p.prevRotationPitch = camPitch;
        swapped = true;
    }

    /** End of the render frame: give the player its real angles back. */
    public void renderEnd() {
        EntityPlayerSP p = mc.thePlayer;
        if (!swapped) return;
        swapped = false;
        if (p == null) return;
        p.rotationYaw = sYaw; p.prevRotationYaw = sPYaw; p.rotationPitch = sPitch; p.prevRotationPitch = sPPitch;
    }
}
