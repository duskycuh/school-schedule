package ru.uni.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/** Сетка всей недели: дни по горизонтали, уроки по вертикали. */
public class WeekActivity extends BaseActivity {

    private static final int CELL_W = 62;
    private static final int CELL_H = 62;
    private static final int NUM_W = 46;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store st = new Store(this);
        int grade = st.grade();
        String group = st.group();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(col(R.color.bg));
        root.setPadding(dp(16), dp(18), dp(16), dp(12));

        TextView title = new TextView(this);
        title.setText((grade + " КЛАСС" + (Timetable.hasGroups(grade) ? " · " + (group.equals("ya") ? "я" : "н") : ""))
                .toUpperCase(Locale.ROOT));
        title.setTextSize(14);
        title.setLetterSpacing(0.1f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Нажми на урок, чтобы заменить или убрать его.");
        hint.setTextSize(12);
        hint.setTextColor(col(R.color.faint));
        hint.setPadding(0, dp(4), 0, dp(14));
        root.addView(hint);

        int todayDow = Replace.todayDow();
        Day.State now = Data.state(this);
        LessonLookup lk = Data.lookup(this);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout numCol = new LinearLayout(this);
        numCol.setOrientation(LinearLayout.VERTICAL);
        TextView corner = new TextView(this);
        corner.setHeight(dp(38));
        numCol.addView(corner);
        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_VERTICAL);
            cell.setLayoutParams(new LinearLayout.LayoutParams(dp(NUM_W), dp(CELL_H)));
            TextView tv = new TextView(this);
            tv.setText(String.valueOf(n));
            tv.setTextSize(13);
            tv.setTextColor(col(R.color.dim));
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            cell.addView(tv);
            TextView time = new TextView(this);
            time.setText(Timetable.hm(Timetable.lessonStart(n)));
            time.setTextSize(9);
            time.setTextColor(col(R.color.faint));
            cell.addView(time);
            numCol.addView(cell);
        }
        grid.addView(numCol);

        for (int d = 1; d <= Src.lastDay(this); d++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            // считаем уроки этого дня, чтобы видеть загрузку
            int dayCount = 0;
            for (int n = 1; n <= Timetable.breaksLength(); n++) if (lk.get(d, n) != null) dayCount++;
            TextView head = new TextView(this);
            head.setText(Timetable.DAY_SHORT[d] + (dayCount > 0 ? "\n" + dayCount : ""));
            head.setTextSize(11);
            head.setGravity(Gravity.CENTER);
            head.setHeight(dp(38));
            head.setWidth(dp(CELL_W - 4));
            head.setLineSpacing(0, 0.9f);
            head.setTypeface(Typeface.DEFAULT_BOLD);
            head.setTextColor(d == todayDow ? col(R.color.text) : col(R.color.faint));
            if (d == todayDow) head.setBackground(Shapes.pill(this, true));
            col.addView(head);
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                final int fd = d, fn = n;
                Timetable.Lesson l = lk.get(d, n);
                TextView c = new TextView(this);
                c.setGravity(Gravity.CENTER);
                c.setTextSize(9.5f);
                c.setMaxLines(3);
                c.setPadding(dp(2), dp(2), dp(2), dp(2));
                boolean isNow = now.kind == Day.IN_CLASS && d == todayDow && n == now.curLesson;
                if (l == null) {
                    c.setText("");
                    c.setBackgroundColor(0x00000000);
                } else {
                    c.setText(l.shortTitle());
                    c.setBackground(Shapes.weekCell(this, isNow));
                    if (isNow) c.setTextColor(col(R.color.text));
                    else if (l.overridden) c.setTextColor(col(R.color.warn));
                    else c.setTextColor(col(R.color.dim));
                }
                c.setOnClickListener(v -> Replace.show(WeekActivity.this, fd, fn));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(CELL_W - 4), dp(CELL_H - 4));
                clp.topMargin = dp(4);
                col.addView(c, clp);
            }
            LinearLayout.LayoutParams colp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            colp.setMarginStart(dp(2));
            grid.addView(col, colp);
        }
        hs.addView(grid);
        root.addView(hs);

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
