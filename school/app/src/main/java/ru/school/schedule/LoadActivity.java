package ru.school.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Map;

/** Сводка нагрузки: сколько уроков в неделю по каждому классу. */
public class LoadActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = dp(18);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Нагрузка");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        Map<Integer, Integer> load = Teacher.load(this);
        int total = 0;
        for (int v : load.values()) total += v;

        TextView sub = new TextView(this);
        sub.setText(total + " " + MainActivity.plural(total, "урок", "урока", "уроков") + " в неделю · "
                + load.size() + " " + MainActivity.plural(load.size(), "класс", "класса", "классов"));
        sub.setTextSize(13);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(2), 0, dp(16));
        root.addView(sub);

        for (Map.Entry<Integer, Integer> e : load.entrySet()) {
            root.addView(row(e.getKey(), e.getValue(), total));
        }

        if (load.isEmpty()) {
            TextView e = new TextView(this);
            e.setText("Выберите свои уроки в настройках.");
            e.setTextSize(13);
            e.setTextColor(col(R.color.faint));
            root.addView(e);
        }

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
    }

    private LinearLayout row(int grade, int count, int total) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setBackground(Shapes.cardSmall(this));
        int p = dp(14);
        row.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        TextView g = new TextView(this);
        g.setText(grade + " класс");
        g.setTextSize(15);
        g.setTextColor(col(R.color.text));
        row.addView(g, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView c = new TextView(this);
        c.setText(count + " " + MainActivity.plural(count, "урок", "урока", "уроков"));
        c.setTextSize(13);
        c.setTextColor(col(R.color.dim));
        row.addView(c);
        return row;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
