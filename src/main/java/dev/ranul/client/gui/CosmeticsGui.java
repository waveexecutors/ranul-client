package dev.ranul.client.gui;

import dev.ranul.client.Config;
import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Cosmetics on the left, the free ranuL+ nametag on the right. */
public class CosmeticsGui extends RanulScreen {
    private static class Toggle {
        final Btn btn; final String name; final Supplier<Boolean> state;
        Toggle(Btn btn, String name, Supplier<Boolean> state) { this.btn = btn; this.name = name; this.state = state; }
    }

    private final List<Toggle> toggles = new ArrayList<Toggle>();
    private float leftX, rightX, top;
    private static final float PANEL_W = 196, GAP = 14;

    public CosmeticsGui(GuiScreen parent) { super(parent); }

    private void addToggle(float x, float y, float w, final String name, Supplier<Boolean> state, Runnable flip) {
        Btn b = new Btn(x, y, w, 24, name, flip);
        btns.add(b);
        toggles.add(new Toggle(b, name, state));
    }

    @Override
    public void initGui() {
        btns.clear();
        toggles.clear();
        leftX = width / 2f - PANEL_W - GAP / 2f;
        rightX = width / 2f + GAP / 2f;
        top = Math.max(30f, height / 2f - 120f);

        for (int i = 0; i < CosmeticManager.IDS.length; i++) {
            final String id = CosmeticManager.IDS[i];
            addToggle(leftX + 8, top + 34 + i * 30, PANEL_W - 16, CosmeticManager.NAMES[i],
                    () -> CosmeticManager.enabled(id), () -> CosmeticManager.toggle(id));
        }
        addToggle(rightX + 8, top + 104, PANEL_W - 16, "Nametag",
                () -> Config.data.nametag, () -> { Config.data.nametag = !Config.data.nametag; Config.save(); });
        addToggle(rightX + 8, top + 134, PANEL_W - 16, "Show my nametag (F5)",
                () -> Config.data.ownNametag, () -> { Config.data.ownNametag = !Config.data.ownNametag; Config.save(); });
        btns.add(new Btn(width / 2f - 50, top + 250, 100, 22, "Done", this::back));
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        for (Toggle t : toggles) {
            boolean on = t.state.get();
            t.btn.label = t.name + ": " + (on ? "ON" : "OFF");
            t.btn.accent = on ? Draw.ACCENT : 0;
        }
        Draw.glass(leftX, top, PANEL_W, 240, 10, 0f, 0);
        Draw.glass(rightX, top, PANEL_W, 240, 10, 0f, 0);

        Draw.centeredScaled("Cosmetics", leftX + PANEL_W / 2f, top + 10, 1.5f, 0xFFFFFFFF);
        Draw.centered("Shown on your own player", leftX + PANEL_W / 2f, top + 24 + 142, 0xFF9080B0);
        Draw.centered("Original ranuL art, no server needed", leftX + PANEL_W / 2f, top + 24 + 154, 0xFF9080B0);

        // ranuL+ panel
        float rc = rightX + PANEL_W / 2f;
        Draw.image(Draw.LOGO_PLUS, rc - 26, top + 6, 52, 52, 0xFFFFFFFF);
        Draw.centeredScaled("ranuL+", rc, top + 60, 1.5f, 0xFFFF7AE6);
        Draw.centered("FREE nametag, for everyone", rc, top + 76, 0xFFB0A0D0);
        Draw.centered("Badge colour", rc, top + 168, 0xFFFFFFFF);
        for (int i = 0; i < Nametag.COLORS.length; i++) {
            float sx = swatchX(i), sy = top + 184;
            boolean sel = Nametag.COLORS[i] == Config.data.nametagColor;
            if (sel) Draw.circle(sx, sy, 9.5f, 0xFFFFFFFF);
            Draw.circle(sx, sy, 7.5f, 0xFF000000 | Nametag.COLORS[i]);
        }
        // live preview
        String name = mc.getSession().getUsername();
        int tw = mc.fontRendererObj.getStringWidth(name);
        float total = 12 + 4 + tw, px = rc - total / 2f, py = top + 204;
        Draw.roundRect(px - 5, py - 3, total + 10, 16, 4, 0x80000000);
        Draw.image(Draw.LOGO, px, py - 1, 12, 12, 0xFF000000 | Config.data.nametagColor);
        Draw.text(name, px + 16, py + 1, 0xFFFFFFFF);

        drawButtons(mx, my);
    }

    private float swatchX(int i) {
        float step = (PANEL_W - 28) / (Nametag.COLORS.length - 1);
        return rightX + 14 + i * step;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        if (button != 0) return;
        for (int i = 0; i < Nametag.COLORS.length; i++) {
            float dx = mx - swatchX(i), dy = my - (top + 184);
            if (dx * dx + dy * dy <= 100) {
                Config.data.nametagColor = Nametag.COLORS[i];
                Config.save();
                return;
            }
        }
    }
}
