package ru.uni.schedule;

import android.app.Activity;
import android.content.Intent;

/** Единая точка входа универсальной версии. */
public final class Launch {
    private Launch() {}

    public static void main(Activity a) {
        Store st = new Store(a);
        Intent i;
        if (!MySchedule.exists(a)) {
            // первый запуск — сразу к загрузке своего расписания
            i = new Intent(a, ImportActivity.class);
        } else if (st.mode() == Store.MODE_TEACHER && !st.teaching().isEmpty()) {
            i = new Intent(a, TeacherActivity.class);
        } else {
            i = new Intent(a, MainActivity.class);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    public static void restart(Activity a) {
        Intent i = new Intent(a, a.getClass());
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.overridePendingTransition(0, 0);
        a.finish();
    }
}
