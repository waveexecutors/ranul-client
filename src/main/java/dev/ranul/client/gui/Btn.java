package dev.ranul.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

/** Lightweight glass button with a hover animation. */
public class Btn {
    public static final int ICON_NONE = 0, ICON_EMOTE = 1, ICON_COSMETIC = 2, ICON_MODS = 3, ICON_GEAR = 4;

    public float x, y, w, h;
    public String label;
    public Runnable action;
    public int icon = ICON_NONE;
    public boolean round;
    public int accent;
    public boolean flat;
    public String glyph; // icon font glyph name
    public int fill;
    private float hover;

    public Btn(float x, float y, float w, float h, String label, Runnable action) {
        this.x = x; this.y = y; this.w = w; this.h = h; this.label = label; this.action = action;
    }

    public static Btn icon(float cx, float cy, float size, int icon, Runnable action) {
        Btn b = new Btn(cx - size / 2f, cy - size / 2f, size, size, null, action);
        b.icon = icon;
        b.round = true;
        return b;
    }

    /** Flat dark Lunar-style button with letter-spaced caps. */
    public static Btn flat(float x, float y, float w, float h, String label, Runnable action) {
        Btn b = new Btn(x, y, w, h, label, action);
        b.flat = true;
        return b;
    }

    public static Btn square(float x, float y, float s, int icon, String label, Runnable action) {
        Btn b = flat(x, y, s, s, label, action);
        b.icon = icon;
        return b;
    }

    public boolean hit(int mx, int my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void draw(int mx, int my) {
        hover += ((hit(mx, my) ? 1f : 0f) - hover) * 0.3f;
        if (flat) {
            int base = fill != 0 ? fill : 0xFF2A2A30;
            int c = hover > 0.5f ? lighten(base) : base;
            Draw.flat(x, y, w, h, c);
            float fx = x + w / 2f, fy = y + h / 2f;
            String gl = glyph != null ? glyph : ("X".equals(label) ? "close" : iconName());
            if (gl != null) Icons.draw(gl, fx, fy, Math.min(w, h) * 0.62f, 0xFFFFFFFF);
            else drawIcon(fx, fy);
            if (label != null && !"X".equals(label)) Draw.spaced(label, fx, fy - 4, 0xFFE6E6E6);
            return;
        }
        float grow = hover * 1.0f;
        float r = round ? (w + grow * 2) / 2f : 7f;
        Draw.glass(x - grow, y - grow, w + grow * 2, h + grow * 2, r, hover, accent);
        float cx = x + w / 2f, cy = y + h / 2f;
        if (iconName() != null) Icons.draw(iconName(), cx, cy, w * 0.55f, 0xFFFFFFFF);
        if (label != null) {
            Draw.centered(label, cx, cy - 4, 0xFFFFFFFF);
        }
    }

    private String iconName() {
        return icon == ICON_EMOTE ? "emote" : icon == ICON_COSMETIC ? "shirt" : icon == ICON_MODS ? "mods" : icon == ICON_GEAR ? "gear" : null;
    }

    private static int lighten(int c) {
        int r = Math.min(255, ((c >> 16) & 255) + 22), g = Math.min(255, ((c >> 8) & 255) + 22), b = Math.min(255, (c & 255) + 22);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void drawIcon(float cx, float cy) {
        float s = Math.min(w, h);
        if (icon == ICON_COSMETIC) {
            Draw.sparkle(cx - s * 0.06f, cy + s * 0.05f, s * 0.3f, 0xFFFFFFFF);
            Draw.sparkle(cx + s * 0.2f, cy - s * 0.2f, s * 0.13f, 0xFFFFFFFF);
        } else if (icon == ICON_EMOTE) {
            Draw.smiley(cx, cy, s * 0.3f, 0xFFFFFFFF);
        } else if (icon == ICON_MODS) {
            for (int i = 0; i < 4; i++) {
                Draw.roundRect(cx - s * 0.28f + (i % 2) * s * 0.3f, cy - s * 0.28f + (i / 2) * s * 0.3f, s * 0.26f, s * 0.26f, 1.5f, 0xFFFFFFFF);
            }
        } else if (icon == ICON_GEAR) {
            Draw.circle(cx, cy, s * 0.3f, 0xFFFFFFFF);
            Draw.circle(cx, cy, s * 0.13f, 0xFF2A2A30);
        }
    }

    public boolean click(int mx, int my, int button) {
        if (button == 0 && hit(mx, my)) {
            Minecraft.getMinecraft().getSoundHandler().playSound(
                    PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
            if (action != null) action.run();
            return true;
        }
        return false;
    }
}
