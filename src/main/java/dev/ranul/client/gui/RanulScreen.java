package dev.ranul.client.gui;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Base screen: dark backdrop, glass buttons, ESC goes back to the parent. */
public abstract class RanulScreen extends GuiScreen {
    protected final GuiScreen parent;
    protected final List<Btn> btns = new ArrayList<Btn>();

    protected RanulScreen(GuiScreen parent) {
        this.parent = parent;
    }

    protected void back() {
        mc.displayGuiScreen(parent);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    protected boolean opaque() { return true; }

    protected void backdrop(int mx, int my) {
        if (mc.theWorld == null) {
            Draw.background(width, height, mx, my);
        } else {
            if (opaque()) Draw.gradient(0, 0, width, height, 0xFF0B0B10, 0xFF150F1F);
            else Draw.gradient(0, 0, width, height, 0xC00A0614, 0xDD14061E);
        }
    }

    protected void drawButtons(int mx, int my) {
        for (Btn b : btns) b.draw(mx, my);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (Btn b : btns) {
            if (b.click(mx, my, button)) return;
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) back();
    }
}
