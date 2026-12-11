package com.example.iosanim;

import android.os.SystemClock;

/**
 * Кривые морфинга иконка <-> окно, применяются поверх расчёта Samsung (SpringCalculator).
 * p = 0 — окно в виде иконки, p = 1 — окно на весь экран.
 */
final class Morph {
    static volatile boolean forward = true;
    private static long lastCall = 0, sessionStart = 0;
    private static float maxP = 0f;
    private static boolean sessionOff = false, logged = false;

    private Morph() { }

    private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    /** Плавная ступенька (smootherstep) между e0 и e1. */
    static float smooth(float e0, float e1, float x) {
        if (e1 <= e0) return x >= e1 ? 1f : 0f;
        float t = clamp((x - e0) / (e1 - e0));
        return t * t * t * (t * (t * 6f - 15f) + 10f);
    }

    static void updateDirection(Object player) {
        Object f = Refl.get(player, "isForward");
        if (f instanceof Boolean) forward = (Boolean) f;
    }

    private static boolean on() { return Settings.b("morph_enabled") && !sessionOff; }

    /** Иконка (передний план): плавно гаснет. */
    static void foreground(Object out, float p) {
        if (!on() || out == null) return;
        float end = Settings.f(forward ? "open_icon_fade_end" : "close_icon_fade_end");
        float k = smooth(0f, end, p);
        Refl.setF(out, "fgAlpha", 1f - k);
        float st = Settings.f("fg_stretch");
        if (st != 0f) Refl.setF(out, "fgScaleOffset", Refl.getF(out, "fgScaleOffset") + st * k);
        log("fg", p, 1f - k);
    }

    /** Скругление окна: возле иконки больше, к полному экрану сходит к обычному. */
    static void radius(Object out, float p) {
        if (!on() || out == null) return;
        float mult = Settings.f("radius_mult");
        if (mult == 1f) return;
        float q = 1f - clamp(p);
        Refl.setF(out, "radius", Refl.getF(out, "radius") * (1f + (mult - 1f) * q * q));
    }

    /** Содержимое окна: проявляется после иконки (и гаснет раньше неё при закрытии). */
    static void window(Object out) {
        if (!Settings.b("morph_enabled") || out == null) return;
        float p = Math.max(Refl.getF(out, "positionProgress"), Refl.getF(out, "progress"));
        long now = SystemClock.uptimeMillis();
        if (now - lastCall > 400) { sessionStart = now; maxP = 0f; sessionOff = false; logged = false; }
        lastCall = now;
        maxP = Math.max(maxP, p);
        // Предохранитель: если прогресс не растёт, не оставляем окно невидимым
        if (now - sessionStart > 1000 && maxP < 0.05f) { sessionOff = true; return; }
        if (sessionOff) return;
        float s = Settings.f(forward ? "open_win_fade_start" : "close_win_fade_start");
        float e = Settings.f(forward ? "open_win_fade_end" : "close_win_fade_end");
        float a = smooth(s, e, p);
        Refl.setF(out, "windowAlpha", a);
        log("window", p, a);
        Genie.onFrame(out);
    }

    private static void log(String what, float p, float v) {
        if (logged || !Settings.b("debug_morph")) return;
        logged = true;
        MainModule.L("morph " + what + " forward=" + forward + " p=" + p + " -> " + v);
    }
}
