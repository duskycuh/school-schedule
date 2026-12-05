package ru.uni.schedule;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;

/** Сборка JSON расписания из разобранного текста (или из редактора). */
public final class Build {
    private Build() {}

    /** Превратить результат разбора в JSON для сохранения. */
    public static String toJson(TextParser.Result r, int defaultGrade) {
        try {
            JSONObject o = new JSONObject();
            o.put("school", "Моя школа");

            JSONArray grades = new JSONArray();
            if (r.grades.isEmpty()) grades.put(defaultGrade);
            else for (Integer g : r.grades) grades.put(g);
            o.put("grades", grades);

            // звонки: если в тексте нашлись — сохраняем, иначе стандартные
            JSONArray bells = bellsJson(r.bells != null ? r.bells : defaults());
            o.put("bells40", bells);
            o.put("bells30", bells);

            o.put("hasSaturday", hasSaturday(r));
            o.put("maxLessons", Math.max(r.maxLesson, 7));

            JSONObject upper = new JSONObject();
            for (Map.Entry<String, MySchedule.Item> e : r.lessons.entrySet()) {
                JSONObject it = new JSONObject();
                it.put("s", e.getValue().subject);
                it.put("c", e.getValue().cab == null ? "" : e.getValue().cab);
                it.put("g", e.getValue().group == null ? "" : e.getValue().group);
                upper.put(e.getKey(), it);
            }
            o.put("upper", upper);
            return o.toString();
        } catch (JSONException e) {
            return "";
        }
    }

    private static boolean hasSaturday(TextParser.Result r) {
        for (String k : r.lessons.keySet()) {
            String[] p = k.split("\\|");
            if (p.length == 3 && "6".equals(p[1])) return true;
        }
        return false;
    }

    /** Стандартные звонки, если человек их не дал. */
    public static int[][] defaults() {
        return new int[][]{
                {9 * 60, 9 * 60 + 40, 10},
                {9 * 60 + 50, 10 * 60 + 30, 15},
                {10 * 60 + 45, 11 * 60 + 25, 15},
                {11 * 60 + 40, 12 * 60 + 20, 10},
                {12 * 60 + 30, 13 * 60 + 10, 10},
                {13 * 60 + 20, 14 * 60, 5},
                {14 * 60 + 5, 14 * 60 + 45, 0},
        };
    }

    private static JSONArray bellsJson(int[][] b) throws JSONException {
        JSONArray arr = new JSONArray();
        for (int[] row : b) {
            JSONArray r = new JSONArray();
            r.put(row[0]);
            r.put(row[1]);
            r.put(row[2]);
            arr.put(r);
        }
        return arr;
    }
}
