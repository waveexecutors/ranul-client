package dev.ranul.client.gui;

import dev.ranul.client.module.Module;
import dev.ranul.client.module.ModuleManager;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** Options of one module: sliders, toggles, choices and colour swatches. */
public class ModSettingsGui extends RanulScreen {
    private static final float ROW = 24;
    private final Module m;
    private float px, py, pw, ph, scroll;
    private int drag = -1;

    public ModSettingsGui(GuiScreen parent, Module m) {
        super(parent);
        this.m = m;
    }

    @Override
    public void initGui() {
        btns.clear();
        pw = Math.min(width - 16, 340);
        ph = Math.min(height - 16, 300);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
    }

    private float top() { return py + 62; }
    private float bottom() { return py + ph - 8; }
    private float rowY(int i) { return top() + i * ROW - scroll; }
    private float maxScroll() { return Math.max(0f, m.settings.size() * ROW - (bottom() - top())); }
    private boolean in(int mx, int my, float x, float y, float w, float h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }
    private float ctlX() { return px + pw * 0.46f; }
    private float ctlW() { return pw - (ctlX() - px) - 14; }

    private void changed() { ModuleManager.saveAll(); }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0xFF2A2A30);
        Draw.spaced(m.name, px + pw / 2f, py + 11, 0xFFFFFFFF);
        float bx = px + 10, bw = pw - 20;
        Draw.roundRect(bx, py + 36, bw, 17, 3, m.enabled ? 0xFF229A5B : 0xFFA21D44);
        Draw.spaced(m.enabled ? "Enabled" : "Disabled", px + pw / 2f, py + 41, 0xFFFFFFFF);

        scroll = Math.max(0f, Math.min(maxScroll(), scroll));
        Draw.scissor(px + 4, top(), pw - 8, bottom() - top());
        for (int i = 0; i < m.settings.size(); i++) {
            Module.Setting s = m.settings.get(i);
            float y = rowY(i);
            if (y + ROW < top() || y > bottom()) continue;
            Draw.text(Fonts.trim(s.name, (int) (ctlX() - px - 14)), px + 12, y + 7, 0xFFD0D0D8);
            float x = ctlX(), w = ctlW();
            if (s.type == Module.Setting.SLIDER) {
                float frac = (s.v - s.min) / (s.max - s.min);
                Draw.roundRect(x, y + 10, w - 34, 4, 2, 0xFF2C2C33);
                Draw.roundRect(x, y + 10, (w - 34) * frac, 4, 2, 0xFF3B82F6);
                Draw.circle(x + (w - 34) * frac, y + 12, 5, 0xFFFFFFFF);
                String v = s.step >= 1f ? String.valueOf(Math.round(s.v)) : String.format("%.2f", s.v);
                Draw.text(v, x + w - 30, y + 7, 0xFFB0B0BA);
            } else if (s.type == Module.Setting.TOGGLE) {
                boolean on = s.v >= 0.5f;
                Draw.roundRect(x, y + 3, 44, 15, 3, on ? 0xFF229A5B : 0xFFA21D44);
                Draw.spaced(on ? "On" : "Off", x + 22, y + 7, 0xFFFFFFFF);
            } else if (s.type == Module.Setting.CHOICE) {
                Draw.roundRect(x, y + 3, w, 15, 3, in(mx, my, x, y + 3, w, 15) ? 0xFF38383F : 0xFF2A2A30);
                Draw.spaced(s.opts[Math.max(0, Math.min(s.opts.length - 1, Math.round(s.v)))], x + w / 2f, y + 7, 0xFFE6E6E6);
            } else {
                float step = Math.min(18f, w / Module.PALETTE.length);
                for (int c = 0; c < Module.PALETTE.length; c++) {
                    float cx = x + step * c + step / 2f;
                    if (c == Math.round(s.v)) Draw.circle(cx, y + 11, 7.5f, 0xFFFFFFFF);
                    Draw.circle(cx, y + 11, 6f, 0xFF000000 | Module.PALETTE[c]);
                }
            }
        }
        Draw.scissorOff();
        drawButtons(mx, my);
    }

    private void setSlider(Module.Setting s, int mx) {
        float x = ctlX(), w = ctlW() - 34;
        float frac = Math.max(0f, Math.min(1f, (mx - x) / w));
        float v = s.min + (s.max - s.min) * frac;
        v = Math.round(v / s.step) * s.step;
        s.v = Math.max(s.min, Math.min(s.max, v));
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        if (button != 0) return;
        if (in(mx, my, px + 10, py + 36, pw - 20, 17)) { m.toggle(); changed(); return; }
        if (my < top() || my > bottom()) return;
        for (int i = 0; i < m.settings.size(); i++) {
            Module.Setting s = m.settings.get(i);
            float y = rowY(i), x = ctlX(), w = ctlW();
            if (my < y || my > y + ROW) continue;
            if (s.type == Module.Setting.SLIDER) {
                if (in(mx, my, x - 6, y + 4, w - 28, 16)) { drag = i; setSlider(s, mx); }
            } else if (s.type == Module.Setting.TOGGLE) {
                if (in(mx, my, x, y + 3, 44, 15)) { s.v = s.v >= 0.5f ? 0f : 1f; changed(); }
            } else if (s.type == Module.Setting.CHOICE) {
                if (in(mx, my, x, y + 3, w, 15)) { s.v = (Math.round(s.v) + 1) % s.opts.length; changed(); }
            } else {
                float step = Math.min(18f, w / Module.PALETTE.length);
                for (int c = 0; c < Module.PALETTE.length; c++) {
                    float cx = x + step * c + step / 2f, dx = mx - cx, dy = my - (y + 11);
                    if (dx * dx + dy * dy <= 49f) { s.v = c; changed(); break; }
                }
            }
            return;
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (drag >= 0 && drag < m.settings.size()) setSlider(m.settings.get(drag), mx);
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        if (drag >= 0) { drag = -1; changed(); }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll -= Math.signum(wheel) * 20f;
    }
}
