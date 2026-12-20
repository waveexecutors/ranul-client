package dev.ranul.client.module;

import dev.ranul.client.Config;
import dev.ranul.client.module.modules.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<Module>();

    public static void init() {
        add(new FpsModule());
        add(new CpsModule());
        add(new KeystrokesModule());
        add(new CoordsModule());
        add(new ArmorModule());
        add(new PotionModule());
        add(new PingModule());
        add(new SpeedModule());
        add(new ClockModule());
        add(new ServerModule());
        add(new ToggleSprintModule());
        add(new ZoomModule());
        add(new FullbrightModule());
        add(new FpsBoostModule());
        add(new SpoofFpsModule());
        add(new MemoryModule());
        add(new ComboModule());
        add(new ItemCounterModule());
        add(new DayCounterModule());
        add(new ToggleSneakModule());
        add(new MotionBlurModule());
        add(new HitBoxesModule());
        add(new FovChangerModule());
        add(new DamageTintModule());
        add(new FreelookModule());

        for (Module m : MODULES) {
            Config.ModData d = Config.data.modules.get(m.name);
            if (d != null) {
                m.enabled = d.enabled;
                m.x = d.x;
                m.y = d.y;
                m.scale = d.scale <= 0 ? 1f : d.scale;
                if (d.settings != null) for (Module.Setting s : m.settings) {
                    Float v = d.settings.get(s.name);
                    if (v != null) s.v = Math.max(s.min, Math.min(s.max, v));
                }
            }
        }
        // modules that were saved as enabled need their hooks applied
        for (Module m : MODULES) if (m.enabled) m.onEnable();
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            public void run() { saveAll(); }
        }));
    }

    private static void add(Module m) { MODULES.add(m); }

    public static List<Module> all() { return Collections.unmodifiableList(MODULES); }

    public static <T extends Module> T get(Class<T> type) {
        for (Module m : MODULES) if (type.isInstance(m)) return type.cast(m);
        return null;
    }

    public static void saveAll() {
        for (Module m : MODULES) {
            Config.ModData d = new Config.ModData();
            d.enabled = m.enabled;
            d.x = m.x;
            d.y = m.y;
            d.scale = m.scale;
            for (Module.Setting s : m.settings) d.settings.put(s.name, s.v);
            Config.data.modules.put(m.name, d);
        }
        Config.save();
    }

    public static void tick() {
        for (Module m : MODULES) if (m.enabled) m.tick();
    }

    public static void renderHud(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution sr = new ScaledResolution(mc);
        for (Module m : MODULES) {
            if (!m.hud || !m.enabled) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate(m.px(sr.getScaledWidth()), m.py(sr.getScaledHeight()), 0);
            GlStateManager.scale(m.scale, m.scale, 1f);
            m.render(partialTicks);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private ModuleManager() {}
}
