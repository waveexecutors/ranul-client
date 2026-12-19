package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.client.settings.GameSettings;
import org.lwjgl.opengl.Display;

/** Trades some visuals for frames: no fancy graphics, clouds, shadows, particles or frame cap. */
public class FpsBoostModule extends Module {
    private boolean fancy, shadows, vsync;
    private int clouds, particles, limit, ao;

    public FpsBoostModule() { super("FPS Boost", "Uncapped FPS, fast graphics, fewer particles", false, false, 0, 0); }

    @Override public void onEnable() {
        GameSettings g = mc.gameSettings;
        fancy = g.fancyGraphics; clouds = g.clouds; particles = g.particleSetting;
        shadows = g.entityShadows; limit = g.limitFramerate; vsync = g.enableVsync; ao = g.ambientOcclusion;
        g.fancyGraphics = false; g.clouds = 0; g.particleSetting = 2;
        g.entityShadows = false; g.limitFramerate = 260; g.enableVsync = false; g.ambientOcclusion = 0;
        Display.setVSyncEnabled(false);
        reload();
    }

    @Override public void onDisable() {
        GameSettings g = mc.gameSettings;
        g.fancyGraphics = fancy; g.clouds = clouds; g.particleSetting = particles;
        g.entityShadows = shadows; g.limitFramerate = limit; g.enableVsync = vsync; g.ambientOcclusion = ao;
        Display.setVSyncEnabled(vsync);
        reload();
    }

    private void reload() { if (mc.renderGlobal != null && mc.theWorld != null) mc.renderGlobal.loadRenderers(); }
}