package ru.school.schedule;

import java.util.LinkedHashMap;
import java.util.Map;

/** Справочник предметов и сокращённые названия для мелких шрифтов. */
public final class Subjects {
    private Subjects() {}

    /** Полные названия: ключ латиницей -> подпись. */
    public static final Map<String, String> NAMES = new LinkedHashMap<>();
    /** Короткие подписи для сетки недели. */
    private static final Map<String, String> SHORT = new LinkedHashMap<>();

    private static void put(String key, String name, String shortName) {
        NAMES.put(key, name);
        SHORT.put(key, shortName);
    }

    static {
        put("math", "Математика", "Матем.");
        put("algebra", "Алгебра", "Алг.");
        put("geometry", "Геометрия", "Геом.");
        put("rus", "Русский яз.", "Рус. яз.");
        put("lit", "Литература", "Лит-ра");
        put("read", "Чтение", "Чтение");
        put("world", "Окруж. мир", "Окр. мир");
        put("bio", "Биология", "Биол.");
        put("geo", "География", "Геогр.");
        put("hist", "История", "Истор.");
        put("soc", "Обществознание", "Обществ.");
        put("phys", "Физика", "Физика");
        put("chem", "Химия", "Химия");
        put("inf", "Информатика", "Информ.");
        put("eng", "Англ. язык", "Англ. яз.");
        put("pe", "Физкультура", "Физ-ра");
        put("trud", "Труд", "Труд");
        put("izo", "ИЗО", "ИЗО");
        put("music", "Музыка", "Музыка");
        put("obzh", "ОБЖ", "ОБЖ");
        put("orkse", "ОРКСЭ", "ОРКСЭ");
        put("chess", "Шахматы", "Шахматы");
        put("proj", "Индивид. проект", "Проект");
        put("probio", "Пр. биология", "Пр. биол.");
        put("pmath", "Пр. математика", "Пр. матем.");
        put("pchem", "Практ. химия", "Пр. хим.");
        put("probzh", "Практ. ОБЖ", "Пр. ОБЖ");
        put("stat", "Вер. и статист.", "Вер. и ст.");
        put("vmirlit", "В мире литературы", "В мире лит.");
        put("chel", "Человек и общ.", "Чел. и общ.");
        put("other", "Другое", "Другое");
    }

    public static String name(String key) {
        String s = NAMES.get(key);
        return s == null ? key : s;
    }

    public static String shortName(String key) {
        String s = SHORT.get(key);
        return s == null ? key : s;
    }

    /** Ключи для спиннера выбора предмета. */
    public static String[] keys() {
        return NAMES.keySet().toArray(new String[0]);
    }

    public static String[] labels() {
        return NAMES.values().toArray(new String[0]);
    }
}
