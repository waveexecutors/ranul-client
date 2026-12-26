package dev.ranul.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Persistent settings, stored in .minecraft/config/ranul.json. */
public final class Config {
    public static class ModData {
        public boolean enabled;
        public float x, y, scale = 1f;
        public Map<String, Float> settings = new LinkedHashMap<String, Float>();
    }

    public static class Data {
        public Map<String, ModData> modules = new LinkedHashMap<String, ModData>();
        /** Master switch: hides every cosmetic, cape, bandana and ranuL+ nametag, yours and other users'. */
        public boolean cosmeticsOff;
        public boolean nametag = true;
        public boolean ownNametag = true;
        public int nametagColor = 0xFF14D2;
        public int spoofMin = 100, spoofMax = 100000;
        public int[] emoteSlots = {0, 1, 2, 3, 4, 5, 6, 7};
        public boolean perfCull, perfIdle, perfNoFlames;
        public int savedRenderDistance = 12;
        public boolean share = true;
        public java.util.Set<String> perfFlags = new java.util.LinkedHashSet<String>();
        public String cape = "";
        public String bandana = "";
        public Set<String> cosmetics = new LinkedHashSet<String>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Data data = new Data();
    private static File file;

    public static void load() {
        file = new File(Minecraft.getMinecraft().mcDataDir, "config/ranul.json");
        if (!file.exists()) return;
        try (FileReader r = new FileReader(file)) {
            Data d = GSON.fromJson(r, Data.class);
            if (d != null) data = d;
        } catch (Exception e) {
            RanulClient.LOG.warn("Could not read config, using defaults", e);
        }
    }

    public static void save() {
        if (file == null) return;
        try {
            file.getParentFile().mkdirs();
            try (FileWriter w = new FileWriter(file)) {
                GSON.toJson(data, w);
            }
        } catch (Exception e) {
            RanulClient.LOG.warn("Could not save config", e);
        }
    }

    private Config() {}
}
