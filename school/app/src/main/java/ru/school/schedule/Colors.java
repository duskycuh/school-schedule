package ru.school.schedule;

import android.content.Context;
import android.content.res.Configuration;
import android.util.TypedValue;

/**
 * Тема приложения: тёмная, светлая, тёплая, «как в системе».
 * Все цвета идут из темы Android через ?attr/app_* — поэтому XML и код
 * всегда совпадают, и смена темы перекрашивает всё без ручной доводки.
 */
public final class Colors {
    private Colors() {}

    public static final int DARK = 0;
    public static final int LIGHT = 1;
    public static final int WARM = 2;
    public static final int SYSTEM = 3;

    private static int current = DARK;

    public static int resolve(Context ctx, int choice) {
        if (choice != SYSTEM) return (choice >= 0 && choice <= 2) ? choice : DARK;
        int mode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES ? DARK : LIGHT;
    }

    public static void apply(Context ctx, int choice) {
        current = resolve(ctx, choice);
    }

    public static int current() { return current; }

    /** R.color.* → R.attr.app_*, по имени ресурса. */
    private static int attrOf(int colorRes) {
        if (colorRes == R.color.bg) return R.attr.app_bg;
        if (colorRes == R.color.bg_elev) return R.attr.app_bg_elev;
        if (colorRes == R.color.card) return R.attr.app_card;
        if (colorRes == R.color.card_hi) return R.attr.app_card_hi;
        if (colorRes == R.color.line) return R.attr.app_line;
        if (colorRes == R.color.text) return R.attr.app_text;
        if (colorRes == R.color.dim) return R.attr.app_dim;
        if (colorRes == R.color.faint) return R.attr.app_faint;
        if (colorRes == R.color.accent) return R.attr.app_accent;
        if (colorRes == R.color.good) return R.attr.app_good;
        if (colorRes == R.color.warn) return R.attr.app_warn;
        if (colorRes == R.color.bad) return R.attr.app_bad;
        return 0;
    }

    /** Цвет из текущей темы. */
    public static int c(Context ctx, int colorRes) {
        int attr = attrOf(colorRes);
        if (attr == 0) return ctx.getColor(colorRes);
        TypedValue tv = new TypedValue();
        if (ctx.getTheme().resolveAttribute(attr, tv, true)) return tv.data;
        return ctx.getColor(colorRes);
    }

    /** Светлая ли текущая тема. */
    public static boolean isLight() { return current == LIGHT; }

    /**
     * Производные оттенки для строк списка (сейчас/далее/прошлое).
     * Тонкая настройка под каждую тему, чтобы контраст оставался читаемым.
     */
    public static int shade(Context ctx, String key) {
        boolean light = current == LIGHT;
        boolean warm = current == WARM;
        switch (key) {
            case "rowNow":   return light ? 0xFFEDEDF0 : (warm ? 0xFF2E261D : 0xFF1C1C20);
            case "rowIdle":  return light ? 0xFFFFFFFF : (warm ? 0xFF1D1813 : 0xFF121214);
            case "barNow":   return light ? 0xFF121214 : (warm ? 0xFFF0E6D8 : 0xFFF2F2F3);
            case "barNext":  return light ? 0xFF8A8A92 : (warm ? 0xFF7A6E5D : 0xFF6A6A72);
            case "barPast":  return light ? 0xFFDDDDE1 : (warm ? 0xFF2A231B : 0xFF232328);
            case "numPast":  return light ? 0xFFB4B4BA : (warm ? 0xFF544A3D : 0xFF44444A);
            case "numIdle":  return light ? 0xFF9A9AA2 : (warm ? 0xFF8A7E6C : 0xFF7A7A81);
            case "subjPast": return light ? 0xFF9A9AA2 : (warm ? 0xFF7A6E5D : 0xFF6E6E76);
            case "metaNow":  return light ? 0xFF5E5E66 : (warm ? 0xFFD8CCBB : 0xFFCFCFD4);
            default:         return warm ? 0xFFA79A86 : 0xFF8B8B91;
        }
    }
}
