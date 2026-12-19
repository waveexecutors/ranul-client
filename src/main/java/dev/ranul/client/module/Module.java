package dev.ranul.client.module;

import dev.ranul.client.Config;
import dev.ranul.client.gui.Draw;
import net.minecraft.client.Minecraft;

/** A client feature. HUD modules draw themselves at local (0,0); the manager positions and scales them. */
public abstract class Module {
    protected final Minecraft mc = Minecraft.getMinecraft();
    public final String name;
    public final String description;
    public final boolean hud;
    public final boolean defaultOn;
    public final float defX, defY;
    public boolean enabled;
    public float x, y, scale = 1f; // x, y are fractions of the scaled screen
    public int w = 60, h = 14;     // size from the last render, unscaled

    protected Module(String name, String description, boolean hud, boolean defaultOn, float x, float y) {
        this.name = name;
        this.description = description;
        this.hud = hud;
        this.defaultOn = defaultOn;
        this.defX = x;
        this.defY = y;
        this.enabled = defaultOn;
        this.x = x;
        this.y = y;
    }

    public void setEnabled(boolean on) {
        if (on == enabled) return;
        enabled = on;
        if (on) onEnable(); else onDisable();
        Config.save();
    }

    public void toggle() { setEnabled(!enabled); }

    public void onEnable() {}
    public void onDisable() {}
    public void tick() {}
    public void render(float partialTicks) {}

    public float px(int sw) { return Math.max(0f, Math.min(x * sw, sw - w * scale)); }
    public float py(int sh) { return Math.max(0f, Math.min(y * sh, sh - h * scale)); }

    /** Draws a glass box with the given lines, and records the module size. */
    protected void textBox(String... lines) {
        int width = 0;
        for (String l : lines) width = Math.max(width, mc.fontRendererObj.getStringWidth(l));
        w = width + 10;
        h = lines.length * 10 + 4;
        Draw.roundRect(0, 0, w, h, 4, 0x78000000);
        Draw.roundOutline(0, 0, w, h, 4, 0x40FFFFFF, 1f);
        for (int i = 0; i < lines.length; i++) {
            Draw.text(lines[i], 5, 3 + i * 10, 0xFFFFFFFF);
        }
    }
}
