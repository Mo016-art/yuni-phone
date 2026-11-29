package com.yuni.phone;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.PowerManager;

/* 主动找你的定时器：不依赖无障碍服务。无障碍开着时，YuniAgent 会读屏幕；关着时只用聊天记录和人设。 */
public class YuniProReceiver extends BroadcastReceiver {
    static final String ACT = "com.yuni.phone.PROACTIVE_TICK2";
    static final int RC = 7731;

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, YuniProReceiver.class).setAction(ACT);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, RC, i, flags);
    }

    static void schedule(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences("yuni", Context.MODE_PRIVATE);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            PendingIntent p = pi(c);
            am.cancel(p);
            if (!sp.getBoolean("pro_on", false)) return;
            int min = Math.max(5, sp.getInt("pro_min", 60));
            long ms = (long) (min * 60000L * (0.8 + Math.random() * 0.4));
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + ms, p);
        } catch (Exception e) {}
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        try {
            SharedPreferences sp = c.getSharedPreferences("yuni", Context.MODE_PRIVATE);
            if (!sp.getBoolean("pro_on", false)) return;
            schedule(c);
            if (sp.getBoolean("pro_screen", false)) {
                PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
                if (pm != null && !pm.isInteractive()) return;
            }
            new YuniAgent(c, null).proactive(false);
        } catch (Exception e) {}
    }
}
