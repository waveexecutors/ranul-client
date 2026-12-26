package dev.ranul.client.gui;

import dev.ranul.client.Config;
import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import dev.ranul.client.emote.Emotes;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import java.util.ArrayList;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.List;

/** Locker: Cosmetics, Capes, Bandanas, Emotes (pick your wheel) and ranuL+, with a live 3D dummy on the right. */
public class CosmeticsGui extends RanulScreen {
    private static final float SIDE = 100, DW = 128;
    private static final String[] TABS = {"Cosmetics", "Capes", "Bandanas", "Emotes", "ranuL+"};
    private float px, py, pw, ph;
    private int tab, selSlot, capeScroll, bandScroll, emoScroll, hoverEmote = -1, previewEmote = -1;
    private String hoverName = "";
    private GuiTextField capeSearch;

    /** Capes matching the search box. "No cape" is always first. */
    private List<String[]> capeList() {
        List<String[]> all = CosmeticManager.capeEntries();
        String q = capeSearch == null ? "" : capeSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) return all;
        List<String[]> out = new ArrayList<String[]>();
        for (int i = 0; i < all.size(); i++) if (i == 0 || all.get(i)[1].toLowerCase().contains(q)) out.add(all.get(i));
        return out;
    }

    public CosmeticsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        pw = Math.min(width - 16, 600);
        ph = Math.min(height - 16, 310);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
        String keep = capeSearch == null ? "" : capeSearch.getText();
        capeSearch = new GuiTextField(1, mc.fontRendererObj, (int) (px + SIDE + 12 + (pw - SIDE - DW - 36) - 112), (int) py + 8, 104, 12);
        capeSearch.setMaxStringLength(20);
        capeSearch.setText(keep);
        for (int i = 0; i < TABS.length; i++) {
            final int t = i;
            btns.add(Btn.flat(px + 8, py + 40 + i * 20, SIDE - 8, 16, TABS[i], () -> tab = t));
        }
        btns.add(Btn.flat(px + 8, py + ph - 24, SIDE - 8, 16, null, () -> {
            Config.data.cosmeticsOff = !Config.data.cosmeticsOff;
            Config.save();
        }));
    }

    private boolean in(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private float cx() { return px + SIDE + 12; }
    private float cwid() { return pw - SIDE - DW - 36; }
    private float dx() { return px + pw - DW - 8; }
    private float areaTop() { return py + 36; }
    private float areaBottom() { return py + ph - 22; }

    private String trim(String s, float w) { return dev.ranul.client.gui.Fonts.trim(s, (int) w); }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0xFF2A2A30);
        Draw.rect(px + SIDE + 4, py + 30, 1, ph - 31, 0xFF2A2A30);
        Draw.image(Draw.LOGO, px + 8, py + 5, 20, 20, 0xFFFFFFFF);
        Draw.spaced("Locker", px + 62, py + 10, 0xFFFFFFFF);
        for (int i = 0; i < TABS.length; i++) btns.get(i + 1).fill = tab == i ? 0xFF3B82F6 : 0;
        Btn master = btns.get(TABS.length + 1);
        master.label = Config.data.cosmeticsOff ? "Enable all" : "Disable all";
        master.fill = Config.data.cosmeticsOff ? 0xFF229A5B : 0xFFA21D44;
        if (Config.data.cosmeticsOff) Draw.centered("All cosmetics OFF", px + SIDE / 2f + 4, py + ph - 36, 0xFFFF6A8A);

        hoverEmote = -1;
        hoverName = "";
        if (tab == 0) drawCosmetics(mx, my);
        else if (tab == 1) drawCapes(mx, my);
        else if (tab == 2) drawBandanas(mx, my);
        else if (tab == 3) drawEmotes(mx, my);
        else drawPlus(mx, my);
        drawDummy();
        drawButtons(mx, my);
    }

    // ---- dummy preview: a real skeleton that loops the emote you hover or last picked
    private void drawDummy() {
        float x = dx(), y = py + 36, h = ph - 44;
        Draw.roundRect(x, y, DW, h, 5, 0xFF16161B);
        Draw.roundOutline(x, y, DW, h, 5, 0xFF2C2C33, 1f);
        Draw.rect(x + 14, y + h - 24, DW - 28, 1, 0xFF2C2C33);
        {
            String name = Dummy.JOLLY_NAME;
            float total = 14 + dev.ranul.client.gui.Fonts.width(name), tx = x + DW / 2f - total / 2f;
            Draw.roundRect(tx - 4, y + 6, total + 8, 14, 3, 0xA0000000);
            Draw.image(Draw.LOGO, tx, y + 7, 11, 11, 0xFF000000 | Config.data.nametagColor);
            Draw.text(name, tx + 14, y + 10, 0xFFFFFFFF);
        }
        int show = tab == 3 ? (hoverEmote >= 0 ? hoverEmote : previewEmote) : -1;
        float scale = (h - 72) / 1.95f;
        if (!Emotes.ready) Draw.centered("Loading...", x + DW / 2f, y + h / 2f, 0xFF8A8A94);
        else Dummy.render(x + DW / 2f, y + h - 28, scale, show, show < 0, false, true);
        String label = show >= 0 && Emotes.get(show) != null ? Emotes.get(show).name : "Preview";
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

    // ---- capes tab: thumbnail grid
    private static final int CC = 5;
    private static final float CCH = 76;

    private float capeW() { return (cwid() - (CC - 1) * 4) / CC; }
    private float capeX(int i) { return cx() + (i % CC) * (capeW() + 4); }
    private float capeY(int i) { return areaTop() + 2 + (i / CC - capeScroll) * (CCH + 4); }

    private void drawCapes(int mx, int my) {
        List<String[]> l = capeList();
        int rows = (l.size() + CC - 1) / CC;
        int visible = Math.max(1, (int) ((areaBottom() - areaTop()) / (CCH + 4)));
        capeScroll = Math.max(0, Math.min(Math.max(0, rows - visible), capeScroll));
        String cur = Config.data.cape == null ? "" : Config.data.cape;
        Draw.scissor(cx() - 2, areaTop(), cwid() + 4, areaBottom() - areaTop());
        for (int i = 0; i < l.size(); i++) {
            int r = i / CC - capeScroll;
            if (r < 0 || r >= visible) continue;
            float x = capeX(i), y = capeY(i), w = capeW();
            String key = l.get(i)[0];
            boolean sel = key.equals(cur), hov = in(mx, my, x, y, w, CCH);
            Draw.roundRect(x, y, w, CCH, 4, hov ? 0xFF26262D : 0xFF1C1C21);
            Draw.roundOutline(x, y, w, CCH, 4, sel ? 0xFF229A5B : 0xFF2C2C33, 1f);
            ResourceLocation tex = CosmeticManager.capeTextureOf(key);
            if (tex != null) {
                float[] uv = CosmeticManager.capeFaceUV(key);
                float th = 50, tw = th * 10f / 16f;
                Draw.imageUV(tex, x + (w - tw) / 2f, y + 5, tw, th, uv[0], uv[1], uv[2], uv[3], 0xFFFFFFFF);
            } else {
                Draw.centered("None", x + w / 2f, y + 26, 0xFF8A8A94);
            }
            Draw.centered(trim(l.get(i)[1], w - 4), x + w / 2f, y + CCH - 14, 0xFFD0D0D8);
            if (hov) hoverName = l.get(i)[1];
        }
        Draw.scissorOff();
        capeSearch.drawTextBox();
        if (capeSearch.getText().isEmpty() && !capeSearch.isFocused()) Draw.text("search capes...", capeSearch.xPosition + 4, capeSearch.yPosition + 2, 0xFF70707A);
        Draw.centered(hoverName.isEmpty() ? l.size() - 1 + " capes  -  drop your own PNGs in .minecraft/ranul/capes" : hoverName,
                cx() + cwid() / 2f, py + ph - 14, 0xFF70707A);
    }

    // ---- bandanas tab
    private static final float BH = 44;

    private float bandW() { return (cwid() - 6) / 2f; }
    private float bandX(int i) { return cx() + (i % 2) * (bandW() + 6); }
    private float bandY(int i) { return areaTop() + 2 + (i / 2 - bandScroll) * (BH + 4); }

    private void drawBandanas(int mx, int my) {
        List<String[]> l = CosmeticManager.bandanaEntries();
        int rows = (l.size() + 1) / 2;
        int visible = Math.max(1, (int) ((areaBottom() - areaTop()) / (BH + 4)));
        bandScroll = Math.max(0, Math.min(Math.max(0, rows - visible), bandScroll));
        String cur = Config.data.bandana == null ? "" : Config.data.bandana;
        boolean worn = CosmeticManager.enabled("bandana");
        Draw.scissor(cx() - 2, areaTop(), cwid() + 4, areaBottom() - areaTop());
        for (int i = 0; i < l.size(); i++) {
            int r = i / 2 - bandScroll;
            if (r < 0 || r >= visible) continue;
            float x = bandX(i), y = bandY(i), w = bandW();
            String key = l.get(i)[0];
            boolean sel = worn && key.equals(cur), hov = in(mx, my, x, y, w, BH);
            Draw.roundRect(x, y, w, BH, 4, hov ? 0xFF26262D : 0xFF1C1C21);
            Draw.roundOutline(x, y, w, BH, 4, sel ? 0xFF229A5B : 0xFF2C2C33, 1f);
            ResourceLocation tex = key.isEmpty() ? null : CosmeticManager.bandanaTexture(key);
            if (tex != null) {
                Draw.imageUV(tex, x + 4, y + 4, w - 8, (w - 8) / 5f, 0f, 0.25f, 1f, 0.5f, 0xFFFFFFFF);
            } else {
                Draw.sparkle(x + w / 2f, y + 14, 8, 0xFFFF14D2);
            }
            Draw.centered(trim(l.get(i)[1], w - 6), x + w / 2f, y + BH - 11, 0xFFD0D0D8);
            if (hov) hoverName = l.get(i)[1];
        }
        Draw.scissorOff();
        Draw.centered(hoverName.isEmpty() ? "Pick a bandana. Click the selected one again to take it off." : hoverName,
                cx() + cwid() / 2f, py + ph - 14, 0xFF70707A);
    }

    // ---- emotes tab: pick which emotes are on the wheel, every slot dances
    private static final float SLOT_H = 62;

    private float slotW() { return (cwid() - 7 * 3) / 8f; }
    private float slotX(int i) { return cx() + i * (slotW() + 3); }
    private float eCardW() { return (cwid() - 3 * 4) / 4f; }
    private float eCardX(int i) { return cx() + (i % 4) * (eCardW() + 4); }
    private float eTop() { return py + 36 + 14 + SLOT_H + 8; }
    private float eCardY(int i) { return eTop() + (i / 4 - emoScroll) * 21; }

    private int slotEmote(int i) {
        int[] s = Config.data.emoteSlots;
        int id = (s != null && i < s.length) ? s[i] : i;
        return Math.max(0, Math.min(Emotes.count() - 1, id));
    }

    private void drawEmotes(int mx, int my) {
        if (!Emotes.ready) {
            Draw.centered("Loading emotes...", cx() + cwid() / 2f, py + 80, 0xFFB0B0BA);
            return;
        }
        Draw.centered("Wheel slots: pick a slot, then an emote", cx() + cwid() / 2f, py + 36, 0xFFB0B0BA);
        for (int i = 0; i < 8; i++) {
            float x = slotX(i), y = py + 48, w = slotW();
            boolean sel = i == selSlot, hov = in(mx, my, x, y, w, SLOT_H);
            Draw.roundRect(x, y, w, SLOT_H, 4, sel ? 0xFF2A4C8A : (hov ? 0xFF26262D : 0xFF1C1C21));
            Draw.roundOutline(x, y, w, SLOT_H, 4, sel ? 0xFF3B82F6 : 0xFF2C2C33, 1f);
            int id = slotEmote(i);
            Dummy.render(x + w / 2f, y + SLOT_H - 16, 21f, id, false, true, true);
            Draw.centered(trim(Emotes.get(id).name, w - 2), x + w / 2f, y + SLOT_H - 11, 0xFFD0D0D8);
            if (hov) hoverEmote = id;
        }
        int rows = (Emotes.count() + 3) / 4;
        int visible = Math.max(1, (int) ((areaBottom() - eTop()) / 21));
        emoScroll = Math.max(0, Math.min(Math.max(0, rows - visible), emoScroll));
        Draw.scissor(cx() - 2, eTop() - 1, cwid() + 4, areaBottom() - eTop() + 1);
        for (int i = 0; i < Emotes.count(); i++) {
            int r = i / 4 - emoScroll;
            if (r < 0 || r >= visible) continue;
            float x = eCardX(i), y = eCardY(i), w = eCardW();
            boolean hov = in(mx, my, x, y, w, 19) && my >= eTop() && my <= areaBottom();
            boolean used = false;
            for (int s = 0; s < 8; s++) if (slotEmote(s) == i) used = true;
            Draw.flat(x, y, w, 19, used ? 0xFF1F6B45 : (hov ? 0xFF38383F : 0xFF2A2A30));
            Draw.centered(trim(Emotes.get(i).name, w - 4), x + w / 2f, y + 5, 0xFFFFFFFF);
            if (hov) hoverEmote = i;
        }
        Draw.scissorOff();
        Draw.centered("Green = on your wheel. Hover to preview on the dummy. Scroll for more.", cx() + cwid() / 2f, py + ph - 14, 0xFF70707A);
    }

    // ---- ranuL+ tab
    private void drawPlus(int mx, int my) {
        float c = cx() + cwid() / 2f;
        Draw.spaced("ranuL+  free", c, py + 38, 0xFFFF7AE6);
        toggleBar(cx() + 6, py + 58, cwid() - 12, "Nametag", Config.data.nametag, mx, my);
        toggleBar(cx() + 6, py + 80, cwid() - 12, "Show my nametag (F5)", Config.data.ownNametag, mx, my);
        toggleBar(cx() + 6, py + 168, cwid() - 12, "Share with other ranuL users", Config.data.share, mx, my);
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
            capeSearch.mouseClicked(mx, my, button);
            List<String[]> l = capeList();
            int visible = Math.max(1, (int) ((areaBottom() - areaTop()) / (CCH + 4)));
            for (int i = 0; i < l.size(); i++) {
                int r = i / CC - capeScroll;
                if (r < 0 || r >= visible) continue;
                if (in(mx, my, capeX(i), capeY(i), capeW(), CCH)) {
                    Config.data.cape = l.get(i)[0];
                    Config.save();
                    return;
                }
            }
        } else if (tab == 2) {
            List<String[]> l = CosmeticManager.bandanaEntries();
            int visible = Math.max(1, (int) ((areaBottom() - areaTop()) / (BH + 4)));
            for (int i = 0; i < l.size(); i++) {
                int r = i / 2 - bandScroll;
                if (r < 0 || r >= visible) continue;
                if (in(mx, my, bandX(i), bandY(i), bandW(), BH)) {
                    String key = l.get(i)[0];
                    boolean worn = CosmeticManager.enabled("bandana");
                    if (worn && key.equals(Config.data.bandana == null ? "" : Config.data.bandana)) {
                        CosmeticManager.toggle("bandana"); // click the selected one again to take it off
                    } else {
                        Config.data.bandana = key;
                        if (!worn) CosmeticManager.toggle("bandana");
                        Config.save();
                    }
                    return;
                }
            }
        } else if (tab == 3 && Emotes.ready) {
            for (int i = 0; i < 8; i++) {
                if (in(mx, my, slotX(i), py + 48, slotW(), SLOT_H)) { selSlot = i; previewEmote = slotEmote(i); return; }
            }
            int visible = Math.max(1, (int) ((areaBottom() - eTop()) / 21));
            for (int i = 0; i < Emotes.count(); i++) {
                int r = i / 4 - emoScroll;
                if (r < 0 || r >= visible) continue;
                if (in(mx, my, eCardX(i), eCardY(i), eCardW(), 19) && my >= eTop() && my <= areaBottom()) {
                    Config.data.emoteSlots[selSlot] = i;
                    previewEmote = i;
                    selSlot = (selSlot + 1) % 8;
                    Config.save();
                    return;
                }
            }
        } else if (tab == 4) {
            if (in(mx, my, cx() + 6, py + 58, cwid() - 12, 15)) { Config.data.nametag = !Config.data.nametag; Config.save(); return; }
            if (in(mx, my, cx() + 6, py + 80, cwid() - 12, 15)) { Config.data.ownNametag = !Config.data.ownNametag; Config.save(); return; }
            if (in(mx, my, cx() + 6, py + 168, cwid() - 12, 15)) { Config.data.share = !Config.data.share; Config.save(); return; }
            for (int i = 0; i < Nametag.COLORS.length; i++) {
                float ddx = mx - swatchX(i), ddy = my - (py + 132);
                if (ddx * ddx + ddy * ddy <= 100) { Config.data.nametagColor = Nametag.COLORS[i]; Config.save(); return; }
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (tab == 1 && capeSearch.isFocused() && key != 1) { capeSearch.textboxKeyTyped(c, key); capeScroll = 0; return; }
        super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() { capeSearch.updateCursorCounter(); }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int d = (int) -Math.signum(wheel);
        if (tab == 1) capeScroll += d * 2;
        else if (tab == 2) bandScroll += d;
        else if (tab == 3) emoScroll += d;
    }
}
