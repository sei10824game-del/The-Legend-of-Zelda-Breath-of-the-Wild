package com.hyrulecreatures.client.boss;

import com.google.gson.*;
import com.hyrulecreatures.HyruleCreatures;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.lang.Math;
import org.joml.*;

/** A smooth mesh bound to bones, plus its keyframe clips, leg chains and dangling chains. Written by tools/gen_bosses.py. Units: 16 = one block, y points down, ground at 24, front is -z. */
public final class Rig {
    public record Clip(int len, boolean loop, float[][][] r, float[][][] p, float[][][] s) {}
    public record Leg(int thigh, int shin, int foot, int track, Vector3f tip, int group, Vector3f thighDir, Vector3f shinDir, Vector3f sole, Vector3f pole) {}
    public record Chain(int[] bones, float stiff, float damp, float drag, float sway) {}

    public final String[] names; public final int[] parent; public final Vector3f[] pivot, rest, tip; // tip: farthest vertex of the bone, relative to its pivot
    public final Map<String, Clip> clips = new HashMap<>(); public final List<Leg> legs = new ArrayList<>(); public final List<Chain> chains = new ArrayList<>();
    private final Map<String, Integer> index = new HashMap<>(); private final int[] bone; private final float[] vtx;

    public int bone(String n) { return index.getOrDefault(n, -1); }

