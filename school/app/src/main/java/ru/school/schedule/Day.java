package ru.school.schedule;

import java.util.Calendar;

/**
 * Что происходит прямо сейчас: какой урок идёт, сколько до звонка,
 * какой следующий. Всё считается от календаря устройства.
 */
public final class Day {

    public static final int IDLE = 0;      // сейчас свободно (перемена/до уроков/после)
    public static final int IN_CLASS = 1;  // идёт урок
    public static final int WEEKEND = 2;   // выходной
    public static final int NO_LESSONS = 3; // будний день, но по табелю пусто

    /** Состояние на конкретный момент. */
    public static final class State {
        public int kind;
        public int dow;
        public int nowMin;          // минут с полуночи
        public int curLesson;       // 1..7 или 0
        public int curEnd;          // конец текущего урока, минут
        public int nextLesson;      // 1..7 или 0
        public int nextStart;       // начало следующего урока
        public Timetable.Lesson cur;
        public Timetable.Lesson next;
        public int freeUntil;       // если IDLE: когда начнётся следующий урок
        public int lastLessonToday; // последний урок сегодня (0 = нет)
        public boolean beforeSchool; // ещё не началось
        public boolean afterSchool;  // уже всё

        /** Главная строка для UI: «1 ч 12 мин до звонка» и т.п. */
        public String countdownText() {
            switch (kind) {
                case WEEKEND: return "Выходной";
                case NO_LESSONS: return "Уроков нет";
                case IN_CLASS: return "До звонка с урока";
                default: return "До начала урока";
            }
        }

        /** Время, до которого идёт отсчёт (в минутах от полуночи), 0 — бессмысленно. */
        public int targetMinute() {
            if (kind == IN_CLASS) return curEnd;
            if (kind == IDLE) return nextLesson > 0 ? nextStart : 0;
            return 0;
        }
    }

    /** Учёт замен и группы. */
    public static State compute(LessonLookup lookup, String group, long nowMillis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(nowMillis);
        int dow = c.get(Calendar.DAY_OF_WEEK); // 1=Sun..7=Sat
        int isoDow = dow == Calendar.SUNDAY ? 7 : dow - 1; // 1=Mon..7=Sun
        int nowMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);

        State st = new State();
        st.dow = isoDow;
        st.nowMin = nowMin;

        if (isoDow > 5) {
            st.kind = WEEKEND;
            return st;
        }

        st.lastLessonToday = lookup.lastLesson(isoDow);
        if (st.lastLessonToday == 0) {
            st.kind = NO_LESSONS;
            return st;
        }

        // ищем текущий урок
        for (int n = 1; n <= st.lastLessonToday; n++) {
            Timetable.Lesson l = lookup.get(isoDow, n);
            if (l == null) continue;
            int s = Timetable.lessonStart(n), e = Timetable.lessonEnd(n);
            if (nowMin >= s && nowMin < e) {
                st.kind = IN_CLASS;
                st.curLesson = n;
                st.curEnd = e;
                st.cur = l;
                // следующий урок
                for (int k = n + 1; k <= st.lastLessonToday; k++) {
                    Timetable.Lesson nl = lookup.get(isoDow, k);
                    if (nl != null) { st.nextLesson = k; st.nextStart = Timetable.lessonStart(k); st.next = nl; break; }
                }
                return st;
            }
        }

        // не в уроке — ищем следующий
        st.kind = IDLE;
        for (int n = 1; n <= st.lastLessonToday; n++) {
            Timetable.Lesson l = lookup.get(isoDow, n);
            if (l == null) continue;
            int s = Timetable.lessonStart(n);
            if (nowMin < s) {
                st.nextLesson = n;
                st.nextStart = s;
                st.next = l;
                st.freeUntil = s;
                st.beforeSchool = n == 1;
                return st;
            }
        }
        st.kind = IDLE;
        st.afterSchool = true;
        st.freeUntil = 0;
        return st;
    }

    /** Следующий урок — возможно, завтра. */
    public static final class NextLesson {
        public int dow;
        public int number;
        public Timetable.Lesson lesson;
        public int start;
        public boolean tomorrow;
        public int weekShift;
    }

    /** «1 ч 12 мин» / «35 мин» / «меньше минуты». */
    public static String duration(int totalMinutes) {
        if (totalMinutes <= 0) return "меньше минуты";
        int h = totalMinutes / 60, m = totalMinutes % 60;
        if (h == 0) return m + " мин";
        if (m == 0) return h + " ч";
        return h + " ч " + m + " мин";
    }

    /** Остаток времени до минуты target с учётом секунд. */
    public static long minutesLeft(long nowMillis, int targetMinute) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(nowMillis);
        long secondsNow = c.get(Calendar.HOUR_OF_DAY) * 3600L + c.get(Calendar.MINUTE) * 60L + c.get(Calendar.SECOND);
        long target = targetMinute * 60L;
        long diff = target - secondsNow;
        if (diff <= 0) return 0;
        return diff / 60; // оставшиеся полные минуты
    }

    /** Сколько минут уроков сегодня (с учётом реальных уроков, не звонков). */
    public static int lessonMinutesTotal(LessonLookup lookup, int dow) {
        int sum = 0;
        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            if (lookup.get(dow, n) != null) sum += Timetable.lessonEnd(n) - Timetable.lessonStart(n);
        }
        return sum;
    }

    /** Во сколько заканчивается день (минуты), 0 — пусто. */
    public static int dayEnd(LessonLookup lookup, int dow) {
        int last = 0;
        for (int n = 1; n <= Timetable.breaksLength(); n++) if (lookup.get(dow, n) != null) last = n;
        return last == 0 ? 0 : Timetable.lessonEnd(last);
    }

    /** Уроки на день (только существующие), массив пар (номер, урок). */
    public static java.util.List<Object[]> dayLessons(LessonLookup lookup, int dow) {
        java.util.List<Object[]> out = new java.util.ArrayList<>();
        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            Timetable.Lesson l = lookup.get(dow, n);
            if (l != null) out.add(new Object[]{n, l});
        }
        return out;
    }
}
