package dev.ranul.client.net;

import dev.ranul.client.Config;
import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import dev.ranul.client.emote.EmoteManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.network.play.client.C15PacketClientSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;

/**
 * Serverless ranuL-to-ranuL link. The skin-layer byte of every player is relayed to everyone nearby by any server, and
 * its top bit (0x80) is unused by the game. A ranuL client flips that bit in a slow pattern; other ranuL clients read
 * the pattern from the players around them. Non-ranuL players never touch it, so only real ranuL users are detected.
 *
 * Slots last SLOT ticks (a multiple of the server's 3 tick entity update interval). Frames start with a high slot:
 *   emote: 1 0 | id(6 bits, 63 = stop) | parity                        (9 slots, about 2.7 s)
 *   data:  1 1 | type(1) | payload | parity     type 0 = cosmetics+cape (9 bits), type 1 = bandana+nametag (8 bits)
 * Emotes jump the queue; the loadout is repeated every 30 s and answered when a new ranuL user is seen.
 */
public final class RemoteManager {
    public static final class Remote {
        public Set<String> cosmetics = new HashSet<String>();
        public String cape = "", bandana = "";
        public boolean nametag = true;
        public int color = Nametag.COLORS[0], emote = -1;
        public long emoteStart, seen;
    }

    private static final int SLOT = 6, STOP = 63;
    private static final Map<UUID, Remote> MAP = new HashMap<UUID, Remote>();
    private static final Map<UUID, Rx> RX = new HashMap<UUID, Rx>();
    private static final Random RND = new Random();

    // ---------------------------------------------------------------- receiving

    private static final class Rx {
        boolean waitLow;
        boolean receiving;
        int t0;
        final List<Boolean> s = new ArrayList<Boolean>();
    }

    private static int now;

    public static Remote get(EntityPlayer p) {
        if (p == null || p == Minecraft.getMinecraft().thePlayer) return null;
        Remote r = MAP.get(p.getUniqueID());
        return r != null && System.currentTimeMillis() - r.seen < 120000 ? r : null;
    }

    public static void start() { }

    private static boolean bit(EntityPlayer p) { return (p.getDataWatcher().getWatchableObjectByte(10) & 0x80) != 0; }

    private static int val(List<Boolean> s, int from, int n) {
        int v = 0;
        for (int i = 0; i < n; i++) v = (v << 1) | (s.get(from + i) ? 1 : 0);
        return v;
    }

    private static boolean parityOk(List<Boolean> s, int from, int n) {
        boolean x = false;
        for (int i = 0; i < n; i++) x ^= s.get(from + i);
        return x == s.get(from + n);
    }

    private static void receive(EntityPlayer p) {
        UUID id = p.getUniqueID();
        Rx rx = RX.get(id);
        if (rx == null) { rx = new Rx(); RX.put(id, rx); }
        boolean v = bit(p);
        if (!rx.receiving) {
            if (rx.waitLow) { if (!v) rx.waitLow = false; return; }
            if (v) { rx.receiving = true; rx.t0 = now; rx.s.clear(); }
            return;
        }
        if (now < rx.t0 + 3 + SLOT * rx.s.size()) return;
        rx.s.add(v);
        List<Boolean> s = rx.s;
        int total = -1;
        if (s.size() >= 2) {
            if (!s.get(0)) { rx.receiving = false; rx.waitLow = true; return; }
            if (!s.get(1)) total = 9;
            else if (s.size() >= 3) total = 3 + (s.get(2) ? 8 : 9) + 1;
        }
        if (total < 0 || s.size() < total) return;
        rx.receiving = false;
        rx.waitLow = true;
        if (total == 9 && !s.get(1)) {
            if (parityOk(s, 2, 6)) applyEmote(id, val(s, 2, 6));
        } else if (parityOk(s, 2, total - 3)) {
            applyData(id, s.get(2), val(s, 3, total - 4));
        }
    }

    private static Remote remote(UUID id) {
        Remote r = MAP.get(id);
        if (r == null) { r = new Remote(); MAP.put(id, r); newUserAt = System.currentTimeMillis() + 1500 + RND.nextInt(5000); }
        r.seen = System.currentTimeMillis();
        return r;
    }

    private static void applyEmote(UUID id, int v) {
        Remote r = remote(id);
        if (v == STOP) { r.emote = -1; return; }
        r.emote = v;
        r.emoteStart = System.currentTimeMillis();
    }

    private static void applyData(UUID id, boolean typeB, int v) {
        Remote r = remote(id);
        if (!typeB) {
            int cape = v & 31, flags = v >> 5;
            r.cosmetics.clear();
            for (int i = 0; i < CosmeticManager.IDS.length; i++) if ((flags & (1 << (3 - i))) != 0) r.cosmetics.add(CosmeticManager.IDS[i]);
            List<String[]> l = CosmeticManager.capeEntries();
            r.cape = cape > 0 && cape < l.size() && l.get(cape)[0].startsWith("res:") ? l.get(cape)[0] : "";
        } else {
            int band = v >> 4, nt = (v >> 3) & 1, col = v & 7;
            List<String[]> l = CosmeticManager.bandanaEntries();
            r.bandana = band > 0 && band < l.size() ? l.get(band)[0] : "";
            r.nametag = nt == 1;
            r.color = Nametag.COLORS[Math.min(col, Nametag.COLORS.length - 1)];
        }
    }

