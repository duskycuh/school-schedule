package ru.school.schedule;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/** Рисует скруглённые фоны под текущую тему (аналог drawable/*.xml). */
public final class Shapes {
    private Shapes() {}

    public static GradientDrawable card(Context c, boolean big) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(Colors.c(c, big ? R.color.bg_elev : R.color.card));
        d.setCornerRadius(dp(c, big ? 26 : 16));
        if (big) d.setStroke(dp(c, 1), Colors.c(c, R.color.line));
        return d;
    }

    public static GradientDrawable cardSmall(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(Colors.c(c, R.color.card));
        d.setCornerRadius(dp(c, 16));
        d.setStroke(dp(c, 1), Colors.c(c, R.color.line));
        return d;
    }

    public static GradientDrawable pill(Context c, boolean active) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(Colors.c(c, active ? R.color.card_hi : R.color.card));
        d.setCornerRadius(dp(c, 12));
        d.setStroke(dp(c, 1), Colors.c(c, R.color.line));
        return d;
    }

    public static GradientDrawable weekCell(Context c, boolean now) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(Colors.c(c, now ? R.color.card_hi : R.color.card));
        d.setCornerRadius(dp(c, 8));
        if (now) d.setStroke(dp(c, 1), Colors.c(c, R.color.dim));
        return d;
    }

    static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density); }
}
