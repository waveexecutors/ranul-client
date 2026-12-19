package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class SpeedModule extends Module {
    private double bps;
    public SpeedModule() { super("Speed", "Blocks per second", true, false, 0.01f, 0.32f); }
    @Override public void tick() {
        if (mc.thePlayer == null) return;
        double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX, dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
        bps += (Math.sqrt(dx * dx + dz * dz) * 20.0 - bps) * 0.25;
    }
    @Override public void render(float pt) { textBox(String.format("Speed: %.1f b/s", bps)); }
}