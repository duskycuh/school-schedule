package ru.uni.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Редактор загруженного расписания: тап по клетке — изменить урок.
 * Неделя берётся текущая из настроек (верхняя/нижняя).
 */
public class EditActivity extends BaseActivity {

    private LinearLayout body;
    private int grade;
    private String week;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store st = new Store(this);
        grade = st.grade();
        week = st.weekUpper() ? MySchedule.UP : MySchedule.LOW;

        int pad = dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(24));
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Правка расписания");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        TextView sub = new TextView(this);
        MySchedule.Data d = MySchedule.parse(this);
        String gname = grade + " класс";
        sub.setText(gname + " · " + (MySchedule.UP.equals(week) ? "верхняя неделя" : "нижняя неделя")
                + "\nНажми на урок, чтобы изменить или убрать.");
        sub.setTextSize(12);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        root.addView(body);

        Button add = new Button(this);
        add.setText("Добавить урок");
        add.setAllCaps(false);
        add.setTextSize(15);
        add.setBackground(Shapes.pill(this, true));
        add.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        alp.topMargin = dp(14);
        root.addView(add, alp);
        add.setOnClickListener(v -> addLesson());

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
        render();
    }

    private void render() {
        body.removeAllViews();
        MySchedule.Data d = MySchedule.parse(this);
        if (d == null) {
            TextView e = new TextView(this);
            e.setText("Расписание пустое.");
            e.setTextSize(13);
            e.setTextColor(col(R.color.faint));
            body.addView(e);
            return;
        }
        int lastDay = d.hasSaturday ? 6 : 5;
        for (int day = 1; day <= lastDay; day++) {
            StringBuilder sb = new StringBuilder();
            boolean empty = true;
            for (int n = 1; n <= d.maxLessons; n++) {
                MySchedule.Item it = d.lesson(week, grade, day, n, "A");
                if (it == null) it = d.lesson(week, grade, day, n, "ya");
                if (it == null) continue;
                empty = false;
                sb.append(n).append(". ").append(it.subject);
                if (it.cab != null && !it.cab.isEmpty()) sb.append(" · ").append(it.cab);
                if (it.group != null && !it.group.isEmpty()) sb.append(" · ").append(it.group);
                sb.append('\n');
            }
            body.addView(dayCard(day, empty ? "—" : sb.toString().trim()));
        }
    }

    private LinearLayout dayCard(final int day, String text) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Shapes.cardSmall(this));
        int p = dp(12);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        c.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(Src.dayName(this, day).toUpperCase(java.util.Locale.ROOT));
        t.setTextSize(10);
        t.setLetterSpacing(0.1f);
        t.setTextColor(col(R.color.faint));
        c.addView(t);

        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(13);
        v.setLineSpacing(dp(3), 1f);
        v.setTextColor(col(R.color.text));
        c.addView(v);

        c.setOnClickListener(x -> pickLesson(day));
        return c;
    }

    /** Выбрать, какой урок дня править. */
    private void pickLesson(final int day) {
        MySchedule.Data d = MySchedule.parse(this);
        if (d == null) return;
        final int max = d.maxLessons;
        String[] items = new String[max + 1];
        for (int n = 1; n <= max; n++) {
            MySchedule.Item it = d.lesson(week, grade, day, n, "A");
            if (it == null) it = d.lesson(week, grade, day, n, "ya");
            items[n] = n + "-й урок" + (it == null ? " — пусто" : " — " + it.subject);
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(Src.dayName(this, day))
                .setItems(java.util.Arrays.copyOfRange(items, 1, items.length), (dlg, which) -> {
                    editLesson(day, which + 1);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    /** Изменить урок: предмет, кабинет. */
    private void editLesson(final int day, final int n) {
        MySchedule.Data d = MySchedule.parse(this);
        MySchedule.Item cur = d == null ? null : d.lesson(week, grade, day, n, "A");
        if (cur == null && d != null) cur = d.lesson(week, grade, day, n, "ya");

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        box.setPadding(p, p, p, 0);

        final android.widget.EditText subj = new android.widget.EditText(this);
        subj.setHint("Предмет");
        if (cur != null) subj.setText(cur.subject);
        box.addView(subj);

        final android.widget.EditText cab = new android.widget.EditText(this);
        cab.setHint("Кабинет");
        if (cur != null && cur.cab != null) cab.setText(cur.cab);
        box.addView(cab);

        final android.widget.EditText grp = new android.widget.EditText(this);
        grp.setHint("Группа: пусто / n / ya");
        if (cur != null && cur.group != null) grp.setText(cur.group);
        box.addView(grp);

        new android.app.AlertDialog.Builder(this)
                .setTitle(Src.dayName(this, day) + ", " + n + "-й урок")
                .setView(box)
                .setPositiveButton("Сохранить", (dlg, w) -> {
                    String s = subj.getText().toString().trim();
                    if (s.isEmpty()) s = "—";
                    setCell(day, n, s, cab.getText().toString().trim(), grp.getText().toString().trim());
                })
                .setNeutralButton("Убрать", (dlg, w) -> removeCell(day, n))
                .setNegativeButton("Отмена", null)
                .show();
    }

    /** Добавить урок: выбрать день и номер, дальше как обычно. */
    private void addLesson() {
        final String[] days = new String[6];
        int lastDay = Src.lastDay(this);
        for (int i = 1; i <= lastDay; i++) days[i - 1] = Src.dayName(this, i);
        new android.app.AlertDialog.Builder(this)
                .setTitle("В какой день?")
                .setItems(java.util.Arrays.copyOfRange(days, 0, lastDay), (dlg, w) -> {
                    final int day = w + 1;
                    final MySchedule.Data d = MySchedule.parse(this);
                    int max = d == null ? 7 : d.maxLessons;
                    String[] nums = new String[max];
                    for (int i = 1; i <= max; i++) nums[i - 1] = i + "-й урок";
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("Какой урок?")
                            .setItems(nums, (d2, w2) -> editLesson(day, w2 + 1))
                            .setNegativeButton("Отмена", null)
                            .show();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void setCell(int day, int n, String subject, String cab, String group) {
        MySchedule.Data d = MySchedule.parse(this);
        if (d == null) return;
        d.lesson(week, grade, day, n, "A"); // проверка существования не нужна
        String key = MySchedule.key(grade, day, n);

        // работаем с сырым JSON, чтобы не потерять остальные поля
        try {
            org.json.JSONObject root = new org.json.JSONObject(MySchedule.raw(this));
            org.json.JSONObject w = root.optJSONObject(week);
            if (w == null) { w = new org.json.JSONObject(); root.put(week, w); }
            // если недели были одинаковые — пишем в обе, чтобы отличие появилось осознанно
            for (String wk : new String[]{MySchedule.UP, MySchedule.LOW}) {
                org.json.JSONObject ww = root.optJSONObject(wk);
                if (ww == null) continue;
                if (!ww.has(key)) continue;
                // если есть в другой неделе — меняем только текущую
            }
            org.json.JSONObject item = new org.json.JSONObject();
            item.put("s", subject);
            item.put("c", cab);
            item.put("g", group);
            w.put(key, item);
            // обновляем maxLessons
            int max = root.optInt("maxLessons", 7);
            if (n > max) root.put("maxLessons", n);
            MySchedule.save(this, root.toString());
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Не смог сохранить", android.widget.Toast.LENGTH_SHORT).show();
        }
        render();
        WidgetUpdater.updateAll(this);
    }

    private void removeCell(int day, int n) {
        try {
            org.json.JSONObject root = new org.json.JSONObject(MySchedule.raw(this));
            org.json.JSONObject w = root.optJSONObject(week);
            if (w != null) w.remove(MySchedule.key(grade, day, n));
            MySchedule.save(this, root.toString());
        } catch (Exception ignored) { }
        render();
        WidgetUpdater.updateAll(this);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
