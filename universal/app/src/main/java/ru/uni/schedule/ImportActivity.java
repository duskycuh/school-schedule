package ru.uni.schedule;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

/** Загрузка своего расписания: вставил текст → проверил таблицу → сохранил. */
public class ImportActivity extends BaseActivity {



    private EditText input;
    private LinearLayout preview;
    private TextView status;
    private int grade = 5;
    private static final int REQ_FILE = 1001;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = dp(16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(24));
        root.setBackgroundColor(col(R.color.bg));

        TextView title = new TextView(this);
        title.setText("Своё расписание");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(col(R.color.text));
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Вставь расписание текстом — по строке на урок.\n\n"
                + "Пн 1 Математика каб.2\n"
                + "Пн 2 Русский яз.\n"
                + "Вт 1 Физика каб.7\n\n"
                + "Можно вставлять из Excel: Пн ⇥ 1 ⇥ Математика ⇥ 2\n"
                + "Группа — в скобках: Англ.яз (я)\n"
                + "Класс — заголовком: 5 класс");
        hint.setTextSize(12);
        hint.setLineSpacing(dp(2), 1f);
        hint.setTextColor(col(R.color.dim));
        hint.setPadding(0, dp(8), 0, dp(12));
        root.addView(hint);

        // выбор класса по умолчанию
        LinearLayout gradeRow = new LinearLayout(this);
        gradeRow.setOrientation(LinearLayout.HORIZONTAL);
        gradeRow.setGravity(Gravity.CENTER_VERTICAL);
        gradeRow.setPadding(0, 0, 0, dp(8));
        root.addView(gradeRow);

        TextView gl = new TextView(this);
        gl.setText("Класс: ");
        gl.setTextSize(13);
        gl.setTextColor(col(R.color.dim));
        gradeRow.addView(gl);

        final TextView gradeVal = new TextView(this);
        gradeVal.setText(String.valueOf(grade));
        gradeVal.setTextSize(16);
        gradeVal.setTypeface(Typeface.DEFAULT_BOLD);
        gradeVal.setTextColor(col(R.color.text));
        gradeVal.setPadding(dp(6), 0, dp(12), 0);
        gradeRow.addView(gradeVal);

        TextView minus = new TextView(this);
        minus.setText("−");
        minus.setTextSize(20);
        minus.setTextColor(col(R.color.text));
        minus.setPadding(dp(14), 0, dp(14), 0);
        gradeRow.addView(minus);

        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextSize(20);
        plus.setTextColor(col(R.color.text));
        plus.setPadding(dp(14), 0, dp(14), 0);
        gradeRow.addView(plus);

        minus.setOnClickListener(v -> {
            if (grade > 1) { grade--; gradeVal.setText(String.valueOf(grade)); parseNow(); }
        });
        plus.setOnClickListener(v -> {
            if (grade < 11) { grade++; gradeVal.setText(String.valueOf(grade)); parseNow(); }
        });

        input = new EditText(this);
        input.setHint("Пн 1 Математика каб.2");
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setTextSize(14);
        input.setTextColor(col(R.color.text));
        input.setHintTextColor(col(R.color.faint));
        input.setBackground(Shapes.cardSmall(this));
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        input.setMinLines(6);
        input.setGravity(Gravity.TOP | Gravity.START);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(180));
        root.addView(input, ilp);

        // быстрые способы: файл и буфер обмена
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(10);
        root.addView(tools, tlp);

        TextView fromFile = new TextView(this);
        fromFile.setText("Открыть файл");
        fromFile.setTextSize(12);
        fromFile.setGravity(Gravity.CENTER);
        fromFile.setBackground(Shapes.pill(this, false));
        fromFile.setTextColor(col(R.color.text));
        fromFile.setPadding(0, dp(12), 0, dp(12));
        tools.addView(fromFile, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        fromFile.setOnClickListener(v -> pickFile());

        TextView fromClip = new TextView(this);
        fromClip.setText("Вставить из буфера");
        fromClip.setTextSize(12);
        fromClip.setGravity(Gravity.CENTER);
        fromClip.setBackground(Shapes.pill(this, false));
        fromClip.setTextColor(col(R.color.text));
        fromClip.setPadding(0, dp(12), 0, dp(12));
        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp2.leftMargin = dp(8);
        tools.addView(fromClip, clp2);
        fromClip.setOnClickListener(v -> pasteClipboard());

        TextView fromPhoto = new TextView(this);
        fromPhoto.setText("У меня фото");
        fromPhoto.setTextSize(12);
        fromPhoto.setGravity(Gravity.CENTER);
        fromPhoto.setBackground(Shapes.pill(this, false));
        fromPhoto.setTextColor(col(R.color.text));
        fromPhoto.setPadding(0, dp(12), 0, dp(12));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        plp.leftMargin = dp(8);
        tools.addView(fromPhoto, plp);
        fromPhoto.setOnClickListener(v -> showPromptHelp());

        status = new TextView(this);
        status.setTextSize(12);
        status.setTextColor(col(R.color.dim));
        status.setPadding(0, dp(10), 0, dp(8));
        root.addView(status);

        preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.VERTICAL);
        root.addView(preview);

        Button save = new Button(this);
        save.setText("Сохранить расписание");
        save.setAllCaps(false);
        save.setTextSize(16);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setBackground(Shapes.pill(this, true));
        save.setTextColor(col(R.color.text));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        slp.topMargin = dp(18);
        root.addView(save, slp);
        save.setOnClickListener(v -> saveAll());

        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) { parseNow(); }
        });

        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(col(R.color.bg));
        sc.addView(root);
        setContentView(sc);
        parseNow();
    }

    private void parseNow() {
        String text = input.getText().toString();
        TextParser.Result r = TextParser.parse(text, grade);
        preview.removeAllViews();

        if (!r.ok()) {
            status.setText("Пока ничего не распознано");
            return;
        }

        status.setText("Распознано уроков: " + r.lessons.size()
                + (r.problems.isEmpty() ? "" : " · непонятных строк: " + r.problems.size()));

        // предпросмотр по дням
        for (int d = 1; d <= 6; d++) {
            StringBuilder sb = new StringBuilder();
            for (int n = 1; n <= Math.max(r.maxLesson, 1); n++) {
                MySchedule.Item it = null;
                for (Map.Entry<String, MySchedule.Item> e : r.lessons.entrySet()) {
                    String[] p = e.getKey().split("\\|");
                    if (p.length == 3 && Integer.parseInt(p[1]) == d && Integer.parseInt(p[2]) == n) {
                        it = e.getValue();
                    }
                }
                if (it == null) continue;
                sb.append(n).append(". ").append(it.subject);
                if (it.cab != null && !it.cab.isEmpty()) sb.append(" · ").append(it.cab);
                if (it.group != null && !it.group.isEmpty()) sb.append(" · ").append(it.group);
                sb.append('\n');
            }
            if (sb.length() == 0) continue;
            preview.addView(dayCard(named(d), sb.toString().trim()));
        }

        if (!r.problems.isEmpty()) {
            TextView p = new TextView(this);
            p.setText("Не понял:\n" + String.join("\n", r.problems.subList(0, Math.min(3, r.problems.size()))));
            p.setTextSize(11);
            p.setTextColor(col(R.color.warn));
            p.setPadding(0, dp(8), 0, 0);
            preview.addView(p);
        }
    }

    private static String named(int d) {
        String[] names = {"", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"};
        return d >= 1 && d <= 6 ? names[d] : "";
    }

    private LinearLayout dayCard(String day, String text) {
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
        t.setText(day.toUpperCase(java.util.Locale.ROOT));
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
        return c;
    }

    private void saveAll() {
        TextParser.Result r = TextParser.parse(input.getText().toString(), grade);
        if (!r.ok()) {
            android.widget.Toast.makeText(this, "Сначала распознай хотя бы один урок",
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        String json = Build.toJson(r, grade);
        MySchedule.save(this, json);
        Store st = new Store(this);
        st.setGrade(grade);
        st.setOnboarded(true);
        st.setMode(Store.MODE_STUDENT);
        Launch.main(this);
    }

    /** Открыть выбор файла: JSON от школы или CSV/текст. */
    private void pickFile() {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_FILE);
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Нет приложения для выбора файла",
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        if (data == null || data.getData() == null) return;

        if (req != REQ_FILE || res != RESULT_OK) return;
        String text = FileImport.read(this, data.getData());
        if (text == null || text.trim().isEmpty()) {
            android.widget.Toast.makeText(this, "Не смог прочитать файл", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        // JSON от школы сохраняем сразу целиком, текст — в поле
        if (FileImport.looksLikeJson(text)) {
            String json = FileImport.toJson(this, text, grade);
            if (json == null) {
                android.widget.Toast.makeText(this, "Файл не похож на расписание",
                        android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            MySchedule.save(this, json);
            Store st = new Store(this);
            st.setOnboarded(true);
            st.setMode(Store.MODE_STUDENT);
            android.widget.Toast.makeText(this, "Расписание загружено", android.widget.Toast.LENGTH_SHORT).show();
            Launch.main(this);
            return;
        }
        input.setText(text);
        android.widget.Toast.makeText(this, "Файл прочитан — проверь результат",
                android.widget.Toast.LENGTH_SHORT).show();
    }

    /**
     * Фото распознавать в приложении не умеем — показываем готовый промпт,
     * человек отправляет его нейросети вместе с фото и вставляет ответ.
     */
    private void showPromptHelp() {
        final String prompt = readPrompt();
        new android.app.AlertDialog.Builder(this)
                .setTitle("Распознать фото")
                .setMessage("1. Открой любую нейросеть (ChatGPT, Gemini, DeepSeek)\n"
                        + "2. Прикрепи фото расписания\n"
                        + "3. Вставь промпт ниже и отправь\n"
                        + "4. Скопируй ответ и вставь его сюда")
                .setPositiveButton("Скопировать промпт", (d, w) -> {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("Промпт", prompt));
                        android.widget.Toast.makeText(this, "Промпт скопирован",
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Показать промпт", (d, w) -> showPromptText(prompt))
                .setNegativeButton("Закрыть", null)
                .show();
    }

    /** Прочитать промпт из ресурса. */
    private String readPrompt() {
        try (java.io.InputStream in = getResources().openRawResource(R.raw.prompt)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } catch (Exception e) {
            return "Перепиши расписание с фото строками: Пн 1 Математика каб.2";
        }
    }

    private void showPromptText(String prompt) {
        TextView tv = new TextView(this);
        tv.setText(prompt);
        tv.setTextSize(12);
        tv.setTextIsSelectable(true);
        tv.setTextColor(col(R.color.text));
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        int p = dp(16);
        tv.setPadding(p, p, p, p);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Промпт")
                .setView(sv)
                .setPositiveButton("Скопировать", (d, w) -> {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(
                            android.content.ClipData.newPlainText("Промпт", prompt));
                })
                .setNegativeButton("Закрыть", null)
                .show();
    }

    /** Вставить текст из буфера обмена. */
    private void pasteClipboard() {
        android.content.ClipboardManager cm =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) {
            android.widget.Toast.makeText(this, "Буфер пуст", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        android.content.ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        CharSequence t = clip.getItemAt(0).coerceToText(this);
        if (t == null || t.length() == 0) {
            android.widget.Toast.makeText(this, "В буфере нет текста", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        input.setText(t.toString());
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
