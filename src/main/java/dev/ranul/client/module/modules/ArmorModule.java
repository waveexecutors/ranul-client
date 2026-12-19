package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import dev.ranul.client.gui.Draw;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

public class ArmorModule extends Module {
    public ArmorModule() { super("Armor Status", "Armor pieces and durability", true, true, 0.86f, 0.70f); }
    @Override public void render(float pt) {
        w = 62; h = 4 * 18 + 4;
        Draw.roundRect(0, 0, w, h, 4, 0x78000000);
        Draw.roundOutline(0, 0, w, h, 4, 0x40FFFFFF, 1f);
        if (mc.thePlayer == null) return;
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.thePlayer.inventory.armorInventory[3 - i];
            if (s == null) continue;
            GlStateManager.enableRescaleNormal();
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemIntoGUI(s, 4, 3 + i * 18);
            mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, s, 4, 3 + i * 18);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            if (s.getMaxDamage() > 0) {
                Draw.text(String.valueOf(s.getMaxDamage() - s.getItemDamage()), 24, 7 + i * 18, 0xFFFFFFFF);
            }
        }
    }
}