package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import dev.ranul.client.gui.Draw;
import net.minecraft.client.settings.KeyBinding;

public class KeystrokesModule extends Module {
    private final float[] anim = new float[7];
    public KeystrokesModule() { super("Keystrokes", "WASD, mouse buttons and space", true, true, 0.01f, 0.58f); }

    private void key(int i, KeyBinding kb, String label, int x, int y, int kw, int kh) {
        boolean down = kb != null && kb.isKeyDown();
        anim[i] += ((down ? 1f : 0f) - anim[i]) * 0.35f;
        int a = 0x55 + (int) (0x66 * anim[i]);
        Draw.roundRect(x, y, kw, kh, 4, (a << 24) | (down ? 0xFFFFFF : 0x000000));
        Draw.roundOutline(x, y, kw, kh, 4, 0x40FFFFFF, 1f);
        Draw.centered(label, x + kw / 2f, y + kh / 2f - 4, down ? 0xFF140A1E : 0xFFFFFFFF);
    }

    @Override public void render(float pt) {
        w = 64; h = 20 + 22 + 22 + 14;
        key(0, mc.gameSettings.keyBindForward, "W", 22, 0, 20, 20);
        key(1, mc.gameSettings.keyBindLeft, "A", 0, 22, 20, 20);
        key(2, mc.gameSettings.keyBindBack, "S", 22, 22, 20, 20);
        key(3, mc.gameSettings.keyBindRight, "D", 44, 22, 20, 20);
        key(4, mc.gameSettings.keyBindAttack, "LMB", 0, 44, 31, 20);
        key(5, mc.gameSettings.keyBindUseItem, "RMB", 33, 44, 31, 20);
        key(6, mc.gameSettings.keyBindJump, "", 0, 66, 64, 12);
    }
}