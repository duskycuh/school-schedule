package ru.school.schedule;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

/** Выбор класса и группы при первом запуске (или смене). */
public class SetupActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final Store st = new Store(this);
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Какой у тебя класс?");
        title.setTextSize(24);
        title.setTextColor(col(R.color.text));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Это спросим один раз. Потом можно поменять в настройках.");
        sub.setTextSize(14);
        sub.setTextColor(col(R.color.dim));
        sub.setPadding(0, dp(6), 0, dp(20));
        root.addView(sub);

        final Spinner grade = new Spinner(this);
        String[] grades = new String[11];
        for (int i = 0; i < 11; i++) grades[i] = (i + 1) + " класс";
        grade.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, grades));
        if (st.configured()) grade.setSelection(st.grade() - 1);
        root.addView(grade);

        TextView gl = new TextView(this);
        gl.setText("Группа по английскому (только 5–7 классы)");
        gl.setTextSize(13);
        gl.setTextColor(col(R.color.dim));
        gl.setPadding(0, dp(18), 0, dp(6));
        root.addView(gl);

        final RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton na = new RadioButton(this);
        na.setText("н");
        na.setId(1);
        RadioButton ya = new RadioButton(this);
        ya.setText("я");
        ya.setId(2);
        rg.addView(na);
        rg.addView(ya);
        if ("ya".equals(st.group())) ya.setChecked(true); else na.setChecked(true);
        root.addView(rg);

        Button save = new Button(this);
        save.setText("Готово");
        save.setBackground(getDrawable(R.drawable.btn));
        save.setTextColor(col(R.color.accent));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(28);
        root.addView(save, lp);

        save.setOnClickListener(v -> {
            st.setGrade(grade.getSelectedItemPosition() + 1);
            st.setGroup(rg.getCheckedRadioButtonId() == 2 ? "ya" : "A");
            if (rg.getCheckedRadioButtonId() == 0) st.setGroup("A");
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });

        setContentView(root);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
