package com.oro.testmonitor;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.Random;

/** App-private storage; no document content or user identifiers. */
final class ProgressStore {
    private final SharedPreferences prefs;
    ProgressStore(Context context) {
        prefs = context.getSharedPreferences("oro_test_monitor", Context.MODE_PRIVATE);
    }
    DailyProgress load(String day) {
        if (day.equals(prefs.getString("day", ""))) {
            try {
                JSONArray a = new JSONArray(prefs.getString("functions", "[]"));
                ArrayList<String> functions = new ArrayList<>();
                for (int i=0; i<a.length(); i++) functions.add(a.getString(i));
                return new DailyProgress(day, prefs.getInt("target",120),
                    prefs.getLong("active",0), prefs.getLong("completed",0), functions);
            } catch (Exception ignored) { /* recover invalid local state */ }
        }
        DailyProgress p = DailyProgress.fresh(day, new Random());
        save(p);
        return p;
    }
    void save(DailyProgress p) {
        prefs.edit().putString("day",p.day).putInt("target",p.targetSeconds)
            .putLong("active",p.activeMs()).putLong("completed",p.completedAt())
            .putString("functions",new JSONArray(p.functions()).toString()).apply();
    }
}
