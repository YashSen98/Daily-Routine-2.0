package com.german90;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;

final class Scheduler {
    static String start(Context c) {
        return c.getSharedPreferences("de90", 0).getString("start", "2026-12-01");
    }

    static void setStart(Context c, String s) {
        if (s == null || !s.matches("\\d{4}-\\d{2}-\\d{2}")) return;
        c.getSharedPreferences("de90", 0).edit().putString("start", s).apply();
        cancelAll(c);
        scheduleAll(c);
    }

    static Calendar startCal(Context c) {
        String[] p = start(c).split("-");
        Calendar k = Calendar.getInstance();
        k.clear();
        k.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 0, 0, 0);
        return k;
    }

    static PendingIntent pi(Context c, int i) {
        Intent in = new Intent(c, AlarmReceiver.class);
        in.putExtra("i", i);
        return PendingIntent.getBroadcast(c, i, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void scheduleAll(Context c) {
        for (int i = 0; i < Data.R.length; i++) scheduleOne(c, i);
    }

    static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < Data.R.length; i++) am.cancel(pi(c, i));
    }

    static void scheduleOne(Context c, int i) {
        String[] t = Data.R[i][0].split(":");
        int h = Integer.parseInt(t[0]), m = Integer.parseInt(t[1]);
        Calendar st = startCal(c);
        Calendar k = Calendar.getInstance();
        k.set(Calendar.HOUR_OF_DAY, h);
        k.set(Calendar.MINUTE, m);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= System.currentTimeMillis()) k.add(Calendar.DAY_OF_YEAR, 1);
        if (k.before(st)) {
            k = (Calendar) st.clone();
            k.set(Calendar.HOUR_OF_DAY, h);
            k.set(Calendar.MINUTE, m);
        }
        Calendar end = (Calendar) st.clone();
        end.add(Calendar.DAY_OF_YEAR, Data.DAYS);
        if (!k.before(end)) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent p = pi(c, i);
        long ms = k.getTimeInMillis();
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p);
        }
    }
}
