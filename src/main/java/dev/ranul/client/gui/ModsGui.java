package dev.ranul.client.gui;

import dev.ranul.client.module.Module;
import dev.ranul.client.module.ModuleManager;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.List;

/** Grid of module cards. Click a card to toggle that module. */
public class ModsGui extends RanulScreen {
    private static final float CARD_W = 140, CARD_H = 44, GAP = 10, TOP = 46;
    private float scroll;

    public ModsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        btns.add(new Btn(width / 2f - 50, height - 30, 100, 22, "Done", this::back));
    }

    private int cols() { return Math.max(1, Math.min(4, (int) ((width - 30) / (CARD_W + GAP)))); }
    private float startX() { int c = cols(); return (width - (c * CARD_W + (c - 1) * GAP)) / 2f; }

    private float contentHeight() {
        int rows = (ModuleManager.all().size() + cols() - 1) / cols();
        return rows * (CARD_H + GAP);
    }

    private float maxScroll() { return Math.max(0f, contentHeight() - (height - TOP - 44)); }

    private float cardX(int i) { return startX() + (i % cols()) * (CARD_W + GAP); }
    private float cardY(int i) { return TOP + (i / cols()) * (CARD_H + GAP) - scroll; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        List<Module> all = ModuleManager.all();
        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            float x = cardX(i), y = cardY(i);
            if (y + CARD_H < TOP - 6 || y > height - 40) continue;
            boolean hov = mx >= x && mx <= x + CARD_W && my >= y && my <= y + CARD_H && my > TOP - 6 && my < height - 40;
            Draw.glass(x, y, CARD_W, CARD_H, 8, hov ? 1f : 0f, m.enabled ? Draw.ACCENT : 0);
            Draw.text(m.name, x + 8, y + 7, 0xFFFFFFFF);
            Draw.text(mc.fontRendererObj.trimStringToWidth(m.description, (int) CARD_W - 16), x + 8, y + 19, 0xFFC0B0E0);
            // toggle pill
            float tx = x + 8, ty = y + CARD_H - 11;
            Draw.roundRect(tx, ty, 22, 7, 3.5f, m.enabled ? 0xFFFF14D2 : 0xFF50506A);
            Draw.circle(m.enabled ? tx + 18 : tx + 4, ty + 3.5f, 3.5f, 0xFFFFFFFF);
            Draw.text(m.hud ? "HUD" : "", x + CARD_W - 28, y + CARD_H - 13, 0xFF9080B0);
        }
        // header and footer strips hide cards scrolled underneath
        Draw.rect(0, 0, width, TOP - 8, 0xE00A0614);
        Draw.rect(0, height - 40, width, 40, 0xE00A0614);
        Draw.centeredScaled("Mods", width / 2f, 12, 1.8f, 0xFFFFFFFF);
        Draw.centered("Click a card to toggle it (right-click Spoof FPS for its range). Move and resize HUD mods from the Right Shift menu.",
                width / 2f, 31, 0xFFB0A0D0);
        drawButtons(mx, my);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        if ((button != 0 && button != 1) || my < TOP - 6 || my > height - 40) return;
        List<Module> all = ModuleManager.all();
        for (int i = 0; i < all.size(); i++) {
            float x = cardX(i), y = cardY(i);
            if (mx >= x && mx <= x + CARD_W && my >= y && my <= y + CARD_H) {
                if (button == 1 && all.get(i) instanceof dev.ranul.client.module.modules.SpoofFpsModule) {
                    mc.displayGuiScreen(new SpoofFpsGui(this));
                    return;
                }
                if (button == 0) {
                    all.get(i).toggle();
                    ModuleManager.saveAll();
                }
                return;
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0f, Math.min(maxScroll(), scroll - Math.signum(wheel) * 24f));
    }
}
