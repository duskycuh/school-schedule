package ru.uni.schedule;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Хранилище: выбранный класс и группа, замены, напоминания.
 * Недельное расписание зашито в {@link Timetable}, но при желании пользователь
 * может сохранить свою копию — тогда она перекрывает зашитую.
 */
public final class Store {
    private static final String P = "schedule";

    private final SharedPreferences sp;

    public Store(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(P, Context.MODE_PRIVATE);
    }

    // Безопасное чтение: если в настройках лежит значение не того типа
    // (старая версия, ручная правка, сбой записи) — берём значение по умолчанию,
    // а не роняем приложение на старте.
    private int i(String key, int def) {
        try { return sp.getInt(key, def); }
        catch (ClassCastException e) {
            Object v = sp.getAll().get(key);
            if (v instanceof String) {
                try { return Integer.parseInt(((String) v).trim()); } catch (NumberFormatException ignored) { }
            }
            if (v instanceof Boolean) return ((Boolean) v) ? 1 : 0;
            return def;
        }
    }

    private String s(String key, String def) {
        try { return sp.getString(key, def); }
        catch (ClassCastException e) {
            Object v = sp.getAll().get(key);
            return v == null ? def : String.valueOf(v);
        }
    }

    private boolean bo(String key, boolean def) {
        try { return sp.getBoolean(key, def); }
        catch (ClassCastException e) {
            Object v = sp.getAll().get(key);
            if (v instanceof Integer) return ((Integer) v) != 0;
            if (v instanceof String) return "true".equalsIgnoreCase(((String) v).trim()) || "1".equals(((String) v).trim());
            return def;
        }
    }

    // ---------- класс и группа ----------
    public int grade() {
        int g = i("grade", 0);
        return (g >= 0 && g <= 11) ? g : 0;
    }
    public void setGrade(int g) { sp.edit().putInt("grade", g).commit(); }
    public boolean configured() { return grade() >= 1 && grade() <= 11; }

    public String group() {
        String g = s("group", "x");
        return "ya".equals(g) ? "ya" : "A";
    }
    public void setGroup(String g) { sp.edit().putString("group", g).commit(); }

    public boolean subgroupRequired() { return Timetable.hasGroups(grade()); }

    // ---------- режим ----------
    public static final int MODE_STUDENT = 0;
    public static final int MODE_TEACHER = 1;

    public int mode() { return i("mode", MODE_STUDENT) == MODE_TEACHER ? MODE_TEACHER : MODE_STUDENT; }
    public void setMode(int m) { sp.edit().putInt("mode", m).commit(); }

    /** Прошёл ли пользователь первый выбор роли (ученик/учитель). */
    public boolean onboarded() { return bo("onboarded", false); }
    public void setOnboarded(boolean b) { sp.edit().putBoolean("onboarded", b).commit(); }

    /**
     * Нужен ли первый запуск. Старые версии не писали onboarded, поэтому считаем,
     * что человек уже прошёл выбор, если у него есть класс или уроки учителя.
     */
    public boolean needsOnboarding() {
        return !onboarded() && !configured() && teaching().isEmpty();
    }

    /**
     * Что ведёт учитель: набор ключей "класс|предмет".
     * Выбор делается галочками по списку, повторяется при смене режима не спрашивая.
     */
    public java.util.Set<String> teaching() {
        java.util.Set<String> out = new java.util.HashSet<>();
        String raw = s("teaching", "");
        if (raw.isEmpty()) return out;
        for (String part : raw.split(";")) if (!part.isEmpty()) out.add(part);
        return out;
    }

    public void setTeaching(java.util.Set<String> set) {
        StringBuilder sb = new StringBuilder();
        for (String k : set) { if (sb.length() > 0) sb.append(';'); sb.append(k); }
        sp.edit().putString("teaching", sb.toString()).commit();
    }

    public boolean isTeaching(int grade, String subject) {
        return teaching().contains(grade + "|" + subject);
    }

