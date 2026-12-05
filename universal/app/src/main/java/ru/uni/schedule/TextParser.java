package ru.uni.schedule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Разбор расписания из текста. Понимает несколько видов записи:
 *
 *   Пн 1 Математика каб.2
 *   Пн, 1, Математика, 2
 *   Понедельник 1 урок Математика
 *   Англ.яз (я)          — группа в скобках
 *   09:00-09:40          — звонок
 *
 * Разделители: пробел, табуляция, запятая, точка с запятой, «|».
 */
public final class TextParser {
    private TextParser() {}

    /** Результат разбора. */
    public static final class Result {
        /** "класс|день|урок" -> урок. */
        public final Map<String, MySchedule.Item> lessons = new LinkedHashMap<>();
        /** Звонки, если нашлись в тексте. */
        public int[][] bells;
        /** Классы, которые встретились. */
        public final List<Integer> grades = new ArrayList<>();
        /** Непонятные строки — показать человеку. */
        public final List<String> problems = new ArrayList<>();
        /** Максимальный номер урока. */
        public int maxLesson = 0;

        public boolean ok() { return !lessons.isEmpty(); }
    }

    /** Дни недели в разных написаниях. */
    private static final String[][] DAYS = {
            {"пн", "пон", "понедельник", "monday", "mon"},
            {"вт", "втор", "вторник", "tuesday", "tue"},
            {"ср", "сред", "среда", "wednesday", "wed"},
            {"чт", "чет", "четверг", "thursday", "thu"},
            {"пт", "пят", "пятница", "friday", "fri"},
            {"сб", "суб", "суббота", "saturday", "sat"},
    };

    /** Найти номер дня (1..6), 0 — не день. */
    public static int dayOf(String token) {
        String t = token.toLowerCase(Locale.ROOT).replace(".", "").trim();
        if (t.isEmpty()) return 0;
        for (int d = 0; d < DAYS.length; d++) {
            for (String form : DAYS[d]) {
                if (t.equals(form)) return d + 1;
            }
        }
        return 0;
    }

    /**
     * Разобрать текст. grade — класс, если он не указан в тексте.
     * Если в тексте есть «5 класс», берётся он.
     */
    public static Result parse(String text, int grade) {
        Result r = new Result();
        if (text == null) return r;

        String[] lines = text.split("\\r?\\n");
        int curDay = 0;
        int curGrade = grade;
        int curLesson = 0;

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) continue;


            // звонок: 09:00-09:40 или 9:00 - 9:40 (10)
            int[][] bell = tryBell(line);
            if (bell != null) {
                if (r.bells == null) r.bells = new int[lines.length][3];
                r.bells = appendBell(r.bells, bell[0]);
                continue;
            }

            // заголовок класса: "5 класс" или "Класс 5"
            int g = tryGradeHeader(line);
            if (g > 0) { curGrade = g; curDay = 0; curLesson = 0; addGrade(r, g); continue; }

            // строка — только день недели
            String[] toks = split(line);
            if (toks.length == 1) {
                int d = dayOf(toks[0]);
                if (d > 0) { curDay = d; curLesson = 0; continue; }
            }

            // основная запись: день [номер] предмет [кабинет] [(группа)]
            ParsedLine p = parseLine(toks, curDay, curLesson);
            if (p == null) {
                r.problems.add(raw);
                continue;
            }
            if (p.day > 0) curDay = p.day;
            boolean explicitNumber = p.number > 0;
            if (explicitNumber) { curLesson = p.number; }
            else { curLesson = curLesson + 1; p.number = curLesson; }

            if (curDay == 0) { r.problems.add(raw); continue; }
            // Уроком считаем только строку с признаком структуры:
            // день недели, номер урока или явный кабинет. Иначе — мусор.
            boolean structured = p.day > 0 || explicitNumber || !p.cab.isEmpty();
            if (!structured) { r.problems.add(raw); continue; }
            if (p.subject.isEmpty()) { r.problems.add(raw); continue; }

