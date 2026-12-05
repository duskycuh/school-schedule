package ru.uni.schedule;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Загрузка расписания из файла: JSON (готовый от школы) или CSV/текст.
 * Ходит и через выборник документов, и просто по пути.
 */
public final class FileImport {
    private FileImport() {}

    /** Прочитать файл как текст. null — если не получилось. */
    public static String read(Context ctx, Uri uri) {
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** Файл уже в формате приложения? */
    public static boolean looksLikeJson(String text) {
        if (text == null) return false;
        String t = text.trim();
        return t.startsWith("{") && t.contains("\"upper\"");
    }

    /**
     * Разобрать содержимое: JSON сохраняем как есть (перепроверив),
     * текст прогоняем через парсер.
     */
    public static String toJson(Context ctx, String text, int grade) {
        if (text == null) return null;
        if (looksLikeJson(text)) {
            // проверим, что парсится и содержит уроки
            try {
                MySchedule.Data d = MySchedule.parseJson(text);
                if (d != null && !d.upper.isEmpty()) return text;
            } catch (Exception ignored) { }
            return null;
        }
        // CSV/текст -> через парсер
        String cleaned = cleanCsv(text);
        TextParser.Result r = TextParser.parse(cleaned, grade);
        if (!r.ok()) return null;
        return Build.toJson(r, grade);
    }

    /** Убрать BOM, заменить «;» и «,» на табуляцию, если похоже на CSV. */
    private static String cleanCsv(String text) {
        String t = text.replace("\uFEFF", "");
        String[] lines = t.split("\\r?\\n");
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            // если в строке есть заголовок «День;Урок;Предмет;Кабинет» — пропускаем
            String low = line.toLowerCase(java.util.Locale.ROOT);
            if (low.contains("день") && low.contains("предмет")) continue;
            out.append(line).append('\n');
        }
        return out.toString();
    }
}
