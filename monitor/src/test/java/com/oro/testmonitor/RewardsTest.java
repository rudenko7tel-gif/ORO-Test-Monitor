package com.oro.testmonitor;
import org.junit.Test;
import static org.junit.Assert.*;

public class RewardsTest {
    // 1 жёлтый, 2 жёлтый, 3 синий, 4 красный, 5 красный, 6 фиолетовый, 7 зелёный, 8 оранжевый,
    // 9 коричневый, 10 коричневый, 11 синий, 12 розовый, 13 оранжевый, 14 фиолетовый, 15 зелёный, 16 розовый
    private static final int Y=0xFFF2D100, B=0xFF2456D6, R=0xFFE02424, V=0xFF7B2FBE, G=0xFF2E9E3E,
        O=0xFFF28C28, N=0xFF8B5A2B, P=0xFFF06EAA;
    private static final int[] EXPECTED={Y,Y,B,R,R,V,G,O,N,N,B,P,O,V,G,P};

    @Test public void sequenceIsFixed() {
        assertEquals(16,Rewards.MAX);
        for(int d=1;d<=16;d++) assertEquals("day "+d,EXPECTED[d-1],Rewards.color(d));
    }
    @Test public void firstTwoAreYellowAndEachColorTwice() {
        assertEquals(Rewards.color(1),Rewards.color(2));
        java.util.Map<Integer,Integer> counts=new java.util.HashMap<>();
        for(int d=1;d<=16;d++) counts.merge(Rewards.color(d),1,Integer::sum);
        assertEquals(8,counts.size());
        for(int n:counts.values()) assertEquals(2,n);
    }
    @Test public void noMoreThanTwoSameInARow() {
        for(int d=3;d<=16;d++)
            assertFalse(Rewards.color(d)==Rewards.color(d-1) && Rewards.color(d-1)==Rewards.color(d-2));
    }
    @Test public void earnedStopsGrowingAt16() {
        assertEquals(0,Rewards.earned(0));
        assertEquals(5,Rewards.earned(5));
        assertEquals(16,Rewards.earned(16));
        assertEquals(16,Rewards.earned(17));
        assertEquals(16,Rewards.earned(500));
        assertEquals(0,Rewards.earned(-3));
    }
    @Test(expected=IllegalArgumentException.class) public void dayZeroRejected() { Rewards.color(0); }
    @Test(expected=IllegalArgumentException.class) public void day17Rejected() { Rewards.color(17); }
}