    public Rig(String id) {
        var rm = Minecraft.getInstance().getResourceManager();
        try (var in = new DataInputStream(new BufferedInputStream(rm.open(new ResourceLocation(HyruleCreatures.ID, "bosses/" + id + ".mesh"))))) {
            int n = in.readInt(); names = new String[n]; parent = new int[n]; pivot = new Vector3f[n]; rest = new Vector3f[n]; tip = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                names[i] = in.readUTF(); parent[i] = in.readInt(); pivot[i] = new Vector3f(in.readFloat(), in.readFloat(), in.readFloat()); index.put(names[i], i); tip[i] = new Vector3f();
                rest[i] = new Vector3f(pivot[i]); if (parent[i] >= 0) rest[i].sub(pivot[parent[i]]);
            }
            int q = in.readInt() * 4; bone = new int[q]; vtx = new float[q * 8];
            for (int i = 0; i < q; i++) {
                bone[i] = in.readUnsignedShort(); for (int k = 0; k < 8; k++) vtx[i * 8 + k] = in.readFloat();
                Vector3f v = new Vector3f(vtx[i * 8], vtx[i * 8 + 1], vtx[i * 8 + 2]); if (v.lengthSquared() > tip[bone[i]].lengthSquared()) tip[bone[i]] = v;
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        for (int i = 0; i < names.length; i++) if (tip[i].lengthSquared() < 1e-6f) tip[i].set(0, 1, 0);
        JsonObject o;
        try (var rd = new InputStreamReader(rm.open(new ResourceLocation(HyruleCreatures.ID, "bosses/" + id + ".json")), StandardCharsets.UTF_8)) { o = JsonParser.parseReader(rd).getAsJsonObject(); }
        catch (IOException e) { throw new UncheckedIOException(e); }
        for (var e : o.getAsJsonArray("legs")) {
            var l = e.getAsJsonObject(); int a = bone(l.get("thigh").getAsString()), b = bone(l.get("shin").getAsString()), c = l.get("foot").isJsonNull() ? -1 : bone(l.get("foot").getAsString());
            var t = l.getAsJsonArray("tip"); Vector3f sole = new Vector3f(t.get(0).getAsFloat(), t.get(1).getAsFloat(), t.get(2).getAsFloat()), ankle = c < 0 ? sole : pivot[c];
            Vector3f td = new Vector3f(pivot[b]).sub(pivot[a]), sd = new Vector3f(ankle).sub(pivot[b]), hipToEnd = new Vector3f(ankle).sub(pivot[a]).normalize();
            Vector3f pole = new Vector3f(td).sub(new Vector3f(hipToEnd).mul(td.dot(hipToEnd))); if (pole.lengthSquared() < 1e-4f) pole.set(0, 0, -1); pole.normalize();
            legs.add(new Leg(a, b, c, c < 0 ? b : c, sole, l.get("group").getAsInt(), td, sd, new Vector3f(sole).sub(ankle), pole));
        }
        for (var e : o.getAsJsonArray("chains")) {
            var c = e.getAsJsonObject(); var b = c.getAsJsonArray("bones"); int[] ids = new int[b.size()]; for (int i = 0; i < ids.length; i++) ids[i] = bone(b.get(i).getAsString());
            chains.add(new Chain(ids, c.get("stiff").getAsFloat(), c.get("damp").getAsFloat(), c.get("drag").getAsFloat(), c.get("sway").getAsFloat()));
        }
        for (var e : o.getAsJsonObject("clips").entrySet()) {
            var c = e.getValue().getAsJsonObject(); float[][][][] k = new float[3][names.length][][];
            for (var t : c.getAsJsonObject("tracks").entrySet()) for (var ch : t.getValue().getAsJsonObject().entrySet()) {
                var a = ch.getValue().getAsJsonArray(); float[][] keys = new float[a.size()][5];
                for (int i = 0; i < keys.length; i++) for (int j = 0; j < 5; j++) keys[i][j] = a.get(i).getAsJsonArray().get(j).getAsFloat();
                k["rps".indexOf(ch.getKey())][bone(t.getKey())] = keys;
            }
            clips.put(e.getKey(), new Clip(c.get("len").getAsInt(), c.get("loop").getAsBoolean(), k[0], k[1], k[2]));
        }
    }

    /** value of one track at time t */
    static float ev(float[][] k, float t, int axis) {
        if (t <= k[0][0]) return k[0][axis];
        for (int i = 1; i < k.length; i++) if (t < k[i][0]) {
            float[] a = k[i - 1], b = k[i]; float u = (t - a[0]) / (b[0] - a[0]);
            u = switch ((int) b[4]) { case 0 -> u * u * (3 - 2 * u); case 1 -> u * u * u; case 2 -> 1 - (1 - u) * (1 - u) * (1 - u); case 3 -> 1 + 2.2f * (u - 1) * (u - 1) * (u - 1) + 1.2f * (u - 1) * (u - 1); case 4 -> u; default -> 0; };
            return a[axis] + (b[axis] - a[axis]) * u;
        }
        return k[k.length - 1][axis];
    }

    public void draw(PoseStack ps, VertexConsumer vc, Matrix4f[] m, int only, int light, int overlay, float r, float g, float b, float a) {
        Matrix4f base = ps.last().pose(); float[] c = new float[m.length * 12]; Matrix4f t = new Matrix4f();
        for (int i = 0; i < m.length; i++) { base.mul(m[i], t); int k = i * 12; c[k] = t.m00(); c[k + 1] = t.m10(); c[k + 2] = t.m20(); c[k + 3] = t.m30(); c[k + 4] = t.m01(); c[k + 5] = t.m11(); c[k + 6] = t.m21(); c[k + 7] = t.m31(); c[k + 8] = t.m02(); c[k + 9] = t.m12(); c[k + 10] = t.m22(); c[k + 11] = t.m32(); }
        for (int i = 0; i < bone.length; i++) {
            if (only >= 0 && bone[i] != only) continue;
            int k = bone[i] * 12, v = i * 8; float x = vtx[v], y = vtx[v + 1], z = vtx[v + 2], nx = vtx[v + 3], ny = vtx[v + 4], nz = vtx[v + 5];
            float X = c[k] * nx + c[k + 1] * ny + c[k + 2] * nz, Y = c[k + 4] * nx + c[k + 5] * ny + c[k + 6] * nz, Z = c[k + 8] * nx + c[k + 9] * ny + c[k + 10] * nz, l = Mth.invSqrt(Math.max(1e-12f, X * X + Y * Y + Z * Z));
            vc.vertex(c[k] * x + c[k + 1] * y + c[k + 2] * z + c[k + 3], c[k + 4] * x + c[k + 5] * y + c[k + 6] * z + c[k + 7], c[k + 8] * x + c[k + 9] * y + c[k + 10] * z + c[k + 11], r, g, b, a, vtx[v + 6], vtx[v + 7], overlay, light, X * l, Y * l, Z * l);
        }
    }
}
