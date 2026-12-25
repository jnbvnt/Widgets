package io.github.jnbvnt.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** After a restart or a change of time, the widgets draw again and the minute alarm comes back. */
public final class Restarter extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Clock.drawAll(c);
        ClockWidget.plan(c);
        WeatherJob.plan(c);
        WeatherJob.now(c);
    }
}
