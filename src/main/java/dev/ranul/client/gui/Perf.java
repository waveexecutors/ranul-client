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

    private static boolean flag(String k) { return Config.data.perfFlags.contains(k); }
    private static void flag(String n, String d, final String k) {
        add(n, d, () -> flag(k), v -> { if (v) Config.data.perfFlags.add(k); else Config.data.perfFlags.remove(k); });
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
        flag("Hide Dropped Items", "Do not draw items on the ground", "items");
        flag("Hide Armor Stands", "Also hides holograms made with them", "stands");
        flag("Hide Item Frames", "Skip item frames", "frames");
        flag("Hide Paintings", "Skip paintings", "paintings");
        flag("Hide XP Orbs", "Skip experience orbs", "orbs");
        flag("Hide Animals", "Do not draw passive mobs", "animals");
        flag("Hide Far Nametags", "No nametags past 24 blocks", "tags");
        flag("Disable Weather", "No rain or snow", "weather");
        add("Disable Mipmaps", "Skips distant texture smoothing", () -> g().mipmapLevels == 0, v -> {
            Minecraft mc = Minecraft.getMinecraft();
            g().mipmapLevels = v ? 0 : 4;
            mc.getTextureMapBlocks().setMipmapLevels(g().mipmapLevels);
            mc.scheduleResourcesRefresh();
        });
        add("Disable Framebuffer", "Faster on weak GPUs, breaks Motion Blur", () -> !g().fboEnable, v -> g().fboEnable = !v);
        add("Cull Far Entities", "Skip mobs over 48 blocks away", () -> Config.data.perfCull, v -> Config.data.perfCull = v);
        add("Background FPS Limit", "20 FPS while the window is unfocused", () -> Config.data.perfIdle, v -> Config.data.perfIdle = v);
    }

    private static final java.util.Map<net.minecraft.entity.Entity, Double> WEIGHTS = new java.util.WeakHashMap<net.minecraft.entity.Entity, Double>();
    private static int timer;

    private static boolean hidden(net.minecraft.entity.Entity e) {
        return e instanceof net.minecraft.entity.item.EntityItem && flag("items")
                || e instanceof net.minecraft.entity.item.EntityArmorStand && flag("stands")
                || e instanceof net.minecraft.entity.item.EntityItemFrame && flag("frames")
                || e instanceof net.minecraft.entity.item.EntityPainting && flag("paintings")
                || e instanceof net.minecraft.entity.item.EntityXPOrb && flag("orbs")
                || e instanceof net.minecraft.entity.passive.EntityAnimal && flag("animals");
    }

    /** The one place that changes entity draw distance: FPS Boost shortens it, the hide toggles set it to zero. */
    private static void entities() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        if (flag("weather")) { mc.theWorld.setRainStrength(0f); mc.theWorld.setThunderStrength(0f); }
        if (++timer < 5) return;
        timer = 0;
        dev.ranul.client.module.modules.FpsBoostModule boost =
                dev.ranul.client.module.ModuleManager.get(dev.ranul.client.module.modules.FpsBoostModule.class);
        double k = boost != null && boost.enabled ? boost.f("Entity distance") : 1.0;
        for (net.minecraft.entity.Entity e : mc.theWorld.loadedEntityList) {
            if (e instanceof net.minecraft.entity.player.EntityPlayer) continue;
            Double w = WEIGHTS.get(e);
            if (w == null) { w = e.renderDistanceWeight; WEIGHTS.put(e, w); }
            e.renderDistanceWeight = hidden(e) ? 0.0 : w * k;
        }
    }

    /** Applies the background frame-rate cap. Called every client tick. */
    public static void tick() {
        entities();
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
