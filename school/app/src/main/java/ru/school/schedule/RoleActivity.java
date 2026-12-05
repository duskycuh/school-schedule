package ru.school.schedule;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Первый запуск: выбор роли — ученик или учитель. */
public class RoleActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = dp(22);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Кто вы?");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("От этого зависит, что покажет приложение.");
        sub.setTextSize(14);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(6), 0, dp(28));
        root.addView(sub);

        root.addView(roleCard("Ученик", "Своё расписание: класс, группа, замены", () -> {
            Store st = new Store(this);
            st.setMode(Store.MODE_STUDENT);
            st.setOnboarded(true);
            startActivity(new Intent(this, SetupActivity.class));
            finish();
        }));

        root.addView(roleCard("Учитель", "Свои уроки по всем классам и нагрузка", () -> {
            Store st = new Store(this);
            st.setMode(Store.MODE_TEACHER);
            st.setOnboarded(true);
            startActivity(new Intent(this, TeacherSetupActivity.class));
            finish();
        }));

        setContentView(root);
    }

    private LinearLayout roleCard(String name, String desc, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Shapes.card(this, true));
        int p = dp(20);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        card.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(name);
        t.setTextSize(22);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(col(R.color.text));
        card.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(13);
        d.setTextColor(col(R.color.dim));
        d.setPadding(0, dp(4), 0, 0);
        card.addView(d);

        card.setOnClickListener(v -> action.run());
        return card;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
