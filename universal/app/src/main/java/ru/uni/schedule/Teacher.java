package ru.uni.schedule;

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

    /** Все пары (класс, предмет) из загруженного расписания — для списка с галочками. */
    public static List<Option> options(android.content.Context ctx) {
        List<Option> out = new ArrayList<>();
        MySchedule.Data d = MySchedule.parse(ctx);
        if (d == null) return out;

        // проходим по всем клеткам всех недель и собираем «класс + предмет»
        for (MySchedule.Item it : d.upper.values()) {
            // ключ хранится отдельно, поэтому собираем через отдельный обход
        }
        java.util.LinkedHashMap<String, Option> map = new java.util.LinkedHashMap<>();

        collect(d.upper, map);
        collect(d.lower, map);

        List<Option> list = new ArrayList<>(map.values());
        list.sort((a, b) -> {
            if (a.grade != b.grade) return a.grade - b.grade;
            return a.subject.compareTo(b.subject);
        });
        return list;
    }

    private static void collect(java.util.Map<String, MySchedule.Item> week,
                                java.util.LinkedHashMap<String, Option> into) {
        for (java.util.Map.Entry<String, MySchedule.Item> e : week.entrySet()) {
            String[] p = e.getKey().split("\\|");
            if (p.length != 3) continue;
            int g;
            try { g = Integer.parseInt(p[0]); } catch (NumberFormatException ex) { continue; }
            String subj = e.getValue().subject;
            if (subj == null || subj.isEmpty()) continue;
            String k = g + "|" + subj;
            if (!into.containsKey(k)) into.put(k, new Option(g, subj));
        }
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

    /** Все уроки учителя за неделю — из загруженного расписания. */
    public static List<Slot> week(Context ctx) {
        List<Slot> out = new ArrayList<>();
        Store st = new Store(ctx);
        Set<String> teach = st.teaching();
        MySchedule.Data d = MySchedule.parse(ctx);
        if (teach.isEmpty() || d == null) return out;

        String wk = st.weekUpper() ? MySchedule.UP : MySchedule.LOW;
        int lastDay = d.hasSaturday ? 6 : 5;

        for (int day = 1; day <= lastDay; day++) {
            for (int n = 1; n <= d.maxLessons; n++) {
                for (String k : teach) {
                    String[] p = k.split("\\|");
                    if (p.length != 2) continue;
                    int g;
                    try { g = Integer.parseInt(p[0]); } catch (NumberFormatException e) { continue; }
                    String subj = p[1];

                    MySchedule.Item it = d.lesson(wk, g, day, n, "A");
                    if (it == null) it = d.lesson(wk, g, day, n, "ya");
                    if (it == null) continue;
                    if (!subj.equals(it.subject)) continue;

                    Slot s = new Slot();
                    s.dow = day;
                    s.number = n;
                    s.grade = g;
                    s.subject = it.subject;
                    s.cab = it.cab;
                    s.groups = it.group;
                    out.add(s);
                    break;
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
        for (int d = 1; d <= Src.lastDay(ctx); d++) {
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
