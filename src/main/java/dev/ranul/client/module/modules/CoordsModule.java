package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;

public class CoordsModule extends Module {
    public CoordsModule() { super("Coordinates", "XYZ position and facing", true, true, 0.01f, 0.16f); }
    @Override public void render(float pt) {
        if (mc.thePlayer == null) { textBox("XYZ: 0 64 0", "Facing: south"); return; }
        textBox("XYZ: " + MathHelper.floor_double(mc.thePlayer.posX) + " " + MathHelper.floor_double(mc.thePlayer.posY)
                + " " + MathHelper.floor_double(mc.thePlayer.posZ),
                "Facing: " + EnumFacing.fromAngle(mc.thePlayer.rotationYaw).getName());
    }
}