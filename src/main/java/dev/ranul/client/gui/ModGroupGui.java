package dev.ranul.client.gui;

import dev.ranul.client.module.Module;
import dev.ranul.client.module.ModuleManager;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** One card that holds several related mods (1.7 Visuals): each has its own switch and options. */
public class ModGroupGui extends RanulScreen {
    private static final float ROW = 34;
    private final String group;
    private final List<Module> members = new ArrayList<Module>();
    private float px, py, pw, ph;

    public ModGroupGui(GuiScreen parent, String group) {
        super(parent);
        this.group = group;
        for (Module m : ModuleManager.all()) if (group.equals(m.group)) members.add(m);
    }

    @Override
    public void initGui() {
        btns.clear();
        pw = Math.min(width - 16, 380);
        ph = Math.min(height - 16, 44 + members.size() * ROW + 12);
        px = (width - pw) / 2f;
        py = (height - ph) / 2f;
        btns.add(Btn.square(px + pw - 22, py + 8, 14, 0, "X", this::back));
    }

    private boolean in(int mx, int my, float x, float y, float w, float h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        Draw.panel(px, py, pw, ph);
        Icons.draw("mods", px + 17, py + 15, 13, 0xFFFFFFFF);
        Draw.spaced(group, px + pw / 2f, py + 11, 0xFFFFFFFF);
        Draw.rect(px + 1, py + 29, pw - 2, 1, 0x30FFFFFF);
        for (int i = 0; i < members.size(); i++) {
            Module m = members.get(i);
            float y = py + 36 + i * ROW;
            Draw.roundRect(px + 8, y, pw - 16, ROW - 4, 5, 0x55000000);
            Draw.roundOutline(px + 8, y, pw - 16, ROW - 4, 5, 0x22FFFFFF, 1f);
            Draw.text(Fonts.trim(m.name, (int) pw - 170), px + 16, y + 6, 0xFFFFFFFF);
            Draw.text(Fonts.trim(m.description, (int) pw - 170), px + 16, y + 17, 0xFF8E8E9A);
            float ox = px + pw - 150;
            Draw.flat(ox, y + 6, 60, 18, in(mx, my, ox, y + 6, 60, 18) ? 0xFF3A3A44 : 0xFF2A2A32);
            Icons.draw("gear", ox + 12, y + 15, 11, 0xFFFFFFFF);
            Draw.text("Options", ox + 22, y + 11, 0xFFE6E6E6);
            float sx = px + pw - 84;
            int c = m.enabled ? 0xFF229A5B : 0xFFA21D44;
            Draw.roundRect(sx, y + 6, 68, 18, 4, in(mx, my, sx, y + 6, 68, 18) ? c + 0x00151515 : c);
            Draw.spaced(m.enabled ? "Enabled" : "Disabled", sx + 34, y + 11, 0xFFFFFFFF);
        }
        drawButtons(mx, my);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        if (button != 0) return;
        for (int i = 0; i < members.size(); i++) {
            Module m = members.get(i);
            float y = py + 36 + i * ROW;
            if (in(mx, my, px + pw - 150, y + 6, 60, 18)) { mc.displayGuiScreen(new ModSettingsGui(this, m)); return; }
            if (in(mx, my, px + pw - 84, y + 6, 68, 18)) { m.toggle(); ModuleManager.saveAll(); return; }
        }
    }
}