    // ---------- неделя (верхняя/нижняя) ----------
    /** true — верхняя неделя. */
    public boolean weekUpper() { return bo("weekUpper", true); }
    public void setWeekUpper(boolean up) { sp.edit().putBoolean("weekUpper", up).commit(); }

    // ---------- тема ----------
    public int theme() { int t = i("theme", Colors.DARK); return (t >= 0 && t <= 3) ? t : Colors.DARK; }
    public void setTheme(int t) { sp.edit().putInt("theme", t).commit(); }

    // ---------- заметки ----------
    public String note() { return s("note", ""); }
    public void setNote(String n) { sp.edit().putString("note", n == null ? "" : n).commit(); }

    // ---------- длительность урока ----------
    public int lessonMinutes() { int m = i("lessonMin", Timetable.MODE_40); return m == Timetable.MODE_30 ? Timetable.MODE_30 : Timetable.MODE_40; }
    public void setLessonMinutes(int m) { sp.edit().putInt("lessonMin", m == Timetable.MODE_30 ? Timetable.MODE_30 : Timetable.MODE_40).commit(); }

    // ---------- напоминание ----------
    public int remindMinutes() { int m = i("remind", 10); return (m >= 0 && m <= 60) ? m : 10; }
    public void setRemindMinutes(int m) { sp.edit().putInt("remind", m).commit(); }
    public boolean remindOn() { return bo("remindOn", true); }
    public void setRemindOn(boolean b) { sp.edit().putBoolean("remindOn", b).commit(); }

    // ---------- замены: one-off правки на текущую неделю ----------
    public static String instKey(int grade, String group, int dow, int n) {
        return grade + "|" + group + "|" + dow + "|" + n;
    }

