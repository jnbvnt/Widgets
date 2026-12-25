package io.github.jnbvnt.clock;

import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Where the phone is: the last known position, without a new scan, or null. */
final class Where {
    static boolean allowed(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** The last place of the phone, or null. No new scan, so it is fast and it uses no power. */
    static double[] last(Context c) {
        if (!allowed(c)) return null;
        LocationManager m = c.getSystemService(LocationManager.class);
        Location best = null;
        for (String p : new String[] {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
            Location l;
            try { l = m.getLastKnownLocation(p); } catch (SecurityException | IllegalArgumentException e) { continue; }
            if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
        }
        return best == null ? null : new double[] {best.getLatitude(), best.getLongitude()};
    }

    /** The name of the place, from the phone. "": the name is not known. */
    static String name(Context c, double lat, double lon) {
        try {
            List<Address> all = new Geocoder(c, Locale.FRANCE).getFromLocation(lat, lon, 1);
            if (all == null || all.isEmpty()) return "";
            Address a = all.get(0);
            String city = a.getLocality();
            if (city == null || city.isEmpty()) city = a.getSubAdminArea();
            return city == null ? "" : city;
        } catch (IOException e) { return ""; }
    }

    private Where() {}
}
