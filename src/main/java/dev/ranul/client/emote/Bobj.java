package dev.ranul.client.emote;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BOBJ (Blockbuster OBJ) loader and skeletal animator, ported from McHorse's Emoticons / mclib / skin_n_bones
 * to Minecraft 1.8.9: bone armature, keyframed actions (linear / constant / bezier) and CPU skinning.
 */
public final class Bobj {
    // ------------------------------------------------------------------ matrices (row-major, like javax.vecmath)

    static float[] ident() {
        float[] m = new float[16];
        m[0] = m[5] = m[10] = m[15] = 1f;
        return m;
    }

    static void mul(float[] a, float[] b, float[] o) {
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                o[r * 4 + c] = a[r * 4] * b[c] + a[r * 4 + 1] * b[4 + c] + a[r * 4 + 2] * b[8 + c] + a[r * 4 + 3] * b[12 + c];
            }
        }
    }

    /** a = a * b */
    static void mulInto(float[] a, float[] b) {
        float[] t = new float[16];
        mul(a, b, t);
        System.arraycopy(t, 0, a, 0, 16);
    }

    static float[] invert(float[] m) {
        double[][] a = new double[4][8];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) a[i][j] = m[i * 4 + j];
            a[i][4 + i] = 1;
        }
        for (int i = 0; i < 4; i++) {
            int p = i;
            for (int r = i + 1; r < 4; r++) if (Math.abs(a[r][i]) > Math.abs(a[p][i])) p = r;
            double[] t = a[i]; a[i] = a[p]; a[p] = t;
            double d = a[i][i];
            if (Math.abs(d) < 1e-12) return ident();
            for (int j = 0; j < 8; j++) a[i][j] /= d;
            for (int r = 0; r < 4; r++) {
                if (r == i) continue;
                double f = a[r][i];
                if (f == 0) continue;
                for (int j = 0; j < 8; j++) a[r][j] -= f * a[i][j];
            }
        }
        float[] o = new float[16];
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) o[i * 4 + j] = (float) a[i][4 + j];
        return o;
    }

    // ------------------------------------------------------------------ animation data

    public static final class Key {
        float frame, value, lx, ly, rx, ry;
        int interp; // 0 linear, 1 constant, 2 bezier

        float interpolate(float x, Key next) {
            if (interp == 1) return value;
            if (interp == 0) return value + (next.value - value) * x;
            if (x <= 0) return value;
            if (x >= 1) return next.value;
            float w = next.frame - frame, h = next.value - value;
            if (h == 0) h = 0.00001f;
            if (w == 0) return value;
            float x1 = clamp01((rx - frame) / w), y1 = (ry - value) / h;
            float x2 = clamp01((next.lx - frame) / w), y2 = (next.ly - value) / h;
            // solve bezier x(t) = x by bisection, then evaluate y(t)
            float lo = 0, hi = 1, t = x;
            for (int i = 0; i < 24; i++) {
                t = (lo + hi) * 0.5f;
                float u = 1 - t;
                float bx = 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t;
                if (bx < x) lo = t; else hi = t;
            }
            float u = 1 - t;
            float by = 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t;
            return by * h + value;
        }

        private static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    }

    public static final class Channel {
        final String path;
        final int index;
        final List<Key> keys = new ArrayList<Key>();

        Channel(String path, int index) { this.path = path; this.index = index; }

        float calc(float frame) {
            int c = keys.size();
            if (c == 0) return 0;
            if (c == 1) return keys.get(0).value;
            Key k = keys.get(0);
            if (k.frame > frame) return k.value;
            for (int i = 0; i < c; i++) {
                k = keys.get(i);
                if (k.frame > frame && i != 0) {
                    Key prev = keys.get(i - 1);
                    return prev.interpolate((frame - prev.frame) / (k.frame - prev.frame), k);
                }
            }
            return k.value;
        }
    }

    public static final class Action {
        public final String name;
        public final Map<String, List<Channel>> groups = new LinkedHashMap<String, List<Channel>>();
        public int duration;

        Action(String name) { this.name = name; }

        void finish() {
            int max = 0;
            for (List<Channel> l : groups.values()) {
                for (Channel c : l) if (!c.keys.isEmpty()) max = Math.max(max, (int) c.keys.get(c.keys.size() - 1).frame);
            }
            duration = max;
        }
    }

    // ------------------------------------------------------------------ model data

    static final class Bone {
        int index, parent = -1;
        String name, parentName;
        float[] boneMat, inv, rel;
    }

    public static final class Model {
        final List<Bone> bones = new ArrayList<Bone>();
        final Map<String, Integer> boneIndex = new HashMap<String, Integer>();
        float[] pos;        // 3 per unique vertex
        int[] vbone;        // 4 per unique vertex
        float[] vweight;    // 4 per unique vertex
        int[] fv;           // vertex index per face corner
        float[] uv;         // 2 per face corner
        float[] nrm;        // 3 per face corner
        public final Map<String, Action> actions = new LinkedHashMap<String, Action>();

        public boolean hasGeometry() { return fv != null && fv.length > 0; }
    }

    private static final class Vtx {
        float x, y, z;
        final List<String> wn = new ArrayList<String>();
        final List<Float> wf = new ArrayList<Float>();

        void clean() {
            for (int i = wf.size() - 1; i >= 0; i--) {
                if (wf.get(i) < 0.05f) { wf.remove(i); wn.remove(i); }
            }
            if (!wf.isEmpty()) {
                float s = 0;
                for (float f : wf) s += f;
                if (s < 1f) wf.set(wf.size() - 1, wf.get(wf.size() - 1) + 1f - s);
            }
        }
    }

    /** Parses a BOBJ stream. With geometry=false only armature and actions are kept. */
    public static Model parse(InputStream in, boolean geometry) throws Exception {
        Model m = new Model();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        List<Vtx> verts = new ArrayList<Vtx>();
        List<float[]> uvs = new ArrayList<float[]>();
        List<float[]> nrms = new ArrayList<float[]>();
        List<int[]> faces = new ArrayList<int[]>(); // 9 ints per face: (v,t,n) x3
        Vtx cur = null;
        Action action = null;
        List<Channel> group = null;
        Channel channel = null;
        String line;
        int boneCount = 0;
        while ((line = br.readLine()) != null) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] t = line.split("\\s+");
            String k = t[0];
            if (k.equals("v")) {
                if (!geometry) continue;
                if (cur != null) cur.clean();
                verts.add(cur = new Vtx());
                cur.x = Float.parseFloat(t[1]); cur.y = Float.parseFloat(t[2]); cur.z = Float.parseFloat(t[3]);
            } else if (k.equals("vw")) {
                if (!geometry || cur == null) continue;
                float w = Float.parseFloat(t[2]);
                if (w != 0) { cur.wn.add(t[1]); cur.wf.add(w); }
            } else if (k.equals("vt")) {
                if (geometry) uvs.add(new float[]{Float.parseFloat(t[1]), 1f - Float.parseFloat(t[2])});
            } else if (k.equals("vn")) {
                if (geometry) nrms.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])});
            } else if (k.equals("f")) {
                if (!geometry) continue;
                int[] f = new int[9];
                for (int i = 0; i < 3; i++) {
                    String[] p = t[1 + i].split("/");
                    f[i * 3] = Integer.parseInt(p[0]) - 1;
                    f[i * 3 + 1] = p.length > 1 && !p[1].isEmpty() ? Integer.parseInt(p[1]) - 1 : -1;
                    f[i * 3 + 2] = p.length > 2 && !p[2].isEmpty() ? Integer.parseInt(p[2]) - 1 : -1;
                }
                faces.add(f);
            } else if (k.equals("arm_bone")) {
                Bone b = new Bone();
                b.index = boneCount++;
                b.name = t[1];
                b.parentName = t.length > 2 && !t[2].isEmpty() ? t[2] : "";
                // "arm_bone name parent tx ty tz m00..m33": an empty parent leaves a double space, handled by split
                int o = 6;
                if (t.length < 22) { // empty parent collapsed by \\s+: shift
                    b.parentName = "";
                    o = 5;
                }
                b.boneMat = new float[16];
                for (int i = 0; i < 16; i++) b.boneMat[i] = Float.parseFloat(t[o + i]);
                m.bones.add(b);
                m.boneIndex.put(b.name, b.index);
            } else if (k.equals("an")) {
                m.actions.put(t[1], action = new Action(t[1]));
            } else if (k.equals("ao")) {
                group = new ArrayList<Channel>();
                action.groups.put(t[1], group);
            } else if (k.equals("ag")) {
                group.add(channel = new Channel(t[1], Integer.parseInt(t[2])));
            } else if (k.equals("kf")) {
                Key key = new Key();
                key.frame = Float.parseFloat(t[1]);
                key.value = Float.parseFloat(t[2]);
                if (t.length >= 4) key.interp = t[3].equals("CONSTANT") ? 1 : (t[3].equals("BEZIER") ? 2 : 0);
                if (t.length == 8) {
                    key.lx = Float.parseFloat(t[4]); key.ly = Float.parseFloat(t[5]);
                    key.rx = Float.parseFloat(t[6]); key.ry = Float.parseFloat(t[7]);
                }
                channel.keys.add(key);
            }
        }
        br.close();
        if (cur != null) cur.clean();
        for (Action a : m.actions.values()) a.finish();

        // armature: parent links and rest matrices relative to the parent
        for (Bone b : m.bones) {
            b.inv = invert(b.boneMat);
            Integer p = b.parentName.isEmpty() ? null : m.boneIndex.get(b.parentName);
            b.parent = p == null ? -1 : p;
        }
        for (Bone b : m.bones) {
            if (b.parent >= 0) {
                float[] r = new float[16];
                mul(m.bones.get(b.parent).inv, b.boneMat, r);
                b.rel = r;
            } else {
                b.rel = b.boneMat.clone();
            }
        }

        if (geometry && !faces.isEmpty()) {
            int n = verts.size();
            m.pos = new float[n * 3];
            m.vbone = new int[n * 4];
            m.vweight = new float[n * 4];
            for (int i = 0; i < n; i++) {
                Vtx v = verts.get(i);
                m.pos[i * 3] = v.x; m.pos[i * 3 + 1] = v.y; m.pos[i * 3 + 2] = v.z;
                for (int w = 0; w < 4; w++) m.vbone[i * 4 + w] = -1;
                int c = 0;
                for (int w = 0; w < v.wn.size() && c < 4; w++) {
                    Integer bi = m.boneIndex.get(v.wn.get(w));
                    if (bi == null) continue;
                    m.vbone[i * 4 + c] = bi;
                    m.vweight[i * 4 + c] = v.wf.get(w);
                    c++;
                }
            }
            int fc = faces.size() * 3;
            m.fv = new int[fc];
            m.uv = new float[fc * 2];
            m.nrm = new float[fc * 3];
            for (int i = 0; i < faces.size(); i++) {
                int[] f = faces.get(i);
                for (int j = 0; j < 3; j++) {
                    int c = i * 3 + j;
                    m.fv[c] = f[j * 3];
                    if (f[j * 3 + 1] >= 0) { m.uv[c * 2] = uvs.get(f[j * 3 + 1])[0]; m.uv[c * 2 + 1] = uvs.get(f[j * 3 + 1])[1]; }
                    if (f[j * 3 + 2] >= 0) {
                        float[] nn = nrms.get(f[j * 3 + 2]);
                        m.nrm[c * 3] = nn[0]; m.nrm[c * 3 + 1] = nn[1]; m.nrm[c * 3 + 2] = nn[2];
                    } else {
                        m.nrm[c * 3 + 1] = 1;
                    }
                }
            }
        }
        return m;
    }

    // ------------------------------------------------------------------ posing and drawing

    public static final class Rig {
        public final Model model;
        private final int n;
        private final float[] t;       // per bone: x y z rx ry rz sx sy sz
        private final float[][] glob, pose;
        private final float[] tmp = new float[16], tmp2 = new float[16], ts = new float[16];
        private float[] skinned;

        public Rig(Model model) {
            this.model = model;
            this.n = model.bones.size();
            this.t = new float[n * 9];
            this.glob = new float[n][16];
            this.pose = new float[n][16];
            reset();
        }

        public void reset() {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < 6; j++) t[i * 9 + j] = 0;
                t[i * 9 + 6] = t[i * 9 + 7] = t[i * 9 + 8] = 1;
            }
        }

        private int slot(String path, int index) {
            if (path.equals("location")) return index;
            if (path.equals("rotation")) return 3 + index;
            if (path.equals("scale")) return 6 + index;
            return -1;
        }

        /** Sets every bone the action animates. */
        public void apply(Action a, float frame) {
            if (a == null) return;
            for (Map.Entry<String, List<Channel>> e : a.groups.entrySet()) {
                Integer bi = model.boneIndex.get(e.getKey());
                if (bi == null) continue;
                for (Channel c : e.getValue()) {
                    int s = slot(c.path, c.index);
                    if (s >= 0 && s < 9) t[bi * 9 + s] = c.calc(frame);
                }
            }
        }

        /** Blends the action into the current pose: weight 1 = action only, 0 = keep the pose. Only the named bones are touched. */
        public void blend(Action a, float frame, float weight, String... only) {
            if (a == null || weight <= 0) return;
            for (String name : only) {
                List<Channel> l = a.groups.get(name);
                Integer bi = model.boneIndex.get(name);
                if (l == null || bi == null) continue;
                for (Channel c : l) {
                    int s = slot(c.path, c.index);
                    if (s < 0 || s >= 9) continue;
                    float v = c.calc(frame);
                    t[bi * 9 + s] = t[bi * 9 + s] + (v - t[bi * 9 + s]) * weight;
                }
            }
        }

        /** Computes global bone matrices and skinning matrices. */
        public void solve() {
            for (int i = 0; i < n; i++) {
                Bone b = model.bones.get(i);
                float[] m = tmp2;
                System.arraycopy(b.rel, 0, m, 0, 16);
                int o = i * 9;
                // translation
                setIdent(ts);
                ts[3] = t[o]; ts[7] = t[o + 1]; ts[11] = t[o + 2];
                mulInto(m, ts);
                if (t[o + 5] != 0) { rot(ts, 2, t[o + 5]); mulInto(m, ts); }
                if (t[o + 4] != 0) { rot(ts, 1, t[o + 4]); mulInto(m, ts); }
                if (t[o + 3] != 0) { rot(ts, 0, t[o + 3]); mulInto(m, ts); }
                setIdent(ts);
                ts[0] = t[o + 6]; ts[5] = t[o + 7]; ts[10] = t[o + 8];
                mulInto(m, ts);
                if (b.parent >= 0 && b.parent < i) mul(glob[b.parent], m, glob[i]);
                else System.arraycopy(m, 0, glob[i], 0, 16);
                mul(glob[i], b.inv, pose[i]);
            }
        }

        private static void setIdent(float[] m) {
            for (int i = 0; i < 16; i++) m[i] = 0;
            m[0] = m[5] = m[10] = m[15] = 1;
        }

        private static void rot(float[] m, int axis, float a) {
            setIdent(m);
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            if (axis == 0) { m[5] = c; m[6] = -s; m[9] = s; m[10] = c; }
            else if (axis == 1) { m[0] = c; m[2] = s; m[8] = -s; m[10] = c; }
            else { m[0] = c; m[1] = -s; m[4] = s; m[5] = c; }
        }

        /** Skinning matrix (row-major) of a bone, or identity when it does not exist. */
        public float[] poseOf(String bone) {
            Integer i = model.boneIndex.get(bone);
            return i == null ? ident() : pose[i];
        }

        /** Draws the skinned mesh with the currently bound texture. Shading is baked into vertex colour. */
        public void draw(float r, float g, float b, float a) {
            Model m = model;
            if (!m.hasGeometry()) return;
            int nv = m.pos.length / 3;
            if (skinned == null) skinned = new float[nv * 3];
            for (int v = 0; v < nv; v++) {
                float px = m.pos[v * 3], py = m.pos[v * 3 + 1], pz = m.pos[v * 3 + 2];
                float x = 0, y = 0, z = 0, ws = 0;
                for (int w = 0; w < 4; w++) {
                    float wt = m.vweight[v * 4 + w];
                    int bi = m.vbone[v * 4 + w];
                    if (wt <= 0 || bi < 0) continue;
                    float[] M = pose[bi];
                    x += wt * (M[0] * px + M[1] * py + M[2] * pz + M[3]);
                    y += wt * (M[4] * px + M[5] * py + M[6] * pz + M[7]);
                    z += wt * (M[8] * px + M[9] * py + M[10] * pz + M[11]);
                    ws += wt;
                }
                if (ws <= 0) { x = px; y = py; z = pz; ws = 1; }
                skinned[v * 3] = x / ws; skinned[v * 3 + 1] = y / ws; skinned[v * 3 + 2] = z / ws;
            }

            boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(516, 0.1f);

            Tessellator ts = Tessellator.getInstance();
            WorldRenderer wr = ts.getWorldRenderer();
            wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_TEX_COLOR);
            int fc = m.fv.length;
            for (int c = 0; c < fc; c++) {
                int v = m.fv[c];
                float nx = m.nrm[c * 3], ny = m.nrm[c * 3 + 1], nz = m.nrm[c * 3 + 2];
                float sx = 0, sy = 0, sz = 0, ws = 0;
                for (int w = 0; w < 4; w++) {
                    float wt = m.vweight[v * 4 + w];
                    int bi = m.vbone[v * 4 + w];
                    if (wt <= 0 || bi < 0) continue;
                    float[] M = pose[bi];
                    sx += wt * (M[0] * nx + M[1] * ny + M[2] * nz);
                    sy += wt * (M[4] * nx + M[5] * ny + M[6] * nz);
                    sz += wt * (M[8] * nx + M[9] * ny + M[10] * nz);
                    ws += wt;
                }
                if (ws <= 0) { sx = nx; sy = ny; sz = nz; }
                float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
                float shade = 0.82f;
                if (len > 1e-5f) {
                    float d = (sx * 0.30f + sy * 0.75f + sz * 0.58f) / len;
                    shade = 0.62f + 0.38f * Math.max(-0.2f, d);
                    if (shade > 1f) shade = 1f;
                }
                wr.pos(skinned[v * 3], skinned[v * 3 + 1], skinned[v * 3 + 2])
                        .tex(m.uv[c * 2], m.uv[c * 2 + 1])
                        .color(r * shade, g * shade, b * shade, a).endVertex();
            }
            ts.draw();

            if (cull) GlStateManager.enableCull();
            if (lit) GlStateManager.enableLighting();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    private Bobj() {}
}
