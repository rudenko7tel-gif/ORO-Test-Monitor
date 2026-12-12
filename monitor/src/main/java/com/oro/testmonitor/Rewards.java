package com.oro.testmonitor;

/**
 * Награды-звёзды. Цвета вшиты в код намертво (решение владельца 12.12.2026):
 * не читаются из настроек и файлов. За каждый завершённый день одна звезда,
 * цвет определяется порядковым номером завершённого дня. Максимум 16 звёзд.
 */
public final class Rewards {
    public static final int MAX = 16;
    // 1 жёлтый, 2 жёлтый, 3 синий, 4 красный, 5 красный, 6 фиолетовый, 7 зелёный, 8 оранжевый,
    // 9 коричневый, 10 коричневый, 11 синий, 12 розовый, 13 оранжевый, 14 фиолетовый, 15 зелёный, 16 розовый
    private static final int[] COLORS = {
        0xFFF2D100, 0xFFF2D100, 0xFF2456D6, 0xFFE02424, 0xFFE02424, 0xFF7B2FBE, 0xFF2E9E3E, 0xFFF28C28,
        0xFF8B5A2B, 0xFF8B5A2B, 0xFF2456D6, 0xFFF06EAA, 0xFFF28C28, 0xFF7B2FBE, 0xFF2E9E3E, 0xFFF06EAA
    };
    private Rewards() {}

    /** Цвет звезды за день номер 1..16 (ARGB). */
    public static int color(int dayNumber) {
        if (dayNumber < 1 || dayNumber > MAX) throw new IllegalArgumentException("Day number 1..16");
        return COLORS[dayNumber - 1];
    }
    /** Сколько звёзд получено при данном числе завершённых дней: не больше 16. */
    public static int earned(int completedDays) {
        return Math.max(0, Math.min(completedDays, MAX));
    }
}
