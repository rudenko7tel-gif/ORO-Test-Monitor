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
        try {
            String raw = prefs.getString("daily:" + day, null);
            if (raw != null) {
                org.json.JSONObject o = new org.json.JSONObject(raw);
                JSONArray a = o.getJSONArray("functions");
                ArrayList<String> functions = new ArrayList<>();
                for (int i=0; i<a.length(); i++) functions.add(a.getString(i));
                DailyProgress p = new DailyProgress(day,o.getInt("target"),
                    o.getLong("active"),o.getLong("completed"),functions);
                p.freezeMetadata(o.optString("name"),o.optString("version"),o.optString("zone"),o.optString("edition"));
                return p;
            }
        } catch (org.json.JSONException | IllegalArgumentException ignored) {
            // Recover invalid local state.
        }
        DailyProgress p = DailyProgress.fresh(day, new Random());
        save(p);
        return p;
    }
    void save(DailyProgress p) {
        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("target",p.targetSeconds);
            o.put("active",p.activeMs());
            o.put("completed",p.completedAt());
            o.put("functions",new JSONArray(p.functions()));
            o.put("name",p.completedName());
            o.put("version",p.completedVersion());
            o.put("zone",p.completedZone());
            o.put("edition",p.completedEdition());
            String key = "daily:" + p.day;
            String value = o.toString();
            if (!value.equals(prefs.getString(key,null))) prefs.edit().putString(key,value).apply();
        } catch (org.json.JSONException e) { throw new IllegalStateException(e); }
    }
}