            addGrade(r, curGrade);
            String key = MySchedule.key(curGrade, curDay, p.number);
            r.lessons.put(key, new MySchedule.Item(p.subject, p.cab, p.group));
            if (p.number > r.maxLesson) r.maxLesson = p.number;
        }
        return r;
    }

    /**
     * Разбор строки таблицы: колонки через табуляцию/точку с запятой.
     * Порядок колонок угадываем: день, номер, предмет, кабинет.
     */
    private static ParsedTable parseTable(String raw, int curDay, int curGrade, int curLesson, Result r) {
        String[] cols = raw.split("[\t;]");
        List<String> c = new ArrayList<>();
        for (String s : cols) {
            String t = s.trim();
            if (!t.isEmpty()) c.add(t);
        }
        if (c.isEmpty()) return null;

        ParsedTable pt = new ParsedTable();
        int i = 0;

        int d = dayOf(c.get(0));
        if (d > 0) { pt.day = d; i = 1; }
        else pt.day = curDay;

        // класс в первой колонке?
        if (i < c.size()) {
            int g = tryGradeHeader(c.get(i));
            if (g > 0) { pt.grade = g; i++; addGrade(r, g); }
            else pt.grade = curGrade;
        } else pt.grade = curGrade;

        // номер урока
        if (i < c.size() && c.get(i).replace(".", "").matches("\\d{1,2}")) {
            int n = Integer.parseInt(c.get(i).replace(".", ""));
            if (n >= 1 && n <= 12) { pt.number = n; i++; }
        }
        if (pt.number == 0) pt.number = curLesson + 1;

        if (i >= c.size()) return null;

        String subject = c.get(i++);
        String cab = "";
        // остальные колонки — кабинет и группа
        String group = "";
        for (; i < c.size(); i++) {
            String t = c.get(i);
            String lt = t.toLowerCase(Locale.ROOT);
            java.util.regex.Matcher gm = java.util.regex.Pattern.compile("^\\(\\s*([няnaya])\\s*\\)$").matcher(lt);
            if (gm.find()) { group = ("я".equals(gm.group(1)) || "ya".equals(gm.group(1))) ? "ya" : "n"; continue; }
            if (cab.isEmpty() && t.matches("[0-9a-zA-Zа-яА-Я/.-]{1,6}")) { cab = t; continue; }
            subject = subject + " " + t;
        }

        if (pt.day == 0 || subject.isEmpty()) return null;
        addGrade(r, pt.grade > 0 ? pt.grade : curGrade);
        String key = MySchedule.key(pt.grade > 0 ? pt.grade : curGrade, pt.day, pt.number);
        r.lessons.put(key, new MySchedule.Item(subject, cab, group));
        if (pt.number > r.maxLesson) r.maxLesson = pt.number;
        return pt;
    }

    private static final class ParsedTable {
        int day, grade, number;
    }

    /** Разобрать одну строку. */
    private static ParsedLine parseLine(String[] toks, int knownDay, int knownLesson) {
        if (toks.length == 0) return null;
        ParsedLine p = new ParsedLine();
        int i = 0;

        int d = dayOf(toks[0]);
        if (d > 0) { p.day = d; i = 1; }

        // номер урока: 1..12
        if (i < toks.length) {
            String t = toks[i].replace(".", "").replace(")", "").trim();
            if (t.matches("\\d{1,2}")) {
                int n = Integer.parseInt(t);
                if (n >= 1 && n <= 12) { p.number = n; i++; }
            }
        }

        // дальше — предмет и кабинет
        StringBuilder subj = new StringBuilder();
        for (; i < toks.length; i++) {
            String t = toks[i];
            String lt = t.toLowerCase(Locale.ROOT);

            // группа в скобках
            java.util.regex.Matcher gm = java.util.regex.Pattern
                    .compile("\\(\\s*([няnaya])\\s*\\)").matcher(lt);
            if (gm.find()) {
                String g = gm.group(1);
                p.group = ("я".equals(g) || "ya".equals(g) || "a".equals(g)) ? "ya" : "n";
                continue;
            }

            // кабинет: "каб.2", "каб 2", "к.2"
            java.util.regex.Matcher cm = java.util.regex.Pattern
                    .compile("^(?:каб\\.?|к\\.?)\\s*([0-9a-zа-я/]+)$").matcher(lt);
            if (cm.find()) { p.cab = cm.group(1); continue; }
            if (lt.equals("каб") || lt.equals("каб.") || lt.equals("каб.2")) continue;

            // слово "урок"
            if (lt.equals("урок") || lt.equals("ур.")) continue;

            // голое число/код после предмета = кабинет (вставка из таблицы)
            if (p.cab.isEmpty() && subj.length() > 0
                    && t.matches("[0-9MМ]{1,3}|[Сс]/[Зз]|[А-ЯA-Z]\\.?[0-9]?")) {
                p.cab = t;
                continue;
            }

            if (subj.length() > 0) subj.append(' ');
            subj.append(t);
        }

        p.subject = subj.toString().trim();
        // если предмет пустой, а кабинет похож на предмет — вернём
        if (p.subject.isEmpty() && p.cab != null) { p.subject = p.cab; p.cab = ""; }
        return p;
    }

    private static final class ParsedLine {
        int day, number;
        String subject = "", cab = "", group = "";
    }

    /** Разбить строку на токены с учётом табуляции и запятых. */
    private static String[] split(String line) {
        String s = line.replace('\t', ' ')
                .replace(";", " ")
                .replace("|", " ")
                .replace(",", " ");
        // скобки не разделяем
        String[] parts = s.trim().split("\\s{1,}");
        List<String> out = new ArrayList<>();
        StringBuilder buf = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (p.startsWith("(") && !p.endsWith(")")) { buf.append(p); continue; }
            if (buf.length() > 0) { buf.append(p); out.add(buf.toString()); buf.setLength(0); continue; }
            out.add(p);
        }
        if (buf.length() > 0) out.add(buf.toString());
        return out.toArray(new String[0]);
    }

    /** Звонок в строке: 09:00-09:40 или 9.00-9.40. */
    private static int[][] tryBell(String line) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d{1,2})[:.](\\d{2})\\s*[-–—]\\s*(\\d{1,2})[:.](\\d{2})")
                .matcher(line);
        if (!m.find()) return null;
        int from = Integer.parseInt(m.group(1)) * 60 + Integer.parseInt(m.group(2));
        int to = Integer.parseInt(m.group(3)) * 60 + Integer.parseInt(m.group(4));
        if (to <= from) return null;
        int[][] out = {{from, to, 0}};
        return out;
    }

    private static int[][] appendBell(int[][] arr, int[] bell) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i][0] == 0) {
                arr[i] = bell;
                // перемена = разрыв до следующего
                if (i > 0) arr[i - 1][2] = arr[i][0] - arr[i - 1][1];
                return arr;
            }
        }
        return arr;
    }

    /** «5 класс», «класс 5», «5А» -> 5. */
    private static int tryGradeHeader(String line) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?i)^(?:класс\\s*)?(\\d{1,2})\\s*(?:класс|кл\\.?)?[а-яa-z]?$")
                .matcher(line.trim());
        if (!m.find()) return 0;
        int g = Integer.parseInt(m.group(1));
        return (g >= 1 && g <= 11) ? g : 0;
    }

    private static void addGrade(Result r, int g) {
        if (g > 0 && !r.grades.contains(g)) r.grades.add(g);
    }
}
