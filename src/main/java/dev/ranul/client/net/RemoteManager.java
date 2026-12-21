package dev.ranul.client.net;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.ranul.client.Config;
import dev.ranul.client.RanulClient;
import dev.ranul.client.emote.EmoteManager;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shows ranuL cosmetics, nametag badge and emotes of other ranuL users. Every client posts its own loadout to a small
 * relay (see /relay) about once a second and gets back the loadouts of the players around it.
 */
public final class RemoteManager {
    public static final class Remote {
        public Set<String> cosmetics = new HashSet<String>();
        public String cape = "", bandana = "";
        public boolean nametag = true;
        public int color = 0xFF14D2, emote = -1;
        public long emoteStart, seen;
    }

    private static final Map<String, Remote> MAP = new ConcurrentHashMap<String, Remote>();
    private static final Gson GSON = new Gson();
    private static volatile String[] nearby = new String[0];
    private static volatile int sentEmote = -2;
    private static final Object WAKE = new Object();
    private static boolean started;

    public static Remote get(EntityPlayer p) {
        if (p == null || p == Minecraft.getMinecraft().thePlayer) return null;
        Remote r = MAP.get(p.getUniqueID().toString());
        return r != null && System.currentTimeMillis() - r.seen < 15000 ? r : null;
    }

    public static synchronized void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(new Runnable() { public void run() { loop(); } }, "ranuL-sync");
        t.setDaemon(true);
        t.start();
    }

    /** Client tick: snapshot the players around us, and sync right away when our emote changes. */
    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) { nearby = new String[0]; return; }
        List<String> ids = new ArrayList<String>();
        for (EntityPlayer p : mc.theWorld.playerEntities) if (p != mc.thePlayer) ids.add(p.getUniqueID().toString());
        nearby = ids.toArray(new String[0]);
        int e = EmoteManager.current();
        if (e != sentEmote) synchronized (WAKE) { WAKE.notifyAll(); }
    }

    private static void loop() {
        while (true) {
            try {
                if (Config.data.share && Config.data.relayUrl != null && !Config.data.relayUrl.isEmpty()
                        && Minecraft.getMinecraft().theWorld != null) sync();
                prune();
            } catch (Throwable t) {
                RanulClient.LOG.debug("ranuL sync failed: {}", t.toString());
            }
            try { synchronized (WAKE) { WAKE.wait(1500); } } catch (InterruptedException ignored) { }
        }
    }

    private static void prune() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Remote> e : MAP.entrySet()) if (now - e.getValue().seen > 20000) MAP.remove(e.getKey());
    }

    private static void sync() throws Exception {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getSession().getProfile() == null || mc.getSession().getProfile().getId() == null) return;
        int emote = EmoteManager.current();
        sentEmote = emote;
        JsonObject o = new JsonObject();
        o.addProperty("uuid", mc.getSession().getProfile().getId().toString());
        JsonArray cos = new JsonArray();
        for (String c : new ArrayList<String>(Config.data.cosmetics)) cos.add(new com.google.gson.JsonPrimitive(c));
        o.add("cosmetics", cos);
        String cape = Config.data.cape == null ? "" : Config.data.cape;
        o.addProperty("cape", cape.startsWith("res:") ? cape : ""); // custom cape files only exist on your computer
        o.addProperty("bandana", Config.data.bandana == null ? "" : Config.data.bandana);
        o.addProperty("nametag", Config.data.nametag);
        o.addProperty("color", Config.data.nametagColor);
        o.addProperty("emote", emote);
        o.addProperty("age", emote >= 0 ? EmoteManager.elapsedTicks() : 0f);
        JsonArray ids = new JsonArray();
        for (String s : nearby) ids.add(new com.google.gson.JsonPrimitive(s));
        o.add("ids", ids);

        HttpURLConnection c = (HttpURLConnection) new URL(Config.data.relayUrl.replaceAll("/+$", "") + "/sync").openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(4000);
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json");
        c.setDoOutput(true);
        OutputStream out = c.getOutputStream();
        out.write(GSON.toJson(o).getBytes("UTF-8"));
        out.close();
        if (c.getResponseCode() != 200) return;
        InputStream in = c.getInputStream();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        JsonObject resp = GSON.fromJson(new String(bo.toByteArray(), "UTF-8"), JsonObject.class);
        if (resp == null || !resp.has("players")) return;
        long now = System.currentTimeMillis();
        for (Map.Entry<String, JsonElement> e : resp.getAsJsonObject("players").entrySet()) {
            JsonObject p = e.getValue().getAsJsonObject();
            Remote r = new Remote();
            for (JsonElement c2 : p.getAsJsonArray("cosmetics")) r.cosmetics.add(c2.getAsString());
            r.cape = p.get("cape").getAsString();
            r.bandana = p.get("bandana").getAsString();
            r.nametag = p.get("nametag").getAsBoolean();
            r.color = p.get("color").getAsInt();
            r.emote = p.get("emote").getAsInt();
            r.emoteStart = now - (long) (p.get("age").getAsFloat() * 50f);
            r.seen = now;
            MAP.put(e.getKey(), r);
        }
    }

    private RemoteManager() {}
}
