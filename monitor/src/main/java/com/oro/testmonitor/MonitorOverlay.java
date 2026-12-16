package com.oro.testmonitor;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.DateFormat;
import java.util.Date;
import java.util.function.Function;

/**
 * Окно наград. Плавающего индикатора больше нет.
 * Окно открывается само при завершении ежедневного задания и по команде хоста
 * ({@link #showRewards()}, обычно длительное удержание кнопки «О приложении»,
 * см. {@link #attachLongPress(View)}). Закрывается только крестиком.
 * При повороте экрана окно (и режим «показать все») восстанавливается в новом Activity.
 * Без системного разрешения показа поверх окон. Один экземпляр на активное Activity.
 */
public final class MonitorOverlay implements ActivityMonitor.Listener {
    private static final long HOLD_MS = 1200L;
    /** Окно открыто и должно пережить пересоздание Activity (поворот экрана). Живёт до закрытия крестиком или приложения. */
    private static boolean keepOpen;
    private static boolean keepShowAll;
    /** Класс Activity, в котором окно было открыто: восстанавливаем только в нём, не в других экранах. */
    private static String keepOwner = "";

    private final Activity host;
    private final Function<String,String> labels;
    private final ProgressStore store;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private DailyProgress progress;
    private Dialog window;
    private RewardsLayout layout;
    private boolean disposed;
    private boolean recreating;
    private boolean showAll;
    private String lastBody = "";
    private String lastDay = "";
    private boolean lastComplete;
    private int earnedStars;
    private String lastTitle = "", lastDescription = "";
    private BroadcastReceiver screenOff;

    public MonitorOverlay(Activity host, Function<String,String> labels) {
        this.host = host;
        this.labels = labels;
        this.store = new ProgressStore(host);
        if (keepOpen && keepOwner.equals(host.getClass().getName())) {
            // Поворот экрана: окно было открыто, открываем его снова в новом Activity.
            host.getWindow().getDecorView().post(() -> {
                if (!disposed && window == null) open(keepShowAll);
            });
        }
    }

    @Override public void onState(DailyProgress p, ActivityMonitor.State state, boolean justCompleted) {
        if (disposed) return;
        progress = p;
        if (justCompleted) showRewards();
        else if (window != null && window.isShowing()) refresh();
    }

    /** Подключает вызов окна наград к длительному удержанию кнопки «О приложении». */
    public void attachLongPress(View aboutButton) {
        aboutButton.setOnLongClickListener(v -> { showRewards(); return true; });
    }

    /** Совместимость со старым API. */
    public void showCard() { showRewards(); }

    /** Открывает окно наград. Если оно уже открыто, только обновляет содержимое. */
    public void showRewards() { open(false); }

