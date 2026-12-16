package com.oro.testmonitor;

import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Local activity state. All calls must run on the same thread. */
public final class DailyProgress {
    /** Разрыв между тиками больше этого не засчитывается (сон, зависший интерфейс). */
    public static final long MAX_GAP_MS = 2000L;
    /** Диапазон случайной цели дня: от 2 до 7 минут, шаг 5 секунд (решение владельца 12.12.2026). */
    public static final int MIN_TARGET_SECONDS = 120;
    public static final int MAX_TARGET_SECONDS = 420;
    public final String day;
    public final int targetSeconds;
    private long activeMs;
    private long completedAt;
    private int completedDayNumber;
    private String completedName = "";
    private String completedVersion = "";
    private String completedZone = "";
    private String completedEdition = "";
    private long lastTick = -1;
    private long lastInteraction = -1;
    private boolean wasEligible;
    private final LinkedHashSet<String> functions = new LinkedHashSet<>();

    public DailyProgress(String day, int targetSeconds, long activeMs,
                         long completedAt, List<String> functions) {
        if (targetSeconds < MIN_TARGET_SECONDS || targetSeconds > MAX_TARGET_SECONDS || targetSeconds % 5 != 0)
            throw new IllegalArgumentException("Invalid target");
        this.day = day;
        this.targetSeconds = targetSeconds;
        this.activeMs = Math.max(0, Math.min(activeMs, targetSeconds * 1000L));
        this.completedAt = completedAt;
        this.functions.addAll(functions);
    }

    public static DailyProgress fresh(String day, Random random) {
        return new DailyProgress(day, MIN_TARGET_SECONDS + 5 * random.nextInt((MAX_TARGET_SECONDS - MIN_TARGET_SECONDS) / 5 + 1), 0, 0,
            new ArrayList<>());
    }

    public void freezeMetadata(String name, String version, String zone) {
        freezeMetadata(name, version, zone, "");
    }
    public void freezeMetadata(String name, String version, String zone, String edition) {
        if (isComplete() && completedZone.isEmpty()) {
            completedName = name; completedVersion = version; completedZone = zone;
            completedEdition = "PRO".equals(edition) || "FREE".equals(edition) ? edition : "";
        }
    }
    public void freezeDayNumber(int number) {
        if (isComplete() && completedDayNumber == 0 && number > 0) completedDayNumber = number;
    }
    public int completedDayNumber() { return completedDayNumber; }
    public String completedName() { return completedName; }
    public String completedVersion() { return completedVersion; }
    public String completedEdition() { return completedEdition; }
    /** Секунды в виде м:сс, например 225 -> 3:45. */
    public static String formatMinSec(int seconds) {
        int s = Math.max(0, seconds);
        return String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
    public String completedZone() { return completedZone; }

    public void interaction(long elapsed) { lastInteraction = elapsed; }

    public void functionUsed(String key) {
        if (!isComplete() && key != null && !key.trim().isEmpty()) functions.add(key);
    }

    public void tick(long elapsed, long wallTime, boolean eligible) {
        if (!isComplete() && wasEligible && eligible && lastTick >= 0 && elapsed >= lastTick) {
            // Never credit large gaps caused by sleeping, blocked UI, or process suspension.
            long delta = elapsed - lastTick;
            if (delta <= MAX_GAP_MS && delta > 0 && inactivityAllows(elapsed)) {
                activeMs = Math.min(targetSeconds * 1000L, activeMs + delta);
                if (activeMs == targetSeconds * 1000L) completedAt = wallTime;
            }
        }
        lastTick = elapsed;
        wasEligible = eligible;
    }

    /**
     * ЗАГЛУШКА датчика бездействия: отключён решением владельца 12.12.2026, всегда разрешает счёт.
     * Прежняя логика (касание не реже раза в 30 секунд) убрана. Счёт определяют только условия
     * eligible: приложение на экране, экран включён, есть интернет.
     */
    private boolean inactivityAllows(long elapsed) { return true; }

    public void pause() { lastTick = -1; wasEligible = false; lastInteraction = -1; }
    public boolean isIdle(long elapsed) { return !inactivityAllows(elapsed); }
    public boolean isComplete() { return completedAt > 0; }
    public long activeMs() { return activeMs; }
    public long completedAt() { return completedAt; }
    public int remainingSeconds() {
        return (int)((targetSeconds * 1000L - activeMs + 999L) / 1000L);
    }
    public List<String> functions() { return new ArrayList<>(functions); }
}
