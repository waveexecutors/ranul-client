package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import dev.ranul.client.Config;
import java.util.Random;

/** Display-only: shows a random FPS number between your chosen min and max. Does not change real performance. */
public class SpoofFpsModule extends Module {
    private final Random rng = new Random();
    private long next;
    private int shown = 100;
    public SpoofFpsModule() { super("Spoof FPS", "Shows a random FPS in your min-max range", true, false, 0.01f, 0.50f); }

    @Override public void render(float pt) {
        int lo = Math.max(100, Math.min(100000, Config.data.spoofMin));
        int hi = Math.max(lo, Math.min(100000, Config.data.spoofMax));
        long now = System.currentTimeMillis();
        if (now >= next) { shown = lo + rng.nextInt(hi - lo + 1); next = now + 400; }
        textBox("FPS: " + shown);
    }
}