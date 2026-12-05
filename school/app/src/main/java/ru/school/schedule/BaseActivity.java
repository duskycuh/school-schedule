package ru.school.schedule;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Window;

/**
 * Базовый экран. Применяет тему до создания разметки: после этого и XML (?attr/...),
 * и код (Colors.c) читают один и тот же набор цветов, ничего докрашивать не нужно.
 */
public abstract class BaseActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        Store st = new Store(this);
        Colors.apply(this, st.theme());
        setTheme(Colors.current() == Colors.LIGHT ? R.style.AppTheme_Light
                : (Colors.current() == Colors.WARM ? R.style.AppTheme_Warm : R.style.AppTheme));

        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Colors.c(this, R.color.bg)));
        w.setStatusBarColor(Colors.c(this, R.color.bg));
        w.setNavigationBarColor(Colors.c(this, R.color.bg));

        // тёмные иконки статусбара на светлой теме, светлые — на тёмной
        int flags = w.getDecorView().getSystemUiVisibility();
        if (Colors.current() == Colors.LIGHT) {
            flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        } else {
            flags &= ~android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                flags &= ~android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        w.getDecorView().setSystemUiVisibility(flags);
        super.onCreate(b);
    }

    /** Цвет из текущей темы. */
    protected int col(int res) { return Colors.c(this, res); }
}
