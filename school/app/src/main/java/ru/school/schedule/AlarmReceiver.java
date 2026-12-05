package ru.school.schedule;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Напоминание за N минут до урока и ежечастная перерисовка виджета.
 * Для каждого урока ставим отдельный будильник на сегодня, если он ещё не прошёл.
 */
public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL = "lesson_reminder";
    private static final String ACTION_REMIND = "ru.school.schedule.REMIND";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (ACTION_REMIND.equals(intent.getAction())) {
            int n = intent.getIntExtra("number", 0);
            String subj = intent.getStringExtra("subject");
            String cab = intent.getStringExtra("cab");
            notifyLesson(ctx, n, subj, cab);
        }
        schedule(ctx);
    }

    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Store st = new Store(ctx);

        // 1) отменяем старые будильники — всегда, даже если класс ещё не выбран
        //    (иначе после сброса настроек старые напоминания продолжают звонить)
        for (int dow = 1; dow <= 5; dow++) {
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                am.cancel(pending(ctx, dow, n));
            }
        }
        if (!st.configured()) {
            scheduleWidgetTick(ctx, am);
            return;
        }
        Timetable.setLessonMinutes(st.lessonMinutes());
        if (!st.remindOn() || st.remindMinutes() <= 0) {
            scheduleWidgetTick(ctx, am);
            return;
        }

        java.util.Calendar now = java.util.Calendar.getInstance();
        int iso = now.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SUNDAY
                ? 7 : now.get(java.util.Calendar.DAY_OF_WEEK) - 1;
        int nowMin = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
        LessonLookup lk = Data.lookup(ctx);
        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            Timetable.Lesson l = (iso <= 5) ? lk.get(iso, n) : null;
            if (l == null) continue;
            int start = Timetable.lessonStart(n);
            int at = start - st.remindMinutes();
            if (at <= nowMin) continue;
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.set(java.util.Calendar.HOUR_OF_DAY, at / 60);
            c.set(java.util.Calendar.MINUTE, at % 60);
            c.set(java.util.Calendar.SECOND, 0);
            Intent i = new Intent(ctx, AlarmReceiver.class).setAction(ACTION_REMIND);
            i.putExtra("number", n);
            i.putExtra("subject", l.title());
            i.putExtra("cab", l.cab == null ? "" : l.cab);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, alarmId(iso, n), i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            try {
                if (Build.VERSION.SDK_INT >= 23) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
                }
            } catch (SecurityException e) {
                am.set(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
            }
        }
        scheduleWidgetTick(ctx, am);
    }

    private static PendingIntent pending(Context ctx, int dow, int n) {
        Intent i = new Intent(ctx, AlarmReceiver.class).setAction(ACTION_REMIND);
        return PendingIntent.getBroadcast(ctx, alarmId(dow, n), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static int alarmId(int dow, int n) { return 1000 + dow * 10 + n; }

    /** Перерисовка виджета раз в 15 минут (время в виджете не тикает само). */
    private static void scheduleWidgetTick(Context ctx, AlarmManager am) {
        Intent i = new Intent(ctx, WidgetUpdater.class).setAction("ru.school.schedule.WIDGET_TICK");
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 900, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + 5 * 60_000L,
                15 * 60_000L, pi);
    }

    private static void notifyLesson(Context ctx, int n, String subj, String cab) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Напоминания об уроках",
                    NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 500, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        String title = "Скоро " + n + "-й урок: " + subj;
        String text = (cab != null && !cab.isEmpty()) ? ("Кабинет " + cab) : "Скоро звонок";
        nb.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true);
        try {
            nm.notify(2000 + n, nb.build());
        } catch (SecurityException ignored) { }
    }
}
