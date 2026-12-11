package com.example.iosanim;

import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Эффект «джинна» при открытии/закрытии приложения:
 * 1) на старте анимации асинхронно берём снимок окна по taskId;
 * 2) если снимок готов в самом начале анимации, прячем реальное окно и рисуем снимок сеткой в ContainerView;
 * 3) в конце возвращаем реальное окно. Если что-то не удалось — анимация идёт как обычно.
 */
final class Genie {
    private enum State { PENDING, READY, ACTIVE, FAILED, DONE }

    private static final class Session {
        Object player;
        volatile State state = State.PENDING;
        volatile Bitmap bmp;
        FrameLayout container;
        GenieView view;
        boolean forward;
        RectF iconRect = new RectF();
    }

    private static volatile Session cur;

    private Genie() { }

    private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    static void onSetup(final Object player) {
        if (!Settings.b("genie_enabled")) return;
        try {
            onReset(null);
            Morph.updateDirection(player);
            boolean fwd = Morph.forward;
            if (!Settings.b(fwd ? "genie_open" : "genie_close")) return;
            final Session s = new Session();
            s.player = player;
            s.forward = fwd;
            Object input = Refl.get(player, "inputData");
            Object r = Refl.get(input, fwd ? "startRect" : "endRect");   // прямоугольник иконки
            if (r instanceof RectF) s.iconRect.set((RectF) r);
            Object cv = Refl.call(player, "getContainerView");
            if (!(cv instanceof FrameLayout)) { MainModule.L("genie: container is not FrameLayout: " + cv); return; }
            s.container = (FrameLayout) cv;
            cur = s;
            new Thread(new Runnable() {
                @Override public void run() { fetch(s); }
            }, "IosAnim-genie").start();
        } catch (Throwable t) { MainModule.L("genie setup: " + t); }
    }

    private static void fetch(Session s) {
        try {
            Object targets = null;
            for (int i = 0; i < 40 && targets == null; i++) {      // ждём до ~400 мс, пока Samsung заполнит цели
                targets = Refl.get(s.player, "finalRemoteTargets");
                if (targets == null) Thread.sleep(10);
            }
            Object target = Refl.call(targets, "getFirstAppTarget");
            Object tid = Refl.get(target, "taskId");
            if (!(tid instanceof Integer)) { MainModule.L("genie: no taskId"); s.state = State.FAILED; return; }
            Bitmap b = Snapshots.get((Integer) tid, !s.forward);
            if (b == null) { s.state = State.FAILED; return; }
            s.bmp = b;
            s.state = State.READY;
            MainModule.L("genie: snapshot " + b.getWidth() + "x" + b.getHeight() + " task=" + tid + " forward=" + s.forward);
        } catch (Throwable t) { MainModule.L("genie fetch: " + t); s.state = State.FAILED; }
    }

    /** Вызывается на каждом кадре из расчёта Samsung (после Morph.window). */
    static void onFrame(Object out) {
        Session s = cur;
        if (s == null || out == null) return;
        try {
            float p = clamp(Math.max(Refl.getF(out, "positionProgress"), Refl.getF(out, "progress")));
            if (s.state == State.PENDING || s.state == State.FAILED || s.state == State.DONE) return;
            if (s.state == State.READY) {
                boolean early = s.forward ? p < 0.30f : p > 0.70f;   // подключаемся только в самом начале анимации
                if (!early || s.bmp == null) { s.state = State.FAILED; MainModule.L("genie: too late, p=" + p); return; }
                if (Looper.myLooper() != Looper.getMainLooper()) return;
                s.view = new GenieView(s.container.getContext(), s.bmp);
                s.container.addView(s.view, new FrameLayout.LayoutParams(-1, -1));
                s.state = State.ACTIVE;
            }
            Object rect = Refl.get(out, "currentRectF");
            float tx = 0.5f;
            if (rect instanceof RectF && ((RectF) rect).width() > 1f) {
                RectF cr = (RectF) rect;
                tx = (s.iconRect.centerX() - cr.left) / cr.width();
            }
            boolean finished = s.forward ? p >= 0.985f : p <= 0.015f;
            if (finished) {
                if (s.forward) Refl.setF(out, "windowAlpha", 1f);
                finish(s);
                return;
            }
            Refl.setF(out, "windowAlpha", 0f);                        // реальное окно прячем, видна наша сетка
            Refl.setF(out, "bgAlpha", 0f);
            s.view.setAlpha(Morph.smooth(0f, 0.12f, p));              // у самой иконки плавно уступаем место иконке
            s.view.update(p, tx, Settings.f("genie_strength"));
        } catch (Throwable t) { MainModule.L("genie frame: " + t); fail(s); }
    }

    private static void fail(Session s) { s.state = State.FAILED; remove(s); }

    private static void finish(Session s) { s.state = State.DONE; remove(s); }

    private static void remove(final Session s) {
        final GenieView v = s.view;
        s.view = null;
        if (v == null) return;
        v.release();
        Runnable r = new Runnable() { @Override public void run() { try { ((android.view.ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignored) { } } };
        if (v.getParent() != null) v.post(r);
    }

    static void onReset(Object player) {
        Session s = cur;
        if (s == null) return;
        if (player != null && s.player != player) return;
        remove(s);
        cur = null;
        Bitmap b = s.bmp;
        s.bmp = null;
        if (b != null && !b.isRecycled()) b.recycle();
    }
}
