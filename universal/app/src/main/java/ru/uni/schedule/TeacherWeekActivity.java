package ru.uni.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/** Неделя учителя: только его уроки, по дням. */
public class TeacherWeekActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = dp(18);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(20));
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("МОЯ НЕДЕЛЯ");
        title.setTextSize(14);
        title.setLetterSpacing(0.1f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        List<Teacher.Slot> all = Teacher.week(this);
        int dow = Replace.todayDow();

        if (all.isEmpty()) {
            TextView e = new TextView(this);
            e.setText("Отметьте свои уроки в настройках.");
            e.setTextSize(13);
            e.setTextColor(col(R.color.faint));
            e.setPadding(0, dp(14), 0, 0);
            root.addView(e);
        }

        for (int d = 1; d <= Src.lastDay(this); d++) {
            StringBuilder sb = new StringBuilder();
            for (Teacher.Slot s : all) {
                if (s.dow != d) continue;
                sb.append(s.number).append("-й  ")
                  .append(Timetable.hm(Timetable.lessonStart(s.number))).append("–")
                  .append(Timetable.hm(Timetable.lessonEnd(s.number)))
                  .append("  ").append(s.grade).append(" кл.");
                if (s.cab != null && !s.cab.isEmpty()) sb.append(" · ").append(s.cab);
                if (s.conflict) sb.append("  ⚠");
                sb.append('\n');
            }
            if (sb.length() == 0) continue;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Shapes.cardSmall(this));
            int p = dp(14);
            card.setPadding(p, p, p, p);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = dp(8);
            root.addView(card, clp);

            TextView h = new TextView(this);
            h.setText(Timetable.DAY_NAMES[d].toUpperCase(Locale.ROOT) + (d == dow ? "  ·  СЕГОДНЯ" : ""));
            h.setTextSize(10);
            h.setLetterSpacing(0.1f);
            h.setTypeface(Typeface.DEFAULT_BOLD);
            h.setTextColor(d == dow ? col(R.color.text) : col(R.color.faint));
            card.addView(h);

            TextView v = new TextView(this);
            v.setText(sb.toString().trim());
            v.setTextSize(13.5f);
            v.setLineSpacing(dp(4), 1f);
            v.setTextColor(col(R.color.text));
            card.addView(v);
        }

        TextView hint = new TextView(this);
        hint.setText("⚠ — в одно время два класса, физически не успеть.");
        hint.setTextSize(11);
        hint.setTextColor(col(R.color.faint));
        hint.setPadding(0, dp(8), 0, 0);
        root.addView(hint);

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
