package ru.school.schedule;

/** Источник уроков для расчётов: класс + группа + замены, уже связанные вместе. */
public interface LessonLookup {
    /** Урок на (день 1..5, номер 1..7) или null. */
    Timetable.Lesson get(int dow, int n);

    /** Последний урок дня (0 — уроков нет). */
    int lastLesson(int dow);
}