    /** Замещающие уроки {индекс -> урок}. Индекс = младший номер недели. */
    public Map<Integer, Timetable.Lesson> overrides(int grade, String group) {
        Map<Integer, Timetable.Lesson> out = new HashMap<>();
        String raw = sp.getString("ovr:" + grade + "|" + group, null);
        if (raw == null) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                int dow = o.getInt("d"), n = o.getInt("n");
                Timetable.Lesson l = new Timetable.Lesson(o.getString("s"));
                l.cab = o.optString("c", "");
                if (!o.optBoolean("groupEmpty", false)) l.groups = o.optString("g", "");
                l.subject = o.optString("s", "");
                l.custom = o.optString("t", "");
                l.overridden = true;
                out.put(Timetable.index(dow, n), l);
            }
        } catch (JSONException ignored) { }
        return out;
    }

    /** Пустые клетки из-за замены («урока не будет»). */
    public java.util.Set<Integer> empties(int grade, String group) {
        java.util.Set<Integer> out = new java.util.HashSet<>();
        String raw = sp.getString("emp:" + grade + "|" + group, null);
        if (raw == null) return out;
        for (String part : raw.split(",")) {
            if (part.isEmpty()) continue;
            try { out.add(Integer.parseInt(part)); } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    public void putEmpty(int grade, String group, int dow, int n) {
        java.util.Set<Integer> e = empties(grade, group);
        e.add(Timetable.index(dow, n));
        // саму замену убираем, чтобы не путаться
        java.util.Map<Integer, Timetable.Lesson> ovr = overrides(grade, group);
        ovr.remove(Timetable.index(dow, n));
        writeOverrides(grade, group, ovr);
        writeEmpties(grade, group, e);
    }

    public void clearEmpty(int grade, String group, int dow, int n) {
        java.util.Set<Integer> e = empties(grade, group);
        e.remove(Timetable.index(dow, n));
        writeEmpties(grade, group, e);
    }

    private void writeEmpties(int grade, String group, java.util.Set<Integer> e) {
        StringBuilder sb = new StringBuilder();
        for (Integer i : e) { if (sb.length() > 0) sb.append(','); sb.append(i); }
        sp.edit().putString("emp:" + grade + "|" + group, sb.toString()).commit();
    }

    /** Замены: урок на (день, номер) или null чтобы снять замену. */
    public void putOverride(int grade, String group, int dow, int n, Timetable.Lesson lesson) {
        Map<Integer, Timetable.Lesson> cur = overrides(grade, group);
        int idx = Timetable.index(dow, n);
        if (lesson == null) {
            cur.remove(idx);
            clearEmpty(grade, group, dow, n);
        } else {
            lesson.overridden = true;
            cur.put(idx, lesson);
        }
        writeOverrides(grade, group, cur);
    }

    private void writeOverrides(int grade, String group, Map<Integer, Timetable.Lesson> map) {
        JSONArray arr = new JSONArray();
        for (Map.Entry<Integer, Timetable.Lesson> e : map.entrySet()) {
            int[] dn = Timetable.unindex(e.getKey());
            JSONObject o = new JSONObject();
            try {
                o.put("d", dn[0]);
                o.put("n", dn[1]);
                o.put("s", e.getValue().subject);
                o.put("t", e.getValue().custom == null ? "" : e.getValue().custom);
                o.put("c", e.getValue().cab);
                o.put("g", e.getValue().groups == null ? "" : e.getValue().groups);
                o.put("groupEmpty", e.getValue().groups == null);
            } catch (JSONException ignored) { }
            arr.put(o);
        }
        sp.edit().putString("ovr:" + grade + "|" + group, arr.toString()).commit();
    }

    public boolean hasOverride(int grade, String group, int dow, int n) {
        return overrides(grade, group).containsKey(Timetable.index(dow, n));
    }

    public int overrideCount(int grade, String group) {
        return overrides(grade, group).size();
    }

    public void clearOverrides(int grade, String group) {
        sp.edit().remove("ovr:" + grade + "|" + group).commit();
        sp.edit().remove("emp:" + grade + "|" + group).commit();
    }

    // ---------- пользовательская копия табеля ----------
    public boolean hasCustomTable() { return bo("custom", false); }
    public void setCustomTable(boolean b) { sp.edit().putBoolean("custom", b).commit(); }

    /** Все замены по текущему классу, уже применённые к неделе. */
    public Set<String> overrideLabelSet() {
        Set<String> out = new HashSet<>();
        for (Map.Entry<Integer, Timetable.Lesson> e : overrides(grade(), group()).entrySet()) {
            int[] dn = Timetable.unindex(e.getKey());
            out.add(instKey(grade(), group(), dn[0], dn[1]));
        }
        for (Integer idx : empties(grade(), group())) {
            int[] dn = Timetable.unindex(idx);
            out.add(instKey(grade(), group(), dn[0], dn[1]));
        }
        return out;
    }

    public List<String> overrideList() {
        return new ArrayList<>(overrideLabelSet());
    }

    /** Человекочитаемый список замен: "Пн, 2 урок — Физика (каб. 7)". */
    public List<String> overrideDescriptions() {
        List<String> out = new ArrayList<>();
        int g = grade();
        String grp = group();
        for (Map.Entry<Integer, Timetable.Lesson> e : overrides(g, grp).entrySet()) {
            int[] dn = Timetable.unindex(e.getKey());
            Timetable.Lesson l = e.getValue();
            StringBuilder sb = new StringBuilder();
            sb.append(Timetable.DAY_SHORT[dn[0]]).append(", ").append(dn[1]).append(" урок — ")
              .append(l.title());
            if (l.cab != null && !l.cab.isEmpty()) sb.append(" (каб. ").append(l.cab).append(')');
            out.add(sb.toString());
        }
        for (Integer idx : empties(g, grp)) {
            int[] dn = Timetable.unindex(idx);
            out.add(Timetable.DAY_SHORT[dn[0]] + ", " + dn[1] + " урок — урок убран");
        }
        java.util.Collections.sort(out);
        return out;
    }

    /** Полный сброс: класс, группа, тема, режим, замены, заметки — всё в исходное. */
    public void resetAll() {
        sp.edit().clear().commit();
    }
}
