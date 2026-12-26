package com.example.sudokucozucu;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.util.*;

public class SolverService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private LinearLayout bar;
    private Button solveButton;
    private SharedPreferences prefs;
    private Reader reader;
    private boolean running;
    private int run;

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("cal", MODE_PRIVATE);
        reader = new Reader();
        bar = new LinearLayout(this);
        solveButton = new Button(this);
        solveButton.setText("ÇÖZ");
        solveButton.setOnClickListener(v -> { if (running) stop(); else start(); });
        Button cal = new Button(this);
        cal.setText("AYAR");
        cal.setOnClickListener(v -> { stop(); calibrate(); });
        bar.addView(solveButton);
        bar.addView(cal);
        WindowManager.LayoutParams p = params(-2, -2);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = 80;
        wm.addView(bar, p);
    }

    private WindowManager.LayoutParams params(int w, int h) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        return p;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void calibrate() {
        String[] steps = {"Tahtanın SOL ÜST köşesine dokun", "Tahtanın SAĞ ALT köşesine dokun",
                "Alttaki 1 tuşuna dokun", "Alttaki 9 tuşuna dokun"};
        TextView v = new TextView(this);
        v.setBackgroundColor(0x33000000);
        v.setTextColor(Color.RED);
        v.setTextSize(22);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        v.setPadding(20, 250, 20, 0);
        v.setText(steps[0]);
        float[] pts = new float[8];
        int[] n = {0};
        v.setOnTouchListener((view, e) -> {
            if (e.getAction() != MotionEvent.ACTION_UP) return true;
            pts[n[0] * 2] = e.getRawX();
            pts[n[0] * 2 + 1] = e.getRawY();
            if (++n[0] < 4) v.setText(steps[n[0]]);
            else {
                SharedPreferences.Editor ed = prefs.edit();
                for (int i = 0; i < 8; i++) ed.putFloat("p" + i, pts[i]);
                ed.apply();
                wm.removeView(v);
                toast("Ayar kaydedildi");
            }
            return true;
        });
        wm.addView(v, params(-1, -1));
    }

    private void start() {
        if (!prefs.contains("p7")) { toast("Önce AYAR yap"); return; }
        float[] p = new float[8];
        for (int i = 0; i < 8; i++) p[i] = prefs.getFloat("p" + i, 0);
        running = true;
        int id = ++run;
        bar.setVisibility(View.INVISIBLE);
        handler.postDelayed(() -> takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(),
                new TakeScreenshotCallback() {
            @Override public void onSuccess(ScreenshotResult r) {
                Bitmap hw = Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(), r.getColorSpace());
                Bitmap shot = hw.copy(Bitmap.Config.ARGB_8888, false);
                r.getHardwareBuffer().close();
                bar.setVisibility(View.VISIBLE);
                if (id == run) play(id, shot, p);
            }
            @Override public void onFailure(int code) {
                bar.setVisibility(View.VISIBLE);
                stop();
                toast("Ekran görüntüsü alınamadı: " + code);
            }
        }), 400);
    }

    private void play(int id, Bitmap shot, float[] p) {
        int[] grid, sol = new int[81];
        try {
            grid = reader.read(shot, p[0], p[1], p[2], p[3]);
        } catch (IllegalArgumentException e) {
            stop(); toast("Ayar ekran dışında, tekrar AYAR yap"); return;
        }
        if (Solver.solve(grid, sol) != 1) {
            stop(); toast("Tahta yanlış okundu. Not/hata varsa sil veya tekrar AYAR yap"); return;
        }
        float cw = (p[2] - p[0]) / 9, ch = (p[3] - p[1]) / 9;
        ArrayDeque<float[]> taps = new ArrayDeque<>();
        for (int i = 0; i < 81; i++) {
            if (grid[i] != 0) continue;
            float k = (sol[i] - 1) / 8f;
            taps.add(new float[]{p[0] + (i % 9 + .5f) * cw, p[1] + (i / 9 + .5f) * ch});
            taps.add(new float[]{p[4] + (p[6] - p[4]) * k, p[5] + (p[7] - p[5]) * k});
        }
        solveButton.setText("DUR");
        next(id, taps);
    }

    private void next(int id, ArrayDeque<float[]> taps) {
        if (id != run) return;
        float[] t = taps.poll();
        if (t == null) { stop(); return; }
        Path path = new Path();
        path.moveTo(t[0], t[1]);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 40)).build();
        boolean ok = dispatchGesture(g, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription d) {
                handler.postDelayed(() -> next(id, taps), 150);
            }
            @Override public void onCancelled(GestureDescription d) { stop(); }
        }, null);
        if (!ok) stop();
    }

    private void stop() {
        running = false;
        run++;
        if (solveButton != null) solveButton.setText("ÇÖZ");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() { stop(); }
}
