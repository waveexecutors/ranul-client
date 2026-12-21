package dev.ranul.client.gui;

import dev.ranul.client.module.Module;
import dev.ranul.client.module.ModuleManager;
import dev.ranul.client.module.modules.SpoofFpsModule;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Transparent mods panel (Lunar style): MODS / PERFORMANCE / SETTINGS tabs, filter chips, search and module cards. */
public class ModsGui extends RanulScreen {
    private static final float CARD_H = 76, GAP = 8, SIDE = 98, PERF_H = 34;
    private float px, py, pw, ph, scroll;
    private int filter; // 0 all, 1 hud, 2 mechanic
    private int tab;    // 0 mods, 1 performance
    private GuiTextField search;
    private final Btn[] chips = new Btn[3];
    private final Btn[] tabs = new Btn[3];

    public ModsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        final ModsGui self = this;
        pw = Math.min(width - 16, 560);
        ph = Math.min(height - 16, 320);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
        float tx = px + pw / 2f - 120;
        tabs[0] = Btn.flat(tx, py + 8, 76, 14, "Mods", () -> { tab = 0; scroll = 0; });
        tabs[1] = Btn.flat(tx + 80, py + 8, 90, 14, "Performance", () -> { tab = 1; scroll = 0; });
        tabs[2] = Btn.flat(tx + 174, py + 8, 66, 14, "Settings", () -> mc.displayGuiScreen(new GuiOptions(self, mc.gameSettings)));
        for (Btn b : tabs) btns.add(b);
        String[] names = {"All", "HUD", "Mechanic"};
        float cx = px + SIDE + 10;
        for (int i = 0; i < 3; i++) {
            final int f = i;
            float cw = i == 2 ? 52 : 34;
            chips[i] = Btn.flat(cx, py + 36, cw, 12, names[i], () -> { filter = f; scroll = 0; });
            btns.add(chips[i]);
            cx += cw + 4;
        }
        if (mc.theWorld != null) {
            Btn edit = Btn.flat(px + 8, py + ph - 24, SIDE - 8, 15, "Edit HUD layout", () -> mc.displayGuiScreen(new HudEditorGui()));
            edit.fill = 0xB03B82F6;
            btns.add(edit);
        }
        search = new GuiTextField(0, mc.fontRendererObj, (int) (px + pw - 112), (int) py + 36, 102, 12);
        search.setMaxStringLength(20);
    }

    /** Entries of the grid: a Module, or a String naming a group card. */
    private List<Object> visible() {
        List<Object> out = new ArrayList<Object>();
        String q = search == null ? "" : search.getText().toLowerCase();
        List<String> seen = new ArrayList<String>();
        for (Module m : ModuleManager.all()) {
            if (filter == 1 && !m.hud) continue;
            if (filter == 2 && m.hud) continue;
            if (!q.isEmpty() && !m.name.toLowerCase().contains(q) && !(m.group != null && m.group.toLowerCase().contains(q))) continue;
            if (m.group != null) {
                if (!seen.contains(m.group)) { seen.add(m.group); out.add(m.group); }
            } else out.add(m);
        }
        return out;
    }

    private float gx() { return px + SIDE + 10; }
    private float gy() { return tab == 0 ? py + 54 : py + 38; }
    private float gw() { return pw - SIDE - 20; }
    private float gh() { return ph - (tab == 0 ? 62 : 46); }
    private int cols() { return tab == 1 ? 2 : (gw() > 330 ? 3 : 2); }
    private float cardH() { return tab == 1 ? PERF_H : CARD_H; }
    private float cw() { return (gw() - 8 - (cols() - 1) * GAP) / cols(); }
    private float cardX(int i) { return gx() + (i % cols()) * (cw() + GAP); }
    private float cardY(int i) { return gy() + (i / cols()) * (cardH() + GAP) - scroll; }
    private int count() { return tab == 1 ? Perf.ITEMS.size() : visible().size(); }
    private float maxScroll(int n) { return Math.max(0f, ((n + cols() - 1) / cols()) * (cardH() + GAP) - gh()); }

    private List<Module> members(String g) {
        List<Module> l = new ArrayList<Module>();
        for (Module m : ModuleManager.all()) if (g.equals(m.group)) l.add(m);
        return l;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0x28FFFFFF);
        Draw.rect(px + SIDE + 4, py + 30, 1, ph - 31, 0x28FFFFFF);
        Draw.image(Draw.LOGO, px + 8, py + 5, 20, 20, 0xFFFFFFFF);
        GlStateManager.pushMatrix();
        GlStateManager.translate(px + 32, py + 10, 0);
        GlStateManager.scale(1.1f, 1.1f, 1f);
        Draw.text("RANUL", 0, 0, 0xFFFFFFFF);
        Draw.text("CLIENT", 31, 0, 0xFFC8D8FF);
        GlStateManager.popMatrix();

        tabs[0].fill = tab == 0 ? 0xB03B82F6 : 0x70202028;
        tabs[1].fill = tab == 1 ? 0xB03B82F6 : 0x70202028;
        tabs[2].fill = 0x70202028;
        for (int i = 0; i < 3; i++) chips[i].fill = filter == i ? 0xB03B82F6 : 0x70202028;

        Draw.flat(px + 8, py + 36, SIDE - 8, 14, 0x70202028);
        Draw.spaced("Default", px + 8 + (SIDE - 8) / 2f, py + 39, 0xFFFFFFFF);

        int n = count();
        scroll = Math.max(0f, Math.min(maxScroll(n), scroll));
        Draw.scissor(gx() - 2, gy(), gw() + 4, gh());
        if (tab == 1) drawPerf(mx, my); else drawMods(mx, my);
        Draw.scissorOff();
        float max = maxScroll(n);
        if (max > 0) {
            float th = Math.max(16f, gh() * gh() / (gh() + max));
            Draw.roundRect(px + pw - 9, gy() + (gh() - th) * (scroll / max), 4, th, 2, 0x66FFFFFF);
        }
        if (tab == 0) {
            search.drawTextBox();
            if (search.getText().isEmpty() && !search.isFocused()) Draw.text("search...", search.xPosition + 4, search.yPosition + 2, 0xFF70707A);
            Icons.draw("search", search.xPosition + search.width - 8, search.yPosition + 6, 9, 0xFFB0B0BA);
        }
        for (int i = 0; i < 3; i++) chips[i].h = tab == 0 ? 12 : 0;
        for (Btn b : btns) {
            if (b == chips[0] || b == chips[1] || b == chips[2]) { if (tab == 0) b.draw(mx, my); }
            else b.draw(mx, my);
        }
    }

    private void drawPerf(int mx, int my) {
        float cw = cw();
        for (int i = 0; i < Perf.ITEMS.size(); i++) {
            Perf.Item it = Perf.ITEMS.get(i);
            float x = cardX(i), y = cardY(i);
            if (y + PERF_H < gy() || y > gy() + gh()) continue;
            boolean hov = inside(mx, my, x, y, cw, PERF_H);
            Draw.roundRect(x, y, cw, PERF_H, 5, hov ? 0x80181822 : 0x60000000);
            Draw.roundOutline(x, y, cw, PERF_H, 5, 0x26FFFFFF, 1f);
            Draw.text(Fonts.trim(it.name, (int) cw - 46), x + 8, y + 7, 0xFFFFFFFF);
            Draw.text(Fonts.trim(it.desc, (int) cw - 46), x + 8, y + 19, 0xFF8E8E9A);
            boolean on = it.on();
            float sx = x + cw - 32, sy = y + PERF_H / 2f - 6;
            Draw.roundRect(sx, sy, 24, 12, 6, on ? 0xFF229A5B : 0xFF55555F);
            Draw.circle(sx + (on ? 18 : 6), sy + 6, 4.5f, 0xFFFFFFFF);
        }
    }

    private void drawMods(int mx, int my) {
        List<Object> list = visible();
        float cw = cw();
        for (int i = 0; i < list.size(); i++) {
            Object o = list.get(i);
            float x = cardX(i), y = cardY(i);
            if (y + CARD_H < gy() || y > gy() + gh()) continue;
            Draw.roundRect(x, y, cw, CARD_H, 6, 0x60000000);
            Draw.roundOutline(x, y, cw, CARD_H, 6, 0x26FFFFFF, 1f);
            Draw.circle(x + cw / 2f, y + 15, 10, 0x40FFFFFF);
            String name; boolean hasOpt; boolean on; String label;
            if (o instanceof String) {
                String g = (String) o;
                List<Module> ms = members(g);
                int n = 0;
                for (Module m : ms) if (m.enabled) n++;
                name = g; hasOpt = true; on = n > 0; label = n + "/" + ms.size() + " on";
                Icons.draw("mods", x + cw / 2f, y + 15, 12, 0xFFFFFFFF);
            } else {
                Module m = (Module) o;
                name = m.name; hasOpt = m instanceof SpoofFpsModule || !m.settings.isEmpty(); on = m.enabled; label = m.enabled ? "Enabled" : "Disabled";
                Draw.centered(m.name.substring(0, 1), x + cw / 2f, y + 11, 0xFFF0F0F0);
            }
            Draw.centered(Fonts.trim(name, (int) cw - 6), x + cw / 2f, y + 29, 0xFFE0E0E8);
            float ow = cw - 6 - 15 - 2;
            Draw.flat(x + 3, y + 42, ow, 13, hasOpt && inside(mx, my, x + 3, y + 42, ow, 13) ? 0xFF3A3A44 : 0xFF2A2A32);
            Draw.spaced("Options", x + 3 + ow / 2f, y + 45, hasOpt ? 0xFFE6E6E6 : 0xFF70707A);
            Draw.flat(x + 3 + ow + 2, y + 42, 15, 13, 0xFF2A2A32);
            Icons.draw("gear", x + 3 + ow + 2 + 7.5f, y + 48.5f, 9, 0xFFD0D0D8);
            int bar = on ? 0xFF229A5B : 0xFFA21D44;
            Draw.roundRect(x + 3, y + 58, cw - 6, 14, 4, inside(mx, my, x + 3, y + 58, cw - 6, 14) ? bar + 0x00151515 : bar);
            Draw.spaced(label, x + cw / 2f, y + 61.5f, 0xFFFFFFFF);
        }
    }

    private boolean inside(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) {
            if ((b == chips[0] || b == chips[1] || b == chips[2]) && tab != 0) continue;
            if (b.click(mx, my, button)) return;
        }
        if (tab == 0) search.mouseClicked(mx, my, button);
        if (button != 0 || !inside(mx, my, gx(), gy(), gw(), gh())) return;
        float cw = cw();
        if (tab == 1) {
            for (int i = 0; i < Perf.ITEMS.size(); i++) {
                if (inside(mx, my, cardX(i), cardY(i), cw, PERF_H)) { Perf.ITEMS.get(i).toggle(); return; }
            }
            return;
        }
        List<Object> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Object o = list.get(i);
            float x = cardX(i), y = cardY(i);
            boolean barHit = inside(mx, my, x + 3, y + 58, cw - 6, 14), optHit = inside(mx, my, x + 3, y + 42, cw - 6, 13);
            if (o instanceof String) {
                String g = (String) o;
                if (optHit) { mc.displayGuiScreen(new ModGroupGui(this, g)); return; }
                if (barHit) {
                    List<Module> ms = members(g);
                    boolean any = false;
                    for (Module m : ms) if (m.enabled) any = true;
                    for (Module m : ms) m.setEnabled(!any);
                    ModuleManager.saveAll();
                    return;
                }
                continue;
            }
            Module m = (Module) o;
            if (barHit) { m.toggle(); ModuleManager.saveAll(); return; }
            if (optHit) {
                if (m instanceof SpoofFpsModule) mc.displayGuiScreen(new SpoofFpsGui(this));
                else if (!m.settings.isEmpty()) mc.displayGuiScreen(new ModSettingsGui(this, m));
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) { back(); return; }
        if (tab == 0) search.textboxKeyTyped(c, key);
    }

    @Override
    public void updateScreen() { search.updateCursorCounter(); }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll -= Math.signum(wheel) * 24f;
    }
}
