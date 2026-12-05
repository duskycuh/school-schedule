package ru.uni.schedule;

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

/** Главный экран: сколько до звонка, что дальше и что было сегодня. */
public class MainActivity extends BaseActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            long ms = System.currentTimeMillis();
            handler.postDelayed(this, 60_000 - (ms % 60_000) + 100);
        }
    };

    private TextView header, date, countLabel, countValue, countUnit, clock, countHint,
            nextValue, nextWhen, nextSub, todayTitle, todayProgress, warn;
    private ProgressBar progress;
    private LinearLayout todayList;
    private TextView btnDuration, btnGroup, btnNote, noteText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Store st = new Store(this);
        if (!MySchedule.exists(this)) {
            startActivity(new Intent(this, ImportActivity.class));
            finish();
            return;
        }
        if (st.mode() == Store.MODE_TEACHER) {
            startActivity(new Intent(this, TeacherActivity.class));
            finish();
            return;
        }
        // класс берётся из загруженного расписания; если не задан — ставим первый
        if (!st.configured()) {
            MySchedule.Data md = MySchedule.parse(this);
            java.util.List<Integer> gl = md == null ? null : md.gradeList();
            int g = (gl != null && !gl.isEmpty()) ? gl.get(0) : 5;
            st.setGrade(g);
        }
        setContentView(R.layout.activity_main);
        header = findViewById(R.id.header);
        date = findViewById(R.id.date);
        countLabel = findViewById(R.id.countLabel);
        countValue = findViewById(R.id.countValue);
        countUnit = findViewById(R.id.countUnit);
        clock = findViewById(R.id.clock);
        countHint = findViewById(R.id.countHint);
        nextValue = findViewById(R.id.nextValue);
        nextWhen = findViewById(R.id.nextWhen);
        nextSub = findViewById(R.id.nextSub);
        todayTitle = findViewById(R.id.todayTitle);
        todayProgress = findViewById(R.id.todayProgress);
        todayList = findViewById(R.id.todayList);
        warn = findViewById(R.id.warn);
        progress = findViewById(R.id.progress);

        findViewById(R.id.btnWeek).setOnClickListener(v -> startActivity(new Intent(this, WeekActivity.class)));
        findViewById(R.id.btnSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btnTomorrow).setOnClickListener(v -> startActivity(new Intent(this, TomorrowActivity.class)));
        findViewById(R.id.btnBell).setOnClickListener(v -> startActivity(new Intent(this, BellsActivity.class)));
        findViewById(R.id.btnShare).setOnClickListener(v -> Share.text(this));
        findViewById(R.id.btnSearch).setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        btnDuration = findViewById(R.id.btnDuration);
        btnGroup = findViewById(R.id.btnGroup);
        btnNote = findViewById(R.id.btnNote);
        noteText = findViewById(R.id.noteText);

        // 30/40 минут — переключается одним касанием, без настроек
        btnDuration.setOnClickListener(v -> {
            Store s2 = new Store(this);
            int next = s2.lessonMinutes() == Timetable.MODE_30 ? Timetable.MODE_40 : Timetable.MODE_30;
            s2.setLessonMinutes(next);
            Timetable.setLessonMinutes(next);
            AlarmReceiver.schedule(this);
            WidgetUpdater.updateAll(this);
            refresh();
        });

        // группа н/я — только для 5–7 классов
        btnGroup.setOnClickListener(v -> {
            Store s2 = new Store(this);
            s2.setGroup(s2.group().equals("ya") ? "A" : "ya");
            Timetable.setLessonMinutes(s2.lessonMinutes());
            WidgetUpdater.updateAll(this);
            AlarmReceiver.schedule(this);
            refresh();
        });

        // заметка
        btnNote.setOnClickListener(v -> editNote());
        AlarmReceiver.schedule(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Store st = new Store(this);
        // класс берётся из загруженного расписания; если не задан — ставим первый
        if (!st.configured()) {
            MySchedule.Data md = MySchedule.parse(this);
            java.util.List<Integer> gl = md == null ? null : md.gradeList();
            int g = (gl != null && !gl.isEmpty()) ? gl.get(0) : 5;
            st.setGrade(g);
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
        WidgetUpdater.updateAll(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void refresh() {
        Store st = new Store(this);
        int grade = st.grade();
        String group = st.group();
        long now = System.currentTimeMillis();
        Day.State s = Data.state(this);

        String grp = Timetable.hasGroups(grade) ? " · " + (group.equals("ya") ? "я" : "н") : "";
        header.setText((grade + " КЛАСС" + grp).toUpperCase(Locale.ROOT));
        SimpleDateFormat df = new SimpleDateFormat("EEEE, d MMMM", new Locale("ru", "RU"));
        date.setText(cap(df.format(new Date())));
        clock.setText(Timetable.hm(s.nowMin));

        int pct = 0;
        if (s.kind == Day.WEEKEND) {
            countLabel.setText("СЕГОДНЯ");
            countValue.setText("Выходной");
            countValue.setTextSize(36);
            countUnit.setText("");
            countHint.setText("Ближайший учебный день — понедельник");
        } else if (s.kind == Day.NO_LESSONS) {
            countLabel.setText("СЕГОДНЯ");
            countValue.setText("Уроков нет");
            countValue.setTextSize(36);
            countUnit.setText("");
            countHint.setText("");
        } else if (s.kind == Day.IN_CLASS) {
            long left = Day.minutesLeft(now, s.curEnd);
            countLabel.setText("ДО ЗВОНКА");
            countValue.setText(left > 0 ? String.valueOf(left) : "0");
            countValue.setTextSize(54);
            countUnit.setText("МИН");
            countHint.setText("Идёт " + s.curLesson + "-й урок · " + s.cur.title()
                    + " · до " + Timetable.hm(s.curEnd));
            pct = WidgetUpdater.progressPercent(s.nowMin,
                    Timetable.lessonStart(s.curLesson), Timetable.lessonEnd(s.curLesson));
        } else if (s.afterSchool) {
            countLabel.setText("СЕГОДНЯ");
            countValue.setText("Свободен");
            countValue.setTextSize(36);
            countUnit.setText("");
            int leftLessons = 0;
            LessonLookup lk0 = Data.lookup(this);
            for (int n = 1; n <= s.lastLessonToday; n++) if (lk0.get(s.dow, n) != null) leftLessons++;
            countHint.setText("Последний урок закончился в " + Timetable.hm(Timetable.lessonEnd(s.lastLessonToday))
                    + " · было " + leftLessons + " " + plural(leftLessons, "урок", "урока", "уроков"));
            pct = 100;
        } else {
            long left = Day.minutesLeft(now, s.nextStart);
            countLabel.setText(s.beforeSchool ? "ДО ПЕРВОГО УРОКА" : "ДО ЗВОНКА");
            countValue.setText(String.valueOf(left));
            countValue.setTextSize(54);
            countUnit.setText("МИН");
            int brk = s.nextLesson - 1;
            String brkText = brk >= 1 ? (" · перемена " + Timetable.breakAfter(brk) + " мин") : "";
            LessonLookup lk0 = Data.lookup(this);
            int ahead = 0;
            for (int n = s.nextLesson; n <= Timetable.breaksLength(); n++) if (lk0.get(s.dow, n) != null) ahead++;
            countHint.setText("Начало в " + Timetable.hm(s.nextStart) + brkText
                    + (ahead > 0 ? " · впереди " + ahead + " " + plural(ahead, "урок", "урока", "уроков") : ""));
            int from = s.nextLesson > 1 ? Timetable.lessonEnd(s.nextLesson - 1) : s.nextStart - 60;
            // если пауза меньше минуты, полоска иначе стоит на 100% и выглядит пустой
            pct = WidgetUpdater.progressPercent(s.nowMin, from, s.nextStart);
            if (pct >= 100) pct = 99;
        }
        progress.setProgress(s.kind == Day.WEEKEND || s.kind == Day.NO_LESSONS ? 0 : pct);

        btnDuration.setText("Уроки: " + Timetable.lessonMinutes() + " мин");
        btnDuration.setTextColor(col(R.color.text));
        btnGroup.setVisibility(Timetable.hasGroups(grade) ? View.VISIBLE : View.GONE);
        btnGroup.setText("Группа: " + (group.equals("ya") ? "я" : "н"));

        String note = st.note();
        if (note == null || note.trim().isEmpty()) {
            noteText.setVisibility(View.GONE);
        } else {
            noteText.setVisibility(View.VISIBLE);
            noteText.setText("📌 " + note.trim());
            noteText.setTextColor(col(R.color.dim));
        }

        Day.NextLesson nl = Data.next(this);
        if (nl == null) {
            nextValue.setText("—");
            nextWhen.setText("");
            nextSub.setText("Расписание пустое");
        } else {
            String when;
            if (nl.weekShift == 0) when = "сегодня";
            else if (nl.weekShift == 1) when = "завтра";
            else when = Timetable.DAY_NAMES[nl.dow].toLowerCase(new Locale("ru"));
            nextValue.setText(nl.lesson.title());
            nextWhen.setText(Timetable.hm(nl.start));
            StringBuilder sb = new StringBuilder();
            sb.append(nl.number).append("-й урок, ").append(when);
            if (nl.lesson.cab != null && !nl.lesson.cab.isEmpty()) sb.append(" · каб. ").append(nl.lesson.cab);
            if (nl.lesson.overridden) sb.append(" · замена");
            nextSub.setText(sb.toString());
        }

        buildToday(s);

        List<String> susp = Timetable.suspects(grade, group);
        if (!susp.isEmpty()) {
            warn.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder("Проверьте в табеле:\n");
            for (int i = 0; i < Math.min(3, susp.size()); i++) sb.append("• ").append(susp.get(i)).append('\n');
            if (susp.size() > 3) sb.append("…и ещё ").append(susp.size() - 3);
            warn.setText(sb.toString().trim());
        } else {
            warn.setVisibility(View.GONE);
        }
    }

    private void buildToday(Day.State s) {
        todayList.removeAllViews();
        if (s.dow > 5) {
            todayTitle.setText("СЕГОДНЯ");
            todayProgress.setText("");
            addEmpty("Суббота и воскресенье — выходные.");
            return;
        }
        Store st = new Store(this);
        LessonLookup lk = Data.lookup(this);
        Map<Integer, Timetable.Lesson> ovr = st.overrides(st.grade(), st.group());

        int shown = 0, done = 0;
        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            if (lk.get(s.dow, n) == null) continue;
            shown++;
            if (Timetable.lessonEnd(n) <= s.nowMin) done++;
        }

        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            Timetable.Lesson l = lk.get(s.dow, n);
            if (l == null) continue;
            boolean isCur = s.kind == Day.IN_CLASS && s.curLesson == n;
            boolean isNext = s.nextLesson == n && !isCur;
            boolean isPast = Timetable.lessonEnd(n) <= s.nowMin;
            todayList.addView(row(n, l, isCur, isNext, isPast));
        }

        todayTitle.setText("СЕГОДНЯ · " + shown + " " + plural(shown, "УРОК", "УРОКА", "УРОКОВ"));
        int totalMin = Day.lessonMinutesTotal(lk, s.dow);
        String durText = totalMin > 0 ? (totalMin / 60) + " ч" + (totalMin % 60 > 0 ? " " + (totalMin % 60) + " м" : "") : "";
        // сколько уроков ещё впереди и во сколько закончим
        int leftCount = shown - done;
        String leftText = "";
        if (leftCount > 0) {
            int end = Day.dayEnd(lk, s.dow);
            leftText = " · ещё " + leftCount + " до " + Timetable.hm(end);
        }
        todayProgress.setText(shown == 0 ? "" : (done + " из " + shown + (durText.isEmpty() ? "" : " · " + durText) + leftText));
        if (shown == 0) addEmpty("Уроков нет.");
    }

    private void addEmpty(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(col(R.color.faint));
        tv.setTextSize(13);
        tv.setPadding(0, dp(10), 0, 0);
        todayList.addView(tv);
    }

    /** Строка одного урока в списке «сегодня». */
    private View row(int n, Timetable.Lesson l, boolean cur, boolean next, boolean past) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = dp(6);
        wrap.setLayoutParams(wlp);

        View bar = new View(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(3), LinearLayout.LayoutParams.MATCH_PARENT);
        bar.setBackgroundColor(Colors.shade(this, cur ? "barNow" : (next ? "barNext" : "barPast")));
        wrap.addView(bar, blp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(Colors.shade(this, cur ? "rowNow" : "rowIdle"));
        int p = dp(13);
        row.setPadding(p, p, p, p);
        wrap.addView(row, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView num = new TextView(this);
        num.setText(String.valueOf(n));
        num.setTextSize(15);
        num.setTypeface(Typeface.DEFAULT_BOLD);
        num.setTextColor(cur ? col(R.color.text) : Colors.shade(this, past ? "numPast" : "numIdle"));
        num.setWidth(dp(26));
        row.addView(num);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        row.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView subj = new TextView(this);
        subj.setText(l.title() + (l.groups != null ? " · " + (l.groups.equals("ya") ? "я" : "н") : ""));
        subj.setTextSize(15.5f);
        subj.setTextColor(past && !cur ? Colors.shade(this, "subjPast") : col(R.color.text));
        subj.setTypeface(cur ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        mid.addView(subj);

        TextView meta = new TextView(this);
        StringBuilder m = new StringBuilder(Timetable.hm(Timetable.lessonStart(n)) + "–" + Timetable.hm(Timetable.lessonEnd(n)));
        if (l.cab != null && !l.cab.isEmpty()) m.append(" · ").append(l.cab);
        if (l.overridden) m.append(" · замена");
        meta.setText(m.toString());
        meta.setTextSize(11.5f);
        meta.setTextColor(cur ? Colors.shade(this, "metaNow") : col(R.color.faint));
        mid.addView(meta);

        if (cur || next) {
            TextView tag = new TextView(this);
            tag.setText(cur ? "сейчас" : "далее");
            tag.setTextSize(10);
            tag.setLetterSpacing(0.05f);
            tag.setTextColor(cur ? col(R.color.text) : col(R.color.dim));
            row.addView(tag);
        }

        wrap.setOnClickListener(v -> Replace.start(this, n));
        return wrap;
    }

    /** Диалог заметки: пишется одна, видна и здесь, и на виджете. */
    private void editNote() {
        Store st = new Store(this);
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Например: сдать сочинение, взять сменку");
        input.setText(st.note());
        input.setSelection(input.getText().length());
        int pad = dp(18);
        input.setPadding(pad, pad, pad, pad);

        new android.app.AlertDialog.Builder(this)
                .setTitle("Заметка")
                .setView(input)
                .setPositiveButton("Сохранить", (d, w) -> {
                    st.setNote(input.getText().toString().trim());
                    WidgetUpdater.updateAll(this);
                    refresh();
                })
                .setNeutralButton("Очистить", (d, w) -> {
                    st.setNote("");
                    WidgetUpdater.updateAll(this);
                    refresh();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    /** 1 урок / 2 урока / 5 уроков */
    static String plural(int n, String one, String few, String many) {
        int m10 = n % 10, m100 = n % 100;
        if (m10 == 1 && m100 != 11) return one;
        if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) return few;
        return many;
    }

    private static String cap(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
