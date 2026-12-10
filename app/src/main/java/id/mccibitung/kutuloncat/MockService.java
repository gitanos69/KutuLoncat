package id.mccibitung.kutuloncat;

import android.app.*;
import android.content.*;
import android.location.*;
import android.os.*;

/** Standard Android test provider; locations are explicitly marked as mock by Android. */
public class MockService extends Service {
    public static volatile boolean active = false;
    public static volatile String error = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LocationManager manager;
    private boolean installed;
    private double lat, lon;
    private final Runnable ticker = new Runnable() {
        public void run() {
            try {
                Location location = new Location(LocationManager.GPS_PROVIDER);
                location.setLatitude(lat); location.setLongitude(lon);
                location.setAccuracy(10); location.setTime(System.currentTimeMillis());
                location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
                manager.setTestProviderLocation(LocationManager.GPS_PROVIDER, location);
                handler.postDelayed(this, 1000);
            } catch (RuntimeException e) { fail(e); }
        }
    };
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || "STOP".equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        error = "";
        lat = intent.getDoubleExtra("lat", Double.NaN); lon = intent.getDoubleExtra("lon", Double.NaN);
        if (!Double.isFinite(lat) || !Double.isFinite(lon) || Math.abs(lat)>90 || Math.abs(lon)>180) { stopSelf(); return START_NOT_STICKY; }
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("mock", "Simulasi lokasi", NotificationManager.IMPORTANCE_LOW));
            }
            PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this,MainActivity.class), PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this,MockService.class).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b = Build.VERSION.SDK_INT>=26 ? new Notification.Builder(this,"mock") : new Notification.Builder(this);
            startForeground(7,b.setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("KUTU LONCAT • Simulasi GPS").setContentText("Lokasi uji aktif (mock)").setContentIntent(open).setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"STOP",stop).build());
            manager = (LocationManager)getSystemService(LOCATION_SERVICE);
            if (!installed) {
                manager.addTestProvider(LocationManager.GPS_PROVIDER,false,true,false,false,true,true,true,1,1);
                installed=true;
                manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,true);
            }
            handler.removeCallbacks(ticker); active=true; ticker.run();
        } catch (RuntimeException e) { fail(e); }
        return START_NOT_STICKY;
    }
    private void fail(RuntimeException e) { error = "Simulasi gagal. Pilih KUTU LONCAT sebagai aplikasi lokasi tiruan di Opsi pengembang dan periksa izin lokasi."; active=false; stopSelf(); }
    @Override public void onDestroy() { handler.removeCallbacks(ticker); if (installed && manager!=null) { try {manager.removeTestProvider(LocationManager.GPS_PROVIDER);} catch(RuntimeException ignored){} } installed=false; active=false; stopForeground(true); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
