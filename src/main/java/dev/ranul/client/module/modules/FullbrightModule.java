package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class FullbrightModule extends Module {
    private float old = 1f;
    public FullbrightModule() { super("Fullbright", "Maximum brightness everywhere", false, false, 0, 0); }
    @Override public void onEnable() { old = mc.gameSettings.gammaSetting; }
    @Override public void tick() { mc.gameSettings.gammaSetting = 100f; }
    @Override public void onDisable() { mc.gameSettings.gammaSetting = Math.min(old, 1f); }
}