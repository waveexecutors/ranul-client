package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class ComboModule extends Module {
    private int combo; private long last;
    public ComboModule() { super("Combo Counter", "Consecutive hits without being hit", true, false, 0.01f, 0.62f); }
    public void hit() { combo++; last = System.currentTimeMillis(); }
    @Override public void tick() {
        if (mc.thePlayer != null && mc.thePlayer.hurtTime == mc.thePlayer.maxHurtTime - 1 && mc.thePlayer.hurtTime > 0) combo = 0;
        if (System.currentTimeMillis() - last > 3000) combo = 0;
    }
    @Override public void render(float pt) { textBox(combo + " combo"); }
}