package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import dev.ranul.client.RanulClient;

public class ZoomModule extends Module {
    private boolean zooming, prevSmooth;
    public ZoomModule() { super("Zoom", "Hold C to zoom in", false, true, 0, 0); }
    public boolean isZooming() { return enabled && zooming; }
    @Override public void tick() {
        boolean z = RanulClient.ZOOM.isKeyDown() && mc.currentScreen == null;
        if (z != zooming) {
            zooming = z;
            if (z) { prevSmooth = mc.gameSettings.smoothCamera; mc.gameSettings.smoothCamera = true; }
            else mc.gameSettings.smoothCamera = prevSmooth;
        }
    }
    @Override public void onDisable() { if (zooming) { zooming = false; mc.gameSettings.smoothCamera = prevSmooth; } }
}