package ru.uni.schedule;

import android.content.Context;

import java.util.Calendar;
import java.util.List;

/**
 * Источник уроков для университетского расписания: читает то, что человек загрузил.
 * Все экраны ходят сюда, а не в жёсткую таблицу.
 */
public final class Src {
    private Src() {}

    /** Данные или null, если ничего не загружено. */
    public static MySchedule.Data data(Context ctx) {
        return MySchedule.parse(ctx);
    }

    /** Какая неделя сейчас: верхняя или нижняя (по настройке). */
    public static String week(Context ctx) {
        Store st = new Store(ctx);
        return st.weekUpper() ? MySchedule.UP : MySchedule.LOW;
    }

    /** Урок на (день, номер) для текущего класса и группы. */
    public static MySchedule.Item get(Context ctx, int dow, int n) {
        MySchedule.Data d = data(ctx);
        if (d == null) return null;
        Store st = new Store(ctx);
        return d.lesson(week(ctx), st.grade(), dow, n, st.group());
    }

    public static int lastLesson(Context ctx, int dow) {
        MySchedule.Data d = data(ctx);
        if (d == null) return 0;
        Store st = new Store(ctx);
        return d.lastLesson(week(ctx), st.grade(), dow, st.group());
    }

    /** Сколько уроков в дне. */
    public static int count(Context ctx, int dow) {
        MySchedule.Data d = data(ctx);
        if (d == null) return 0;
        Store st = new Store(ctx);
        int c = 0;
        for (int n = 1; n <= d.maxLessons; n++) {
            if (d.lesson(week(ctx), st.grade(), dow, n, st.group()) != null) c++;
        }
        return c;
    }

    /** Названия дней с учётом субботы. */
    public static String dayName(Context ctx, int d) {
        MySchedule.Data data = data(ctx);
        boolean sat = data != null && data.hasSaturday;
        String[] names = sat
                ? new String[]{"", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"}
                : new String[]{"", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница"};
        return (d >= 1 && d < names.length) ? names[d] : "";
    }

    public static String dayShort(Context ctx, int d) {
        MySchedule.Data data = data(ctx);
        boolean sat = data != null && data.hasSaturday;
        String[] s = sat
                ? new String[]{"", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"}
                : new String[]{"", "Пн", "Вт", "Ср", "Чт", "Пт"};
        return (d >= 1 && d < s.length) ? s[d] : "";
    }

    /** Последний учебный день (5 или 6). */
    public static int lastDay(Context ctx) {
        MySchedule.Data d = data(ctx);
        return (d != null && d.hasSaturday) ? 6 : 5;
    }

    public static String hm(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    /** Время урока. */
    public static int start(Context ctx, int n) {
        MySchedule.Data d = data(ctx);
        if (d == null) return 0;
        return d.lessonStart(new Store(ctx).lessonMinutes() == 30, n);
    }

    public static int end(Context ctx, int n) {
        MySchedule.Data d = data(ctx);
        if (d == null) return 0;
        return d.lessonEnd(new Store(ctx).lessonMinutes() == 30, n);
    }
}
