package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class ToggleSprintModule extends Module {
    public ToggleSprintModule() { super("Toggle Sprint", "Sprint automatically while moving forward", false, true, 0, 0); }
    @Override public void tick() {
        if (mc.thePlayer == null || mc.currentScreen != null) return;
        if (mc.thePlayer.movementInput.moveForward > 0 && !mc.thePlayer.isSneaking()
                && !mc.thePlayer.isUsingItem() && !mc.thePlayer.isCollidedHorizontally
                && mc.thePlayer.getFoodStats().getFoodLevel() > 6) {
            mc.thePlayer.setSprinting(true);
        }
    }
}