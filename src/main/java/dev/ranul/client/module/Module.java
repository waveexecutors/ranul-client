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
    public String group; // modules that share a group are shown together in one card (e.g. 1.7 Visuals)
    public float x, y, scale = 1f; // x, y are fractions of the scaled screen
    public int w = 60, h = 14;     // size from the last render, unscaled

    /** One configurable option of a module. Sliders and toggles keep their value in v; choices and colours keep an index. */
    public static final class Setting {
        public static final int SLIDER = 0, TOGGLE = 1, CHOICE = 2, COLOR = 3;
        public final String name;
        public final int type;
        public float v, min, max, step;
        public final String[] opts;
        Setting(String name, int type, float v, float min, float max, float step, String[] opts) {
            this.name = name; this.type = type; this.v = v; this.min = min; this.max = max; this.step = step; this.opts = opts;
        }
    }

    public static final int[] PALETTE = {0xFF3B30, 0xFF9500, 0xFFE600, 0x30D158, 0x00C7FF, 0x3B82F6, 0xFF14D2, 0xFFFFFF, 0x000000};
    public final java.util.List<Setting> settings = new java.util.ArrayList<Setting>();

    protected Module slider(String n, float def, float min, float max, float step) {
        settings.add(new Setting(n, Setting.SLIDER, def, min, max, step, null));
        return this;
    }
    protected Module toggle(String n, boolean def) {
        settings.add(new Setting(n, Setting.TOGGLE, def ? 1f : 0f, 0, 1, 1, null));
        return this;
    }
    protected Module choice(String n, int def, String... opts) {
        settings.add(new Setting(n, Setting.CHOICE, def, 0, opts.length - 1, 1, opts));
        return this;
    }
    protected Module color(String n, int def) {
        settings.add(new Setting(n, Setting.COLOR, def, 0, PALETTE.length - 1, 1, null));
        return this;
    }

    public Setting setting(String n) {
        for (Setting s : settings) if (s.name.equals(n)) return s;
        return null;
    }
    public float f(String n) { Setting s = setting(n); return s == null ? 0f : s.v; }
    public boolean b(String n) { return f(n) >= 0.5f; }
    public int i(String n) { return Math.round(f(n)); }
    public int rgb(String n) { return PALETTE[Math.max(0, Math.min(PALETTE.length - 1, i(n)))]; }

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
        for (String l : lines) width = Math.max(width, dev.ranul.client.gui.Fonts.width(l));
        w = width + 10;
        h = lines.length * 10 + 4;
        Draw.roundRect(0, 0, w, h, 4, 0x78000000);
        Draw.roundOutline(0, 0, w, h, 4, 0x40FFFFFF, 1f);
        for (int i = 0; i < lines.length; i++) {
            Draw.text(lines[i], 5, 3 + i * 10, 0xFFFFFFFF);
        }
    }
}
