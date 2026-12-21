package dev.ranul.client.gui;

import dev.ranul.client.RanulClient;
import dev.ranul.client.module.Module;
import dev.ranul.client.module.ModuleManager;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.List;

/** Right Shift menu: MODS in the middle, emotes on the left, cosmetics on the right; the rest is the HUD editor. */
public class HudEditorGui extends RanulScreen {
    private Module drag;
    private float offX, offY;

    public HudEditorGui() { super(null); }

    @Override protected boolean opaque() { return false; }

    private boolean showHelp = true, showBoxes = true;

    @Override
    public void initGui() {
        btns.clear();
        final HudEditorGui self = this;
        float cx = width / 2f, cy = height / 2f + 22;
        Btn emote = Btn.flat(cx - 112, cy, 30, 30, null, new Runnable() {
            public void run() { mc.displayGuiScreen(new EmoteWheelGui(self)); }
        });
        emote.glyph = "emote";
        Btn mods = Btn.flat(cx - 76, cy, 152, 30, "MODS", new Runnable() {
            public void run() { mc.displayGuiScreen(new ModsGui(self)); }
        });
        mods.fill = 0xA03B82F6;
        Btn shirt = Btn.flat(cx + 82, cy, 30, 30, null, new Runnable() {
            public void run() { mc.displayGuiScreen(new CosmeticsGui(self)); }
        });
        shirt.glyph = "shirt";
        btns.add(emote); btns.add(mods); btns.add(shirt);
        Btn help = Btn.flat(6, height - 30, 24, 24, null, new Runnable() { public void run() { showHelp = !showHelp; } });
        help.glyph = "help";
        Btn eye = Btn.flat(36, height - 30, 24, 24, null, new Runnable() { public void run() { showBoxes = !showBoxes; } });
        eye.glyph = "eye";
        btns.add(help); btns.add(eye);
    }

    private Module moduleAt(int mx, int my) {
        List<Module> all = ModuleManager.all();
        for (int i = all.size() - 1; i >= 0; i--) {
            Module m = all.get(i);
            if (!m.hud || !m.enabled) continue;
            float x = m.px(width), y = m.py(height);
            if (mx >= x && mx <= x + m.w * m.scale && my >= y && my <= y + m.h * m.scale) return m;
        }
        return null;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        ModuleManager.renderHud(pt);
        Module hover = drag != null ? drag : moduleAt(mx, my);
        for (Module m : ModuleManager.all()) {
            if (!m.hud || !m.enabled) continue;
            float x = m.px(width), y = m.py(height), w = m.w * m.scale, h = m.h * m.scale;
            boolean on = m == hover;
            if (!showBoxes && !on) continue;
            Draw.roundOutline(x - 2, y - 2, w + 4, h + 4, 4, on ? 0xFFFFFFFF : 0x99FF14D2, on ? 1.6f : 1f);
        }
        if (hover != null) {
            String tip = hover.name + "  " + Math.round(hover.scale * 100) + "%";
            Draw.glass(mx + 8, my + 8, dev.ranul.client.gui.Fonts.width(tip) + 10, 16, 5, 0f, 0);
            Draw.text(tip, mx + 13, my + 12, 0xFFFFFFFF);
        }
        float cx = width / 2f, cy = height / 2f;
        Draw.image(Draw.LOGO, cx - 32, cy - 78, 64, 64, 0xFFFFFFFF);
        float tw = Fonts.width("RANUL") * 1.5f + 6 + Fonts.width("CLIENT") * 1.5f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx - tw / 2f, cy - 8, 0);
        GlStateManager.scale(1.5f, 1.5f, 1f);
        Draw.text("RANUL", 0, 0, 0xFFFFFFFF);
        Draw.text("CLIENT", Fonts.width("RANUL") + 4, 0, 0xFFC8D8FF);
        GlStateManager.popMatrix();
        drawButtons(mx, my);
        if (showHelp) Draw.centered("Drag modules to move them  -  scroll over one to resize  -  right shift or esc to close",
                width / 2f, height - 16, 0xFFB8B8C8);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) if (b.click(mx, my, button)) return;
        if (button == 0) {
            Module m = moduleAt(mx, my);
            if (m != null) {
                drag = m;
                offX = mx - m.px(width);
                offY = my - m.py(height);
            }
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (drag == null) return;
        float maxX = Math.max(0f, 1f - drag.w * drag.scale / width);
        float maxY = Math.max(0f, 1f - drag.h * drag.scale / height);
        drag.x = Math.max(0f, Math.min(maxX, (mx - offX) / width));
        drag.y = Math.max(0f, Math.min(maxY, (my - offY) / height));
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        if (drag != null) {
            drag = null;
            ModuleManager.saveAll();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int mx = Mouse.getEventX() * width / mc.displayWidth;
            int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            Module m = moduleAt(mx, my);
            if (m != null) {
                m.scale = Math.max(0.5f, Math.min(2.5f, m.scale + (wheel > 0 ? 0.1f : -0.1f)));
                ModuleManager.saveAll();
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1 || key == RanulClient.OPEN_MENU.getKeyCode()) back();
    }
}
