package dev.ranul.client.gui;

import dev.ranul.client.Config;
import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import dev.ranul.client.emote.EmoteManager;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Locker: Cosmetics, Capes, Emotes (pick your wheel) and ranuL+, with a live 3D dummy on the right. */
public class CosmeticsGui extends RanulScreen {
    private static final float SIDE = 100, DW = 128;
    private static final String[] TABS = {"Cosmetics", "Capes", "Emotes", "ranuL+"};
    private float px, py, pw, ph;
    private int tab, selSlot, capeScroll, hoverPose = -1;

    public CosmeticsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        pw = Math.min(width - 16, 600);
        ph = Math.min(height - 16, 310);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
        for (int i = 0; i < TABS.length; i++) {
            final int t = i;
            btns.add(Btn.flat(px + 8, py + 40 + i * 20, SIDE - 8, 16, TABS[i], () -> tab = t));
        }
    }

    private boolean in(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private float cx() { return px + SIDE + 12; }
    private float cwid() { return pw - SIDE - DW - 36; }
    private float dx() { return px + pw - DW - 8; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0xFF2A2A30);
        Draw.rect(px + SIDE + 4, py + 30, 1, ph - 31, 0xFF2A2A30);
        Draw.image(Draw.LOGO, px + 8, py + 5, 20, 20, 0xFFFFFFFF);
        Draw.spaced("Locker", px + 62, py + 10, 0xFFFFFFFF);
        for (int i = 0; i < TABS.length; i++) btns.get(i + 1).fill = tab == i ? 0xFF3B82F6 : 0;

        hoverPose = -1;
        if (tab == 0) drawCosmetics(mx, my);
        else if (tab == 1) drawCapes(mx, my);
        else if (tab == 2) drawEmotes(mx, my);
        else drawPlus(mx, my);
        drawDummy();
        drawButtons(mx, my);
    }

    // ---- dummy preview (replaces the old logo/text panel)
    private void drawDummy() {
        float x = dx(), y = py + 36, h = ph - 44;
        Draw.roundRect(x, y, DW, h, 5, 0xFF16161B);
        Draw.roundOutline(x, y, DW, h, 5, 0xFF2C2C33, 1f);
        Draw.rect(x + 14, y + h - 24, DW - 28, 1, 0xFF2C2C33);
        if (Config.data.nametag) {
            String name = mc.getSession().getUsername();
            float total = 14 + mc.fontRendererObj.getStringWidth(name), tx = x + DW / 2f - total / 2f;
            Draw.roundRect(tx - 4, y + 6, total + 8, 14, 3, 0xA0000000);
            Draw.image(Draw.LOGO, tx, y + 7, 11, 11, 0xFF000000 | Config.data.nametagColor);
            Draw.text(name, tx + 14, y + 10, 0xFFFFFFFF);
        }
        Dummy.render(x + DW / 2f, y + h - 28, (h - 70) / 2.05f, hoverPose);
        String label = hoverPose >= 0 ? EmoteManager.NAMES[hoverPose] : "Preview";
        Draw.spaced(label, x + DW / 2f, y + h - 16, 0xFF9A9AA6);
    }

    // ---- cosmetics tab
    private float cardW() { return (cwid() - 8) / 2f; }
    private float cardX(int i) { return cx() + (i % 2) * (cardW() + 8); }
    private float cardY(int i) { return py + 38 + (i / 2) * 88; }

    private void drawCosmetics(int mx, int my) {
        for (int i = 0; i < CosmeticManager.IDS.length; i++) {
            float x = cardX(i), y = cardY(i), cw = cardW();
            boolean on = CosmeticManager.enabled(CosmeticManager.IDS[i]);
            Draw.roundRect(x, y, cw, 80, 5, 0xFF1C1C21);
            Draw.roundOutline(x, y, cw, 80, 5, on ? 0xFF229A5B : 0xFF2C2C33, 1f);
            Draw.sparkle(x + cw / 2f, y + 24, 14, on ? 0xFFFF14D2 : 0xFF6A6A78);
            Draw.centered(CosmeticManager.NAMES[i], x + cw / 2f, y + 46, 0xFFD0D0D8);
            bar(x + 4, y + 60, cw - 8, on ? "Unequip" : "Equip", on ? 0xFFA21D44 : 0xFF229A5B, mx, my);
        }
        Draw.centered("Cosmetics show on your own player.", cx() + cwid() / 2f, py + ph - 14, 0xFF70707A);
    }

    private void bar(float x, float y, float w, String text, int color, int mx, int my) {
        Draw.roundRect(x, y, w, 15, 3, in(mx, my, x, y, w, 15) ? color + 0x00151515 : color);
        Draw.spaced(text, x + w / 2f, y + 4, 0xFFFFFFFF);
    }

    // ---- capes tab: any standard cape PNG from .minecraft/ranul/capes
    private List<String> capeList() {
        List<String> l = new ArrayList<String>();
        l.add("");
        l.addAll(CosmeticManager.listCapes());
        return l;
    }

    private static final int CAPE_ROWS = 9;

    private void drawCapes(int mx, int my) {
        List<String> l = capeList();
        capeScroll = Math.max(0, Math.min(Math.max(0, l.size() - CAPE_ROWS), capeScroll));
        for (int r = 0; r < CAPE_ROWS && r + capeScroll < l.size(); r++) {
            String n = l.get(r + capeScroll);
            boolean sel = n.equals(Config.data.cape == null ? "" : Config.data.cape);
            float y = py + 38 + r * 20;
            Draw.flat(cx(), y, cwid(), 17, sel ? 0xFF229A5B : (in(mx, my, cx(), y, cwid(), 17) ? 0xFF38383F : 0xFF2A2A30));
            Draw.spaced(n.isEmpty() ? "No cape" : mc.fontRendererObj.trimStringToWidth(n.replace(".png", ""), (int) cwid() - 16), cx() + cwid() / 2f, y + 5, 0xFFFFFFFF);
        }
        if (l.size() == 1) {
            Draw.centered("No capes found.", cx() + cwid() / 2f, py + 60, 0xFFB0B0BA);
            Draw.centered("Drop cape PNGs (OptiFine or vanilla format) into", cx() + cwid() / 2f, py + 76, 0xFF8A8A94);
            Draw.centered(".minecraft/ranul/capes and reopen this menu.", cx() + cwid() / 2f, py + 88, 0xFF8A8A94);
        }
    }

    // ---- emotes tab: pick which emotes are on the wheel
    private float slotW() { return (cwid() - 7 * 3) / 8f; }
    private float slotX(int i) { return cx() + i * (slotW() + 3); }
    private float eCardW() { return (cwid() - 3 * 4) / 4f; }
    private float eCardX(int i) { return cx() + (i % 4) * (eCardW() + 4); }
    private float eCardY(int i) { return py + 80 + (i / 4) * 22; }

    private void drawEmotes(int mx, int my) {
        Draw.centered("Wheel slots: pick a slot, then an emote", cx() + cwid() / 2f, py + 36, 0xFFB0B0BA);
        for (int i = 0; i < 8; i++) {
            boolean sel = i == selSlot;
            Draw.flat(slotX(i), py + 48, slotW(), 24, sel ? 0xFF3B82F6 : 0xFF2A2A30);
            Draw.centered(String.valueOf(i + 1), slotX(i) + slotW() / 2f, py + 51, 0xFFFFFFFF);
            int id = Config.data.emoteSlots[i];
            Draw.centered(mc.fontRendererObj.trimStringToWidth(EmoteManager.NAMES[id], (int) slotW() - 2), slotX(i) + slotW() / 2f, py + 62, 0xFFD0D0D8);
        }
        for (int i = 0; i < EmoteManager.NAMES.length; i++) {
            float x = eCardX(i), y = eCardY(i), w = eCardW();
            boolean hov = in(mx, my, x, y, w, 19);
            boolean used = false;
            for (int s : Config.data.emoteSlots) if (s == i) used = true;
            Draw.flat(x, y, w, 19, used ? 0xFF1F6B45 : (hov ? 0xFF38383F : 0xFF2A2A30));
            Draw.centered(EmoteManager.NAMES[i], x + w / 2f, y + 5, 0xFFFFFFFF);
            if (hov && EmoteManager.isPose(i)) hoverPose = i;
        }
        Draw.centered("Green = on your wheel. Bone emotes preview on the dummy.", cx() + cwid() / 2f, py + ph - 14, 0xFF70707A);
    }

    // ---- ranuL+ tab
    private void drawPlus(int mx, int my) {
        float c = cx() + cwid() / 2f;
        Draw.spaced("ranuL+  free", c, py + 38, 0xFFFF7AE6);
        toggleBar(cx() + 6, py + 58, cwid() - 12, "Nametag", Config.data.nametag, mx, my);
        toggleBar(cx() + 6, py + 80, cwid() - 12, "Show my nametag (F5)", Config.data.ownNametag, mx, my);
        Draw.centered("Badge colour", c, py + 110, 0xFFD0D0D8);
        for (int i = 0; i < Nametag.COLORS.length; i++) {
            float sx = swatchX(i), sy = py + 132;
            if (Nametag.COLORS[i] == Config.data.nametagColor) Draw.circle(sx, sy, 9.5f, 0xFFFFFFFF);
            Draw.circle(sx, sy, 7.5f, 0xFF000000 | Nametag.COLORS[i]);
        }
    }

    private void toggleBar(float x, float y, float w, String label, boolean on, int mx, int my) {
        bar(x, y, w, label + (on ? ": on" : ": off"), on ? 0xFF229A5B : 0xFFA21D44, mx, my);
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
            for (int i = 0; i < CosmeticManager.IDS.length; i++) {
                if (in(mx, my, cardX(i) + 4, cardY(i) + 60, cardW() - 8, 15)) { CosmeticManager.toggle(CosmeticManager.IDS[i]); return; }
            }
        } else if (tab == 1) {
            List<String> l = capeList();
            for (int r = 0; r < CAPE_ROWS && r + capeScroll < l.size(); r++) {
                if (in(mx, my, cx(), py + 38 + r * 20, cwid(), 17)) {
                    Config.data.cape = l.get(r + capeScroll);
                    Config.save();
                    return;
                }
            }
        } else if (tab == 2) {
            for (int i = 0; i < 8; i++) if (in(mx, my, slotX(i), py + 48, slotW(), 24)) { selSlot = i; return; }
            for (int i = 0; i < EmoteManager.NAMES.length; i++) {
                if (in(mx, my, eCardX(i), eCardY(i), eCardW(), 19)) {
                    Config.data.emoteSlots[selSlot] = i;
                    selSlot = (selSlot + 1) % 8;
                    Config.save();
                    return;
                }
            }
        } else {
            if (in(mx, my, cx() + 6, py + 58, cwid() - 12, 15)) { Config.data.nametag = !Config.data.nametag; Config.save(); return; }
            if (in(mx, my, cx() + 6, py + 80, cwid() - 12, 15)) { Config.data.ownNametag = !Config.data.ownNametag; Config.save(); return; }
            for (int i = 0; i < Nametag.COLORS.length; i++) {
                float ddx = mx - swatchX(i), ddy = my - (py + 132);
                if (ddx * ddx + ddy * ddy <= 100) { Config.data.nametagColor = Nametag.COLORS[i]; Config.save(); return; }
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && tab == 1) capeScroll -= (int) Math.signum(wheel);
    }
}
