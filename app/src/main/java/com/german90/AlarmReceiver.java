package com.german90;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import java.util.Calendar;

public class AlarmReceiver extends BroadcastReceiver {
    static final String CH = "routine";

    @Override
    public void onReceive(Context c, Intent in) {
        int i = in.getIntExtra("i", 0);
        if (i < 0 || i >= Data.R.length) return;
        String title = Data.R[i][1];
        String body = Data.R[i][2];
        if (i == Data.WEEK_ITEM) {
            long days = (System.currentTimeMillis() - Scheduler.startCal(c).getTimeInMillis()) / 86400000L + 1;
            if (days >= 1) {
                int wk = (int) Math.min(13, Math.max(1, (days + 6) / 7));
                body = "সপ্তাহ " + wk + " (" + Data.W[wk - 1][0] + "): " + Data.W[wk - 1][1] + "\n" + body;
            }
        }
        show(c, i, title, body);
        Scheduler.scheduleOne(c, i);
    }

    static void show(Context c, int id, String title, String body) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CH, "রুটিন অ্যালার্ম", NotificationManager.IMPORTANCE_HIGH);
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), aa);
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
        PendingIntent open = PendingIntent.getActivity(c, 100, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(open)
                .build();
        nm.notify(id, n);
    }
}
