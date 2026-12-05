package ru.school.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Таблица звонков: расписание перемен на будни. */
public class BellsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store store = new Store(this);
        Timetable.setLessonMinutes(store.lessonMinutes());
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Звонки");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Будни. Урок " + Timetable.lessonMinutes() + " минут.");
        sub.setTextSize(13);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(2), 0, dp(16));
        root.addView(sub);

        int now = Timetable.breaksLength();
        for (int n = 1; n <= now; n++) {
            root.addView(row(n));
        }

        ScrollView sc = new ScrollView(this);
        sc.addView(root);
        setContentView(sc);
    }

    private LinearLayout row(int n) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Shapes.cardSmall(this));
        int p = dp(14);
        row.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        TextView num = new TextView(this);
        num.setText(String.valueOf(n));
        num.setTextSize(18);
        num.setTypeface(Typeface.DEFAULT_BOLD);
        num.setTextColor(col(R.color.text));
        num.setWidth(dp(36));
        row.addView(num);

        TextView time = new TextView(this);
        time.setText(Timetable.hm(Timetable.lessonStart(n)) + " — " + Timetable.hm(Timetable.lessonEnd(n)));
        time.setTextSize(16);
        time.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(time, tlp);

        int brk = Timetable.breakAfter(n);
        if (brk > 0) {
            TextView b = new TextView(this);
            b.setText("перемена " + brk + " мин");
            b.setTextSize(12);
            b.setTextColor(col(R.color.dim));
            row.addView(b);
        }
        return row;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
