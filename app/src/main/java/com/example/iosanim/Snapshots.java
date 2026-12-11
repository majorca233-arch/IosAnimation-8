package com.example.iosanim;

import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.hardware.HardwareBuffer;
import java.lang.reflect.Method;

/** Снимок окна приложения по taskId: ActivityTaskManager.takeTaskSnapshot / getTaskSnapshot (скрытое API, нужен READ_FRAME_BUFFER). */
final class Snapshots {
    private Snapshots() { }

    /** fresh = true — свежий снимок текущего содержимого (закрытие); иначе — последний сохранённый (открытие). */
    static Bitmap get(int taskId, boolean fresh) {
        try {
            Object svc = Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
            Object snap = null;
            if (fresh) snap = invoke(svc, "takeTaskSnapshot", taskId, false);
            if (snap == null) snap = invoke(svc, "getTaskSnapshot", taskId, false, false);
            if (snap == null) snap = invoke(svc, "getTaskSnapshot", taskId, false);
            if (snap == null) { MainModule.L("genie: snapshot is null for task " + taskId); return null; }
            return toBitmap(snap);
        } catch (Throwable t) {
            MainModule.L("genie: snapshot failed: " + t);
            return null;
        }
    }

    /** Ищет метод по имени: первый параметр int (taskId), остальные boolean; значения берёт из bools, остаток — false. */
    private static Object invoke(Object svc, String name, int taskId, boolean... bools) {
        for (Method m : svc.getClass().getMethods()) {
            if (!m.getName().equals(name)) continue;
            Class<?>[] pt = m.getParameterTypes();
            if (pt.length < 1 || pt[0] != int.class) continue;
            boolean ok = true;
            for (int i = 1; i < pt.length; i++) if (pt[i] != boolean.class) ok = false;
            if (!ok || pt.length - 1 != bools.length) continue;
            Object[] args = new Object[pt.length];
            args[0] = taskId;
            for (int i = 1; i < pt.length; i++) args[i] = bools[i - 1];
            try { return m.invoke(svc, args); }
            catch (Throwable t) { MainModule.L("genie: " + name + " failed: " + t); }
        }
        return null;
    }

    private static Bitmap toBitmap(Object snap) throws Exception {
        Object buf = snap.getClass().getMethod("getHardwareBuffer").invoke(snap);
        Object cs = snap.getClass().getMethod("getColorSpace").invoke(snap);
        if (!(buf instanceof HardwareBuffer)) return null;
        HardwareBuffer hb = (HardwareBuffer) buf;
        Bitmap hw = Bitmap.wrapHardwareBuffer(hb, cs instanceof ColorSpace ? (ColorSpace) cs : null);
        if (hw == null) { hb.close(); return null; }
        // в программный битмап и до разумного размера
        Bitmap sw = hw.copy(Bitmap.Config.ARGB_8888, false);
        hw.recycle();
        hb.close();
        if (sw == null) return null;
        int max = 720;
        if (sw.getWidth() > max) {
            int h = Math.round(sw.getHeight() * (max / (float) sw.getWidth()));
            Bitmap scaled = Bitmap.createScaledBitmap(sw, max, h, true);
            if (scaled != sw) sw.recycle();
            sw = scaled;
        }
        return sw;
    }
}
