package ru.school.schedule;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Главный экран учителя: где он сейчас, что дальше и сколько всего ведёт. */
public class TeacherActivity extends BaseActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            long ms = System.currentTimeMillis();
            handler.postDelayed(this, 60_000 - (ms % 60_000) + 100);
        }
    };

    private TextView countLabel, countValue, countUnit, clock, countHint,
            nextValue, nextWhen, nextSub, todayTitle, todayProgress;
    private ProgressBar progress;
    private LinearLayout todayList;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (new Store(this).teaching().isEmpty()) {
            startActivity(new Intent(this, TeacherSetupActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_teacher);

        countLabel = findViewById(R.id.tLabel);
        countValue = findViewById(R.id.tValue);
        countUnit = findViewById(R.id.tUnit);
        clock = findViewById(R.id.tClock);
        countHint = findViewById(R.id.tHint);
        nextValue = findViewById(R.id.tNextValue);
        nextWhen = findViewById(R.id.tNextWhen);
        nextSub = findViewById(R.id.tNextSub);
        todayTitle = findViewById(R.id.tTodayTitle);
        todayProgress = findViewById(R.id.tTodayProgress);
        todayList = findViewById(R.id.tTodayList);
        progress = findViewById(R.id.tProgress);

        findViewById(R.id.tBtnWeek).setOnClickListener(v -> startActivity(new Intent(this, TeacherWeekActivity.class)));
        findViewById(R.id.tBtnSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.tBtnEdit).setOnClickListener(v -> startActivity(new Intent(this, TeacherSetupActivity.class)));
        findViewById(R.id.tBtnLoad).setOnClickListener(v -> startActivity(new Intent(this, LoadActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        Store st = new Store(this);
        if (st.teaching().isEmpty()) {
            startActivity(new Intent(this, TeacherSetupActivity.class));
            finish();
            return;
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void refresh() {
        Store st = new Store(this);
        Timetable.setLessonMinutes(st.lessonMinutes());
        Day.State now = Data.state(this);
        long ms = System.currentTimeMillis();

        TextView header = findViewById(R.id.tHeader);
        java.util.Set<String> subs = new java.util.LinkedHashSet<>();
        for (String k : st.teaching()) {
            String[] parts = k.split("\\|");
            if (parts.length == 2) subs.add(parts[1]);
        }
        String subjWord = subs.size() == 1 ? "ПРЕДМЕТ" : (subs.size() < 5 ? "ПРЕДМЕТА" : "ПРЕДМЕТОВ");
        header.setText("УЧИТЕЛЬ · " + subs.size() + " " + subjWord + " · " + st.teaching().size()
                + " " + MainActivity.plural(st.teaching().size(), "КЛАСС", "КЛАССА", "КЛАССОВ"));
        SimpleDateFormat df = new SimpleDateFormat("EEEE, d MMMM", new Locale("ru", "RU"));
        ((TextView) findViewById(R.id.tDate)).setText(cap(df.format(new Date())));
        clock.setText(Timetable.hm(now.nowMin));

        List<Teacher.Slot> today = Teacher.today(this);
        int nowMin = now.nowMin;

        // что идёт прямо сейчас
        Teacher.Slot cur = null;
        for (Teacher.Slot s : today) {
            if (nowMin >= Timetable.lessonStart(s.number) && nowMin < Timetable.lessonEnd(s.number)) { cur = s; break; }
        }

        int pct = 0;
        if (cur != null) {
            long left = Day.minutesLeft(ms, Timetable.lessonEnd(cur.number));
            countLabel.setText("ЕЩЁ ИДЁТ УРОК");
            countValue.setText(left > 0 ? String.valueOf(left) : "0");
            countValue.setTextSize(54);
            countUnit.setText("МИН");
            countHint.setText(cur.grade + " класс · " + cur.where() + " · до " + Timetable.hm(Timetable.lessonEnd(cur.number)));
            pct = WidgetUpdater.progressPercent(nowMin, Timetable.lessonStart(cur.number), Timetable.lessonEnd(cur.number));
        } else if (today.isEmpty()) {
            countLabel.setText("СЕГОДНЯ");
            countValue.setText(now.dow > 5 ? "Выходной" : "Уроков нет");
            countValue.setTextSize(34);
            countUnit.setText("");
            countHint.setText("Отдых");
        } else {
            Teacher.Slot nx = null;
            for (Teacher.Slot s : today) if (Timetable.lessonStart(s.number) > nowMin) { nx = s; break; }
            if (nx == null) {
                int lastN = today.get(today.size() - 1).number;
                countLabel.setText("СЕГОДНЯ");
                countValue.setText("Свободны");
                countValue.setTextSize(34);
                countUnit.setText("");
                countHint.setText("Последний урок закончился в " + Timetable.hm(Timetable.lessonEnd(lastN)));
                pct = 100;
            } else {
                long left = Day.minutesLeft(ms, Timetable.lessonStart(nx.number));
                countLabel.setText("ДО УРОКА В " + nx.grade + " КЛАССЕ");
                countValue.setText(String.valueOf(left));
                countValue.setTextSize(54);
                countUnit.setText("МИН");
                countHint.setText("Начало в " + Timetable.hm(Timetable.lessonStart(nx.number)) + " · " + nx.where());
                int from = nx.number > 1 ? Timetable.lessonEnd(nx.number - 1) : Timetable.lessonStart(nx.number) - 60;
                pct = WidgetUpdater.progressPercent(nowMin, from, Timetable.lessonStart(nx.number));
            }
        }
        progress.setProgress(pct);

        // следующий урок (или ближайший дальше по неделе)
        Teacher.Slot next = Teacher.next(this);
        if (next == null) {
            nextValue.setText("—");
            nextWhen.setText("");
            nextSub.setText("Отметьте уроки, которые ведёте");
        } else {
            String when;
            int dow = Replace.todayDow();
            if (next.dow == dow) when = "сегодня";
            else when = Timetable.DAY_NAMES[next.dow].toLowerCase(new Locale("ru"));
            nextValue.setText(next.grade + " класс · " + Subjects.name(next.subject));
            nextWhen.setText(Timetable.hm(Timetable.lessonStart(next.number)));
            StringBuilder sb2 = new StringBuilder();
            sb2.append(next.number).append("-й урок, ").append(when);
            if (next.cab != null && !next.cab.isEmpty()) sb2.append(" · каб. ").append(next.cab);
            nextSub.setText(sb2.toString());
        }

        // список на сегодня
        todayList.removeAllViews();
        todayTitle.setText("СЕГОДНЯ");
        todayProgress.setText(today.size() + " " + MainActivity.plural(today.size(), "урок", "урока", "уроков"));
        if (today.isEmpty()) {
            TextView e = new TextView(this);
            e.setText(now.dow > 5 ? "Выходной." : "Уроков нет.");
            e.setTextSize(13);
            e.setTextColor(col(R.color.faint));
            e.setPadding(0, dp(8), 0, 0);
            todayList.addView(e);
        }
        for (Teacher.Slot s : today) {
            boolean isNow = cur != null && s == cur;
            boolean isNext = Timetable.lessonStart(s.number) > nowMin;
            todayList.addView(row(s, isNow, isNext));
        }
    }

    private View row(Teacher.Slot s, boolean isNow, boolean upcoming) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = dp(6);
        wrap.setLayoutParams(wlp);

        View bar = new View(this);
        bar.setBackgroundColor(Colors.shade(this, isNow ? "barNow" : (upcoming ? "barNext" : "barPast")));
        wrap.addView(bar, new LinearLayout.LayoutParams(dp(3), LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(Colors.shade(this, isNow ? "rowNow" : "rowIdle"));
        int p = dp(12);
        row.setPadding(p, p, p, p);
        wrap.addView(row, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView num = new TextView(this);
        num.setText(String.valueOf(s.number));
        num.setTextSize(15);
        num.setTypeface(Typeface.DEFAULT_BOLD);
        num.setTextColor(isNow ? col(R.color.text) : col(R.color.dim));
        num.setWidth(dp(24));
        row.addView(num);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        row.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView subj = new TextView(this);
        subj.setText(s.grade + " класс · " + Subjects.name(s.subject));
        subj.setTextSize(15);
        subj.setTextColor(col(R.color.text));
        subj.setTypeface(isNow ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        mid.addView(subj);

        TextView meta = new TextView(this);
        StringBuilder m = new StringBuilder(Timetable.hm(Timetable.lessonStart(s.number)) + "–" + Timetable.hm(Timetable.lessonEnd(s.number)));
        if (s.cab != null && !s.cab.isEmpty()) m.append(" · каб. ").append(s.cab);
        meta.setText(m.toString());
        meta.setTextSize(11.5f);
        meta.setTextColor(col(R.color.faint));
        mid.addView(meta);

        if (s.conflict) {
            TextView c = new TextView(this);
            c.setText("конфликт");
            c.setTextSize(10);
            c.setTextColor(col(R.color.warn));
            row.addView(c);
        } else if (isNow) {
            TextView t = new TextView(this);
            t.setText("сейчас");
            t.setTextSize(10);
            t.setTextColor(col(R.color.text));
            row.addView(t);
        }

        // учитель может заменить или убрать свой урок (тап по строке)
        wrap.setOnClickListener(v -> Replace.showFor(TeacherActivity.this,
                s.grade, s.groups == null ? "A" : s.groups, s.dow, s.number));
        return wrap;
    }

    private static String cap(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
