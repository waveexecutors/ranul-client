package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;

public class PotionModule extends Module {
    public PotionModule() { super("Potion Status", "Active potion effects", true, true, 0.88f, 0.02f); }
    @Override public void render(float pt) {
        List<String> lines = new ArrayList<String>();
        if (mc.thePlayer != null) {
            for (Object o : mc.thePlayer.getActivePotionEffects()) {
                PotionEffect e = (PotionEffect) o;
                lines.add(I18n.format(e.getEffectName()) + " " + (e.getAmplifier() + 1) + "  " + Potion.getDurationString(e));
            }
        }
        if (lines.isEmpty()) lines.add("No effects");
        textBox(lines.toArray(new String[0]));
    }
}