package ru.uni.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Что ведёт учитель: один сплошной список «предмет → классы с галочками».
 * Никаких переключений — всё видно сразу, галочка ставится и снимается одним касанием.
 */
public class TeacherSetupActivity extends BaseActivity {

    private Set<String> selected;
    private TextView summaryView;
    /** Строки классов по предмету — чтобы обновлять счётчик выбранного. */
    private final List<Runnable> refreshers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store st = new Store(this);
        selected = new HashSet<>(st.teaching());
        int pad = dp(18);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(26));
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Мои уроки");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Отметьте, что вы ведёте. Галочка ставится и снимается касанием.");
        sub.setTextSize(13);
        sub.setLineSpacing(dp(3), 1f);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(6), 0, dp(8));
        root.addView(sub);

        summaryView = new TextView(this);
        summaryView.setTextSize(12);
        summaryView.setTextColor(col(R.color.text));
        summaryView.setPadding(0, 0, 0, dp(14));
        root.addView(summaryView);

        // Группируем: предмет -> список классов, где он есть
        Map<String, List<Integer>> bySubject = subjectsWithGrades();
        for (Map.Entry<String, List<Integer>> e : bySubject.entrySet()) {
            root.addView(subjectHeader(e.getKey()));
            for (Integer g : e.getValue()) {
                root.addView(gradeRow(e.getKey(), g));
            }
        }

        Button save = new Button(this);
        save.setText("Сохранить");
        save.setAllCaps(false);
        save.setTextSize(16);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setBackground(Shapes.pill(this, true));
        save.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        slp.topMargin = dp(20);
        root.addView(save, slp);

        save.setOnClickListener(v -> {
            if (selected.isEmpty()) {
                android.widget.Toast.makeText(this, "Отметьте хотя бы один урок",
                        android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            Store s2 = new Store(this);
            s2.setTeaching(selected);
            s2.setMode(Store.MODE_TEACHER);
            s2.setOnboarded(true);
            Launch.main(this);
        });

        refreshAll();

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
    }

    /** Какие предметы встречаются и в каких классах — из загруженного расписания. */
    private Map<String, List<Integer>> subjectsWithGrades() {
        Map<String, List<Integer>> map = new LinkedHashMap<>();
        MySchedule.Data d = MySchedule.parse(this);
        if (d == null) return map;

        // собираем: предмет -> набор классов
        java.util.LinkedHashMap<String, java.util.TreeSet<Integer>> raw = new java.util.LinkedHashMap<>();
        collectSubjects(d.upper, raw);
        collectSubjects(d.lower, raw);

        for (Map.Entry<String, java.util.TreeSet<Integer>> e : raw.entrySet()) {
            map.put(e.getKey(), new ArrayList<>(e.getValue()));
        }
        return map;
    }

    private void collectSubjects(Map<String, MySchedule.Item> week,
                                 Map<String, java.util.TreeSet<Integer>> into) {
        for (Map.Entry<String, MySchedule.Item> e : week.entrySet()) {
            String[] p = e.getKey().split("\\|");
            if (p.length != 3) continue;
            int g;
            try { g = Integer.parseInt(p[0]); } catch (NumberFormatException ex) { continue; }
            String subj = e.getValue().subject;
            if (subj == null || subj.isEmpty()) continue;
            java.util.TreeSet<Integer> set = into.get(subj);
            if (set == null) { set = new java.util.TreeSet<>(); into.put(subj, set); }
            set.add(g);
        }
    }

    /** Сколько раз предмет стоит в неделе класса. */
    private int lessonCount(int grade, String subject) {
        MySchedule.Data d = MySchedule.parse(this);
        if (d == null) return 0;
        int c = 0;
        c += countIn(d.upper, grade, subject);
        c += countIn(d.lower, grade, subject);
        // если недели совпадают — не удваиваем
        if (d.upper.equals(d.lower)) c = countIn(d.upper, grade, subject);
        return c;
    }

    private int countIn(Map<String, MySchedule.Item> week, int grade, String subject) {
        int c = 0;
        for (Map.Entry<String, MySchedule.Item> e : week.entrySet()) {
            String[] p = e.getKey().split("\\|");
            if (p.length != 3) continue;
            try {
                if (Integer.parseInt(p[0]) != grade) continue;
            } catch (NumberFormatException ex) { continue; }
            if (subject.equals(e.getValue().subject)) c++;
        }
        return c;
    }

    private TextView subjectHeader(String subject) {
        TextView h = new TextView(this);
        h.setText(Subjects.name(subject).toUpperCase(java.util.Locale.ROOT));
        h.setTextSize(11);
        h.setLetterSpacing(0.12f);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setTextColor(col(R.color.faint));
        h.setPadding(0, dp(16), 0, dp(6));
        return h;
    }

    private LinearLayout gradeRow(final String subject, final int grade) {
        final String key = grade + "|" + subject;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Shapes.cardSmall(this));
        int p = dp(13);
        row.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        row.setLayoutParams(lp);

        final CheckBox cb = new CheckBox(this);
        cb.setChecked(selected.contains(key));
        cb.setButtonTintList(android.content.res.ColorStateList.valueOf(col(R.color.text)));
        row.addView(cb);

        TextView name = new TextView(this);
        name.setText(grade + " класс");
        name.setTextSize(15);
        name.setTextColor(col(R.color.text));
        name.setPadding(dp(4), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView cnt = new TextView(this);
        int lessons = lessonCount(grade, subject);
        cnt.setText(lessons == 0 ? "нет в расписании"
                : lessons + " " + MainActivity.plural(lessons, "урок", "урока", "уроков"));
        cnt.setTextSize(11);
        cnt.setTextColor(lessons == 0 ? col(R.color.warn) : col(R.color.faint));
        row.addView(cnt);

        cb.setOnCheckedChangeListener((b2, checked) -> {
            if (checked) selected.add(key); else selected.remove(key);
            refreshAll();
        });
        // тап по всей строке тоже переключает
        row.setOnClickListener(v -> cb.performClick());
        return row;
    }

    /** Сводка сверху: сколько всего и что выбрано. */
    private void refreshAll() {
        if (summaryView == null) return;
        int total = 0;
        for (Integer n : Teacher.load(this, selected).values()) total += n;

        if (selected.isEmpty()) {
            summaryView.setText("Пока ничего не выбрано");
            return;
        }
        summaryView.setText("Выбрано " + selected.size() + " · " + total
                + " " + MainActivity.plural(total, "урок", "урока", "уроков") + " в неделю");
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
