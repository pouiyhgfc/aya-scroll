package nl.ltc.ayascroll;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import java.io.File;
import java.io.IOException;

/** Haalt alle recitatie op de achtergrond op, met een melding zolang het loopt. */
public class Offline extends Service {
  static volatile Store.Loader loader;

  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent i, int flags, int id) {
    NotificationManager m = getSystemService(NotificationManager.class);
    m.createNotificationChannel(new NotificationChannel("audio", "Recitation download", NotificationManager.IMPORTANCE_LOW));
    if (Build.VERSION.SDK_INT >= 29) startForeground(1, note(0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(1, note(0));
    if (loader != null && loader.run) return START_NOT_STICKY;
    Store.Loader l;
    try { l = loader = new Store.Loader(getAssets().open("pakket.bin")); } catch (IOException e) { stopSelf(); return START_NOT_STICKY; }
    PowerManager.WakeLock awake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "aya:audio");
    awake.acquire(3 * 3600 * 1000L);
    new Thread(() -> {
      while (l.run) {
        m.notify(1, note(l.done.get()));
        try { Thread.sleep(3000); } catch (InterruptedException e) { return; }
      }
    }).start();
    new Thread(() -> {
      try { l.all(new File(getFilesDir(), "audio"), 6, 2000); } catch (InterruptedException ignored) { }
      l.run = false;
      if (awake.isHeld()) awake.release();
      if (loader == l) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); } // niet stoppen als er al een nieuwe ronde loopt
    }).start();
    return START_NOT_STICKY;
  }

  @Override public void onDestroy() {
    if (loader != null) loader.run = false;
    super.onDestroy();
  }

  private Notification note(int n) {
    PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this, "audio").setSmallIcon(R.drawable.rozet_klein).setContentTitle("Saving recitation").setContentText(n + " of " + Store.TOTAL + " verses")
        .setProgress(Store.TOTAL, n, n == 0).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open).build();
  }
}