    // ---------------------------------------------------------------- sending

    private static boolean[] active;
    private static int idx, slotTick;
    private static boolean line;
    private static final LinkedList<boolean[]> QUEUE = new LinkedList<boolean[]>();
    private static int emoteReq = -2, lastEmote = -1;
    private static String lastKey = "";
    private static long nextLook, newUserAt;
    private static boolean wasIn;

    private static void bits(List<Boolean> o, int v, int n) { for (int i = n - 1; i >= 0; i--) o.add(((v >> i) & 1) != 0); }

    private static boolean[] frame(boolean emote, boolean typeB, int payload, int n) {
        List<Boolean> o = new ArrayList<Boolean>();
        o.add(true);
        o.add(!emote);
        int from;
        if (!emote) { o.add(typeB); }
        from = o.size();
        bits(o, payload, n);
        boolean x = false;
        for (int i = from - (emote ? 0 : 1); i < o.size(); i++) x ^= o.get(i);
        o.add(x);
        o.add(false); // gap so the next frame starts with a rising edge
        boolean[] a = new boolean[o.size()];
        for (int i = 0; i < a.length; i++) a[i] = o.get(i);
        return a;
    }

    private static void queueLook() {
        QUEUE.clear();
        int flags = 0;
        for (int i = 0; i < CosmeticManager.IDS.length; i++) if (CosmeticManager.enabled(CosmeticManager.IDS[i])) flags |= 1 << (3 - i);
        int cape = 0, band = 0;
        List<String[]> cl = CosmeticManager.capeEntries();
        for (int i = 1; i < cl.size() && i < 32; i++) if (cl.get(i)[0].equals(Config.data.cape) && cl.get(i)[0].startsWith("res:")) cape = i;
        List<String[]> bl = CosmeticManager.bandanaEntries();
        for (int i = 1; i < bl.size() && i < 16; i++) if (bl.get(i)[0].equals(Config.data.bandana)) band = i;
        int col = 0;
        for (int i = 0; i < Nametag.COLORS.length; i++) if (Nametag.COLORS[i] == Config.data.nametagColor) col = i;
        QUEUE.add(frame(false, false, (flags << 5) | cape, 9));
        QUEUE.add(frame(false, true, (band << 4) | ((Config.data.nametag ? 1 : 0) << 3) | col, 8));
        nextLook = System.currentTimeMillis() + 30000;
    }

    private static void setLine(boolean on) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.thePlayer.sendQueue == null) return;
        GameSettings g = mc.gameSettings;
        int flags = 0;
        for (EnumPlayerModelParts p : g.getModelParts()) flags |= p.getPartMask();
        if (on) flags |= 0x80;
        line = on;
        mc.thePlayer.sendQueue.addToSendQueue(new C15PacketClientSettings(g.language, g.renderDistanceChunks, g.chatVisibility, g.chatColours, flags));
    }

    private static void send() {
        Minecraft mc = Minecraft.getMinecraft();
        boolean in = Config.data.share && mc.theWorld != null && mc.thePlayer != null && !mc.isSingleplayer();
        if (!in) { wasIn = false; active = null; QUEUE.clear(); emoteReq = -2; return; }
        long ms = System.currentTimeMillis();
        if (!wasIn) { wasIn = true; line = false; lastEmote = EmoteManager.current(); queueLook(); nextLook = ms + 30000; }
        String key = Config.data.cosmetics + "|" + Config.data.cape + "|" + Config.data.bandana + "|" + Config.data.nametag + "|" + Config.data.nametagColor;
        if (!key.equals(lastKey) || ms >= nextLook || (newUserAt != 0 && ms >= newUserAt)) {
            lastKey = key;
            newUserAt = 0;
            if (active == null || QUEUE.isEmpty()) queueLook();
        }
        int e = EmoteManager.current();
        if (e != lastEmote) { lastEmote = e; emoteReq = e < 0 ? STOP : Math.min(62, e); }

        if (active == null) {
            if (emoteReq != -2) { active = frame(true, false, emoteReq, 6); emoteReq = -2; }
            else if (!QUEUE.isEmpty()) active = QUEUE.poll();
            if (active == null) return;
            idx = 0;
            slotTick = 0;
        }
        if (slotTick == 0 && active[idx] != line) setLine(active[idx]);
        if (++slotTick >= SLOT) {
            slotTick = 0;
            if (++idx >= active.length) { active = null; if (line) setLine(false); }
        }
    }

    // ---------------------------------------------------------------- tick

    /** Client tick: read the signal of nearby players and advance our own. */
    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        now++;
        if (mc.theWorld == null || mc.thePlayer == null) return;
        for (EntityPlayer p : mc.theWorld.playerEntities) if (p != mc.thePlayer) receive(p);
        send();
    }

    private RemoteManager() {}
}
