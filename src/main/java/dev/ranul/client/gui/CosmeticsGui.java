package dev.ranul.client.gui;

import dev.ranul.client.Config;
import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Locker: category sidebar, cosmetic cards with Equip bars, and the free ranuL+ nametag page. */
public class CosmeticsGui extends RanulScreen {
    private static final float SIDE = 104;
    private float px, py, pw, ph;
    private int tab; // 0 cosmetics, 1 ranuL+

    public CosmeticsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        pw = Math.min(width - 16, 520);
        ph = Math.min(height - 16, 300);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
        btns.add(Btn.flat(px + 8, py + 40, SIDE - 8, 16, "Cosmetics", () -> tab = 0));
        btns.add(Btn.flat(px + 8, py + 60, SIDE - 8, 16, "ranuL+", () -> tab = 1));
    }

    private boolean in(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private float cx() { return px + SIDE + 12; }
    private float cwid() { return pw - SIDE - 24; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0xFF2A2A30);
        Draw.rect(px + SIDE + 4, py + 30, 1, ph - 31, 0xFF2A2A30);
        Draw.image(Draw.LOGO, px + 8, py + 5, 20, 20, 0xFFFFFFFF);
        Draw.spaced("Locker", px + 62, py + 10, 0xFFFFFFFF);
        btns.get(1).fill = tab == 0 ? 0xFF3B82F6 : 0;
        btns.get(2).fill = tab == 1 ? 0xFF3B82F6 : 0;
        if (tab == 0) drawCosmetics(mx, my); else drawPlus(mx, my);
        drawButtons(mx, my);
    }

    private void drawCosmetics(int mx, int my) {
        int cols = cwid() > 330 ? 3 : 2;
        float gap = 8, cw = (cwid() - (cols - 1) * gap) / cols, ch = 92;
        for (int i = 0; i < CosmeticManager.IDS.length; i++) {
            float x = cx() + (i % cols) * (cw + gap), y = py + 40 + (i / cols) * (ch + gap);
            boolean on = CosmeticManager.enabled(CosmeticManager.IDS[i]);
            Draw.roundRect(x, y, cw, ch, 5, 0xFF1C1C21);
            Draw.roundOutline(x, y, cw, ch, 5, on ? 0xFF229A5B : 0xFF2C2C33, 1f);
            Draw.sparkle(x + cw / 2f, y + 30, 16, on ? 0xFFFF14D2 : 0xFF6A6A78);
            Draw.sparkle(x + cw / 2f + 18, y + 17, 6, on ? 0xFFFFFFFF : 0xFF4A4A56);
            Draw.centered(CosmeticManager.NAMES[i], x + cw / 2f, y + 56, 0xFFD0D0D8);
            int bar = on ? 0xFFA21D44 : 0xFF229A5B;
            Draw.roundRect(x + 4, y + ch - 20, cw - 8, 15, 3, in(mx, my, x + 4, y + ch - 20, cw - 8, 15) ? bar + 0x00151515 : bar);
            Draw.spaced(on ? "Unequip" : "Equip", x + cw / 2f, y + ch - 16, 0xFFFFFFFF);
        }
        Draw.centered("Cosmetics show on your own player. Original ranuL art.", cx() + cwid() / 2f, py + ph - 14, 0xFF70707A);
    }

    private void drawPlus(int mx, int my) {
        float c = cx() + cwid() / 2f;
        Draw.image(Draw.LOGO_PLUS, c - 28, py + 36, 56, 56, 0xFFFFFFFF);
        Draw.spaced("ranuL+", c, py + 96, 0xFFFF7AE6);
        Draw.centered("Free nametag for everyone", c, py + 110, 0xFF9A9AA6);
        toggleBar(cx() + 10, py + 128, cwid() - 20, "Nametag", Config.data.nametag, mx, my);
        toggleBar(cx() + 10, py + 148, cwid() - 20, "Show my nametag (F5)", Config.data.ownNametag, mx, my);
        Draw.centered("Badge colour", c, py + 172, 0xFFD0D0D8);
        for (int i = 0; i < Nametag.COLORS.length; i++) {
            float sx = swatchX(i), sy = py + 190;
            if (Nametag.COLORS[i] == Config.data.nametagColor) Draw.circle(sx, sy, 9.5f, 0xFFFFFFFF);
            Draw.circle(sx, sy, 7.5f, 0xFF000000 | Nametag.COLORS[i]);
        }
        String name = mc.getSession().getUsername();
        float total = 16 + mc.fontRendererObj.getStringWidth(name), tx = c - total / 2f, ty = py + 210;
        Draw.roundRect(tx - 5, ty - 3, total + 10, 16, 4, 0x90000000);
        Draw.image(Draw.LOGO, tx, ty - 1, 12, 12, 0xFF000000 | Config.data.nametagColor);
        Draw.text(name, tx + 16, ty + 1, 0xFFFFFFFF);
    }

    private void toggleBar(float x, float y, float w, String label, boolean on, int mx, int my) {
        int bar = on ? 0xFF229A5B : 0xFFA21D44;
        Draw.roundRect(x, y, w, 16, 3, in(mx, my, x, y, w, 16) ? bar + 0x00151515 : bar);
        Draw.spaced(label + (on ? ": on" : ": off"), x + w / 2f, y + 4, 0xFFFFFFFF);
    }

    private float swatchX(int i) {
        float step = (cwid() - 40) / (Nametag.COLORS.length - 1);
        return cx() + 20 + i * step;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        if (button != 0) return;
        if (tab == 0) {
            int cols = cwid() > 330 ? 3 : 2;
            float gap = 8, cw = (cwid() - (cols - 1) * gap) / cols, ch = 92;
            for (int i = 0; i < CosmeticManager.IDS.length; i++) {
                float x = cx() + (i % cols) * (cw + gap), y = py + 40 + (i / cols) * (ch + gap);
                if (in(mx, my, x + 4, y + ch - 20, cw - 8, 15)) { CosmeticManager.toggle(CosmeticManager.IDS[i]); return; }
            }
        } else {
            if (in(mx, my, cx() + 10, py + 128, cwid() - 20, 16)) { Config.data.nametag = !Config.data.nametag; Config.save(); return; }
            if (in(mx, my, cx() + 10, py + 148, cwid() - 20, 16)) { Config.data.ownNametag = !Config.data.ownNametag; Config.save(); return; }
            for (int i = 0; i < Nametag.COLORS.length; i++) {
                float dx = mx - swatchX(i), dy = my - (py + 190);
                if (dx * dx + dy * dy <= 100) { Config.data.nametagColor = Nametag.COLORS[i]; Config.save(); return; }
            }
        }
    }
}
