package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.client.Minecraft;

public class FpsModule extends Module {
    public FpsModule() { super("FPS", "Shows your frame rate", true, true, 0.01f, 0.02f); }
    @Override public void render(float pt) { textBox("FPS: " + Minecraft.getDebugFPS()); }
}