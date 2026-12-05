package ru.school.schedule;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Быстрая правка урока: заменить предмет, кабинет или убрать урок на неделю. */
public final class Replace {
    private Replace() {}

    /** Открыть диалог замены для (день, номер). */
    public static void start(Activity a, int n) {
        int dow = todayDow();
        if (dow > 5) {
            Toast.makeText(a, "В субботу и воскресенье уроков нет", Toast.LENGTH_SHORT).show();
            return;
        }
        show(a, dow, n);
    }

    /** Из сетки недели: известен и день (для ученика — свой класс/группа). */
    public static void show(final Activity a, final int dow, final int n) {
        Store st = new Store(a);
        showFor(a, st.grade(), st.group(), dow, n);
    }

    /** То же, но с явным классом и группой — для учителя, который правит чужой урок. */
    public static void showFor(final Activity a, final int grade, final String group, final int dow, final int n) {
        final Store st = new Store(a);
        final Timetable.Lesson cur = Timetable.lesson(grade, group, dow, n, st.overrides(grade, group));

        String[] actions;
        if (cur == null) {
            actions = new String[]{"Поставить урок вместо пустой клетки"};
        } else {
            actions = new String[]{"Заменить предмет/кабинет", "Убрать урок", "Вернуть как в табеле"};
        }

        new AlertDialog.Builder(a)
                .setTitle(Timetable.DAY_NAMES[dow] + ", " + n + "-й урок"
                        + (cur != null ? ("\n" + cur.title()) : ""))
                .setItems(actions, (d, which) -> {
                    if (actions[which].startsWith("Убрать")) {
                        st.putEmpty(grade, group, dow, n);
                        done(a);
                    } else if (actions[which].startsWith("Вернуть")) {
                        st.putOverride(grade, group, dow, n, null);
                        done(a);
                    } else {
                        editDialog(a, dow, n, cur, st, grade, group);
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private static void editDialog(Activity a, final int dow, final int n,
                                   final Timetable.Lesson cur, final Store st,
                                   final int grade, final String group) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * a.getResources().getDisplayMetrics().density);
        box.setPadding(p, p, p, 0);

        final EditText subject = new EditText(a);
        subject.setHint("Предмет (например, Алгебра)");
        subject.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (cur != null) subject.setText(cur.title());
        box.addView(subject);

        final EditText cab = new EditText(a);
        cab.setHint("Кабинет (необязательно)");
        cab.setInputType(InputType.TYPE_CLASS_TEXT);
        if (cur != null && cur.cab != null) cab.setText(cur.cab);
        box.addView(cab);

        new AlertDialog.Builder(a)
                .setTitle("Заменить урок")
                .setView(box)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String sub = subject.getText().toString().trim();
                    if (sub.isEmpty()) { Toast.makeText(a, "Пустое название", Toast.LENGTH_SHORT).show(); return; }
                    String key = matchKey(sub);
                    Timetable.Lesson nl = new Timetable.Lesson(key, cab.getText().toString().trim(), null);
                    if ("other".equals(key)) nl.custom = sub; // неизвестный предмет — показываем как ввели
                    nl.overridden = true;
                    st.putOverride(grade, group, dow, n, nl);
                    st.clearEmpty(grade, group, dow, n);
                    done(a);
                })
                .setNeutralButton("Убрать урок", (d, w) -> {
                    st.putEmpty(grade, group, dow, n);
                    done(a);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    /** Сопоставить введённый текст с ключом предмета (по-русски или латиницей). */
    static String matchKey(String typed) {
        String t = typed.toLowerCase(java.util.Locale.ROOT).trim();
        for (String key : Subjects.keys()) {
            String n = Subjects.name(key).toLowerCase(java.util.Locale.ROOT);
            if (n.equals(t) || n.startsWith(t) || t.startsWith(n)) return key;
        }
        String lat = translit(t);
        // порядок важен: «физк» ловим раньше «физи», «информ» раньше прочего
        if (lat.contains("algebra")) return "algebra";
        if (lat.contains("geometr")) return "geometry";
        if (lat.contains("matem")) return "math";
        if (lat.contains("fizkul") || lat.contains("fiz-ra") || lat.contains("fizk")) return "pe";
        if (lat.contains("fizik") || lat.equals("fizika")) return "phys";
        if (lat.contains("xim") || lat.contains("him") || lat.contains("chem")) return "chem";
        if (lat.contains("angli") || lat.contains("angl") || lat.contains("engli")) return "eng";
        if (lat.contains("rus")) return "rus";
        if (lat.contains("liter") || lat.contains("lit-")) return "lit";
        if (lat.contains("istor")) return "hist";
        if (lat.contains("geograf") || lat.contains("geogr")) return "geo";
        if (lat.contains("biolog") || lat.contains("biol")) return "bio";
        if (lat.contains("informat") || lat.contains("inform")) return "inf";
        if (lat.contains("obshchestv") || lat.contains("obsh") || lat.contains("soc")) return "soc";
        if (lat.contains("obzh") || lat.contains("obzhr")) return "obzh";
        if (lat.contains("izo")) return "izo";
        if (lat.contains("muzyk") || lat.contains("muz")) return "music";
        if (lat.contains("trud")) return "trud";
        if (lat.contains("chten") || lat.contains("chit")) return "read";
        if (lat.contains("okruzh") || lat.contains("okruz")) return "world";
        return "other";
    }

    /** Русские буквы -> латиница, чтобы «Ximiya» и «Химия» понимались одинаково. */
    static String translit(String s) {
        StringBuilder sb = new StringBuilder();
        String[] ru = {"а","б","в","г","д","е","ё","ж","з","и","й","к","л","м","н","о","п","р","с","т","у","ф","х","ц","ч","ш","щ","ъ","ы","ь","э","ю","я"};
        String[] la = {"a","b","v","g","d","e","e","zh","z","i","y","k","l","m","n","o","p","r","s","t","u","f","x","c","ch","sh","shch","","y","","e","yu","ya"};
        for (char c : s.toCharArray()) {
            int i = java.util.Arrays.asList(ru).indexOf(String.valueOf(c));
            sb.append(i >= 0 ? la[i] : String.valueOf(c));
        }
        return sb.toString();
    }

    private static void done(Activity a) {
        Toast.makeText(a, "Готово", Toast.LENGTH_SHORT).show();
        WidgetUpdater.updateAll(a);
        AlarmReceiver.schedule(a);
        if (a instanceof MainActivity || a instanceof WeekActivity || a instanceof TeacherActivity) {
            a.recreate(); // перерисовать текущий экран
        } else {
            a.finish();
            a.startActivity(new Intent(a, WeekActivity.class));
        }
    }

    static int todayDow() {
        int d = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK);
        return d == java.util.Calendar.SUNDAY ? 7 : d - 1;
    }
}
