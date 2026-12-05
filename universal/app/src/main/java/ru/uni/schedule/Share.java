package ru.uni.schedule;

import android.app.Activity;
import android.content.Intent;

/** Отправка расписания текстом в мессенджер. */
public final class Share {
    private Share() {}

    public static void text(Activity a) {
        Store st = new Store(a);
        LessonLookup lk = Data.lookup(a);
        StringBuilder sb = new StringBuilder();
        sb.append("Расписание · ").append(st.grade()).append(" класс");
        if (Timetable.hasGroups(st.grade())) sb.append(" (").append(st.group().equals("ya") ? "я" : "н").append(")");
        sb.append('\n');
        for (int d = 1; d <= Src.lastDay(a); d++) {
            boolean any = false;
            StringBuilder line = new StringBuilder();
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                Timetable.Lesson l = lk.get(d, n);
                if (l == null) continue;
                any = true;
                line.append(n).append(") ").append(Timetable.hm(Timetable.lessonStart(n)))
                    .append(" ").append(l.title());
                if (l.cab != null && !l.cab.isEmpty()) line.append(" к.").append(l.cab);
                line.append('\n');
            }
            if (any) {
                sb.append('\n').append(Timetable.DAY_NAMES[d]).append('\n').append(line);
            }
        }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "Расписание " + st.grade() + " класс");
        i.putExtra(Intent.EXTRA_TEXT, sb.toString());
        a.startActivity(Intent.createChooser(i, "Поделиться расписанием"));
    }
}
