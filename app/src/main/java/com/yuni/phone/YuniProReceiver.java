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

    /* 按全局开关：所有角色轮流主动说话。每个角色跑完恢复原来的资料，不串号 */
    static void runAll(Context c) {
        SharedPreferences sp = c.getSharedPreferences("yuni", Context.MODE_PRIVATE);
        org.json.JSONArray arr;
        try { arr = new org.json.JSONArray(sp.getString("chars_json", "[]")); } catch (Exception ex) { arr = new org.json.JSONArray(); }
        if (arr.length() == 0) {
            try { new YuniAgent(c, YuniA11yService.inst).doProactive(false); } catch (Exception ex) {}
            return;
        }
        String oName = sp.getString("char_name", ""), oPersona = sp.getString("char_persona", "");
        String oSys = sp.getString("char_sysmain", ""), oCtx = sp.getString("char_context", "");
        String oId = sp.getString("char_id", ""), oHist = sp.getString("chat_hist", "[]");
        for (int i = 0; i < arr.length(); i++) {
            try {
                org.json.JSONObject o = arr.getJSONObject(i);
                sp.edit().putString("char_name", o.optString("name"))
                    .putString("char_persona", o.optString("persona"))
                    .putString("char_sysmain", o.optString("sysMain"))
                    .putString("char_context", o.optString("context"))
                    .putString("char_id", o.optString("id"))
                    .putString("chat_hist", "[]").apply();
                YuniAgent ag = new YuniAgent(c, YuniA11yService.inst);
                ag.forCid = o.optString("id");
                ag.forName = o.optString("name");
                ag.doProactive(false);
            } catch (Exception ex) {}
        }
        sp.edit().putString("char_name", oName).putString("char_persona", oPersona)
            .putString("char_sysmain", oSys).putString("char_context", oCtx)
            .putString("char_id", oId).putString("chat_hist", oHist).apply();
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
            final Context fc = c;
            new Thread(new Runnable() { public void run() { runAll(fc); } }).start();
        } catch (Exception e) {}
    }
}
