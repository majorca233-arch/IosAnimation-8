package com.example.iosanim;

import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

/** Настройки: значения по умолчанию + чтение из Remote Preferences (их выдаёт фреймворк). */
public class Settings {
    public static final String PREFS = "iosanim_prefs";
    private static final Map<String, Object> DEF = new HashMap<>();
    private static volatile SharedPreferences sp;
    private static volatile int version = 0;

    static {
        // Системные переходы окон
        DEF.put("sys_enabled", true);
        DEF.put("sys_duration", 480f);
        DEF.put("sys_damping", 0.72f);
        DEF.put("sys_stiff", 11f);
        // Лаунчер: пружины открытия/закрытия (множители к оригиналу Samsung)
        DEF.put("rect_enabled", true);
        DEF.put("open_stiff_mult", 0.55f);
        DEF.put("open_damp_mult", 0.85f);
        DEF.put("close_stiff_mult", 0.50f);
        DEF.put("close_damp_mult", 0.80f);
        // Морфинг иконка <-> окно: кривые прозрачности и скругление (p: 0 = иконка, 1 = окно на весь экран)
        DEF.put("morph_enabled", true);
        DEF.put("open_icon_fade_end", 0.30f);
        DEF.put("open_win_fade_start", 0.06f);
        DEF.put("open_win_fade_end", 0.36f);
        DEF.put("close_icon_fade_end", 0.45f);
        DEF.put("close_win_fade_start", 0.10f);
        DEF.put("close_win_fade_end", 0.60f);
        DEF.put("radius_mult", 1.5f);
        DEF.put("fg_stretch", 0.0f);
        // Genie (джинн): снимок окна сеткой, нижняя часть тянется к иконке
        DEF.put("genie_enabled", true);
        DEF.put("genie_open", true);
        DEF.put("genie_close", true);
        DEF.put("genie_strength", 1.0f);
        // Цвет иконки «перетекает» в окно
        DEF.put("backdrop_enabled", true);
        // Разблокировка
        DEF.put("unlock_enabled", true);
        DEF.put("unlock_scale", 2.2f);
        DEF.put("unlock_pivot_y", 0.6f);
        DEF.put("unlock_hold_ms", 450f);
        DEF.put("unlock_ms", 1000f);
        DEF.put("unlock_stagger", 120f);
        DEF.put("unlock_damp", 0.95f);
        DEF.put("unlock_stiff", 6f);
        DEF.put("unlock_search", true);
        // Нажатие на иконку
        DEF.put("press_enabled", true);
        DEF.put("press_scale", 0.92f);
        // Отладка
        DEF.put("debug_dump", false);
        DEF.put("debug_morph", false);
    }

    public static void setPrefs(SharedPreferences p) { sp = p; version++; }
    public static void changed() { version++; }
    public static int version() { return version; }
    /** Оставлено для совместимости: Remote Preferences обновляются сами. */
    public static void refresh() { }

    public static float f(String k) {
        Object d = DEF.get(k);
        float def = d instanceof Float ? (Float) d : 0f;
        try { SharedPreferences s = sp; return s == null ? def : s.getFloat(k, def); }
        catch (Throwable t) { return def; }
    }

    public static boolean b(String k) {
        Object d = DEF.get(k);
        boolean def = d instanceof Boolean && (Boolean) d;
        try { SharedPreferences s = sp; return s == null ? def : s.getBoolean(k, def); }
        catch (Throwable t) { return def; }
    }
}
