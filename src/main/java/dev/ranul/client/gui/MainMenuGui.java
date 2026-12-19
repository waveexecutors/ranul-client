package dev.ranul.client.gui;

import dev.ranul.client.RanulClient;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiSelectWorld;

import java.io.IOException;

/** Minimal Lunar-style main menu: centered logo, two flat buttons, small icon row at the bottom. */
public class MainMenuGui extends RanulScreen {
    public MainMenuGui() { super(null); }

    @Override
    public void initGui() {
        btns.clear();
        final MainMenuGui self = this;
        float bw = 170, bh = 16, x = width / 2f - bw / 2f, y = height / 2f + 12;
        btns.add(Btn.flat(x, y, bw, bh, "Singleplayer", () -> mc.displayGuiScreen(new GuiSelectWorld(self))));
        btns.add(Btn.flat(x, y + bh + 4, bw, bh, "Multiplayer", () -> mc.displayGuiScreen(new GuiMultiplayer(self))));

        float s = 18, gap = 6, ix = width / 2f - (4 * s + 3 * gap) / 2f, iy = height - 28;
        btns.add(Btn.square(ix, iy, s, Btn.ICON_COSMETIC, null, () -> mc.displayGuiScreen(new CosmeticsGui(self))));
        btns.add(Btn.square(ix + (s + gap), iy, s, Btn.ICON_MODS, null, () -> mc.displayGuiScreen(new ModsGui(self))));
        btns.add(Btn.square(ix + 2 * (s + gap), iy, s, Btn.ICON_GEAR, null, () -> mc.displayGuiScreen(new GuiOptions(self, mc.gameSettings))));
        btns.add(Btn.square(ix + 3 * (s + gap), iy, s, 0, "X", () -> mc.shutdown()));

        btns.add(Btn.square(8, 8, 16, 0, mc.getSession().getUsername().substring(0, 1), null));
        btns.add(Btn.square(width - 24, 8, 16, 0, "X", () -> mc.shutdown()));

        // ranuL+ card, bottom right
        btns.add(new Btn(width - 88, height - 38, 80, 30, null, () -> mc.displayGuiScreen(new CosmeticsGui(self))) {
            @Override public void draw(int mx, int my) {
                Draw.gradient(x, y, w, h, hit(mx, my) ? 0xFF7A33A0 : 0xFF63288A, 0xFF2A0F40);
                Draw.roundOutline(x, y, w, h, 3, 0xFF8A4AB0, 1f);
                Draw.image(Draw.LOGO, x + 6, y + 5, 20, 20, 0xFFFFFFFF);
                Draw.spaced("ranuL+", x + 52, y + 11, 0xFFFFFFFF);
            }
        });
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        backdrop(mx, my);
        float cx = width / 2f, cy = height / 2f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 900.0);
        Draw.circle(cx, cy - 56, 44 + pulse * 3f, 0x18FF14D2); // soft glow behind the logo
        Draw.image(Draw.LOGO, cx - 36, cy - 94, 72, 72, 0xFFFFFFFF); // logo sits on top of the title
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(cx, cy - 16, 0);
        net.minecraft.client.renderer.GlStateManager.scale(1.5f, 1.5f, 1f);
        Draw.spaced("ranuL Client", 0, 0, 0xFFFFFFFF);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        drawButtons(mx, my);
        Draw.text(mc.getSession().getUsername(), 28, 12, 0xFFCCCCCC);
        Draw.text("ranuL Client 1.8.9 (" + RanulClient.VERSION + ")", 6, height - 12, 0xFF8A8A94);
        String c = "Not affiliated with Mojang or Microsoft.";
        Draw.text(c, width - 92 - mc.fontRendererObj.getStringWidth(c), height - 12, 0xFF6A6A74);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException { /* no ESC on the main menu */ }
}
