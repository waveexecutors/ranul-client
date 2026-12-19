package dev.ranul.client.gui;

import dev.ranul.client.Config;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import java.io.IOException;

/** Pick the minimum and maximum of the spoofed FPS display (100 to 100000). */
public class SpoofFpsGui extends RanulScreen {
    private GuiTextField min, max;

    public SpoofFpsGui(GuiScreen parent) { super(parent); }

    @Override
    public void initGui() {
        btns.clear();
        min = new GuiTextField(0, mc.fontRendererObj, width / 2 - 100, height / 2 - 20, 200, 20);
        max = new GuiTextField(1, mc.fontRendererObj, width / 2 - 100, height / 2 + 20, 200, 20);
        min.setText(String.valueOf(Config.data.spoofMin));
        max.setText(String.valueOf(Config.data.spoofMax));
        min.setMaxStringLength(6); max.setMaxStringLength(6);
        min.setFocused(true);
        btns.add(new Btn(width / 2f - 50, height / 2f + 56, 100, 22, "Save", () -> { save(); back(); }));
    }

    private int parse(String s, int def) {
        try { return Math.max(100, Math.min(100000, Integer.parseInt(s.trim()))); } catch (Exception e) { return def; }
    }

    private void save() {
        int lo = parse(min.getText(), 100), hi = parse(max.getText(), 100000);
        Config.data.spoofMin = Math.min(lo, hi);
        Config.data.spoofMax = Math.max(lo, hi);
        Config.save();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.centeredScaled("Spoof FPS", width / 2f, height / 2f - 62, 1.8f, 0xFFFFFFFF);
        Draw.centered("Minimum FPS (100 - 100000)", width / 2f, height / 2f - 32, 0xFFB0A0D0);
        Draw.centered("Maximum FPS (100 - 100000)", width / 2f, height / 2f + 8, 0xFFB0A0D0);
        min.drawTextBox();
        max.drawTextBox();
        drawButtons(mx, my);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        min.mouseClicked(mx, my, button);
        max.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) { save(); back(); return; }
        if (key == 15) { boolean f = min.isFocused(); min.setFocused(!f); max.setFocused(f); return; }
        if (Character.isDigit(c) || key == 14 || key == 203 || key == 205 || key == 211) {
            min.textboxKeyTyped(c, key);
            max.textboxKeyTyped(c, key);
        }
    }

    @Override
    public void updateScreen() { min.updateCursorCounter(); max.updateCursorCounter(); }
}
