package ru.school.schedule;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

/** Единая точка входа: открывает нужный главный экран по режиму. */
public final class Launch {
    private Launch() {}

    /** Открыть главный экран заново, вычистив стек. */
    public static void main(Activity a) {
        Store st = new Store(a);
        Intent i;
        if (st.needsOnboarding()) {
            i = new Intent(a, RoleActivity.class);
        } else if (st.mode() == Store.MODE_TEACHER) {
            i = st.teaching().isEmpty()
                    ? new Intent(a, TeacherSetupActivity.class)
                    : new Intent(a, TeacherActivity.class);
        } else if (!st.configured()) {
            i = new Intent(a, SetupActivity.class);
        } else {
            i = new Intent(a, MainActivity.class);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    /** Перезапустить приложение целиком — после смены темы. */
    public static void restart(Activity a) {
        Intent i = new Intent(a, a.getClass());
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.overridePendingTransition(0, 0);
        a.finish();
    }
}
