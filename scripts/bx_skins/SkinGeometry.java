package com.movtery.zalithlauncher.ui.skin;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometry of the player model, without Android dependencies.
 * Units are skin pixels; x points right, y up and z towards the viewer.
 */
public final class SkinGeometry {
    public interface Texture {
        int width();
        int height();
        int pixel(int x, int y);
    }

    /** One texel: four corners (x,y,z) in order around the quad, plus its ARGB color. */
    public static final class Quad {
        public final float[] p = new float[12];
        public int color;
    }

    private SkinGeometry() {}

    public static List<Quad> build(Texture skin, boolean slim, Texture cape) {
        List<Quad> out = new ArrayList<>();
        int s = Math.max(1, skin.width() / 64);
        boolean legacy = skin.height() < skin.width();
        int arm = slim ? 3 : 4;

        // head, body, arms, legs
        box(out, skin, s, -4, 8, -4, 8, 8, 8, 0, 0, 0f, false);
        box(out, skin, s, -4, -4, -2, 8, 12, 4, 16, 16, 0f, false);
        box(out, skin, s, -4 - arm, -4, -2, arm, 12, 4, 40, 16, 0f, false);
        box(out, skin, s, -4, -16, -2, 4, 12, 4, 0, 16, 0f, false);
        if (legacy) {
            // 64x32 skins reuse the right limbs, mirrored, for the left ones
            box(out, skin, s, 4, -4, -2, arm, 12, 4, 40, 16, 0f, true);
            box(out, skin, s, 0, -16, -2, 4, 12, 4, 0, 16, 0f, true);
            box(out, skin, s, -4, 8, -4, 8, 8, 8, 32, 0, 0.5f, false);
        } else {
            box(out, skin, s, 4, -4, -2, arm, 12, 4, 32, 48, 0f, false);
            box(out, skin, s, 0, -16, -2, 4, 12, 4, 16, 48, 0f, false);
            // outer layers
            box(out, skin, s, -4, 8, -4, 8, 8, 8, 32, 0, 0.5f, false);
            box(out, skin, s, -4, -4, -2, 8, 12, 4, 16, 32, 0.25f, false);
            box(out, skin, s, -4 - arm, -4, -2, arm, 12, 4, 40, 32, 0.25f, false);
            box(out, skin, s, 4, -4, -2, arm, 12, 4, 48, 48, 0.25f, false);
            box(out, skin, s, -4, -16, -2, 4, 12, 4, 0, 32, 0.25f, false);
            box(out, skin, s, 0, -16, -2, 4, 12, 4, 0, 48, 0.25f, false);
        }

        if (cape != null) {
            List<Quad> capeQuads = new ArrayList<>();
            box(capeQuads, cape, Math.max(1, cape.width() / 64), -5, -8, 2, 10, 16, 1, 0, 0, 0f, false);
            for (Quad q : capeQuads) {
                for (int i = 0; i < 4; i++) {
                    // turn it around so the design faces backwards
                    q.p[i * 3] = -q.p[i * 3];
                    q.p[i * 3 + 2] = -q.p[i * 3 + 2];
                }
            }
            out.addAll(capeQuads);
        }
        return out;
    }

    private static void box(List<Quad> out, Texture t, int s, float x, float y, float z,
                            int w, int h, int d, int u, int v, float grow, boolean mirror) {
        float x0 = x - grow, x1 = x + w + grow;
        float y0 = y - grow, y1 = y + h + grow;
        float z0 = z - grow, z1 = z + d + grow;
        int side1 = mirror ? u + d + w : u;
        int side2 = mirror ? u : u + d + w;
        // Each face: top-left, top-right and bottom-left corners as seen from outside
        face(out, t, s, u + d, v + d, w, h, mirror, x0, y1, z1, x1, y1, z1, x0, y0, z1);
        face(out, t, s, u + 2 * d + w, v + d, w, h, mirror, x1, y1, z0, x0, y1, z0, x1, y0, z0);
        face(out, t, s, side1, v + d, d, h, mirror, x0, y1, z0, x0, y1, z1, x0, y0, z0);
        face(out, t, s, side2, v + d, d, h, mirror, x1, y1, z1, x1, y1, z0, x1, y0, z1);
        face(out, t, s, u + d, v, w, d, mirror, x0, y1, z0, x1, y1, z0, x0, y1, z1);
        face(out, t, s, u + d + w, v, w, d, mirror, x0, y0, z1, x1, y0, z1, x0, y0, z0);
    }

    private static void face(List<Quad> out, Texture t, int s, int u, int v, int w, int h, boolean mirror,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz) {
        int tw = w * s, th = h * s;
        for (int j = 0; j < th; j++) {
            for (int i = 0; i < tw; i++) {
                int px = u * s + (mirror ? tw - 1 - i : i);
                int py = v * s + j;
                if (px >= t.width() || py >= t.height()) continue;
                int color = t.pixel(px, py);
                if ((color >>> 24) == 0) continue;
                Quad q = new Quad();
                q.color = color;
                float i0 = (float) i / tw, i1 = (float) (i + 1) / tw;
                float j0 = (float) j / th, j1 = (float) (j + 1) / th;
                float[][] uv = {{i0, j0}, {i1, j0}, {i1, j1}, {i0, j1}};
                for (int k = 0; k < 4; k++) {
                    float a = uv[k][0], b = uv[k][1];
                    q.p[k * 3] = ax + (bx - ax) * a + (cx - ax) * b;
                    q.p[k * 3 + 1] = ay + (by - ay) * a + (cy - ay) * b;
                    q.p[k * 3 + 2] = az + (bz - az) * a + (cz - az) * b;
                }
                out.add(q);
            }
        }
    }

    /**
     * Rotates and projects the quads.
     * @param screen receives 8 screen coordinates per quad
     * @param order receives the visible quads, far to near (index in the low 32 bits)
     * @return number of visible quads
     */
    public static int project(List<Quad> quads, float yaw, float pitch, float scale,
                              float centerX, float centerY, float[] screen, long[] order) {
        float sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw);
        float sp = (float) Math.sin(pitch), cp = (float) Math.cos(pitch);
        int count = 0;
        for (int n = 0; n < quads.size(); n++) {
            float[] p = quads.get(n).p;
            float depth = 0;
            for (int k = 0; k < 4; k++) {
                float x = p[k * 3], y = p[k * 3 + 1], z = p[k * 3 + 2];
                float rx = x * cy + z * sy;
                float rz = -x * sy + z * cy;
                float ry = y * cp - rz * sp;
                depth += y * sp + rz * cp;
                screen[n * 8 + k * 2] = centerX + rx * scale;
                screen[n * 8 + k * 2 + 1] = centerY - ry * scale;
            }
            float ex = screen[n * 8 + 2] - screen[n * 8], ey = screen[n * 8 + 3] - screen[n * 8 + 1];
            float fx = screen[n * 8 + 6] - screen[n * 8], fy = screen[n * 8 + 7] - screen[n * 8 + 1];
            if (ex * fy - ey * fx <= 0) continue; // facing away
            long key = (long) ((depth / 4f + 1000f) * 100000f);
            order[count++] = (key << 32) | n;
        }
        java.util.Arrays.sort(order, 0, count);
        return count;
    }
}
