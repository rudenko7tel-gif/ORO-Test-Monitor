package com.oro.testmonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.function.Function;

/** In-app indicator. No system overlay permission. Use one instance per active host. */
public final class MonitorOverlay implements ActivityMonitor.Listener {
    private final Activity host;
    private final FrameLayout root;
    private final TextView chip;
    private final SharedPreferences prefs;
    private final Function<String,String> labels;
    private DailyProgress progress;
    private AlertDialog card;
    private boolean disposed;
    private float downX, downY, startX, startY;
    private boolean dragging;
    private final int slop;
    private final View.OnLayoutChangeListener layoutListener =
        (v,l,t,r,b,ol,ot,or,ob) -> restorePosition();

    public MonitorOverlay(Activity host, Function<String,String> labels) {
        this.host = host;
        this.labels = labels;
        root = host.findViewById(android.R.id.content);
        prefs = host.getSharedPreferences("oro_test_monitor_ui", Context.MODE_PRIVATE);
        slop = ViewConfiguration.get(host).getScaledTouchSlop();
        chip = new TextView(host);
        chip.setGravity(Gravity.CENTER);
        chip.setTextColor(Color.WHITE);
        chip.setTextSize(15);
        chip.setAlpha(0.82f);
        chip.setText("—");
        chip.setBackground(background(0xff616161));
        chip.setClickable(true);
        chip.setFocusable(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(72),dp(48),Gravity.TOP|Gravity.LEFT);
        root.addView(chip,lp);
        chip.setOnClickListener(v -> showCard());
        chip.setOnTouchListener((v,e) -> touch(e));
        root.addOnLayoutChangeListener(layoutListener);
        chip.post(this::restorePosition);
    }

    private int dp(float n) { return Math.round(n * host.getResources().getDisplayMetrics().density); }
    private GradientDrawable background(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(24));
        return d;
    }
    private float maxX() { return Math.max(0,root.getWidth()-chip.getWidth()); }
    private float maxY() { return Math.max(0,root.getHeight()-chip.getHeight()); }
    private float clamp(float n,float max) { return Math.max(0,Math.min(n,max)); }
    private void restorePosition() {
        if(disposed || dragging || chip.getWidth()==0 || root.getWidth()==0) return;
        chip.setTranslationX(clamp(prefs.getFloat("x",0.95f),1)*maxX());
        chip.setTranslationY(clamp(prefs.getFloat("y",0.12f),1)*maxY());
    }
    private void savePosition() {
        prefs.edit().putFloat("x",maxX()==0?0:chip.getTranslationX()/maxX())
            .putFloat("y",maxY()==0?0:chip.getTranslationY()/maxY()).apply();
    }
    private boolean touch(MotionEvent e) {
        switch(e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX=e.getRawX(); downY=e.getRawY();
                startX=chip.getTranslationX(); startY=chip.getTranslationY();
                dragging=false;
                chip.getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx=e.getRawX()-downX, dy=e.getRawY()-downY;
                if(Math.hypot(dx,dy)>slop) dragging=true;
                if(dragging) {
                    chip.setTranslationX(clamp(startX+dx,maxX()));
                    chip.setTranslationY(clamp(startY+dy,maxY()));
                }
                return true;
            case MotionEvent.ACTION_UP:
                if(dragging) savePosition(); else chip.performClick();
                dragging=false;
                chip.getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                if(dragging) savePosition();
                dragging=false;
                chip.getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default: return true;
        }
    }

    @Override public void onState(DailyProgress p, ActivityMonitor.State state, boolean justCompleted) {
        if(disposed) return;
        if (progress != null && !progress.day.equals(p.day) && card != null) card.dismiss();
        progress=p;
        int color;
        int description;
        switch(state) {
            case COMPLETE: color=0xff20783e; description=R.string.oro_monitor_complete; break;
            case RUNNING: color=0xff20783e; description=R.string.oro_monitor_running; break;
            case OFFLINE: color=0xffb3261e; description=R.string.oro_monitor_offline; break;
            case IDLE: color=0xff896300; description=R.string.oro_monitor_idle; break;
            default: color=0xff616161; description=R.string.oro_monitor_paused;
        }
        int seconds=p.remainingSeconds();
        String value=p.isComplete()?"✓":String.format(Locale.getDefault(),"%d:%02d",seconds/60,seconds%60);
        chip.setText(value);
        chip.setBackground(background(color));
        chip.setContentDescription(host.getString(description)+" "+value);
        if(justCompleted) showCard();
    }

    private String appVersion() {
        try {
            String version=host.getPackageManager().getPackageInfo(host.getPackageName(),0).versionName;
            return version==null?"—":version;
        } catch(Exception e) { return "—"; }
    }
    public void showCard() {
        if(disposed || progress==null || !progress.isComplete() || host.isFinishing()
            || host.isDestroyed() || (card!=null && card.isShowing())) return;
        StringBuilder text=new StringBuilder(host.getString(R.string.oro_monitor_congratulations));
        text.append("\n\n").append(host.getString(R.string.oro_monitor_functions));
        if(progress.functions().isEmpty()) text.append("\n").append(host.getString(R.string.oro_monitor_no_functions));
        for(String key:progress.functions()) {
            String label=labels==null?key:labels.apply(key);
            text.append("\n✓ ").append(label==null?key:label);
        }
        Date end=new Date(progress.completedAt());
        DateFormat dateFormat=DateFormat.getDateInstance(DateFormat.MEDIUM);
        DateFormat timeFormat=DateFormat.getTimeInstance(DateFormat.MEDIUM);
        if (!progress.completedZone().isEmpty()) {
            java.util.TimeZone zone=java.util.TimeZone.getTimeZone(progress.completedZone());
            dateFormat.setTimeZone(zone);
            timeFormat.setTimeZone(zone);
        }
        text.append("\n\n").append(host.getString(R.string.oro_monitor_date,dateFormat.format(end)));
        text.append("\n").append(host.getString(R.string.oro_monitor_time,timeFormat.format(end)));
        text.append("\n").append(host.getString(R.string.oro_monitor_version,progress.completedVersion().isEmpty()?appVersion():progress.completedVersion()));
        card=new AlertDialog.Builder(host)
            .setTitle(progress.completedName().isEmpty()?host.getApplicationInfo().loadLabel(host.getPackageManager()):progress.completedName())
            .setMessage(text.toString())
            .setPositiveButton(R.string.oro_monitor_close,null).create();
        card.show();
    }
    public void dispose() {
        disposed=true;
        if(card!=null) card.dismiss();
        root.removeOnLayoutChangeListener(layoutListener);
        root.removeView(chip);
    }
}
