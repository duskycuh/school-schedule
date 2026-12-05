package ru.school.schedule;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Виджет на рабочем столе: часы, отсчёт, прогресс урока и следующий урок. */
public class WidgetUpdater extends AppWidgetProvider {

    private static final int REQ = 771;
    static final String ACTION_TICK = "ru.school.schedule.WIDGET_TICK";

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) mgr.updateAppWidget(id, build(ctx));
        AlarmReceiver.schedule(ctx);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        if (ACTION_TICK.equals(intent.getAction())) updateAll(ctx);
    }

    public static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, WidgetUpdater.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews v = build(ctx);
        for (int id : ids) mgr.updateAppWidget(id, v);
    }

    /** Сколько процентов отрезка прошло — для тонкой полоски. */
    static int progressPercent(int nowMin, int from, int to) {
        if (to <= from) return 0;
        int p = (int) Math.round((nowMin - from) * 100.0 / (to - from));
        return Math.max(0, Math.min(100, p));
    }

    private static RemoteViews build(Context ctx) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget);
        Store st = new Store(ctx);
        if (st.mode() == Store.MODE_TEACHER && !st.teaching().isEmpty()) {
            return buildTeacher(ctx, st, v);
        }
        Day.State s = Data.state(ctx);
        long now = System.currentTimeMillis();

        SimpleDateFormat df = new SimpleDateFormat("EEE, d MMM", new Locale("ru", "RU"));
        v.setTextViewText(R.id.wClock, Timetable.hm(s.nowMin));
        v.setTextViewText(R.id.wDate, df.format(new Date()));
        v.setTextViewText(R.id.wGrade, st.configured()
                ? (st.grade() + " кл" + (Timetable.hasGroups(st.grade()) ? (" " + (st.group().equals("ya") ? "я" : "н")) : ""))
                : "");

        String label, time;
        int pct = 0;

        if (s.kind == Day.WEEKEND) {
            label = "ВЫХОДНОЙ";
            time = "—";
        } else if (s.kind == Day.NO_LESSONS) {
            label = "СЕГОДНЯ";
            time = "нет уроков";
        } else if (s.kind == Day.IN_CLASS) {
            long left = Day.minutesLeft(now, s.curEnd);
            label = "ДО ЗВОНКА · " + s.curLesson + "-Й";
            time = left > 0 ? String.valueOf(left) : "<1";
            pct = progressPercent(s.nowMin, Timetable.lessonStart(s.curLesson), Timetable.lessonEnd(s.curLesson));
        } else if (s.afterSchool) {
            label = "СЕГОДНЯ";
            time = "уроки окончены";
        } else {
            long left = Day.minutesLeft(now, s.nextStart);
            label = s.beforeSchool ? "ДО ПЕРВОГО УРОКА" : "ДО ЗВОНКА";
            time = String.valueOf(left);
            int from = s.nextLesson > 1 ? Timetable.lessonEnd(s.nextLesson - 1) : s.nextStart - 60;
            pct = progressPercent(s.nowMin, from, s.nextStart);
            if (pct >= 100) pct = 99;
        }

        // единицу добавляем только к числу, чтобы крупный текст не мылился
        boolean numeric = time.matches("\\d+|—|<1");
        v.setTextViewText(R.id.wTime, ("<1".equals(time)) ? "меньше мин" : (numeric && !"—".equals(time) ? time + " мин" : time));
        v.setTextViewText(R.id.wLabel, label);
        v.setProgressBar(R.id.wProgress, 100, pct, false);

        Day.NextLesson nl = Data.next(ctx);
        if (nl == null) {
            v.setTextViewText(R.id.wNext, "Расписание пустое");
            v.setTextViewText(R.id.wSub, "");
        } else {
            String when = nl.weekShift == 0 ? "сегодня" : nl.weekShift == 1 ? "завтра" : Timetable.DAY_SHORT[nl.dow];
            v.setTextViewText(R.id.wNext, nl.lesson.title());
            StringBuilder sb = new StringBuilder();
            sb.append(nl.number).append("-й, ").append(when).append(" · ").append(Timetable.hm(nl.start));
            if (nl.lesson.cab != null && !nl.lesson.cab.isEmpty()) sb.append(" · каб. ").append(nl.lesson.cab);
            if (nl.lesson.overridden) sb.append(" · замена");
            v.setTextViewText(R.id.wSub, sb.toString());
        }

        // заметка пользователя — самая полезная строка для школьника
        String note = st.note();
        if (note == null || note.trim().isEmpty()) {
            v.setViewVisibility(R.id.wNote, android.view.View.GONE);
        } else {
            v.setViewVisibility(R.id.wNote, android.view.View.VISIBLE);
            v.setTextViewText(R.id.wNote, "📌 " + note.trim());
        }

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, REQ, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.wTime, pi);
        v.setOnClickPendingIntent(R.id.wNext, pi);
        v.setOnClickPendingIntent(R.id.wClock, pi);
        return v;
    }

    /** Виджет для учителя: до урока, следующий класс, нагрузка недели, остаток дня. */
    private static RemoteViews buildTeacher(Context ctx, Store st, RemoteViews v) {
        long now = System.currentTimeMillis();
        Timetable.setLessonMinutes(st.lessonMinutes());
        java.util.Calendar c = java.util.Calendar.getInstance();
        int dow = c.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SUNDAY ? 7 : c.get(java.util.Calendar.DAY_OF_WEEK) - 1;
        int nowMin = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);

        SimpleDateFormat df = new SimpleDateFormat("EEE, d MMM", new Locale("ru", "RU"));
        v.setTextViewText(R.id.wClock, Timetable.hm(nowMin));
        v.setTextViewText(R.id.wDate, df.format(new Date()));

        int weekly = 0;
        for (int n : Teacher.load(ctx).values()) weekly += n;
        v.setTextViewText(R.id.wGrade, "Учитель · " + weekly + " ур/нед");

        java.util.List<Teacher.Slot> today = Teacher.today(ctx);

        Teacher.Slot cur = null;
        for (Teacher.Slot s : today) {
            if (nowMin >= Timetable.lessonStart(s.number) && nowMin < Timetable.lessonEnd(s.number)) { cur = s; break; }
        }

        String label, time;
        int pct = 0;
        if (cur != null) {
            long left = Day.minutesLeft(now, Timetable.lessonEnd(cur.number));
            label = "ДО ЗВОНКА · " + cur.number + "-Й";
            time = left > 0 ? String.valueOf(left) : "<1";
            pct = progressPercent(nowMin, Timetable.lessonStart(cur.number), Timetable.lessonEnd(cur.number));
        } else {
            Teacher.Slot nx = null;
            for (Teacher.Slot s : today) if (Timetable.lessonStart(s.number) > nowMin) { nx = s; break; }
            if (nx != null) {
                long left = Day.minutesLeft(now, Timetable.lessonStart(nx.number));
                label = "ДО УРОКА · " + nx.grade + " КЛ";
                time = String.valueOf(left);
                int from = nx.number > 1 ? Timetable.lessonEnd(nx.number - 1) : Timetable.lessonStart(nx.number) - 60;
                pct = progressPercent(nowMin, from, Timetable.lessonStart(nx.number));
                if (pct >= 100) pct = 99;
            } else {
                label = dow > 5 ? "ВЫХОДНОЙ" : "СЕГОДНЯ";
                time = dow > 5 ? "—" : "уроки окончены";
            }
        }

        boolean numeric = time.matches("\\d+|—|<1");
        v.setTextViewText(R.id.wTime, ("<1".equals(time)) ? "меньше мин" : (numeric && !"—".equals(time) ? time + " мин" : time));
        v.setTextViewText(R.id.wLabel, label);
        v.setProgressBar(R.id.wProgress, 100, pct, false);

        Teacher.Slot next = Teacher.next(ctx);
        if (next == null) {
            v.setTextViewText(R.id.wNext, "Нет уроков");
            v.setTextViewText(R.id.wSub, "");
        } else {
            v.setTextViewText(R.id.wNext, next.grade + " класс · " + Subjects.name(next.subject));
            int remaining = 0;
            for (Teacher.Slot s : today) if (Timetable.lessonStart(s.number) > nowMin) remaining++;
            StringBuilder sb = new StringBuilder();
            sb.append(next.number).append("-й, ").append(next.dow == dow ? "сегодня" : Timetable.DAY_SHORT[next.dow]);
            if (next.dow == dow) sb.append(" · ещё ").append(remaining).append(" ").append(MainActivity.plural(remaining, "урок", "урока", "уроков"));
            if (next.cab != null && !next.cab.isEmpty()) sb.append(" · каб. ").append(next.cab);
            v.setTextViewText(R.id.wSub, sb.toString());
        }

        String note = st.note();
        if (note == null || note.trim().isEmpty()) {
            v.setViewVisibility(R.id.wNote, android.view.View.GONE);
        } else {
            v.setViewVisibility(R.id.wNote, android.view.View.VISIBLE);
            v.setTextViewText(R.id.wNote, "📌 " + note.trim());
        }

        Intent open = new Intent(ctx, TeacherActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, REQ, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.wTime, pi);
        v.setOnClickPendingIntent(R.id.wNext, pi);
        v.setOnClickPendingIntent(R.id.wClock, pi);
        return v;
    }
}
