package com.example.sudokucozucu;

public class Solver {
    /** Returns number of solutions (max 2); writes the first one into out. */
    public static int solve(int[] g, int[] out) {
        for (int i = 0; i < 81; i++)
            if (g[i] != 0 && (mask(g, i) & (1 << g[i])) != 0) return 0;
        return search(g.clone(), out, 0);
    }
    private static int mask(int[] g, int i) {
        int r = i / 9, c = i % 9, m = 0;
        for (int k = 0; k < 9; k++) {
            int[] idx = { r * 9 + k, k * 9 + c, (r / 3 * 3 + k / 3) * 9 + c / 3 * 3 + k % 3 };
            for (int j : idx) if (j != i) m |= 1 << g[j];
        }
        return m;
    }
    private static int search(int[] g, int[] out, int found) {
        int best = -1, bestMask = 0, bestCount = 10;
        for (int i = 0; i < 81; i++) {
            if (g[i] != 0) continue;
            int m = mask(g, i), n = 9 - Integer.bitCount(m & 0x3FE);
            if (n < bestCount) { best = i; bestMask = m; bestCount = n; }
        }
        if (best < 0) {
            if (found == 0) System.arraycopy(g, 0, out, 0, 81);
            return found + 1;
        }
        for (int d = 1; d <= 9 && found < 2; d++) {
            if ((bestMask & (1 << d)) != 0) continue;
            g[best] = d;
            found = search(g, out, found);
            g[best] = 0;
        }
        return found;
    }
}
