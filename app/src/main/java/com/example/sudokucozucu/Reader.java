package com.example.sudokucozucu;

import android.graphics.*;
import java.util.*;

/** Reads digits by comparing each cell with digits rendered in system fonts. */
public class Reader {
    private static final int W = 20, H = 28;
    private final List<float[]> templates = new ArrayList<>();
    private final List<Integer> labels = new ArrayList<>();

    public Reader() {
        String[] families = {"sans-serif", "sans-serif-light", "sans-serif-medium", "serif", "sans-serif-condensed"};
        for (String f : families)
            for (int style : new int[]{Typeface.NORMAL, Typeface.BOLD})
                for (int d = 1; d <= 9; d++) {
                    Bitmap b = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(b);
                    c.drawColor(Color.WHITE);
                    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    p.setTypeface(Typeface.create(f, style));
                    p.setTextSize(80);
                    p.setColor(Color.BLACK);
                    c.drawText(String.valueOf(d), 35, 90, p);
                    float[] v = glyph(b, 0, 0, 120, 120);
                    if (v != null) { templates.add(v); labels.add(d); }
                }
    }

    public int[] read(Bitmap shot, float left, float top, float right, float bottom) {
        float cw = (right - left) / 9, ch = (bottom - top) / 9;
        int[] g = new int[81];
        for (int i = 0; i < 81; i++) {
            float x = left + (i % 9) * cw, y = top + (i / 9) * ch;
            float[] v = glyph(shot, (int) (x + cw * .14f), (int) (y + ch * .14f),
                    (int) (cw * .72f), (int) (ch * .72f));
            if (v == null) continue;
            double best = Double.MAX_VALUE;
            for (int t = 0; t < templates.size(); t++) {
                double s = 0;
                float[] u = templates.get(t);
                for (int k = 0; k < v.length; k++) s += (v[k] - u[k]) * (v[k] - u[k]);
                if (s < best) { best = s; g[i] = labels.get(t); }
            }
        }
        return g;
    }

    private static int lum(int c) {
        return (Color.red(c) * 3 + Color.green(c) * 6 + Color.blue(c)) / 10;
    }

    /** Cuts out the ink, scales it into a W x H box. Returns null for an empty cell. */
    private static float[] glyph(Bitmap b, int x0, int y0, int w, int h) {
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, x0, y0, w, h);
        int[] sorted = new int[px.length];
        for (int i = 0; i < px.length; i++) sorted[i] = lum(px[i]);
        Arrays.sort(sorted);
        int bg = sorted[sorted.length / 2];
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                if (Math.abs(lum(px[y * w + x]) - bg) > 60) {
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                }
        if (maxY - minY < h * .35f) return null;
        int gw = maxX - minX + 1, gh = maxY - minY + 1;
        float scale = Math.min((float) W / gw, (float) H / gh);
        float ox = (W - gw * scale) / 2, oy = (H - gh * scale) / 2;
        float[] out = new float[W * H];
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                int sx = (int) Math.floor((x + .5f - ox) / scale), sy = (int) Math.floor((y + .5f - oy) / scale);
                if (sx >= 0 && sy >= 0 && sx < gw && sy < gh)
                    out[y * W + x] = Math.min(1f, Math.abs(lum(px[(minY + sy) * w + minX + sx]) - bg) / 128f);
            }
        return out;
    }
}
