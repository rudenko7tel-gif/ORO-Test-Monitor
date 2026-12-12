package com.oro.testmonitor;

/** Математика скрытого жеста «показать все награды»: поворот двух пальцев против часовой стрелки. */
final class RewardGesture {
    /** Достаточный поворот, градусов (решение владельца: хотя бы 15). */
    static final double TURN_DEGREES = 15.0;
    private RewardGesture() {}

    /**
     * Поворот вектора между двумя пальцами, градусов против часовой стрелки на экране.
     * Ось Y экрана направлена вниз, поэтому визуально против часовой угол atan2 уменьшается.
     */
    static double ccwDegrees(double refDx, double refDy, double dx, double dy) {
        double d = Math.toDegrees(Math.atan2(dy, dx) - Math.atan2(refDy, refDx));
        while (d > 180) d -= 360;
        while (d <= -180) d += 360;
        return -d;
    }
    static boolean isTurn(double refDx, double refDy, double dx, double dy) {
        return ccwDegrees(refDx, refDy, dx, dy) >= TURN_DEGREES - 1e-6; // допуск на шум вычислений
    }
}
