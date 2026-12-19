package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class DayCounterModule extends Module {
    public DayCounterModule() { super("Day Counter", "In-game day number", true, false, 0.01f, 0.74f); }
    @Override public void render(float pt) {
        long t = mc.theWorld == null ? 0 : mc.theWorld.getWorldTime();
        textBox("Day " + (t / 24000L + 1));
    }
}