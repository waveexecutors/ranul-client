package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class MemoryModule extends Module {
    public MemoryModule() { super("Memory", "Used / max memory", true, false, 0.01f, 0.56f); }
    @Override public void render(float pt) {
        Runtime r = Runtime.getRuntime();
        long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20;
        textBox("Mem: " + used + "/" + max + " MB");
    }
}