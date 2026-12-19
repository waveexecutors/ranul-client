package dev.ranul.client.gui;

import dev.ranul.client.RanulClient;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiSelectWorld;

import java.io.IOException;

/** ranuL main menu: blurred night-sky background, big logo, glass buttons. */
public class MainMenuGui extends RanulScreen {
    public MainMenuGui() { super(null); }

    @Override
    public void initGui() {
        btns.clear();
        final MainMenuGui self = this;
        float bw = 210, bh = 26, x = width / 2f - bw / 2f, y = height / 2f - 4;
        btns.add(new Btn(x, y, bw, bh, "Singleplayer", new Runnable() {
            public void run() { mc.displayGuiScreen(new GuiSelectWorld(self)); }
        }));
        btns.add(new Btn(x, y + 31, bw, bh, "Multiplayer", new Runnable() {
            public void run() { mc.displayGuiScreen(new GuiMultiplayer(self)); }
        }));
        btns.add(new Btn(x, y + 62, bw, bh, "Options", new Runnable() {
            public void run() { mc.displayGuiScreen(new GuiOptions(self, mc.gameSettings)); }
        }));
        float half = (bw - 6) / 2f;
        btns.add(new Btn(x, y + 93, half, bh, "Cosmetics", new Runnable() {
            public void run() { mc.displayGuiScreen(new CosmeticsGui(self)); }
        }));
        btns.add(new Btn(x + half + 6, y + 93, half, bh, "Mods", new Runnable() {
            public void run() { mc.displayGuiScreen(new ModsGui(self)); }
        }));
        btns.add(new Btn(x, y + 124, bw, bh, "Quit Game", new Runnable() {
            public void run() { mc.shutdown(); }
        }));
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        float cx = width / 2f;
        float logo = Math.min(96f, height / 4f);
        Draw.image(Draw.LOGO, cx - logo / 2f, height / 2f - 4 - logo - 38, logo, logo, 0xFFFFFFFF);
        Draw.centeredScaled("ranuL Client", cx, height / 2f - 4 - 32, 2.2f, 0xFFFFFFFF);
        Draw.centered("Forge 1.8.9", cx, height / 2f - 4 - 12, 0xFFB0A0D0);
        drawButtons(mx, my);

        // ranuL+ pill, bottom left: free nametag logo
        Draw.glass(8, height - 28, 112, 20, 10, 0f, 0);
        Draw.image(Draw.LOGO_PLUS, 12, height - 27, 18, 18, 0xFFFFFFFF);
        Draw.text("ranuL+  FREE", 34, height - 22, 0xFFFF7AE6);
        Draw.text("Logged in as " + mc.getSession().getUsername(), 8, height - 42, 0xFFB0A0D0);
        String v = "ranuL " + RanulClient.VERSION;
        Draw.text(v, width - mc.fontRendererObj.getStringWidth(v) - 8, height - 16, 0xFF9080B0);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException { /* no ESC on the main menu */ }
}
