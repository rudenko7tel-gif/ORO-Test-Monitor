package com.oro.testmonitor;
import org.junit.Test;
import static org.junit.Assert.*;

public class RewardGestureTest {
    // Ось Y экрана направлена вниз. Вектор вправо (1,0); визуально против часовой стрелки он уходит вверх.
    private static double[] rotate(double dx,double dy,double degrees,boolean ccwOnScreen) {
        double a=Math.toRadians(ccwOnScreen?-degrees:degrees);
        return new double[]{dx*Math.cos(a)-dy*Math.sin(a), dx*Math.sin(a)+dy*Math.cos(a)};
    }
    @Test public void ccwTurnOf15IsEnough() {
        double[] v=rotate(100,0,15,true);
        assertTrue(RewardGesture.isTurn(100,0,v[0],v[1]));
        assertEquals(15,RewardGesture.ccwDegrees(100,0,v[0],v[1]),1e-6);
    }
    @Test public void ccwTurnOf14IsNotEnough() {
        double[] v=rotate(100,0,14,true);
        assertFalse(RewardGesture.isTurn(100,0,v[0],v[1]));
    }
    @Test public void clockwiseTurnNeverCounts() {
        for(int deg=5;deg<=180;deg+=5) {
            double[] v=rotate(100,0,deg,false);
            assertFalse("cw "+deg,RewardGesture.isTurn(100,0,v[0],v[1]));
        }
    }
    @Test public void upOnScreenIsCounterClockwise() {
        // Вектор вправо стал вектором вверх (y уменьшился): поворот на 90 градусов против часовой.
        assertEquals(90,RewardGesture.ccwDegrees(100,0,0,-100),1e-6);
    }
    @Test public void worksAcrossAngleWrapAround() {
        // Начало около 175 градусов, поворот против часовой через границу +-180.
        double[] ref={Math.cos(Math.toRadians(175)),Math.sin(Math.toRadians(175))};
        double[] v=rotate(ref[0],ref[1],20,true);
        assertEquals(20,RewardGesture.ccwDegrees(ref[0],ref[1],v[0],v[1]),1e-6);
    }
}
