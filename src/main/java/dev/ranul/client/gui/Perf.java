package dev.ranul.client.gui;

import dev.ranul.client.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.opengl.Display;

import java.util.ArrayList;
import java.util.List;

/** Performance toggles shown in the Performance tab. Most read and write the game's own settings directly. */
public final class Perf {
    public static final class Item {
        public final String name, desc;
        private final java.util.function.BooleanSupplier get;
        private final java.util.function.Consumer<Boolean> set;
        Item(String n, String d, java.util.function.BooleanSupplier g, java.util.function.Consumer<Boolean> s) { name = n; desc = d; get = g; set = s; }
        public boolean on() { return get.getAsBoolean(); }
        public void toggle() { set.accept(!on()); Minecraft.getMinecraft().gameSettings.saveOptions(); Config.save(); }
    }

    public static final List<Item> ITEMS = new ArrayList<Item>();
    private static boolean throttled;
    private static int savedLimit;

    private static GameSettings g() { return Minecraft.getMinecraft().gameSettings; }
    private static void reload() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.renderGlobal != null && mc.theWorld != null) mc.renderGlobal.loadRenderers();
    }
    private static void add(String n, String d, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
        ITEMS.add(new Item(n, d, get, set));
    }

    static {
        add("Fast Graphics", "Cheaper leaves, water and sky", () -> !g().fancyGraphics, v -> { g().fancyGraphics = !v; reload(); });
        add("Disable Clouds", "Do not draw clouds", () -> g().clouds == 0, v -> g().clouds = v ? 0 : 2);
        add("Minimal Particles", "Fewer particles on screen", () -> g().particleSetting == 2, v -> g().particleSetting = v ? 2 : 0);
        add("Disable Entity Shadows", "No blob shadows under mobs", () -> !g().entityShadows, v -> g().entityShadows = !v);
        add("Disable Smooth Lighting", "Flat block lighting", () -> g().ambientOcclusion == 0, v -> { g().ambientOcclusion = v ? 0 : 2; reload(); });
        add("VBO Chunk Rendering", "Faster chunk drawing on the GPU", () -> g().useVbo, v -> { g().useVbo = v; reload(); });
        add("Uncapped Frame Rate", "Remove the FPS limit", () -> g().limitFramerate >= 260, v -> g().limitFramerate = v ? 260 : 120);
        add("Disable VSync", "Lower input delay", () -> !g().enableVsync, v -> { g().enableVsync = !v; Display.setVSyncEnabled(!v); });
        add("Low Render Distance", "Cap the view at 6 chunks", () -> g().renderDistanceChunks <= 6, v -> {
            if (v) { if (g().renderDistanceChunks > 6) Config.data.savedRenderDistance = g().renderDistanceChunks; g().renderDistanceChunks = 6; }
            else g().renderDistanceChunks = Math.max(8, Config.data.savedRenderDistance);
        });
        add("Disable View Bobbing", "Steadier camera while moving", () -> !g().viewBobbing, v -> g().viewBobbing = !v);
        add("Disable Snooper", "Stop sending usage stats", () -> !g().snooperEnabled, v -> g().snooperEnabled = !v);
        add("Cull Far Entities", "Skip mobs over 48 blocks away", () -> Config.data.perfCull, v -> Config.data.perfCull = v);
        add("Background FPS Limit", "20 FPS while the window is unfocused", () -> Config.data.perfIdle, v -> Config.data.perfIdle = v);
    }

    /** Applies the background frame-rate cap. Called every client tick. */
    public static void tick() {
        if (!Config.data.perfIdle) {
            if (throttled) { g().limitFramerate = savedLimit; throttled = false; }
            return;
        }
        boolean active = Display.isActive();
        if (!active && !throttled) { savedLimit = g().limitFramerate; g().limitFramerate = 20; throttled = true; }
        else if (active && throttled) { g().limitFramerate = savedLimit; throttled = false; }
    }

    private Perf() {}
}
