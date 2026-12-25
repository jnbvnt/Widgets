package io.github.jnbvnt.stocks;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import io.github.jnbvnt.ui.Ink;

public class PortfolioWidget extends AppWidgetProvider {
    @Override public void onReceive(Context c, Intent i) {
        if (Widgets.UNIT.equals(i.getAction())) {
            Store.edit(c, s -> s.put("view", (s.optInt("view") + 1) % 3));
            Widgets.drawAll(c);
        } else if (Widgets.FILTER.equals(i.getAction())) {
            Store.edit(c, s -> s.put("newsOpen", !s.optBoolean("newsOpen")));
            Widgets.drawAll(c);
        } else if (Widgets.CHOOSE.equals(i.getAction())) {
            String share = i.getStringExtra("share");
            Store.edit(c, s -> s.put("newsOnly", share == null ? "" : share).put("newsOpen", false));
            Widgets.drawAll(c);
        } else if (Widgets.REFRESH.equals(i.getAction())) {
            RefreshJob.now(c, this instanceof NewsWidget);
        } else super.onReceive(c, i);
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Widgets.drawAll(c);
        RefreshJob.plan(c);
        if (System.currentTimeMillis() - Store.read(c).optLong("at") > 10 * 60000L) RefreshJob.now(c, false);
    }

    @Override public void onDeleted(Context c, int[] ids) {
        for (int id : ids) Ink.clear(c, id);   // forget the color of the instances that are gone
    }
}
