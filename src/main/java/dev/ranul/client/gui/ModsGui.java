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

/** Dark mods panel: profile sidebar, ALL / HUD / MECHANIC chips, search, and module cards. */
public class ModsGui extends RanulScreen {
    private static final float CARD_H = 76, GAP = 8, SIDE = 98;
    private float px, py, pw, ph, scroll;
    private int filter; // 0 all, 1 hud, 2 mechanic
    private GuiTextField search;
    private Btn[] chips = new Btn[3];

    public ModsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        final ModsGui self = this;
        pw = Math.min(width - 16, 540);
        ph = Math.min(height - 16, 310);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
        btns.add(Btn.flat(px + 118, py + 9, 52, 13, "Mods", null));
        btns.add(Btn.flat(px + 174, py + 9, 62, 13, "Settings", () -> mc.displayGuiScreen(new GuiOptions(self, mc.gameSettings))));
        String[] names = {"All", "HUD", "Mechanic"};
        float cx = px + SIDE + 10;
        for (int i = 0; i < 3; i++) {
            final int f = i;
            float cw = i == 2 ? 52 : 34;
            chips[i] = Btn.flat(cx, py + 34, cw, 12, names[i], () -> { filter = f; scroll = 0; });
            btns.add(chips[i]);
            cx += cw + 4;
        }
        if (mc.theWorld != null) {
            Btn edit = Btn.flat(px + 8, py + ph - 24, SIDE - 8, 15, "Edit HUD layout", () -> mc.displayGuiScreen(new HudEditorGui()));
            edit.fill = 0xFF3B82F6;
            btns.add(edit);
        }
        search = new GuiTextField(0, mc.fontRendererObj, (int) (px + pw - 112), (int) py + 34, 102, 12);
        search.setMaxStringLength(20);
    }

    private List<Module> visible() {
        List<Module> out = new ArrayList<Module>();
        String q = search == null ? "" : search.getText().toLowerCase();
        for (Module m : ModuleManager.all()) {
            if (filter == 1 && !m.hud) continue;
            if (filter == 2 && m.hud) continue;
            if (!q.isEmpty() && !m.name.toLowerCase().contains(q)) continue;
            out.add(m);
        }
        return out;
    }

    private float gx() { return px + SIDE + 10; }
    private float gy() { return py + 52; }
    private float gw() { return pw - SIDE - 20; }
    private float gh() { return ph - 60; }
    private int cols() { return gw() > 330 ? 3 : 2; }
    private float cw() { return (gw() - 8 - (cols() - 1) * GAP) / cols(); }
    private float cardX(int i) { return gx() + (i % cols()) * (cw() + GAP); }
    private float cardY(int i) { return gy() + (i / cols()) * (CARD_H + GAP) - scroll; }
    private float maxScroll(int n) { return Math.max(0f, ((n + cols() - 1) / cols()) * (CARD_H + GAP) - gh()); }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0xFF2A2A30);
        Draw.rect(px + SIDE + 4, py + 30, 1, ph - 31, 0xFF2A2A30);
        Draw.image(Draw.LOGO, px + 8, py + 5, 20, 20, 0xFFFFFFFF);
        GlStateManager.pushMatrix();
        GlStateManager.translate(px + 32, py + 10, 0);
        GlStateManager.scale(1.3f, 1.3f, 1f);
        Draw.text("RANUL", 0, 0, 0xFFFFFFFF);
        Draw.text("CLIENT", 34, 0, 0xFFC8C8D0);
        GlStateManager.popMatrix();

        chips[0].fill = filter == 0 ? 0xFF3B82F6 : 0xFF2A2A30;
        chips[1].fill = filter == 1 ? 0xFF3B82F6 : 0xFF2D4060;
        chips[2].fill = filter == 2 ? 0xFF3B82F6 : 0xFF2D4060;

        Draw.flat(px + 8, py + 34, SIDE - 8, 14, 0xFF34343C);
        Draw.spaced("Default", px + 8 + (SIDE - 8) / 2f, py + 37, 0xFFFFFFFF);

        List<Module> list = visible();
        scroll = Math.max(0f, Math.min(maxScroll(list.size()), scroll));
        Draw.scissor(gx() - 2, gy(), gw() + 4, gh());
        float cw = cw();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float x = cardX(i), y = cardY(i);
            if (y + CARD_H < gy() || y > gy() + gh()) continue;
            Draw.roundRect(x, y, cw, CARD_H, 5, 0xFF1C1C21);
            Draw.roundOutline(x, y, cw, CARD_H, 5, 0xFF2C2C33, 1f);
            Draw.circle(x + cw / 2f, y + 15, 10, 0xFF2A2A31);
            Draw.centered(m.name.substring(0, 1), x + cw / 2f, y + 11, 0xFFF0F0F0);
            Draw.centered(dev.ranul.client.gui.Fonts.trim(m.name, (int) cw - 6), x + cw / 2f, y + 29, 0xFFD0D0D8);
            float ow = cw - 6 - 15 - 2;
            boolean hasOpt = m instanceof SpoofFpsModule || !m.settings.isEmpty();
            Draw.flat(x + 3, y + 42, ow, 13, hasOpt && inside(mx, my, x + 3, y + 42, ow, 13) ? 0xFF3A3A42 : 0xFF2A2A30);
            Draw.spaced("Options", x + 3 + ow / 2f, y + 45, hasOpt ? 0xFFE6E6E6 : 0xFF8A8A94);
            Draw.flat(x + 3 + ow + 2, y + 42, 15, 13, 0xFF2A2A30);
            Draw.circle(x + 3 + ow + 2 + 7.5f, y + 48.5f, 3.5f, 0xFFD0D0D8);
            int bar = m.enabled ? 0xFF229A5B : 0xFFA21D44;
            Draw.roundRect(x + 3, y + 58, cw - 6, 14, 3, inside(mx, my, x + 3, y + 58, cw - 6, 14) ? bar + 0x00151515 : bar);
            Draw.spaced(m.enabled ? "Enabled" : "Disabled", x + cw / 2f, y + 61.5f, 0xFFFFFFFF);
        }
        Draw.scissorOff();
        // scrollbar
        float max = maxScroll(list.size());
        if (max > 0) {
            float th = Math.max(16f, gh() * gh() / (gh() + max));
            Draw.roundRect(px + pw - 9, gy() + (gh() - th) * (scroll / max), 4, th, 2, 0xFF4A4A54);
        }
        search.drawTextBox();
        if (search.getText().isEmpty() && !search.isFocused()) Draw.text("search...", search.xPosition + 4, search.yPosition + 2, 0xFF70707A);
        drawButtons(mx, my);
    }

    private boolean inside(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        search.mouseClicked(mx, my, button);
        if (button != 0 || !inside(mx, my, gx(), gy(), gw(), gh())) return;
        List<Module> list = visible();
        float cw = cw();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float x = cardX(i), y = cardY(i);
            if (inside(mx, my, x + 3, y + 58, cw - 6, 14)) { m.toggle(); ModuleManager.saveAll(); return; }
            if (m instanceof SpoofFpsModule && inside(mx, my, x + 3, y + 42, cw - 6, 13)) {
                mc.displayGuiScreen(new SpoofFpsGui(this));
                return;
            }
            if (!m.settings.isEmpty() && inside(mx, my, x + 3, y + 42, cw - 6, 13)) {
                mc.displayGuiScreen(new ModSettingsGui(this, m));
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) { back(); return; }
        search.textboxKeyTyped(c, key);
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
