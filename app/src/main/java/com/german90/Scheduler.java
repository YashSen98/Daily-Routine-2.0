package com.german90;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;
import org.json.JSONArray;
import org.json.JSONObject;

final class Scheduler {
    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("de90", 0);
    }

    static String start(Context c) {
        return p(c).getString("start", "2026-12-01");
    }

    static boolean alarmOn(Context c) {
        return p(c).getBoolean("alarm", true);
    }

    // রুটিন: অ্যাপ থেকে সেভ করা থাকলে সেটা, নইলে Data.java-র ডিফল্ট
    static JSONArray tasks(Context c) {
        String s = p(c).getString("routine", null);
        if (s != null) {
            try { return new JSONArray(s); } catch (Exception e) { /* fall through */ }
        }
        JSONArray a = new JSONArray();
        try {
            for (int i = 0; i < Data.R.length; i++) {
                JSONObject o = new JSONObject();
                o.put("id", i);
                o.put("time", Data.R[i][0]);
                o.put("title", Data.R[i][1]);
                o.put("desc", Data.R[i][2]);
                o.put("on", true);
                o.put("wk", i == Data.WEEK_ITEM);
                a.put(o);
            }
        } catch (Exception e) { /* ignore */ }
        return a;
    }

    static JSONObject find(Context c, int id) {
        JSONArray a = tasks(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t != null && t.optInt("id", -1) == id) return t;
        }
        return null;
    }

    // WebView থেকে আসা সব সেটিং একসাথে সেভ ও অ্যালার্ম নতুন করে সাজানো
    static void sync(Context c, String json) {
        try {
            JSONObject o = new JSONObject(json);
            SharedPreferences.Editor ed = p(c).edit();
            String s = o.optString("start", "");
            if (s.matches("\\d{4}-\\d{2}-\\d{2}")) ed.putString("start", s);
            ed.putBoolean("alarm", o.optBoolean("alarm", true));
            JSONArray t = o.optJSONArray("tasks");
            if (t != null) ed.putString("routine", t.toString());
            ed.apply();
            scheduleAll(c);
        } catch (Exception e) { /* ignore bad data */ }
    }

    static Calendar startCal(Context c) {
        Calendar k = Calendar.getInstance();
        k.clear();
        try {
            String[] q = start(c).split("-");
            k.set(Integer.parseInt(q[0]), Integer.parseInt(q[1]) - 1, Integer.parseInt(q[2]), 0, 0, 0);
        } catch (Exception e) {
            k.set(2026, 11, 1, 0, 0, 0);
        }
        return k;
    }

    static PendingIntent pi(Context c, int id) {
        Intent in = new Intent(c, AlarmReceiver.class);
        in.putExtra("i", id);
        return PendingIntent.getBroadcast(c, id, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void scheduleAll(Context c) {
        cancelAll(c);
        if (!alarmOn(c)) return;
        JSONArray a = tasks(c);
        StringBuilder ids = new StringBuilder();
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t == null || !t.optBoolean("on", true)) continue;
            scheduleOne(c, t);
            ids.append(t.optInt("id", -1)).append(',');
        }
        p(c).edit().putString("ids", ids.toString()).apply();
    }

    static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < 40; i++) am.cancel(pi(c, i)); // পুরোনো ভার্সনের অ্যালার্ম
        String s = p(c).getString("ids", "");
        for (String x : s.split(",")) {
            if (x.isEmpty()) continue;
            try { am.cancel(pi(c, Integer.parseInt(x))); } catch (Exception e) { /* ignore */ }
        }
    }

    static void scheduleOne(Context c, JSONObject task) {
        int id = task.optInt("id", -1);
        if (id < 0) return;
        int h, m;
        try {
            String[] t = task.optString("time", "").split(":");
            h = Integer.parseInt(t[0]);
            m = Integer.parseInt(t[1]);
        } catch (Exception e) {
            return;
        }
        Calendar st = startCal(c);
        Calendar k = Calendar.getInstance();
        k.set(Calendar.HOUR_OF_DAY, h);
        k.set(Calendar.MINUTE, m);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= System.currentTimeMillis() + 1000) k.add(Calendar.DAY_OF_YEAR, 1);
        if (k.before(st)) {
            k = (Calendar) st.clone();
            k.set(Calendar.HOUR_OF_DAY, h);
            k.set(Calendar.MINUTE, m);
        }
        Calendar end = (Calendar) st.clone();
        end.add(Calendar.DAY_OF_YEAR, Data.DAYS);
        if (!k.before(end)) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pend = pi(c, id);
        long ms = k.getTimeInMillis();
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pend);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pend);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pend);
        }
    }
}
