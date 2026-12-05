package ru.uni.schedule;

import android.content.Context;

import java.util.Calendar;

/**
 * Источник данных для всех экранов универсальной версии.
 * Читает загруженное своё расписание, а не встроенную школьную таблицу.
 */
public final class Data {
    private Data() {}

    /** Упаковать урок своего расписания в формат, который ждут экраны. */
    private static Timetable.Lesson wrap(MySchedule.Item it) {
        Timetable.Lesson l = new Timetable.Lesson(it.subject);
        l.subject = it.subject;
        l.cab = it.cab;
        l.groups = (it.group == null || it.group.isEmpty()) ? null : it.group;
        l.custom = it.subject;
        return l;
    }

    /** Поставить звонки из загруженного расписания. */
    public static void applyBells(Context ctx) {
        MySchedule.Data d = MySchedule.parse(ctx);
        if (d != null) {
            Timetable.setCustomBells(d.bells40, d.bells30);
            Timetable.setLastStudyDay(d.hasSaturday ? 6 : 5);
            boolean g = false;
            for (MySchedule.Item it : d.upper.values()) {
                if (it.group != null && !it.group.isEmpty()) { g = true; break; }
            }
            if (!g) for (MySchedule.Item it : d.lower.values()) {
                if (it.group != null && !it.group.isEmpty()) { g = true; break; }
            }
            Timetable.setGroupsUsed(g);
        }
    }

    /** Адаптер: уроки из своего расписания. */
    public static LessonLookup lookup(final Context ctx) {
        final Store st = new Store(ctx);
        final MySchedule.Data d = MySchedule.parse(ctx);
        applyBells(ctx);
        final String week = st.weekUpper() ? MySchedule.UP : MySchedule.LOW;
        final int grade = st.grade();
        final String group = st.group();

        return new LessonLookup() {
            @Override
            public Timetable.Lesson get(int dow, int n) {
                if (d == null) return null;
                MySchedule.Item it = d.lesson(week, grade, dow, n, group);
                return it == null ? null : wrap(it);
            }

            @Override
            public int lastLesson(int dow) {
                if (d == null) return 0;
                return d.lastLesson(week, grade, dow, group);
            }
        };
    }

    /** Состояние на сейчас: считается по своему расписанию. */
    public static Day.State state(Context ctx) {
        Store st = new Store(ctx);
        MySchedule.Data d = MySchedule.parse(ctx);
        applyBells(ctx);
        long now = System.currentTimeMillis();
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        int dow = c.get(Calendar.DAY_OF_WEEK);
        int iso = dow == Calendar.SUNDAY ? 7 : dow - 1;
        int nowMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);

        Day.State s = new Day.State();
        s.dow = iso;
        s.nowMin = nowMin;

        int lastDay = (d != null && d.hasSaturday) ? 6 : 5;
        if (iso > lastDay) { s.kind = Day.WEEKEND; return s; }
        if (d == null) { s.kind = Day.NO_LESSONS; return s; }

        boolean thirty = st.lessonMinutes() == 30;
        int grade = st.grade();
        String group = st.group();
        String week = st.weekUpper() ? MySchedule.UP : MySchedule.LOW;

        int last = d.lastLesson(week, grade, iso, group);
        s.lastLessonToday = last;
        if (last == 0) { s.kind = Day.NO_LESSONS; return s; }

        for (int n = 1; n <= last; n++) {
            MySchedule.Item it = d.lesson(week, grade, iso, n, group);
            if (it == null) continue;
            int st1 = d.lessonStart(thirty, n), en1 = d.lessonEnd(thirty, n);
            if (nowMin >= st1 && nowMin < en1) {
                s.kind = Day.IN_CLASS;
                s.curLesson = n;
                s.curEnd = en1;
                s.cur = wrap(it);
                for (int k = n + 1; k <= last; k++) {
                    MySchedule.Item nx = d.lesson(week, grade, iso, k, group);
                    if (nx != null) {
                        s.nextLesson = k;
                        s.nextStart = d.lessonStart(thirty, k);
                        s.next = wrap(nx);
                        break;
                    }
                }
                return s;
            }
        }

        s.kind = Day.IDLE;
        for (int n = 1; n <= last; n++) {
            MySchedule.Item it = d.lesson(week, grade, iso, n, group);
            if (it == null) continue;
            int st1 = d.lessonStart(thirty, n);
            if (nowMin < st1) {
                s.nextLesson = n;
                s.nextStart = st1;
                s.freeUntil = st1;
                s.beforeSchool = (n == 1);
                s.next = wrap(it);
                return s;
            }
        }
        s.afterSchool = true;
        return s;
    }

    /** Следующий урок, возможно в другой день. */
    public static Day.NextLesson next(Context ctx) {
        Store st = new Store(ctx);
        MySchedule.Data d = MySchedule.parse(ctx);
        applyBells(ctx);
        if (d == null) return null;
        boolean thirty = st.lessonMinutes() == 30;
        int grade = st.grade();
        String group = st.group();
        String week = st.weekUpper() ? MySchedule.UP : MySchedule.LOW;

        Calendar c = Calendar.getInstance();
        int dow = c.get(Calendar.DAY_OF_WEEK);
        int iso = dow == Calendar.SUNDAY ? 7 : dow - 1;
        int nowMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        int lastDay = d.hasSaturday ? 6 : 5;

        for (int shift = 0; shift <= 8; shift++) {
            int day = ((iso - 1 + shift) % 7) + 1;
            if (day > lastDay) continue;
            for (int n = 1; n <= d.maxLessons; n++) {
                MySchedule.Item it = d.lesson(week, grade, day, n, group);
                if (it == null) continue;
                int st1 = d.lessonStart(thirty, n);
                if (shift == 0 && st1 <= nowMin) continue;
                Day.NextLesson nl = new Day.NextLesson();
                nl.dow = day;
                nl.number = n;
                nl.start = st1;
                nl.tomorrow = shift > 0;
                nl.weekShift = shift;
                nl.lesson = wrap(it);
                return nl;
            }
        }
        return null;
    }
}
