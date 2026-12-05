package ru.school.schedule;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** После перезагрузки заново назначаем будильник. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        AlarmReceiver.schedule(c);
    }
}
