package ru.uni.schedule;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/** Настройки: класс, группа, напоминание, замены. */
public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store st = new Store(this);
        int pad = dp(20);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(28));
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Настройки");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        title.setPadding(0, 0, 0, dp(4));
        root.addView(title);

        TextView year = new TextView(this);
        year.setText("2026–2027 учебный год");
        year.setTextSize(12f);
        year.setTextColor(col(R.color.dim));
        year.setPadding(0, 0, 0, dp(16));
        root.addView(year);

        // --- режим: ученик или учитель ---
        LinearLayout blockMode = card();
        root.addView(blockMode);
        blockMode.addView(label("РЕЖИМ"));
        final Spinner modeSp = new Spinner(this);
        modeSp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Ученик", "Учитель"}));
        modeSp.setSelection(st.mode() == Store.MODE_TEACHER ? 1 : 0);
        blockMode.addView(modeSp);
        styleSpinner(modeSp);

        final TextView modeHint = new TextView(this);
        modeHint.setTextSize(11.5f);
        modeHint.setTextColor(col(R.color.faint));
        modeHint.setPadding(0, dp(6), 0, 0);
        blockMode.addView(modeHint);

        final TextView btnMyLessons = new TextView(this);
        btnMyLessons.setText("Выбрать мои уроки");
        btnMyLessons.setTextSize(13);
        btnMyLessons.setGravity(android.view.Gravity.CENTER);
        btnMyLessons.setBackground(Shapes.pill(this, false));
        btnMyLessons.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        mlp.topMargin = dp(10);
        blockMode.addView(btnMyLessons, mlp);
        btnMyLessons.setOnClickListener(v -> startActivity(new android.content.Intent(this, TeacherSetupActivity.class)));

        modeSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p0, View v, int pos, long id) {
                boolean teacher = pos == 1;
                modeHint.setText(teacher
                        ? "Показываем ваши уроки по всем классам."
                        : "Расписание для себя: класс, замены, напоминания.");
                btnMyLessons.setVisibility(teacher ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(AdapterView<?> p0) { }
        });
        modeHint.setText(st.mode() == Store.MODE_TEACHER
                ? "Показываем ваши уроки по всем классам."
                : "Расписание для себя: класс, замены, напоминания.");
        btnMyLessons.setVisibility(st.mode() == Store.MODE_TEACHER ? View.VISIBLE : View.GONE);

        // --- тема ---
        LinearLayout blockTheme = card();
        LinearLayout.LayoutParams thlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        thlp.topMargin = dp(12);
        root.addView(blockTheme, thlp);
        blockTheme.addView(label("ТЕМА ОФОРМЛЕНИЯ"));
        final Spinner theme = new Spinner(this);
        theme.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Тёмная", "Светлая", "Тёплая", "Как в системе"}));
        theme.setSelection(Math.max(0, Math.min(3, st.theme())));
        blockTheme.addView(theme);
        styleSpinner(theme);
        theme.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p0, View v, int pos, long id) {
                int old = st.theme();
                st.setTheme(pos);
                Colors.apply(SettingsActivity.this, pos);
                if (old != pos) {
                    // пересоздаём ВЕСЬ стек, иначе тема останется только на этом экране
                    Launch.main(SettingsActivity.this);
                }
            }
            @Override public void onNothingSelected(AdapterView<?> p0) { }
        });

        // --- неделя ---
        LinearLayout blockWeek = card();
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = dp(12);
        root.addView(blockWeek, wlp);
        blockWeek.addView(label("НЕДЕЛЯ"));
        final Spinner weekSp = new Spinner(this);
        weekSp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Верхняя", "Нижняя"}));
        weekSp.setSelection(st.weekUpper() ? 0 : 1);
        blockWeek.addView(weekSp);
        styleSpinner(weekSp);
        weekSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p0, View v, int pos, long id) {
                st.setWeekUpper(pos == 0);
            }
            @Override public void onNothingSelected(AdapterView<?> p0) { }
        });

        TextView changeSched = new TextView(this);
        changeSched.setText("Изменить расписание");
        changeSched.setTextSize(13);
        changeSched.setGravity(android.view.Gravity.CENTER);
        changeSched.setBackground(Shapes.pill(this, false));
        changeSched.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams cslp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        cslp.topMargin = dp(10);
        blockWeek.addView(changeSched, cslp);
        changeSched.setOnClickListener(v -> startActivity(new android.content.Intent(this, ImportActivity.class)));

        TextView editSched = new TextView(this);
        editSched.setText("Править уроки");
        editSched.setTextSize(13);
        editSched.setGravity(android.view.Gravity.CENTER);
        editSched.setBackground(Shapes.pill(this, false));
        editSched.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        elp.topMargin = dp(8);
        blockWeek.addView(editSched, elp);
        editSched.setOnClickListener(v -> startActivity(new android.content.Intent(this, EditActivity.class)));

        // --- класс и группа ---
        LinearLayout block = card();
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(12);
        root.addView(block, blp);
        block.addView(label("КЛАСС"));
        final Spinner grade = new Spinner(this);
        String[] grades = new String[11];
        for (int i = 0; i < 11; i++) grades[i] = (i + 1) + " класс";
        grade.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, grades));
        if (st.configured()) grade.setSelection(st.grade() - 1);
        block.addView(grade);
        styleSpinner(grade);

        block.addView(label("ГРУППА ПО АНГЛИЙСКОМУ (5–7 КЛАСС)"));
        final Spinner grp = new Spinner(this);
        grp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"н — первая группа", "я — вторая группа"}));
        grp.setSelection("ya".equals(st.group()) ? 1 : 0);
        block.addView(grp);
        styleSpinner(grp);

        // --- длительность урока ---
        LinearLayout blockDur = card();
        LinearLayout.LayoutParams bdlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bdlp.topMargin = dp(12);
        root.addView(blockDur, bdlp);
        blockDur.addView(label("ДЛИТЕЛЬНОСТЬ УРОКА"));
        final Spinner dur = new Spinner(this);
        dur.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"40 минут — обычное расписание", "30 минут — сокращённые уроки"}));
        dur.setSelection(st.lessonMinutes() == Timetable.MODE_30 ? 1 : 0);
        blockDur.addView(dur);
        styleSpinner(dur);
        final TextView durHint = new TextView(this);
        durHint.setTextSize(11.5f);
        durHint.setTextColor(col(R.color.faint));
        durHint.setPadding(0, dp(6), 0, 0);
        blockDur.addView(durHint);
        final Runnable updateHint = () -> {
            int mode = dur.getSelectedItemPosition() == 1 ? Timetable.MODE_30 : Timetable.MODE_40;
            Timetable.setLessonMinutes(mode);
            durHint.setText(mode == Timetable.MODE_30
                    ? "Звонки: 09:00–09:30, 09:40–10:10, 10:25–10:55, 11:10–11:40, 11:50–12:20, 12:30–13:00, 13:05–13:35"
                    : "Звонки: 09:00–09:40, 09:50–10:30, 10:45–11:25, 11:40–12:20, 12:30–13:10, 13:20–14:00, 14:05–14:45");
        };
        updateHint.run();
        dur.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) { updateHint.run(); }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        // --- напоминание ---
        LinearLayout block2 = card();
        LinearLayout.LayoutParams b2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        b2lp.topMargin = dp(12);
        root.addView(block2, b2lp);
        block2.addView(label("НАПОМИНАНИЕ ПЕРЕД УРОКОМ"));
        final Spinner rem = new Spinner(this);
        final int[] mins = {0, 5, 10, 15, 30};
        String[] labels = new String[mins.length];
        for (int i = 0; i < mins.length; i++) labels[i] = mins[i] == 0 ? "выключено" : ("за " + mins[i] + " минут");
        rem.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        int cur = st.remindOn() ? st.remindMinutes() : 0;
        int sel = 2;
        for (int i = 0; i < mins.length; i++) if (mins[i] == cur) sel = i;
        rem.setSelection(sel);
        block2.addView(rem);
        styleSpinner(rem);

        // --- замены ---
        LinearLayout block3 = card();
        LinearLayout.LayoutParams b3lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        b3lp.topMargin = dp(12);
        root.addView(block3, b3lp);
        block3.addView(label("ЗАМЕНЫ ЭТОЙ НЕДЕЛИ"));
        final TextView ovrList = new TextView(this);
        ovrList.setTextSize(12.5f);
        ovrList.setLineSpacing(dp(3), 1f);
        ovrList.setTextColor(col(R.color.dim));
        block3.addView(ovrList);
        refreshOverrides(st, ovrList);

        Button clear = new Button(this);
        clear.setText("Сбросить все замены");
        clear.setAllCaps(false);
        clear.setTextSize(14);
        clear.setBackground(Shapes.pill(this, false));
        clear.setTextColor(col(R.color.dim));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        clp.topMargin = dp(12);
        block3.addView(clear, clp);
        clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("Убрать все замены? Вернётся табель из школы.")
                .setPositiveButton("Сбросить", (d, w) -> {
                    st.clearOverrides(st.grade(), st.group());
                    refreshOverrides(st, ovrList);
                    WidgetUpdater.updateAll(this);
                    AlarmReceiver.schedule(this);
                })
                .setNegativeButton("Отмена", null).show());

        // --- сохранить ---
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
            st.setGrade(grade.getSelectedItemPosition() + 1);
            st.setGroup(grp.getSelectedItemPosition() == 1 ? "ya" : "A");
            int m = mins[rem.getSelectedItemPosition()];
            st.setRemindOn(m > 0);
            st.setRemindMinutes(m);
            st.setLessonMinutes(dur.getSelectedItemPosition() == 1 ? Timetable.MODE_30 : Timetable.MODE_40);
            st.setMode(modeSp.getSelectedItemPosition() == 1 ? Store.MODE_TEACHER : Store.MODE_STUDENT);
            Timetable.setLessonMinutes(st.lessonMinutes());
            AlarmReceiver.schedule(this);
            WidgetUpdater.updateAll(this);
            finish();
        });

        TextView hint = new TextView(this);
        hint.setText("Замены хранятся отдельно для каждого класса и группы, "
                + "сам табель не меняется.");
        hint.setTextSize(11.5f);
        hint.setTextColor(col(R.color.faint));
        hint.setPadding(0, dp(14), 0, 0);
        root.addView(hint);

        // сброс всех настроек
        Button resetAll = new Button(this);
        resetAll.setText("Сбросить все настройки");
        resetAll.setAllCaps(false);
        resetAll.setTextSize(14);
        resetAll.setTextColor(col(R.color.bad));
        resetAll.setBackground(Shapes.pill(this, false));
        LinearLayout.LayoutParams ralp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        ralp.topMargin = dp(16);
        root.addView(resetAll, ralp);
        resetAll.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Сбросить всё?")
                .setMessage("Класс, тема, замены, заметки и настройки учителя вернутся к исходным. Расписание школы останется.")
                .setPositiveButton("Сбросить", (d, w) -> {
                    st.resetAll();
                    AlarmReceiver.schedule(this);
                    Launch.main(this);
                })
                .setNegativeButton("Отмена", null)
                .show());

        // подпись автора — мелко, в самом низу
        TextView sign = new TextView(this);
        sign.setText("сделал dusky");
        sign.setTextSize(11f);
        sign.setLetterSpacing(0.18f);
        sign.setTextColor(col(R.color.faint));
        sign.setAlpha(0.75f);
        sign.setGravity(android.view.Gravity.CENTER);
        sign.setPadding(0, dp(26), 0, dp(6));
        root.addView(sign);

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Shapes.cardSmall(this));
        int p = dp(16);
        c.setPadding(p, p, p, p);
        return c;
    }

    private TextView label(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(10);
        tv.setLetterSpacing(0.12f);
        tv.setTextColor(col(R.color.faint));
        tv.setPadding(0, dp(4), 0, dp(2));
        return tv;
    }

    private void refreshOverrides(Store st, TextView tv) {
        List<String> l = st.overrideDescriptions();
        if (l.isEmpty()) {
            tv.setText("Нет замен — всё как в школе.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String k : l) sb.append("• ").append(k).append('\n');
        tv.setText(sb.toString().trim());
    }

    /** Spinner: в светлой теме системный цвет текста сливается с фоном. */
    private void styleSpinner(android.widget.Spinner sp) {
        try {
            java.lang.reflect.Field f = android.widget.Spinner.class.getDeclaredField("mPopup");
            f.setAccessible(true);
            Object popup = f.get(sp);
            if (popup instanceof android.widget.ListPopupWindow) {
                android.widget.ListPopupWindow lp = (android.widget.ListPopupWindow) popup;
                if (lp.getListView() != null) lp.getListView().setBackgroundColor(col(R.color.card));
            }
        } catch (Exception ignored) { }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
