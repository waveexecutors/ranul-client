package dev.ranul.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

/** Lightweight glass button with a hover animation. */
public class Btn {
    public static final int ICON_NONE = 0, ICON_EMOTE = 1, ICON_COSMETIC = 2;

    public float x, y, w, h;
    public String label;
    public Runnable action;
    public int icon = ICON_NONE;
    public boolean round;
    public int accent;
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

    public boolean hit(int mx, int my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void draw(int mx, int my) {
        hover += ((hit(mx, my) ? 1f : 0f) - hover) * 0.3f;
        float grow = hover * 1.0f;
        float r = round ? (w + grow * 2) / 2f : 7f;
        Draw.glass(x - grow, y - grow, w + grow * 2, h + grow * 2, r, hover, accent);
        float cx = x + w / 2f, cy = y + h / 2f;
        if (icon == ICON_EMOTE) {
            Draw.smiley(cx, cy, w * 0.3f, 0xFFFFFFFF);
        } else if (icon == ICON_COSMETIC) {
            Draw.sparkle(cx - w * 0.08f, cy + w * 0.06f, w * 0.30f, 0xFFFFFFFF);
            Draw.sparkle(cx + w * 0.2f, cy - w * 0.2f, w * 0.14f, 0xFFFFFFFF);
        }
        if (label != null) {
            Draw.centered(label, cx, cy - 4, 0xFFFFFFFF);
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
