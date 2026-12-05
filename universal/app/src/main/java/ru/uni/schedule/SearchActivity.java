package ru.uni.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Поиск предмета по всей неделе: «во сколько у меня география». */
public class SearchActivity extends BaseActivity {

    private LinearLayout results;
    private LessonLookup lk;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        lk = Data.lookup(this);
        int pad = dp(18);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Поиск по неделе");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        final EditText input = new EditText(this);
        input.setHint("Например: география");
        input.setTextSize(16);
        input.setTextColor(col(R.color.text));
        input.setHintTextColor(col(R.color.faint));
        input.setSingleLine();
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = dp(10);
        root.addView(input, ilp);

        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(14);
        root.addView(results, rlp);

        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable e) { update(e.toString()); }
        });
        update("");

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
        input.requestFocus();
    }

    private void update(String query) {
        results.removeAllViews();
        String q = query.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.isEmpty()) {
            hint("Печатай предмет или кабинет — например «геометрия» или «каб 2».");
            return;
        }
        // «каб 2», «к.2», «каб. М» — ищем по кабинету
        String cabQuery = null;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?:каб\\.?|к\\.?)\\s*([0-9a-zа-я/]+)").matcher(q);
        if (m.find()) cabQuery = m.group(1);

        int found = 0;
        for (int d = 1; d <= Src.lastDay(this); d++) {
            StringBuilder dayHits = new StringBuilder();
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                Timetable.Lesson l = lk.get(d, n);
                if (l == null) continue;
                boolean match;
                if (cabQuery != null) {
                    match = l.cab != null && l.cab.toLowerCase(java.util.Locale.ROOT).contains(cabQuery);
                } else {
                    String name = l.title().toLowerCase(java.util.Locale.ROOT);
                    match = name.contains(q) || Replace.translit(name).contains(q);
                }
                if (!match) continue;
                found++;
                dayHits.append("· ").append(n).append("-й  ").append(Timetable.hm(Timetable.lessonStart(n)))
                        .append("–").append(Timetable.hm(Timetable.lessonEnd(n)))
                        .append("  ").append(l.title());
                if (l.cab != null && !l.cab.isEmpty()) dayHits.append("  каб. ").append(l.cab);
                dayHits.append('\n');
            }
            if (dayHits.length() > 0) results.addView(dayCard(Timetable.DAY_NAMES[d], dayHits.toString()));
        }
        if (found == 0) hint("Ничего не нашёл на этой неделе.");
    }

    private LinearLayout dayCard(String day, String text) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Shapes.cardSmall(this));
        int p = dp(14);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        c.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(day);
        t.setTextSize(11);
        t.setLetterSpacing(0.1f);
        t.setTextColor(col(R.color.faint));
        c.addView(t);

        TextView v = new TextView(this);
        v.setText(text.trim());
        v.setTextSize(14);
        v.setLineSpacing(dp(3), 1f);
        v.setTextColor(col(R.color.text));
        c.addView(v);
        return c;
    }

    private void hint(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(col(R.color.faint));
        results.addView(tv);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
