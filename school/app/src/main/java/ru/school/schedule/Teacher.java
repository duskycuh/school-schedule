package ru.school.schedule;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Режим учителя: он отмечает, какие уроки ведёт (класс + предмет),
 * а мы находим все его уроки по всей школе.
 */
public final class Teacher {
    private Teacher() {}

    /** Одна пара (класс, предмет) — строка в списке выбора. */
    public static final class Option {
        public int grade;
        public String subject;
        public String title;

        Option(int grade, String subject) {
            this.grade = grade;
            this.subject = subject;
            this.title = grade + " класс — " + Subjects.name(subject);
        }

        public String key() { return grade + "|" + subject; }
    }

    /** Все пары (класс, предмет), которые встречаются в табеле — для списка с галочками. */
    public static List<Option> options() {
        List<Option> out = new ArrayList<>();
        for (int g = 1; g <= 11; g++) {
            java.util.LinkedHashSet<String> subs = new java.util.LinkedHashSet<>();
            for (int d = 1; d <= 5; d++) {
                for (int n = 1; n <= Timetable.breaksLength(); n++) {
                    // берём без учёта группы: учитель может вести одну из групп
                    Timetable.Lesson l = Timetable.lesson(g, "A", d, n, null);
                    if (l == null) l = Timetable.lesson(g, "ya", d, n, null);
                    if (l != null && l.subject != null) subs.add(l.subject);
                }
            }
            for (String sub : subs) out.add(new Option(g, sub));
        }
        return out;
    }

    /** Один урок учителя: день, номер, класс, предмет, кабинет, группа. */
    public static final class Slot {
        public int dow;
        public int number;
        public int grade;
        public String subject;
        public String cab;
        public String groups;
        public boolean conflict;

        public String where() {
            StringBuilder sb = new StringBuilder();
            sb.append(grade).append(" класс");
            if (cab != null && !cab.isEmpty()) sb.append(" · каб. ").append(cab);
            return sb.toString();
        }
    }

    /** Номер урока (5 класс, математика) -> ключ. */
    private static String key(int grade, String subject) { return grade + "|" + subject; }

    /** Все уроки учителя за неделю, по возрастанию дня и номера. */
    public static List<Slot> week(Context ctx) {
        Store st = new Store(ctx);
        Set<String> teach = st.teaching();
        List<Slot> out = new ArrayList<>();
        if (teach.isEmpty()) return out;
        Timetable.setLessonMinutes(st.lessonMinutes());

        for (int d = 1; d <= 5; d++) {
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                for (String k : teach) {
                    String[] parts = k.split("\\|");
                    if (parts.length != 2) continue;
                    int g;
                    try { g = Integer.parseInt(parts[0]); } catch (NumberFormatException e) { continue; }
                    String subj = parts[1];
                    for (String grp : new String[]{"A", "ya"}) {
                        Timetable.Lesson l = Timetable.lesson(g, grp, d, n, null);
                        if (l == null || l.subject == null) continue;
                        if (!l.subject.equals(subj)) continue;
                        Slot s = new Slot();
                        s.dow = d;
                        s.number = n;
                        s.grade = g;
                        s.subject = l.subject;
                        s.cab = l.cab;
                        s.groups = l.groups;
                        out.add(s);
                        break; // одну клетку не дублируем
                    }
                }
            }
        }
        markConflicts(out);
        return out;
    }

    /** В одну клетку времени два разных класса — физически не успеть. */
    private static void markConflicts(List<Slot> list) {
        for (int i = 0; i < list.size(); i++) {
            for (int j = i + 1; j < list.size(); j++) {
                Slot a = list.get(i), b = list.get(j);
                if (a.dow == b.dow && a.number == b.number) {
                    a.conflict = true;
                    b.conflict = true;
                }
            }
        }
    }

    /** Уроки сегодня, по порядку. */
    public static List<Slot> today(Context ctx) {
        List<Slot> out = new ArrayList<>();
        int dow = Replace.todayDow();
        for (Slot s : week(ctx)) if (s.dow == dow) out.add(s);
        return out;
    }

    /** Сколько уроков в неделю по каждому классу — для сводки нагрузки. */
    public static java.util.Map<Integer, Integer> load(Context ctx) {
        java.util.Map<Integer, Integer> m = new java.util.LinkedHashMap<>();
        for (Slot s : week(ctx)) {
            Integer cur = m.get(s.grade);
            m.put(s.grade, cur == null ? 1 : cur + 1);
        }
        return m;
    }

    /** То же, но по произвольному выбору — для предпросмотра до сохранения. */
    public static java.util.Map<Integer, Integer> load(Context ctx, Set<String> teach) {
        java.util.Map<Integer, Integer> m = new java.util.LinkedHashMap<>();
        if (teach == null || teach.isEmpty()) return m;
        Timetable.setLessonMinutes(new Store(ctx).lessonMinutes());
        for (int d = 1; d <= 5; d++) {
            for (int n = 1; n <= Timetable.breaksLength(); n++) {
                for (String k : teach) {
                    String[] parts = k.split("\\|");
                    if (parts.length != 2) continue;
                    int g;
                    try { g = Integer.parseInt(parts[0]); } catch (NumberFormatException e) { continue; }
                    String subj = parts[1];
                    boolean hit = false;
                    for (String grp : new String[]{"A", "ya"}) {
                        Timetable.Lesson l = Timetable.lesson(g, grp, d, n, null);
                        if (l != null && l.subject != null && l.subject.equals(subj)) { hit = true; break; }
                    }
                    if (hit) {
                        Integer cur = m.get(g);
                        m.put(g, cur == null ? 1 : cur + 1);
                        break;
                    }
                }
            }
        }
        return m;
    }

    /**
     * Ближайший урок учителя начиная с текущей минуты.
     * Сначала ищем сегодня по возрастанию номера, потом следующие будни.
     */
    public static Slot next(Context ctx) {
        int nowMin = Data.state(ctx).nowMin;
        int dow = Replace.todayDow();
        List<Slot> all = week(ctx);
        if (all.isEmpty()) return null;

        Slot best = null;
        for (Slot s : all) {
            if (s.dow != dow) continue;
            int start = Timetable.lessonStart(s.number);
            int end = Timetable.lessonEnd(s.number);
            boolean relevant = start > nowMin || (nowMin >= start && nowMin < end);
            if (!relevant) continue;
            if (best == null || Timetable.lessonStart(s.number) < Timetable.lessonStart(best.number)) best = s;
        }
        if (best != null) return best;

        // следующий будний день, в котором есть урок
        for (int shift = 1; shift <= 7; shift++) {
            int d = ((dow - 1 + shift) % 5) + 1;
            Slot first = null;
            for (Slot s : all) {
                if (s.dow != d) continue;
                if (first == null || Timetable.lessonStart(s.number) < Timetable.lessonStart(first.number)) first = s;
            }
            if (first != null) return first;
        }
        return null;
    }
}
