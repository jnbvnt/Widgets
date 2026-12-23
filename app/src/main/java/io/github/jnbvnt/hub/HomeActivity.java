package io.github.jnbvnt.hub;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import io.github.jnbvnt.updater.Updater;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;

/**
 * The list of all the widgets of the app. Android gives the list from the manifests,
 * so a new module in widgets/ shows here automatically.
 */
public final class HomeActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.home);
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        List<AppWidgetProviderInfo> all = new ArrayList<>(m.getInstalledProvidersForPackage(getPackageName(), null));
        all.sort((x, y) -> Collator.getInstance().compare(name(x), name(y)));
        LinearLayout list = findViewById(R.id.home_list);
        for (AppWidgetProviderInfo w : all) {
            View row = getLayoutInflater().inflate(R.layout.home_row, list, false);
            CharSequence about = w.loadDescription(this);
            TextView text = row.findViewById(R.id.home_about);
            ((TextView) row.findViewById(R.id.home_name)).setText(name(w));
            text.setText(about);
            text.setVisibility(about == null ? View.GONE : View.VISIBLE);
            // The settings screen of a widget is its "configure" activity
            if (w.configure != null) row.findViewById(R.id.home_open).setOnClickListener(v -> startActivity(new Intent().setComponent(w.configure)));
            View pin = row.findViewById(R.id.home_pin);
            pin.setContentDescription(getString(R.string.home_add, name(w)));
            pin.setOnClickListener(v -> {
                if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(w.provider, null, null)) Toast.makeText(this, R.string.home_by_hand, Toast.LENGTH_LONG).show();
            });
            list.addView(row);
        }
        Updater.attach(this, findViewById(R.id.home_update), "widgets");
    }

    private String name(AppWidgetProviderInfo w) { return w.loadLabel(getPackageManager()); }
}