    private void open(boolean all) {
        if (disposed || host.isFinishing() || host.isDestroyed()) return;
        if (window != null && window.isShowing()) { refresh(); return; }
        if (progress == null) progress = store.load(java.time.LocalDate.now().toString());
        keepOpen = true;
        keepOwner = host.getClass().getName();
        keepShowAll = all;
        showAll = all;
        lastBody = "";
        lastDay = progress.day;
        lastComplete = progress.isComplete();
        earnedStars = Rewards.earned(store.completedDays());
        lastTitle = "";
        lastDescription = "";

        Dialog d = new Dialog(host);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(false);
        d.setCanceledOnTouchOutside(false);
        layout = new RewardsLayout(host);
        d.setContentView(layout);
        d.setOnDismissListener(di -> {
            if (!recreating && ownsKeep()) { keepOpen = false; keepShowAll = false; }
            showAll = false;
            unregisterScreenOff();
            layout.cancelGesture();
            layout = null;
            window = null;
        });
        window = d;
        registerScreenOff();
        refresh();
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screen = host.getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(Math.round(screen * 0.92f), dp(380));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    public void dispose() {
        disposed = true;
        recreating = host.isChangingConfigurations();
        if (!recreating && ownsKeep()) { keepOpen = false; keepShowAll = false; }
        if (window != null) window.dismiss();
        unregisterScreenOff();
    }

    private boolean ownsKeep() { return keepOwner.equals(host.getClass().getName()); }

    private int dp(float n) { return Math.round(n * host.getResources().getDisplayMetrics().density); }

    private void registerScreenOff() {
        screenOff = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                // Показ всех наград держится до погасшего экрана.
                if (ownsKeep()) keepShowAll = false;
                if (showAll) { showAll = false; if (layout != null) layout.stars.invalidate(); }
            }
        };
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        if (Build.VERSION.SDK_INT >= 33) host.registerReceiver(screenOff, filter, Context.RECEIVER_NOT_EXPORTED);
        else host.registerReceiver(screenOff, filter);
    }
    private void unregisterScreenOff() {
        if (screenOff == null) return;
        try { host.unregisterReceiver(screenOff); } catch (IllegalArgumentException ignored) {}
        screenOff = null;
    }

    private String appName() {
        if (progress != null && progress.isComplete() && !progress.completedName().isEmpty())
            return progress.completedName();
        return host.getApplicationInfo().loadLabel(host.getPackageManager()).toString();
    }
    private String appVersion() {
        try {
            String version = host.getPackageManager().getPackageInfo(host.getPackageName(), 0).versionName;
            return version == null ? "—" : version;
        } catch (Exception e) { return "—"; }
    }

    private String body() {
        if (progress == null) return "";
        if (!progress.isComplete()) {
            return host.getString(R.string.oro_monitor_remaining,
                DailyProgress.formatMinSec(progress.remainingSeconds()));
        }
        StringBuilder text = new StringBuilder(host.getString(R.string.oro_monitor_congratulations));
        text.append("\n\n").append(host.getString(R.string.oro_monitor_functions));
        if (progress.functions().isEmpty()) text.append("\n").append(host.getString(R.string.oro_monitor_no_functions));
        for (String key : progress.functions()) {
            String label = labels == null ? key : labels.apply(key);
            text.append("\n- ").append(label == null ? key : label);
        }
        Date end = new Date(progress.completedAt());
        DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM);
        DateFormat timeFormat = DateFormat.getTimeInstance(DateFormat.MEDIUM);
        if (!progress.completedZone().isEmpty()) {
            java.util.TimeZone zone = java.util.TimeZone.getTimeZone(progress.completedZone());
            dateFormat.setTimeZone(zone);
            timeFormat.setTimeZone(zone);
        }
        text.append("\n\n").append(host.getString(R.string.oro_monitor_date, dateFormat.format(end)));
        text.append("\n").append(host.getString(R.string.oro_monitor_time, timeFormat.format(end),
            DailyProgress.formatMinSec(progress.targetSeconds)));
        text.append("\n").append(host.getString(R.string.oro_monitor_version,
            progress.completedVersion().isEmpty() ? appVersion() : progress.completedVersion()));
        if (!progress.completedEdition().isEmpty()) text.append(" — ").append(progress.completedEdition());
        return text.toString();
    }

    private void refresh() {
        if (layout == null || progress == null) return;
        if (!progress.day.equals(lastDay) || progress.isComplete() != lastComplete) {
            lastDay = progress.day;
            lastComplete = progress.isComplete();
            earnedStars = Rewards.earned(store.completedDays());
            layout.stars.invalidate();
        }
        String name = appName();
        if (!name.equals(lastTitle)) { lastTitle = name; layout.title.setText(name); }
        String text = body();
        if (!text.equals(lastBody)) {
            lastBody = text;
            layout.body.setText(text);
        }
        String description = host.getString(R.string.oro_monitor_rewards_desc, earnedStars, Rewards.MAX);
        if (!description.equals(lastDescription)) {
            lastDescription = description;
            layout.stars.setContentDescription(description);
        }
    }

    /** Содержимое окна: название, текст, звёзды, крестик, обработка скрытого жеста. */
    private final class RewardsLayout extends FrameLayout {
        final TextView title, body;
        final StarsView stars;
        final View close;
        private final GradientDrawable dim = new GradientDrawable();
        private ValueAnimator dimAnimator;
        private boolean multi, armed, ready, done;
        private int titleId = -1, closeId = -1;
        private float refDx, refDy;
        private final float[] pos = new float[4]; // title x,y, close x,y
        private final Runnable holdDone = () -> {
            ready = true;
            Float[] v = vector();
            if (v == null) { cancelGesture(); return; }
            refDx = v[0]; refDy = v[1];
        };

        RewardsLayout(Context c) {
            super(c);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFF2F2F2);
            bg.setCornerRadius(dp(16));
            setBackground(bg);
            dim.setColor(Color.BLACK);
            dim.setCornerRadius(dp(16));
            dim.setAlpha(0);
            setForeground(dim);

            LinearLayout column = new LinearLayout(c);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setPadding(dp(16), dp(12), dp(16), dp(16));
            addView(column, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            title = new TextView(c);
            title.setTextColor(0xFF222222);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            title.setGravity(Gravity.CENTER_VERTICAL);
            title.setPadding(0, 0, dp(48), 0);
            column.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

            body = new TextView(c);
            body.setTextColor(0xFF444444);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = dp(4);
            column.addView(body, bp);

            stars = new StarsView(c);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sp.topMargin = dp(16);
            column.addView(stars, sp);

            close = new CloseView(c);
            close.setContentDescription(c.getString(R.string.oro_monitor_close));
            close.setOnClickListener(v -> { if (!multi && window != null) window.dismiss(); });
            addView(close, new LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.END));
        }

        private boolean inside(View v, float x, float y) {
            Rect r = new Rect(0, 0, v.getWidth(), v.getHeight());
            offsetDescendantRectToMyCoords(v, r);
            int slack = dp(8);
            r.inset(-slack, -slack);
            return r.contains(Math.round(x), Math.round(y));
        }
        private Float[] vector() {
            if (titleId < 0 || closeId < 0) return null;
            return new Float[] {pos[2] - pos[0], pos[3] - pos[1]};
        }
        private boolean updatePositions(MotionEvent ev) {
            int t = ev.findPointerIndex(titleId), c = ev.findPointerIndex(closeId);
            if (t < 0 || c < 0) return false;
            pos[0] = ev.getX(t); pos[1] = ev.getY(t); pos[2] = ev.getX(c); pos[3] = ev.getY(c);
            return true;
        }

        void cancelGesture() {
            handler.removeCallbacks(holdDone);
            if (dimAnimator != null) { dimAnimator.cancel(); dimAnimator = null; }
            dim.setAlpha(0);
            armed = false; ready = false; titleId = -1; closeId = -1;
        }
        private void arm(MotionEvent ev) {
            int t = -1, c = -1;
            for (int i = 0; i < ev.getPointerCount(); i++) {
                float x = ev.getX(i), y = ev.getY(i);
                if (c < 0 && inside(close, x, y)) c = i;
                else if (t < 0 && inside(title, x, y)) t = i;
            }
            if (t < 0 || c < 0) return;
            titleId = ev.getPointerId(t);
            closeId = ev.getPointerId(c);
            updatePositions(ev);
            armed = true;
            dimAnimator = ValueAnimator.ofInt(0, 44); // примерно 17% затемнения, заметно на светлом окне
            dimAnimator.setDuration(HOLD_MS);
            dimAnimator.addUpdateListener(a -> dim.setAlpha((Integer) a.getAnimatedValue()));
            dimAnimator.start();
            handler.postDelayed(holdDone, HOLD_MS);
        }

        private void trackGesture(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (done) return;
            if (!armed) {
                if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_DOWN
                    || action == MotionEvent.ACTION_MOVE) arm(ev);
                return;
            }
            switch (action) {
                case MotionEvent.ACTION_MOVE:
                    if (!updatePositions(ev)) { cancelGesture(); return; }
                    if (!ready) {
                        // До потемнения пальцы должны оставаться на своих элементах.
                        if (!inside(title, pos[0], pos[1]) || !inside(close, pos[2], pos[3])) cancelGesture();
                        return;
                    }
                    if (RewardGesture.isTurn(refDx, refDy, pos[2] - pos[0], pos[3] - pos[1])) {
                        done = true;
                        showAll = true;
                        if (ownsKeep()) keepShowAll = true;
                        cancelGesture();
                        stars.invalidate();
                    }
                    return;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    cancelGesture();
                    return;
                default:
            }
        }

        @Override public boolean dispatchTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) { multi = false; done = false; cancelGesture(); }
            if (ev.getPointerCount() >= 2) multi = true;
            trackGesture(ev);
            return super.dispatchTouchEvent(ev);
        }
    }

    /** Две строки по восемь мест: полученные закрашены цветом, остальные контуром. */
    private final class StarsView extends View {
        private static final int COLUMNS = 8;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path star = new Path();
        StarsView(Context c) {
            super(c);
            fill.setStyle(Paint.Style.FILL);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            int slot = width / COLUMNS;
            setMeasuredDimension(width, slot * (Rewards.MAX / COLUMNS));
        }
        private void buildStar(float outer) {
            star.reset();
            float inner = outer * 0.382f;
            for (int i = 0; i < 10; i++) {
                double angle = Math.toRadians(-90 + i * 36);
                float r = i % 2 == 0 ? outer : inner;
                float x = (float) (Math.cos(angle) * r), y = (float) (Math.sin(angle) * r);
                if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
            }
            star.close();
        }
        @Override protected void onDraw(Canvas canvas) {
            int slot = getWidth() / COLUMNS;
            buildStar(slot * 0.42f);
            for (int i = 0; i < Rewards.MAX; i++) {
                float cx = (i % COLUMNS) * slot + slot / 2f;
                float cy = (i / COLUMNS) * slot + slot / 2f;
                canvas.save();
                canvas.translate(cx, cy);
                // Места будущих звёзд пустые: никаких контуров и фантомов.
                if (showAll || i < earnedStars) {
                    fill.setColor(Rewards.color(i + 1));
                    canvas.drawPath(star, fill);
                }
                canvas.restore();
            }
        }
    }

    /** Крестик закрытия, нарисованный линиями (без символов Unicode). */
    private final class CloseView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        CloseView(Context c) {
            super(c);
            paint.setColor(0xFF222222);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(2.5f));
            setClickable(true);
            setFocusable(true);
        }
        @Override protected void onDraw(Canvas canvas) {
            float u = Math.min(getWidth(), getHeight());
            float a = u * 0.30f, b = u * 0.70f;
            canvas.drawLine(a, a, b, b, paint);
            canvas.drawLine(b, a, a, b, paint);
        }
    }
}
