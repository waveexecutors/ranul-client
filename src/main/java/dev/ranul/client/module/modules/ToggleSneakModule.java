package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

public class ToggleSneakModule extends Module {
    private boolean toggled, last;
    public ToggleSneakModule() { super("Toggle Sneak", "Press sneak once to stay sneaking", false, false, 0, 0); }
    @Override public void tick() {
        if (mc.thePlayer == null || mc.currentScreen != null) return;
        int code = mc.gameSettings.keyBindSneak.getKeyCode();
        boolean down = code > 0 && Keyboard.isKeyDown(code);
        if (down && !last) toggled = !toggled;
        last = down;
        KeyBinding.setKeyBindState(code, toggled || down);
    }
    @Override public void onDisable() { toggled = false; KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false); }
}