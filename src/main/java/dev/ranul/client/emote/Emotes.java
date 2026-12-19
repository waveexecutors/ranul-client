package dev.ranul.client.emote;

import dev.ranul.client.RanulClient;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Registry of the Emoticons emote set (ported animations) plus the shared 1.8.9 player models. */
public final class Emotes {
    public static final class Emote {
        public final String id, name, action;
        public final boolean looping;
        public final boolean sound;
        public int duration; // ticks

        Emote(String id, String action, boolean looping, boolean sound, int duration) {
            this.id = id;
            this.action = action;
            this.looping = looping;
            this.sound = sound;
            this.duration = duration;
            StringBuilder sb = new StringBuilder();
            for (String p : id.split("_")) {
                if (p.isEmpty()) continue;
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            }
            this.name = sb.toString();
        }
    }

    // id, looping
    private static final String[] DANCES = {"best_mates", "boneless", "default", "disco_fever", "electro_shuffle", "floss",
            "fresh", "gangnam_style", "hype", "infinite_dab", "orange_justice", "skibidi", "squat_kick", "star_power",
            "take_the_l", "tidy", "free_flow", "shimmer", "get_funky"};
    private static final String[] LOOPING = {"chicken", "clapping", "club", "crying", "laughing", "popcorn", "t_pose",
            "thinking", "twerk", "exhausted", "stick_bug", "scared", "smug_dance"};
    private static final String[] ONCE = {"boy", "bow", "calculated", "confused", "dab", "facepalm", "fist", "no", "pointing",
            "pure_salt", "rock_paper_scissors", "salute", "shrug", "wave", "yes", "bitchslap", "bongo_cat", "breathtaking",
            "disgusted", "punch", "sneeze", "threatening", "woah", "am_stuff", "slow_clap", "hell_yeah", "paranoid", "tada",
            "nope"};
    private static final String[] WITH_SOUND = {"best_mates", "boneless", "default", "disco_fever", "electro_shuffle", "floss",
            "fresh", "gangnam_style", "hype", "infinite_dab", "orange_justice", "skibidi", "squat_kick", "star_power",
            "take_the_l", "tidy"};

    public static final List<Emote> LIST = new ArrayList<Emote>();
    public static Bobj.Model actions;
    public static Bobj.Model steve, alex, steveSimple, alexSimple;
    public static volatile boolean ready;
    private static boolean started;

    private static Bobj.Model load(String file, boolean geometry) throws Exception {
        InputStream in = Emotes.class.getResourceAsStream("/assets/ranul/models/" + file);
        if (in == null) throw new IllegalStateException("missing model " + file);
        return Bobj.parse(in, geometry);
    }

    /** Loads the models and animations on a background thread (parsing only, no GL). */
    public static synchronized void loadAsync() {
        if (started) return;
        started = true;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Bobj.Model a = load("actions.bobj", false);
                    steve = load("default.bobj", true);
                    alex = load("slim.bobj", true);
                    steveSimple = load("default_simple.bobj", true);
                    alexSimple = load("slim_simple.bobj", true);
                    actions = a;
                    register(DANCES, true);
                    register(LOOPING, true);
                    register(ONCE, false);
                    ready = true;
                    RanulClient.LOG.info("Loaded {} emotes", LIST.size());
                } catch (Throwable e) {
                    RanulClient.LOG.error("Could not load emotes", e);
                }
            }
        }, "ranuL-emotes");
        t.setDaemon(true);
        t.start();
    }

    private static void register(String[] ids, boolean looping) {
        for (String id : ids) {
            String act = "emote_" + id;
            if (!actions.actions.containsKey(act)) act = act + "_IK";
            Bobj.Action a = actions.actions.get(act);
            if (a == null) continue;
            boolean snd = false;
            for (String s : WITH_SOUND) if (s.equals(id)) snd = true;
            LIST.add(new Emote(id, act, looping, snd, Math.max(10, a.duration)));
        }
    }

    public static Emote get(int i) {
        if (LIST.isEmpty()) return null;
        return LIST.get(Math.max(0, Math.min(LIST.size() - 1, i)));
    }

    public static int count() { return LIST.size(); }

    public static Bobj.Action action(String name) {
        return actions == null ? null : actions.actions.get(name);
    }

    public static String lower(String s) { return s.toLowerCase(Locale.ROOT); }

    private Emotes() {}
}
