package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.item.ItemStack;

public class ItemCounterModule extends Module {
    public ItemCounterModule() { super("Item Counter", "How many of the held item you carry", true, false, 0.01f, 0.68f); }
    @Override public void render(float pt) {
        int n = 0; String name = "Hand";
        if (mc.thePlayer != null && mc.thePlayer.getHeldItem() != null) {
            ItemStack held = mc.thePlayer.getHeldItem();
            name = held.getDisplayName();
            for (ItemStack s : mc.thePlayer.inventory.mainInventory)
                if (s != null && s.isItemEqual(held)) n += s.stackSize;
        }
        textBox(name + ": " + n);
    }
}