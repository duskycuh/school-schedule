package ru.school.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

/** Расписание на завтра (или на следующий учебный день в пятницу). */
public class TomorrowActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = dp(20);
        Calendar c = Calendar.getInstance();
        int iso = c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY ? 7 : c.get(Calendar.DAY_OF_WEEK) - 1;
        int dow;
        String label;
        if (iso >= 5) { dow = 1; label = "Понедельник"; }
        else { dow = iso + 1; label = Timetable.DAY_NAMES[dow]; }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText(label);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        LessonLookup lk = Data.lookup(this);
        int count = 0;
        for (int n = 1; n <= Timetable.breaksLength(); n++) if (lk.get(dow, n) != null) count++;

        TextView sub = new TextView(this);
        sub.setText(count + " уроков");
        sub.setTextSize(13);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(2), 0, dp(18));
        root.addView(sub);

        for (int n = 1; n <= Timetable.breaksLength(); n++) {
            Timetable.Lesson l = lk.get(dow, n);
            if (l == null) continue;
            root.addView(row(n, l));
        }

        ScrollView sc = new ScrollView(this);
        sc.addView(root);
        setContentView(sc);
    }

    private LinearLayout row(int n, Timetable.Lesson l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setBackground(Shapes.cardSmall(this));
        int p = dp(14);
        row.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        TextView num = new TextView(this);
        num.setText(String.valueOf(n));
        num.setTextSize(16);
        num.setTextColor(col(R.color.dim));
        num.setWidth(dp(28));
        row.addView(num);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(mid, mlp);

        TextView subj = new TextView(this);
        subj.setText(l.title());
        subj.setTextSize(16);
        subj.setTextColor(col(R.color.text));
        mid.addView(subj);

        TextView meta = new TextView(this);
        String m = Timetable.hm(Timetable.lessonStart(n)) + "–" + Timetable.hm(Timetable.lessonEnd(n));
        if (l.cab != null && !l.cab.isEmpty()) m += " · каб. " + l.cab;
        if (l.overridden) m += " · замена";
        meta.setText(m);
        meta.setTextSize(12);
        meta.setTextColor(col(R.color.faint));
        mid.addView(meta);
        return row;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
