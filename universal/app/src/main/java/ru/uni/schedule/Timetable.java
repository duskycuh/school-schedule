package ru.uni.schedule;

/**
 * Расписание звонков и недельный табель.
 *
 * <p>Будни: 7 уроков, урок 40 минут. Перемена после 1-го — 10 мин, после 2-го и 3-го — 15,
 * после 4-го и 5-го — 10, после 6-го — 5. Суббота не показывается (по выбору пользователя).
 */
public final class Timetable {
    private Timetable() {}

    /** Названия дней, индекс 1..5 — пн..пт. */
    public static final String[] DAY_NAMES = {"", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
    public static final String[] DAY_SHORT = {"", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};

    /** Последний учебный день: 5 или 6, если в расписании есть суббота. */
    private static int lastStudyDay = 5;
    public static void setLastStudyDay(int d) { lastStudyDay = (d == 6) ? 6 : 5; }
    public static int lastStudyDay() { return lastStudyDay; }
    /** Есть ли группы н/я (в универсальной версии — если встретились пометки). */
    private static boolean groupsUsed = false;
    public static void setGroupsUsed(boolean v) { groupsUsed = v; }

    /**
     * [начало, конец, перемена до следующего урока в минутах] — уроки по 40 минут.
     * Это табель из школы: 09:00–14:45, перемены 10/15/15/10/10/5.
     */
    public static final int[][] BELLS_40 = {
            {9 * 60, 9 * 60 + 40, 10},
            {9 * 60 + 50, 10 * 60 + 30, 15},
            {10 * 60 + 45, 11 * 60 + 25, 15},
            {11 * 60 + 40, 12 * 60 + 20, 10},
            {12 * 60 + 30, 13 * 60 + 10, 10},
            {13 * 60 + 20, 14 * 60, 5},
            {14 * 60 + 5, 14 * 60 + 45, 0},
    };

    /**
     * Уроки по 30 минут: те же перемены (10/15/15/10/10/5), но занятия короче,
     * поэтому день кончается раньше — в 14:05 вместо 14:45.
     */
    public static final int[][] BELLS_30 = {
            {9 * 60, 9 * 60 + 30, 10},
            {9 * 60 + 40, 10 * 60 + 10, 15},
            {10 * 60 + 25, 10 * 60 + 55, 15},
            {11 * 60 + 10, 11 * 60 + 40, 10},
            {11 * 60 + 50, 12 * 60 + 20, 10},
            {12 * 60 + 30, 13 * 60, 5},
            {13 * 60 + 5, 13 * 60 + 35, 0},
    };

    /** Сколько минут длится урок в включённом режиме. */
    public static final int MODE_40 = 40;
    public static final int MODE_30 = 30;

    private static int lessonMinutes = MODE_40;

    /** Включить режим по длине урока. Значение приходит из настроек при каждом старте. */
    public static void setLessonMinutes(int m) {
        lessonMinutes = (m == MODE_30) ? MODE_30 : MODE_40;
    }

    public static int lessonMinutes() { return lessonMinutes; }

    /** Внешние звонки, если загружено своё расписание. null — использовать встроенные. */
    private static int[][] custom40;
    private static int[][] custom30;

    public static void setCustomBells(int[][] b40, int[][] b30) {
        custom40 = b40;
        custom30 = b30;
    }

    /** Текущая таблица звонков: сначала своя, потом встроенная. */
    public static int[][] bells() {
        if (lessonMinutes == MODE_30) {
            if (custom30 != null && custom30.length > 0) return custom30;
            return BELLS_30;
        }
        if (custom40 != null && custom40.length > 0) return custom40;
        return BELLS_40;
    }

    /** Обратная совместимость: раньше везде брали BELLS — теперь это 40-минутная таблица. */
    @Deprecated
    public static final int[][] BELLS = BELLS_40;

    public static int lessonStart(int n) { return bells()[n - 1][0]; }
    public static int lessonEnd(int n) { return bells()[n - 1][1]; }
    public static int breakAfter(int n) { return bells()[n - 1][2]; }
    public static int breaksLength() { return bells().length; }

    public static String hm(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    // ---------- данные недели ----------

    /** Урок в клетке табеля. */
    public static final class Lesson {
        public String subject;
        public String cab;
        /** null — без деления, "n" — лишь первая группа (н), "ya" — лишь вторая (я). */
        public String groups;
        /** Подозрительная клетка в исходной таблице — чтобы проверить. */
        public boolean suspect;
        public String suspectWhy;
        public boolean overridden;
        /** Свободное название, если предмет не из справочника. */
        public String custom;

        public Lesson(String subject) { this.subject = subject; }

        public Lesson(String subject, String cab, String groups) {
            this.subject = subject;
            this.cab = cab;
            this.groups = groups;
        }

        public Lesson suspect(String why) { this.suspect = true; this.suspectWhy = why; return this; }

        /** Как показывать: своё имя или название из справочника. */
        public String title() {
            if (custom != null && !custom.isEmpty()) return custom;
            return Subjects.name(subject);
        }

        public String shortTitle() {
            if (custom != null && !custom.isEmpty()) return custom;
            return Subjects.shortName(subject);
        }
    }

    /** Индекс клетки: (день 1..6) * 10 + номер (1..8). */
    public static int index(int dow, int n) { return dow * 10 + n; }
    public static int[] unindex(int idx) { return new int[]{idx / 10, idx % 10}; }

    /** hasGroups: делится ли класс на группы по английскому. */
    private static final int[][] GROUPED = {{5, 1, 3, 5}, {6, 4, 5}, {7, 4, 6}};
    private static final int[][] SPLIT_BY_TWO = {{9, 6}};
    private static final int[][] SPLIT_ALL = {{8, 11}};

    public static boolean hasGroups(int grade) {
        return groupsUsed;
    }

    /** Применимо ли положение к уроку для выбранной группы. */
    public static boolean forGroup(Lesson l, String group) {
        if (l == null || l.subject == null) return false;
        if (l.groups == null) return true;
        if (hasGroupsPlaceholder()) return true;
        return l.groups.equals(group);
    }

    private static boolean hasGroupsPlaceholder() { return false; }

    private static final Object L = null;
    private static volatile Object[][] table;

    /** Поставить урок. */
    private static void s(int g, int dow, int n, Lesson l) { cell(g, dow, n, l); }

    private static synchronized void cell(int g, int dow, int n, Lesson l) {
        if (table == null) table = new Object[12][];
        if (table[g] == null) table[g] = new Object[8 * 10];
        table[g][index(dow, n)] = l;
    }

    private static Lesson get0(int g, int dow, int n) {
        if (g < 1 || g > 11) return null;
        if (table == null) build();
        Object[] row = table[g];
        if (row == null) return null;
        return (Lesson) row[index(dow, n)];
    }

    /**
     * Итоговый урок для класса/группы на (день, номер) с учётом замен.
     * Возвращает null, если урока нет — пустая клетка или этот урок не для нашей группы.
     */
    public static Lesson lesson(int grade, String group, int dow, int n, java.util.Map<Integer, Lesson> overrides) {
        Lesson base = get0(grade, dow, n);
        Lesson ov = overrides == null ? null : overrides.get(index(dow, n));
        Lesson l = ov != null ? ov : base;
        if (l == null) return null;
        if (hasGroups(grade) && l.groups != null && !l.groups.equals(group)) return null;
        return l;
    }

    // ---------- построение табеля ----------

    private static synchronized void build() {
        if (table != null) return;
        table = new Object[12][];
        for (int g = 0; g <= 11; g++) {
            table[g] = new Object[8 * 10];
        }
        fill();
    }

    private static Lesson les(String subj, String cab, String grp) {
        return new Lesson(subj, cab, grp);
    }

    private static Lesson les(String subj) { return new Lesson(subj); }

    private static void fill() {
        // ===== 1 класс =====
        int g = 1;
        s(g,1,1,les("math")); s(g,1,2,les("rus")); s(g,1,3,les("read")); s(g,1,4,les("pe","С/З",null));
        s(g,2,1,les("read")); s(g,2,2,les("rus")); s(g,2,3,les("math")); s(g,2,4,les("world"));
        s(g,3,1,les("math")); s(g,3,2,les("trud")); s(g,3,3,les("pe","В К.",null)); s(g,3,4,les("rus")); s(g,3,5,les("read"));
        s(g,4,1,les("rus")); s(g,4,2,les("pe","С/З",null)); s(g,4,3,les("izo")); s(g,4,4,les("read")); s(g,4,5,les("chess"));
        s(g,5,1,les("world")); s(g,5,2,les("rus")); s(g,5,3,les("math")); s(g,5,4,les("music"));

        // ===== 2 класс =====
        g = 2;
        s(g,1,1,les("math")); s(g,1,2,les("rus")); s(g,1,3,les("read")); s(g,1,4,les("eng"));
        s(g,2,1,les("read")); s(g,2,2,les("math")); s(g,2,3,les("rus")); s(g,2,4,les("world")); s(g,2,5,les("pe","С/З",null));
        s(g,3,1,les("read")); s(g,3,2,les("pe","С/З",null)); s(g,3,3,les("math")); s(g,3,4,les("rus")); s(g,3,5,les("music"));
        s(g,4,1,les("read")); s(g,4,2,les("izo")); s(g,4,3,les("math")); s(g,4,4,les("rus")); s(g,4,5,les("eng")); s(g,4,6,les("chess"));
        s(g,5,1,les("world")); s(g,5,2,les("pe","В К.",null)); s(g,5,3,les("rus")); s(g,5,4,les("trud"));

        // ===== 3 класс =====
        g = 3;
        s(g,1,1,les("math")); s(g,1,2,les("rus")); s(g,1,3,les("read")); s(g,1,4,les("trud"));
        s(g,2,1,les("world")); s(g,2,2,les("rus")); s(g,2,3,les("math")); s(g,2,4,les("music")); s(g,2,5,les("eng"));
        s(g,3,1,les("math")); s(g,3,2,les("izo")); s(g,3,3,les("rus")); s(g,3,4,les("read")); s(g,3,5,les("pe","С/З",null));
        s(g,4,1,les("rus")); s(g,4,2,les("math")); s(g,4,3,les("pe","С/З",null)); s(g,4,4,les("world")); s(g,4,5,les("read"));
        s(g,5,1,les("pe","В К.",null)); s(g,5,2,les("eng")); s(g,5,3,les("rus")); s(g,5,4,les("read"));

        // ===== 4 класс =====
        g = 4;
        s(g,1,1,les("rus")); s(g,1,2,les("math")); s(g,1,3,les("read")); s(g,1,4,les("orkse"));
        s(g,2,1,les("math")); s(g,2,2,les("rus")); s(g,2,3,les("world")); s(g,2,4,les("read")); s(g,2,5,les("music"));
        s(g,3,1,les("rus")); s(g,3,2,les("eng")); s(g,3,3,les("izo")); s(g,3,4,les("pe","С/З",null)); s(g,3,5,les("read"));
        s(g,4,1,les("pe","С/З",null)); s(g,4,2,les("eng")); s(g,4,3,les("rus")); s(g,4,4,les("math")); s(g,4,5,les("world"));
        s(g,5,1,les("math")); s(g,5,2,les("rus")); s(g,5,3,les("read")); s(g,5,4,les("trud"));

        // ===== 5 класс (англ. делится на группы) =====
        g = 5;
        s(g,1,1,les("izo","М",null)); s(g,1,2,les("pe","С/З",null)); s(g,1,3,les("math","2",null)); s(g,1,4,les("rus","1",null));
        s(g,1,5,les("eng",null,null)); s(g,1,6,les("hist","9",null));
        s(g,2,1,les("bio","8",null)); s(g,2,2,les("math","2",null)); s(g,2,3,les("geo","4",null)); s(g,2,4,les("math","2",null));
        s(g,2,5,les("rus","1",null)); s(g,2,6,les("lit","1",null));
        s(g,3,1,les("math","2",null)); s(g,3,2,les("rus","1",null)); s(g,3,3,les("lit","1",null)); s(g,3,4,les("trud","М",null));
        s(g,3,5,les("trud","М",null)); s(g,3,6,les("pe","С/З",null));
        s(g,4,1,les("math","2",null)); s(g,4,2,les("rus","1",null)); s(g,4,3,les("lit","1",null)); s(g,4,4,les("hist","9",null));
        s(g,4,5,les("probio","8",null)); s(g,4,6,les("music","1",null));
        s(g,5,1,les("pe","С/З",null)); s(g,5,2,les("math","2",null)); s(g,5,3,les("hist","9",null)); s(g,5,4,les("eng",null,null));
        s(g,5,5,les("rus","1",null));
        // подозрительные: ИЗО в понедельник вместо русского, ведомость кабинетов не сходится с 5 классом
        get0(5,1,1).suspect("ИЗО первым уроком в понедельник — редкость в 5 классе, проверьте.");
        get0(5,2,4).suspect("Математика два раза за день — проверьте.");

        // ===== 6 класс (англ. делится) =====
        g = 6;
        s(g,1,1,les("rus","5",null)); s(g,1,2,les("math","6",null)); s(g,1,3,les("trud","М",null)); s(g,1,4,les("trud","М",null));
        s(g,1,5,les("geo","4",null)); s(g,1,6,les("eng","3",null));
        s(g,2,1,les("eng","3",null)); s(g,2,2,les("pe","С/З",null)); s(g,2,3,les("math","6",null)); s(g,2,4,les("lit","4",null));
        s(g,2,5,les("music","3",null)); s(g,2,6,les("rus","5",null));
        s(g,3,1,les("hist","9",null)); s(g,3,2,les("math","6",null)); s(g,3,3,les("pe","С/З",null)); s(g,3,4,les("rus","5",null));
        s(g,3,5,les("probio","8",null)); s(g,3,6,les("rus","5",null));
        s(g,4,1,les("math","6",null)); s(g,4,2,les("lit","4",null)); s(g,4,3,les("hist","9",null)); s(g,4,4,les("izo","М",null));
        s(g,4,5,les("pe","С/З",null)); s(g,4,6,les("rus","5",null));
        s(g,5,1,les("bio","8",null)); s(g,5,2,les("hist","9",null)); s(g,5,3,les("math","6",null)); s(g,5,4,les("rus","5",null));
        s(g,5,5,les("eng","3",null)); s(g,5,6,les("lit","5",null));

        // ===== 7 класс (англ. делится) =====
        g = 7;
        s(g,1,1,les("bio","8",null)); s(g,1,2,les("phys","7",null)); s(g,1,3,les("pe","С/З",null)); s(g,1,4,les("rus","5",null));
        s(g,1,5,les("trud","М",null)); s(g,1,6,les("trud","М",null));
        s(g,2,1,les("phys","7",null)); s(g,2,2,les("geometry","6",null)); s(g,2,3,les("pe","С/З",null)); s(g,2,4,les("eng","3",null));
        s(g,2,5,les("lit","6",null)); s(g,2,6,les("algebra","6",null)); s(g,2,7,les("rus","5",null));
        s(g,3,1,les("geometry","2",null)); s(g,3,2,les("eng","3",null)); s(g,3,3,les("algebra","6",null)); s(g,3,4,les("inf","7",null));
        s(g,3,5,les("rus","5",null)); s(g,3,6,les("hist","9",null));
        s(g,4,1,les("geo","4",null)); s(g,4,2,les("hist","9",null)); s(g,4,3,les("algebra","6",null)); s(g,4,4,les("lit","4",null));
        s(g,4,5,les("stat","4",null)); s(g,4,6,les("izo","М",null));
        s(g,5,1,les("eng","3",null)); s(g,5,2,les("music","8",null)); s(g,5,3,les("pe","С/З",null)); s(g,5,4,les("probio","5",null));
        s(g,5,5,les("hist","9",null)); s(g,5,6,les("rus","5",null)); s(g,5,7,les("geo","4",null));
        // подозрительные: второй труд в понедельник без перерыва с математикой в тот же день
        get0(7,1,5).suspect("Труд сразу два раза подряд в понедельник — проверьте.");
        get0(7,2,1).suspect("Физика в понедельник шестым и вторник первым — проверьте.");

        // ===== 8 класс =====
        g = 8;
        s(g,1,1,les("hist","9",null)); s(g,1,2,les("eng","3",null)); s(g,1,3,les("bio","8",null)); s(g,1,4,les("algebra","2",null));
        s(g,1,5,les("rus","5",null)); s(g,1,6,les("pe","С/З",null)); s(g,1,7,les("music","2",null));
        s(g,2,1,les("geometry","2",null)); s(g,2,2,les("eng","3",null)); s(g,2,3,les("lit","5",null)); s(g,2,4,les("pe","С/З",null));
        s(g,2,5,les("bio","8",null)); s(g,2,6,les("phys","7",null));
        s(g,3,1,les("trud","М",null)); s(g,3,2,les("geo","4",null)); s(g,3,3,les("rus","5",null)); s(g,3,4,les("chem","8",null));
        s(g,3,5,les("hist","9",null)); s(g,3,6,les("algebra","2",null));
        s(g,4,1,les("chem","8",null)); s(g,4,2,les("rus","5",null)); s(g,4,3,les("obzh","4",null)); s(g,4,4,les("pmath","2",null));
        s(g,4,5,les("algebra","2",null)); s(g,4,6,les("phys","7",null)); s(g,4,7,les("stat","2",null));
        s(g,5,1,les("geometry","2",null)); s(g,5,2,les("pe","С/З",null)); s(g,5,3,les("eng","3",null)); s(g,5,4,les("geo","4",null));
        s(g,5,5,les("lit","5",null)); s(g,5,6,les("inf","1",null)); s(g,5,7,les("hist","9",null));

        // ===== 9 класс (на две группы делятся ОБЗР и ИЗО — тут студенты по потокам; добавим пометку) =====
        g = 9;
        s(g,1,1,les("pe","С/З",null)); s(g,1,2,les("hist","9",null)); s(g,1,3,les("rus","5",null)); s(g,1,4,les("eng","3",null));
        s(g,1,5,les("bio","8",null)); s(g,1,6,les("algebra","2",null));
        s(g,2,1,les("rus","5",null)); s(g,2,2,les("geo","4",null)); s(g,2,3,les("geometry","2",null)); s(g,2,4,les("lit","5",null));
        s(g,2,5,les("obzh","6",null)); s(g,2,6,les("bio","8",null)); s(g,2,7,les("eng","3",null));
        s(g,3,1,les("geo","4",null)); s(g,3,2,les("lit","5",null)); s(g,3,3,les("chem","8",null)); s(g,3,4,les("phys","7",null));
        s(g,3,5,les("inf","2",null)); s(g,3,6,les("trud","М",null)); s(g,3,7,les("rus","5",null));
        s(g,4,1,les("hist","9",null)); s(g,4,2,les("chem","8",null)); s(g,4,3,les("algebra","2",null)); s(g,4,4,les("lit","5",null));
        s(g,4,5,les("phys","7",null)); s(g,4,6,les("pe","С/З",null));
        s(g,5,1,les("soc","9",null)); s(g,5,2,les("phys","7",null)); s(g,5,3,les("algebra","2",null)); s(g,5,4,les("geometry","2",null));
        s(g,5,5,les("stat","2",null)); s(g,5,6,les("eng","3",null)); s(g,5,7,les("pe","С/З",null));
        get0(9,2,3).suspect("Геометрия вторым и третьим уроком подряд? Проверьте.");
        get0(9,2,5).suspect("ОБЗР — учитель 6, но такого номера в других классах нет; проверьте.");

        // ===== 10 класс =====
        g = 10;
        s(g,1,1,les("phys","7",null)); s(g,1,2,les("inf","2",null)); s(g,1,3,les("chel","9",null)); s(g,1,4,les("bio","8",null));
        s(g,1,5,les("soc","9",null)); s(g,1,6,les("rus","5",null)); s(g,1,7,les("algebra","6",null));
        s(g,2,1,les("geo","4",null)); s(g,2,2,les("lit","5",null)); s(g,2,3,les("phys","7",null)); s(g,2,4,les("proj","8",null));
        s(g,2,5,les("rus","5",null)); s(g,2,6,les("algebra","6",null)); s(g,2,7,les("pe","С/З",null));
        s(g,3,1,les("pchem","8",null)); s(g,3,2,les("obzh","7",null)); s(g,3,3,les("soc","9",null)); s(g,3,4,les("geometry","6",null));
        s(g,3,5,les("algebra","6",null)); s(g,3,6,les("eng","3",null)); s(g,3,7,les("hist","9",null));
        s(g,4,1,les("eng","3",null)); s(g,4,2,les("obzh","6",null)); s(g,4,3,les("chem","8",null)); s(g,4,4,les("pe","С/З",null));
        s(g,4,5,les("lit","5",null)); s(g,4,6,les("stat","6",null)); s(g,4,7,les("hist","9",null));
        s(g,5,1,les("phys","7",null)); s(g,5,2,les("eng","3",null)); s(g,5,3,les("lit","5",null)); s(g,5,4,les("pe","С/З",null));
        s(g,5,5,les("probio","8",null)); s(g,5,6,les("geometry","6",null));
        // подозрительные: химия нет в понедельник, два «пр.» подряд
        get0(10,1,4).suspect("Биология — 8, но в этот день у 10 класса нет химии; проверьте.");
        get0(10,5,5).suspect("Пр. биология в пятницу, а биология не стоит в этот день — проверьте.");

        // ===== 11 класс =====
        g = 11;
        s(g,1,1,les("lit","7",null)); s(g,1,2,les("rus","5",null)); s(g,1,3,les("lit","8",null)); s(g,1,4,les("soc","9",null));
        s(g,1,5,les("pe","С/З",null)); s(g,1,6,les("algebra","6",null));
        s(g,2,1,les("pe","С/З",null)); s(g,2,2,les("bio","8",null)); s(g,2,3,les("eng","3",null)); s(g,2,4,les("phys","7",null));
        s(g,2,5,les("inf","2",null)); s(g,2,6,les("geo","4",null)); s(g,2,7,les("algebra","6",null));
        s(g,3,1,les("pe","С/З",null)); s(g,3,2,les("chem","8",null)); s(g,3,3,les("eng","3",null)); s(g,3,4,les("hist","9",null));
        s(g,3,5,les("obzh","4",null)); s(g,3,6,les("geometry","6",null)); s(g,3,7,les("vmirlit",null,null));
        s(g,4,1,les("obzh","7",null)); s(g,4,2,les("phys","7",null)); s(g,4,3,les("eng","3",null)); s(g,4,4,les("pchem","8",null));
        s(g,4,5,les("algebra","6",null)); s(g,4,6,les("probio","8",null)); s(g,4,7,les("stat","6",null));
        s(g,5,1,les("lit","7",null)); s(g,5,2,les("rus","5",null)); s(g,5,3,les("phys","7",null)); s(g,5,4,les("chel","9",null));
        s(g,5,5,les("geometry","6",null)); s(g,5,6,les("hist","9",null)); s(g,5,7,les("algebra","6",null));
        get0(11,3,5).suspect("ОБЗР — каб. 4, хотя по остальным дням каб. 7; проверьте.");
        get0(11,5,4).suspect("Человек и общество — 9, а обществознание в других классах тоже 9; уточните, тот ли это предмет.");
    }

    /** Список подозрительных клеток для выбранного класса: "Пн, 3 урок — Математика: причина". */
    public static java.util.List<String> suspects(int grade, String group) {
        build();
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int dow = 1; dow <= 5; dow++) {
            for (int n = 1; n <= 7; n++) {
                Lesson l = get0(grade, dow, n);
                if (l != null && l.suspect) {
                    out.add(DAY_SHORT[dow] + ", " + n + " урок — " + Subjects.name(l.subject) + ": " + l.suspectWhy);
                }
            }
        }
        return out;
    }

    /** Максимальное число уроков за неделю для класса/группы (с заменами). */
    public static int maxLessons(int grade, String group, java.util.Map<Integer, Lesson> ovr) {
        int max = 0;
        for (int dow = 1; dow <= 5; dow++) {
            int c = 0;
            for (int n = 1; n <= BELLS.length; n++) if (lesson(grade, group, dow, n, ovr) != null) c = n;
            if (c > max) max = c;
        }
        return max;
    }

    /** Все уроки в течение дня, но настоящие (для подсчёта и прогноза окончания). */
    public static int lastLessonOf(int grade, String group, int dow, java.util.Map<Integer, Lesson> ovr) {
        int last = 0;
        for (int n = 1; n <= BELLS.length; n++) if (lesson(grade, group, dow, n, ovr) != null) last = n;
        return last;
    }
}
