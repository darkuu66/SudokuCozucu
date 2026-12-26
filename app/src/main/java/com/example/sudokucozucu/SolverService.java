package com.example.sudokucozucu;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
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
    private boolean running;
    private int run;

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        bar = new LinearLayout(this);
        solveButton = new Button(this);
        solveButton.setText("ÇÖZ");
        solveButton.setOnClickListener(v -> { if (running) stop(); else start(); });
        bar.addView(solveButton);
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

    private void start() {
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
                if (id == run) play(id, shot);
            }
            @Override public void onFailure(int code) {
                bar.setVisibility(View.VISIBLE);
                stop();
                toast("Ekran görüntüsü alınamadı: " + code);
            }
        }), 400);
    }

    private void play(int id, Bitmap shot) {
        float sw = shot.getWidth(), sh = shot.getHeight();
        float left = sw * Reader.LEFT, top = sh * Reader.TOP;
        float cw = sw * (Reader.RIGHT - Reader.LEFT) / 9, ch = sh * (Reader.BOTTOM - Reader.TOP) / 9;
        int w = (int) (cw * .72f), h = (int) (ch * .72f), count = 0;
        int[] grid = new int[81], sol = new int[81], px = new int[w * h];
        for (int i = 0; i < 81; i++) {
            shot.getPixels(px, 0, w, (int) (left + (i % 9 + .14f) * cw), (int) (top + (i / 9 + .14f) * ch), w, h);
            grid[i] = Reader.digit(px, w, h);
            if (grid[i] != 0) count++;
        }
        if (Solver.solve(grid, sol) != 1) {
            stop(); toast("Tahta okunamadı (" + count + " rakam görüldü)"); return;
        }
        toast(count + " rakam okundu, çözülüyor");
        ArrayDeque<float[]> taps = new ArrayDeque<>();
        for (int i = 0; i < 81; i++) {
            if (grid[i] != 0) continue;
            float k = (sol[i] - 1) / 8f;
            taps.add(new float[]{left + (i % 9 + .5f) * cw, top + (i / 9 + .5f) * ch});
            taps.add(new float[]{sw * (Reader.KEY1 + (Reader.KEY9 - Reader.KEY1) * k), sh * Reader.KEY_Y});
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
