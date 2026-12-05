package ru.school.schedule;

import android.content.Context;

import java.util.Calendar;
import java.util.Map;

/** Связка «класс + группа + замены» — то, что нужно всем экранам и виджету. */
public final class Data {

    /** Готовая связка для расчётов. */
    public static LessonLookup lookup(final Context ctx) {
        final Store st = new Store(ctx);
        Timetable.setLessonMinutes(st.lessonMinutes());
        final int grade = st.grade();
        final String group = st.group();
        final Map<Integer, Timetable.Lesson> ovr = st.overrides(grade, group);
        final java.util.Set<Integer> empty = st.empties(grade, group);
        return new LessonLookup() {
            @Override
            public Timetable.Lesson get(int dow, int n) {
                if (empty.contains(Timetable.index(dow, n))) return null;
                return Timetable.lesson(grade, group, dow, n, ovr);
            }

            @Override
            public int lastLesson(int dow) {
                int last = 0;
                for (int n = 1; n <= Timetable.breaksLength(); n++) {
                    if (get(dow, n) != null) last = n;
                }
                return last;
            }
        };
    }

    public static Day.State state(Context ctx) {
        Store st = new Store(ctx);
        Timetable.setLessonMinutes(st.lessonMinutes());
        return Day.compute(lookup(ctx), st.group(), System.currentTimeMillis());
    }

    /** Следующий урок вообще (если сегодня уже всё — ищет следующий будний день). */
    public static Day.NextLesson next(Context ctx) {
        Store st = new Store(ctx);
        LessonLookup lk = lookup(ctx);
        Calendar c = Calendar.getInstance();
        int iso = c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY ? 7 : c.get(Calendar.DAY_OF_WEEK) - 1;
        int nowMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        for (int shift = 0; shift <= 7; shift++) {
            int dow = ((iso - 1 + shift) % 7) + 1;
            if (dow > 5) continue; // суббота и воскресенье не показываем
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                Timetable.Lesson l = lk.get(dow, n);
                if (l == null) continue;
                if (shift == 0 && Timetable.lessonStart(n) <= nowMin) continue;
                Day.NextLesson nl = new Day.NextLesson();
                nl.dow = dow;
                nl.number = n;
                nl.lesson = l;
                nl.start = Timetable.lessonStart(n);
                nl.tomorrow = shift > 0;
                nl.weekShift = shift;
                return nl;
            }
        }
        return null;
    }

    private Data() {}
}
