package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.settings.GameSettings;
import org.lwjgl.opengl.Display;

/**
 * Trades some visuals for frames: fast graphics, no clouds, shadows or smooth lighting, minimal particles,
 * VBO chunk rendering, uncapped frame rate, a 20 FPS idle cap while the window is in the background,
 * and far-away mobs are not rendered at all (see ClientEvents).
 */
public class FpsBoostModule extends Module {
    private boolean fancy, shadows, vsync, vbo, snooper, bob;
    private int clouds, particles, limit, ao, savedBackgroundLimit;
    private boolean throttled;
    private int distance, timer;
    private final Map<Entity, Double> weights = new WeakHashMap<Entity, Double>();

    public FpsBoostModule() { super("FPS Boost", "Uncapped FPS, fast graphics, VBOs, far-mob culling, idle throttle", false, false, 0, 0);
        slider("Max render distance", 8f, 4f, 16f, 1f);
        slider("Entity distance", 0.5f, 0.25f, 1f, 0.05f);
    }

    @Override public void onEnable() {
        GameSettings g = mc.gameSettings;
        fancy = g.fancyGraphics; clouds = g.clouds; particles = g.particleSetting; vbo = g.useVbo;
        shadows = g.entityShadows; limit = g.limitFramerate; vsync = g.enableVsync; ao = g.ambientOcclusion;
        snooper = g.snooperEnabled; bob = g.viewBobbing;
        g.fancyGraphics = false; g.clouds = 0; g.particleSetting = 2; g.useVbo = true; g.snooperEnabled = false;
        g.entityShadows = false; g.limitFramerate = 260; g.enableVsync = false; g.ambientOcclusion = 0;
        Display.setVSyncEnabled(false);
        distance = g.renderDistanceChunks;
        g.renderDistanceChunks = Math.min(distance, i("Max render distance"));
        throttled = false;
        reload();
    }

    @Override public void onDisable() {
        GameSettings g = mc.gameSettings;
        g.fancyGraphics = fancy; g.clouds = clouds; g.particleSetting = particles; g.useVbo = vbo;
        g.entityShadows = shadows; g.limitFramerate = throttled ? savedBackgroundLimit : limit;
        g.enableVsync = vsync; g.ambientOcclusion = ao; g.snooperEnabled = snooper;
        g.renderDistanceChunks = distance;
        for (Map.Entry<Entity, Double> e : weights.entrySet()) e.getKey().renderDistanceWeight = e.getValue();
        weights.clear();
        throttled = false;
        Display.setVSyncEnabled(vsync);
        reload();
    }

    /** Idle throttle: nobody is looking at the game while it is in the background. */
    @Override public void tick() {
        if (!enabled) return;
        // items, frames, arrows, mobs: stop drawing them sooner (players are never touched)
        if (++timer >= 10 && mc.theWorld != null) {
            timer = 0;
            float k = f("Entity distance");
            for (Entity e : mc.theWorld.loadedEntityList) {
                if (e instanceof EntityPlayer) continue;
                Double w = weights.get(e);
                if (w == null) { w = e.renderDistanceWeight; weights.put(e, w); }
                e.renderDistanceWeight = w * k;
            }
        }
        boolean active = Display.isActive();
        if (!active && !throttled) {
            savedBackgroundLimit = mc.gameSettings.limitFramerate;
            mc.gameSettings.limitFramerate = 20;
            throttled = true;
        } else if (active && throttled) {
            mc.gameSettings.limitFramerate = savedBackgroundLimit;
            throttled = false;
        }
    }

    private void reload() { if (mc.renderGlobal != null && mc.theWorld != null) mc.renderGlobal.loadRenderers(); }
}
