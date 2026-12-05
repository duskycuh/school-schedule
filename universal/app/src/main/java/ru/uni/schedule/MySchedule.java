package ru.uni.schedule;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Своё расписание, которое человек загрузил сам.
 * Хранится в одном JSON: название школы, звонки, недели (верхняя/нижняя) и уроки.
 *
 * Формат:
 * {
 *   "school": "Школа №1",
 *   "bells": {"40": [[540,570,10], ...], "30": [[540,560,10], ...]},
 *   "grades": [5, 6],
 *   "weeks": { "upper": {"5|2|1": {"s":"Математика","c":"2","g":""} }, "lower": {...} },
 *   "hasSaturday": true,
 *   "maxLessons": 7
 * }
 */
public final class MySchedule {
    private MySchedule() {}

    /** Один урок: предмет, кабинет, группа ("" — все, "n", "ya"). */
    public static final class Item {
        public String subject;
        public String cab;
        public String group;

        public Item() {}
        public Item(String subject, String cab, String group) {
            this.subject = subject;
            this.cab = cab;
            this.group = group;
        }

        public String title() { return subject == null ? "" : subject; }
    }

    /** Неделя: "верхняя" и "нижняя". */
    public static final String UP = "upper";
    public static final String LOW = "lower";

    private static final String PREF = "myschedule";

    /** Сохранить целиком, перезаписав старое. */
    public static void save(Context ctx, String json) {
        ctx.getApplicationContext()
                .getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString("data", json).commit();
    }

    public static String raw(Context ctx) {
        return ctx.getApplicationContext()
                .getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString("data", "");
    }

    public static boolean exists(Context ctx) {
        String s = raw(ctx);
        return s != null && !s.trim().isEmpty();
    }

    public static void clear(Context ctx) {
        ctx.getApplicationContext()
                .getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().remove("data").commit();
    }

    /** Разбор JSON в модель. При любой ошибке — null, без падения. */
    public static Data parse(Context ctx) {
        String s = raw(ctx);
        if (s == null || s.trim().isEmpty()) return null;
        try {
            return parseJson(s);
        } catch (Exception e) {
            return null;
        }
    }

    public static Data parseJson(String s) throws JSONException {
        JSONObject o = new JSONObject(s);
        Data d = new Data();
        d.school = o.optString("school", "");
        d.hasSaturday = o.optBoolean("hasSaturday", false);
        d.maxLessons = Math.max(1, o.optInt("maxLessons", 7));
        d.bells40 = readBells(o.optJSONArray("bells40"));
        d.bells30 = readBells(o.optJSONArray("bells30"));

        JSONArray grades = o.optJSONArray("grades");
        if (grades != null) {
            for (int i = 0; i < grades.length(); i++) d.grades.add(grades.getInt(i));
        }

        readWeek(o.optJSONObject("upper"), d.upper);
        readWeek(o.optJSONObject("lower"), d.lower);

        // если недели нет — считаем, что она совпадает с другой
        if (d.lower.isEmpty()) d.lower.putAll(d.upper);
        if (d.upper.isEmpty()) d.upper.putAll(d.lower);

        // если звонков по 30 минут нет — берём сорокаминутные
        if (d.bells30 == null) d.bells30 = d.bells40;
        if (d.bells40 == null) return null;

        // максимальное число уроков — по факту
        d.maxLessons = Math.max(d.maxLessons, detectMax(d));
        return d;
    }

    private static void readWeek(JSONObject week, Map<String, Item> into) {
        if (week == null) return;
        JSONArray names = week.names();
        if (names == null) return;
        for (int i = 0; i < names.length(); i++) {
            String key = names.optString(i);
            JSONObject v = week.optJSONObject(key);
            if (v == null) continue;
            Item it = new Item(v.optString("s", ""), v.optString("c", ""), v.optString("g", ""));
            if (it.subject.isEmpty()) continue;
            into.put(key, it);
        }
    }

