package com.oro.testmonitor;

import android.app.Activity;
import android.app.KeyguardManager;
import android.view.Display;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Main-thread controller for one host Activity.
 * Host forwards onResume, onPause, onDestroy, onUserInteraction and function events.
 * No background service or network requests.
 */
public final class ActivityMonitor {
    public interface Listener {
        void onState(DailyProgress progress, State state, boolean justCompleted);
    }
    public enum State { RUNNING, IDLE, OFFLINE, PAUSED, COMPLETE }
    private final Activity host;
    private final Listener listener;
    private final ProgressStore store;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ConnectivityManager network;
    private final PowerManager power;
    private final KeyguardManager keyguard;
    private DailyProgress progress;
    private boolean resumed, destroyed;
    private long lastSave;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!resumed || destroyed) return;
            update();
            if (resumed && !destroyed) handler.postDelayed(this,250);
        }
    };

    public ActivityMonitor(Activity host, Listener listener) {
        this.host = Objects.requireNonNull(host);
        this.listener = Objects.requireNonNull(listener);
        store = new ProgressStore(host);
        network = (ConnectivityManager) host.getSystemService(Context.CONNECTIVITY_SERVICE);
        power = (PowerManager) host.getSystemService(Context.POWER_SERVICE);
        keyguard = (KeyguardManager) host.getSystemService(Context.KEYGUARD_SERVICE);
        progress = store.load(today());
    }

    private String today() { return LocalDate.now().toString(); }
    private boolean online() {
        if (network == null) return false;
        Network n = network.getActiveNetwork();
        NetworkCapabilities c = n == null ? null : network.getNetworkCapabilities(n);
        return c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
    private boolean screenAvailable() {
        Display display = host.getWindow().getDecorView().getDisplay();
        return power != null && power.isInteractive()
            && keyguard != null && !keyguard.isKeyguardLocked()
            && display != null && display.getState() == Display.STATE_ON;
    }
    private void update() {
        if (destroyed) return;
        String day = today();
        if (!day.equals(progress.day)) {
            store.save(progress);
            progress = store.load(day);
        }
        long now = SystemClock.elapsedRealtime();
        boolean focused = resumed && host.hasWindowFocus()
            && screenAvailable();
        boolean connected = online();
        boolean before = progress.isComplete();
        progress.tick(now,System.currentTimeMillis(),focused && connected);
        boolean completed = !before && progress.isComplete();
        if (completed) {
            String version = "—";
            try {
                String v = host.getPackageManager().getPackageInfo(host.getPackageName(),0).versionName;
                if (v != null) version = v;
            } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {}
            progress.freezeMetadata(host.getApplicationInfo().loadLabel(host.getPackageManager()).toString(),
                version, java.util.TimeZone.getDefault().getID());
        }
        if (completed || now-lastSave >= 1000) {
            store.save(progress);
            lastSave=now;
        }
        State state = progress.isComplete() ? State.COMPLETE :
            !focused ? State.PAUSED : !connected ? State.OFFLINE :
            progress.isIdle(now) ? State.IDLE : State.RUNNING;
        listener.onState(progress,state,completed);
    }

    public void onResume() {
        if (destroyed || resumed) return;
        resumed=true;
        progress.pause();
        handler.post(ticker);
    }
    public void onPause() {
        if (destroyed) return;
        resumed=false;
        handler.removeCallbacks(ticker);
        progress.pause();
        store.save(progress);
    }
    public void onDestroy() { onPause(); destroyed=true; }
    public void onUserInteraction() {
        if (!resumed || destroyed) return;
        update();
        progress.interaction(SystemClock.elapsedRealtime());
    }
    public void functionUsed(String stableKey) {
        if (!resumed || destroyed) return;
        update();
        progress.functionUsed(stableKey);
        store.save(progress);
    }
    public DailyProgress current() { return progress; }
}
