package dev.ranul.client.gui;

import dev.ranul.client.RanulClient;
import dev.ranul.client.emote.EmoteManager;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Radial emote picker. Hover a slice and click to play it. */
public class EmoteWheelGui extends RanulScreen {
    private static final float R_IN = 42, R_OUT = 118;

    public EmoteWheelGui(GuiScreen parent) { super(parent); }

    @Override protected boolean opaque() { return false; }

    private int slot(int i) {
        int[] s = dev.ranul.client.Config.data.emoteSlots;
        int id = (s != null && i < s.length) ? s[i] : i;
        return Math.max(0, Math.min(EmoteManager.NAMES.length - 1, id));
    }

    private int hovered(int mx, int my) {
        float dx = mx - width / 2f, dy = my - height / 2f;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < R_IN || dist > R_OUT + 14) return -1;
        double ang = Math.toDegrees(Math.atan2(dy, dx));
        double rel = (ang + 90 + 22.5 + 720) % 360;
        return (int) (rel / 45) % 8;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        float cx = width / 2f, cy = height / 2f;
        int hov = hovered(mx, my);
        for (int i = 0; i < 8; i++) {
            float a0 = i * 45f - 90f - 22.5f + 1.5f, a1 = i * 45f - 90f + 22.5f - 1.5f;
            boolean on = i == hov;
            float grow = on ? 8 : 0;
            Draw.ringSector(cx, cy, R_IN, R_OUT + grow, a0, a1, on ? 0x99FF14D2 : 0x30FFFFFF);
            Draw.ringSector(cx, cy, R_OUT + grow - 1.5f, R_OUT + grow, a0, a1, on ? 0xFFFFFFFF : 0x60FFFFFF);
            double mid = Math.toRadians(i * 45.0 - 90.0);
            float lr = (R_IN + R_OUT) / 2f + (on ? 4 : 0);
            Draw.centered(EmoteManager.NAMES[slot(i)], (float) (cx + Math.cos(mid) * lr), (float) (cy + Math.sin(mid) * lr) - 4, 0xFFFFFFFF);
        }
        Draw.smiley(cx, cy - 6, 9, 0xFFFFFFFF);
        Draw.centered("Emotes", cx, cy + 8, 0xFFB0A0D0);
        Draw.centered("Click an emote to play it. Pick which emotes go on the wheel in the Locker > Emotes tab.",
                cx, height - 16, 0xFF9080B0);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) return;
        int h = hovered(mx, my);
        if (h >= 0) {
            mc.displayGuiScreen(null);
            EmoteManager.play(slot(h));
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1 || key == RanulClient.EMOTES.getKeyCode()) back();
    }
}
