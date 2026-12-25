package io.github.jnbvnt.clock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import io.github.jnbvnt.ui.Ink;

/** The clock on the home screen. An alarm moves the hands each minute, and a job reads the weather. */
public class ClockWidget extends AppWidgetProvider {
    static final String TICK = "io.github.jnbvnt.clock.TICK";

    @Override public void onReceive(Context c, Intent i) {
        if (TICK.equals(i.getAction())) {
            Clock.drawAll(c);
            plan(c);
        } else super.onReceive(c, i);
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Clock.drawAll(c);
        plan(c);
        WeatherJob.plan(c);
        if (System.currentTimeMillis() - Store.read(c).optLong("at") > 30 * 60000L) WeatherJob.now(c);
    }

    @Override public void onDeleted(Context c, int[] ids) {
        for (int id : ids) Ink.clear(c, id);   // forget the color of the instances that are gone
    }

    /** One alarm each minute. It does not wake the phone: the clock catches up when the screen is on. */
    static void plan(Context c) {
        long at = System.currentTimeMillis() / 60000L * 60000L + 61000L;
        AlarmManager a = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, new Intent(c, ClockWidget.class).setAction(TICK),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (a.canScheduleExactAlarms()) a.setExact(AlarmManager.RTC, at, pi);
        else a.set(AlarmManager.RTC, at, pi);
    }
}
