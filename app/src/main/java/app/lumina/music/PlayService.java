package app.lumina.music;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/** Keeps the process alive and shows what is playing, so music carries on with the screen off or another app open. */
public class PlayService extends Service {
    private static final String CH = "lumina_play";
    private static final int ID = 1;
    private static PlayService inst;
    private boolean fg;

    static void update(Context c, String title, String artist, boolean playing) {
        PlayService s = inst;
        if (s != null) {
            s.show(title, artist, playing);
            return;
        }
        if (!playing) return;
        Intent i = new Intent(c, PlayService.class);
        i.putExtra("t", title);
        i.putExtra("a", artist);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (RuntimeException e) {
            /* the system refused to start it from the background; playback itself is not affected */
        }
    }

    static void stop(Context c) {
        c.stopService(new Intent(c, PlayService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CH, "Playback", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        show(i == null ? "Lumina" : i.getStringExtra("t"), i == null ? "" : i.getStringExtra("a"), true);
        return START_NOT_STICKY;
    }

    private void show(String title, String artist, boolean playing) {
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title == null ? "Lumina" : title)
            .setContentText(playing ? artist : "Paused")
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setOngoing(playing)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC);
        Notification n = b.build();
        try {
            if (playing) {
                if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                else startForeground(ID, n);
                fg = true;
            } else {
                if (fg) stopForeground(false);
                fg = false;
                getSystemService(NotificationManager.class).notify(ID, n);
            }
        } catch (RuntimeException e) {
            getSystemService(NotificationManager.class).notify(ID, n);
        }
    }

    @Override
    public void onTaskRemoved(Intent root) {
        stopSelf();
    }

    @Override
    public void onDestroy() {
        inst = null;
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
