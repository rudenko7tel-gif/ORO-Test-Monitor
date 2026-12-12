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
        migrateCompletedDays();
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
                p.freezeDayNumber(o.optInt("dayNumber",0));
                return p;
            }
        } catch (org.json.JSONException | IllegalArgumentException ignored) {
            // Recover invalid local state.
        }
        DailyProgress p = DailyProgress.fresh(day, new Random());
        save(p);
        return p;
    }
    /** Число завершённых дней всего: по нему считаются награды-звёзды. */
    int completedDays() {
        migrateCompletedDays();
        int count=0;
        for (java.util.Map.Entry<String,?> entry:prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith("daily:") || !(entry.getValue() instanceof String)) continue;
            try {
                if (new org.json.JSONObject((String)entry.getValue()).optLong("completed",0)>0) count++;
            } catch (org.json.JSONException ignored) {}
        }
        return count;
    }
    // Migrate completed records from 0.1 in completion order, preserving existing numbers.
    private int maxDayNumber() {
        int max=0;
        for (java.util.Map.Entry<String,?> entry:prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith("daily:") || !(entry.getValue() instanceof String)) continue;
            try {
                org.json.JSONObject o=new org.json.JSONObject((String)entry.getValue());
                if (o.optLong("completed",0)>0) max=Math.max(max,o.optInt("dayNumber",0));
            } catch (org.json.JSONException ignored) {}
        }
        return max;
    }
    private void migrateCompletedDays() {
        if (prefs.getBoolean("dayNumberMigrationV2",false)) return;
        java.util.List<String> keys=new ArrayList<>();
        java.util.Map<String,org.json.JSONObject> records=new java.util.HashMap<>();
        for (java.util.Map.Entry<String,?> entry:prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith("daily:") || !(entry.getValue() instanceof String)) continue;
            try {
                org.json.JSONObject o=new org.json.JSONObject((String)entry.getValue());
                if (o.optLong("completed",0)>0 && o.optInt("dayNumber",0)==0) {
                    keys.add(entry.getKey()); records.put(entry.getKey(),o);
                }
            } catch (org.json.JSONException ignored) {}
        }
        keys.sort(java.util.Comparator.comparingLong((String k)->records.get(k).optLong("completed")).thenComparing(k->k));
        int next=maxDayNumber();
        SharedPreferences.Editor editor=prefs.edit();
        for(String key:keys) {
            org.json.JSONObject o=records.get(key);
            try { o.put("dayNumber",++next); editor.putString(key,o.toString()); }
            catch(org.json.JSONException e) { throw new IllegalStateException(e); }
        }
        editor.putBoolean("dayNumberMigrationV2",true).apply();
    }
    void save(DailyProgress p) {
        try {
            if (p.isComplete() && p.completedDayNumber() == 0) {
                migrateCompletedDays();
                String previous = prefs.getString("daily:" + p.day,null);
                int existing = previous == null ? 0 : new org.json.JSONObject(previous).optInt("dayNumber",0);
                p.freezeDayNumber(existing > 0 ? existing : maxDayNumber() + 1);
            }
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("target",p.targetSeconds);
            o.put("active",p.activeMs());
            o.put("completed",p.completedAt());
            o.put("functions",new JSONArray(p.functions()));
            o.put("name",p.completedName());
            o.put("version",p.completedVersion());
            o.put("zone",p.completedZone());
            o.put("edition",p.completedEdition());
            o.put("dayNumber",p.completedDayNumber());
            String key = "daily:" + p.day;
            String value = o.toString();
            if (!value.equals(prefs.getString(key,null))) prefs.edit().putString(key,value).apply();
        } catch (org.json.JSONException e) { throw new IllegalStateException(e); }
    }
}
