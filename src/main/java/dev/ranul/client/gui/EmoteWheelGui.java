package dev.ranul.client.gui;

import dev.ranul.client.Config;
import dev.ranul.client.RanulClient;
import dev.ranul.client.emote.EmoteManager;
import dev.ranul.client.emote.Emotes;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Circular emote wheel: every slot shows a 3D dummy performing its emote. Hover and click to play. */
public class EmoteWheelGui extends RanulScreen {
    private static final float R_IN = 46, R_OUT = 138;

    public EmoteWheelGui(GuiScreen parent) { super(parent); }

    @Override protected boolean opaque() { return false; }

    private int slot(int i) {
        int[] s = Config.data.emoteSlots;
        int id = (s != null && i < s.length) ? s[i] : i;
        return Math.max(0, Math.min(Emotes.count() - 1, id));
    }

    private int hovered(int mx, int my) {
        float dx = mx - width / 2f, dy = my - height / 2f;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < R_IN || dist > R_OUT + 10) return -1;
        double ang = Math.toDegrees(Math.atan2(dy, dx));
        double rel = (ang + 90 + 22.5 + 720) % 360;
        return (int) (rel / 45) % 8;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        float cx = width / 2f, cy = height / 2f;
        if (!Emotes.ready) {
            Draw.centered("Loading emotes...", cx, cy - 4, 0xFFB0B0BA);
            return;
        }
        int hov = hovered(mx, my);
        Draw.circle(cx, cy, R_OUT + 14, 0x50000000);
        for (int i = 0; i < 8; i++) Draw.ringSector(cx, cy, R_OUT + 10, R_OUT + 11.5f, i * 45f, i * 45f + 45.5f, 0x70FFFFFF);
        for (int i = 0; i < 8; i++) {
            float a0 = i * 45f - 90f - 22.5f + 1.2f, a1 = i * 45f - 90f + 22.5f - 1.2f;
            boolean on = i == hov;
            float grow = on ? 6 : 0;
            Draw.ringSector(cx, cy, R_IN, R_OUT + grow, a0, a1, on ? 0x80FF14D2 : 0x38FFFFFF);
            Draw.ringSector(cx, cy, R_OUT + grow - 1.5f, R_OUT + grow, a0, a1, on ? 0xFFFFFFFF : 0x60FFFFFF);
        }
        Draw.circle(cx, cy, R_IN - 2, 0xF0121216);
        for (int i = 0; i < 8; i++) Draw.ringSector(cx, cy, R_IN - 3, R_IN - 1.5f, i * 45f, i * 45f + 45.5f, 0x90FFFFFF);

        // dummies after the fills, so the depth clear inside Dummy.render never hides UI drawn later
        for (int i = 0; i < 8; i++) {
            double mid = Math.toRadians(i * 45.0 - 90.0);
            float lr = (R_IN + R_OUT) / 2f;
            float sx = (float) (cx + Math.cos(mid) * lr), sy = (float) (cy + Math.sin(mid) * lr);
            boolean on = i == hov;
            float scale = on ? 40f : 33f;
            Dummy.render(sx, sy + scale * 0.94f, scale, slot(i), on, true);
        }

        Emotes.Emote e = hov >= 0 ? Emotes.get(slot(hov)) : Emotes.get(EmoteManager.active() ? EmoteManager.current() : -1);
        if (hov >= 0 && e != null) {
            Draw.centeredScaled(e.name, cx, cy - 10, 0.9f, 0xFFFFFFFF);
            Draw.centered(e.looping ? "Loops" : "Plays once", cx, cy + 3, 0xFFB0A0D0);
            Draw.centered("Click to play", cx, cy + 14, 0xFF8A8AA0);
        } else if (EmoteManager.active() && e != null) {
            Draw.centered("Playing", cx, cy - 12, 0xFFB0A0D0);
            Draw.centered(e.name, cx, cy - 1, 0xFFFFFFFF);
            Draw.centered("Click to stop", cx, cy + 12, 0xFF8A8AA0);
        } else {
            Draw.smiley(cx, cy - 8, 9, 0xFFFFFFFF);
            Draw.centered("Emotes", cx, cy + 8, 0xFFB0A0D0);
        }
        Draw.centered("Pick which emotes go on the wheel in the Locker > Emotes tab.  Sneak to stop an emote.",
                cx, height - 16, 0xFF9080B0);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0 || !Emotes.ready) return;
        int h = hovered(mx, my);
        if (h >= 0) {
            mc.displayGuiScreen(null);
            EmoteManager.play(slot(h));
        } else if (Math.hypot(mx - width / 2f, my - height / 2f) < R_IN && EmoteManager.active()) {
            mc.displayGuiScreen(null);
            EmoteManager.stop();
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1 || key == RanulClient.EMOTES.getKeyCode()) back();
    }
}
