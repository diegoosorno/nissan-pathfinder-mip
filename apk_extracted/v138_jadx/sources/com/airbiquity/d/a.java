package com.airbiquity.d;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.util.Log;
import com.airbiquity.hap.MetaNcgInfo;
import com.airbiquity.hap.UtilUi;
import java.util.Iterator;

/* loaded from: classes.dex */
public class a {

    /* renamed from: b, reason: collision with root package name */
    private static String f269b = "MyLocationFinder";
    private static String c = "com.airbiquity.LOCATION_UPDATE_ACTION";

    /* renamed from: a, reason: collision with root package name */
    protected BroadcastReceiver f270a = new BroadcastReceiver() { // from class: com.airbiquity.d.a.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            Location location = (Location) intent.getExtras().get(MetaNcgInfo.ID_LOCATION);
            if (location != null) {
                a.this.e.onLocationChanged(location);
            }
            a.this.f.removeUpdates(a.this.d);
        }
    };
    private PendingIntent d;
    private LocationListener e;
    private LocationManager f;

    public a(Context context, LocationListener locationListener) {
        this.e = locationListener;
        this.f = (LocationManager) context.getSystemService(MetaNcgInfo.ID_LOCATION);
        this.d = PendingIntent.getBroadcast(context, 0, new Intent(c), 134217728);
        context.registerReceiver(this.f270a, new IntentFilter(c));
    }

    public Location a() {
        int i;
        Location location;
        Location location2 = null;
        int i2 = Integer.MAX_VALUE;
        long j = 0;
        Iterator<String> it = this.f.getAllProviders().iterator();
        while (it.hasNext()) {
            Location lastKnownLocation = this.f.getLastKnownLocation(it.next());
            if (lastKnownLocation != null) {
                Log.d(f269b, UtilUi.locToString(lastKnownLocation));
                long time = lastKnownLocation.getTime();
                int accuracy = (int) lastKnownLocation.getAccuracy();
                if (10000 + time <= j || accuracy >= i2) {
                    time = j;
                    i = i2;
                    location = location2;
                } else {
                    i = accuracy;
                    location = lastKnownLocation;
                }
                i2 = i;
                location2 = location;
                j = time;
            }
        }
        return location2;
    }

    public boolean a(int i) {
        Criteria criteria = new Criteria();
        try {
            criteria.setAccuracy(i);
            this.f.requestSingleUpdate(criteria, this.d);
            return true;
        } catch (Exception e) {
            Log.i(f269b, "Failed to request single location update: accuracy = " + i + ", exception = " + e.getMessage());
            return false;
        }
    }
}