    private static int[][] readBells(JSONArray arr) {
        if (arr == null || arr.length() == 0) return null;
        int[][] out = new int[arr.length()][3];
        for (int i = 0; i < arr.length(); i++) {
            JSONArray r = arr.optJSONArray(i);
            if (r == null || r.length() < 2) return null;
            out[i][0] = r.optInt(0, 0);
            out[i][1] = r.optInt(1, 0);
            out[i][2] = r.optInt(2, 0);
        }
        return out;
    }

    /** Самое большое число уроков, встречающееся в данных. */
    private static int detectMax(Data d) {
        int max = 0;
        for (String k : d.upper.keySet()) max = Math.max(max, lessonOf(k) + 1);
        for (String k : d.lower.keySet()) max = Math.max(max, lessonOf(k) + 1);
        return max;
    }

    /** Ключ "класс|день|урок" -> номер урока (1-based). */
    public static int lessonOf(String key) {
        String[] p = key.split("\\|");
        if (p.length != 3) return 0;
        try { return Integer.parseInt(p[2]); } catch (NumberFormatException e) { return 0; }
    }

    public static String key(int grade, int dow, int n) {
        return grade + "|" + dow + "|" + n;
    }

    /** Разобранные данные расписания. */
    public static final class Data {
        public String school = "";
        public boolean hasSaturday;
        public int maxLessons = 7;
        public int[][] bells40;
        public int[][] bells30;
        public final List<Integer> grades = new ArrayList<>();
        public final Map<String, Item> upper = new LinkedHashMap<>();
        public final Map<String, Item> lower = new LinkedHashMap<>();

        public int[][] bells(boolean thirty) {
            int[][] b = thirty ? bells30 : bells40;
            return b == null ? bells40 : b;
        }

        public int lessonStart(boolean thirty, int n) {
            int[][] b = bells(thirty);
            return (n >= 1 && n <= b.length) ? b[n - 1][0] : 0;
        }

        public int lessonEnd(boolean thirty, int n) {
            int[][] b = bells(thirty);
            return (n >= 1 && n <= b.length) ? b[n - 1][1] : 0;
        }

        public int breakAfter(boolean thirty, int n) {
            int[][] b = bells(thirty);
            return (n >= 1 && n <= b.length) ? b[n - 1][2] : 0;
        }

        public int lessonCount() {
            int[][] b = bells(false);
            return b == null ? 0 : b.length;
        }

        /** Урок в конкретной клетке. week — UP или LOW. */
        public Item lesson(String week, int grade, int dow, int n, String group) {
            Map<String, Item> map = UP.equals(week) ? upper : lower;
            Item it = map.get(key(grade, dow, n));
            if (it == null) return null;
            if (it.group != null && !it.group.isEmpty()) {
                // урок только для одной группы
                if (!it.group.equals(group)) return null;
            }
            return it;
        }

        public int lastLesson(String week, int grade, int dow, String group) {
            Map<String, Item> map = UP.equals(week) ? upper : lower;
            int last = 0;
            for (int n = 1; n <= maxLessons; n++) {
                Item it = map.get(key(grade, dow, n));
                if (it == null) continue;
                if (it.group != null && !it.group.isEmpty() && !it.group.equals(group)) continue;
                last = n;
            }
            return last;
        }

        /** Список классов для выбора. */
        public List<Integer> gradeList() {
            if (!grades.isEmpty()) return grades;
            // если не заданы явно — собрать из уроков
            java.util.LinkedHashSet<Integer> set = new java.util.LinkedHashSet<>();
            for (String k : upper.keySet()) {
                String[] p = k.split("\\|");
                if (p.length == 3) {
                    try { set.add(Integer.parseInt(p[0])); } catch (NumberFormatException ignored) { }
                }
            }
            List<Integer> out = new ArrayList<>(set);
            java.util.Collections.sort(out);
            return out;
        }
    }
}
