package com.oro.testmonitor;
import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class DailyProgressTest {
    @Test public void randomTargets() {
        Random r = new Random(42);
        for(int i=0;i<1000;i++){
            int t=DailyProgress.fresh("2026-12-08",r).targetSeconds;
            assertTrue(t>=120 && t<=180 && t%5==0);
        }
    }
    @Test public void idleAndOffline() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(1));
        p.interaction(0);
        for(int i=0;i<=40;i++) p.tick(i*1000L,100000+i*1000L,true);
        assertEquals(30000,p.activeMs());
        p.tick(41000,141000,false);
        p.interaction(42000);
        p.tick(42000,142000,true);
        assertEquals(30000,p.activeMs());
        p.tick(43000,143000,true);
        assertEquals(31000,p.activeMs());
    }
    @Test public void completionFrozen() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(2));
        p.functionUsed("open");p.functionUsed("open");p.functionUsed("save");
        for(int i=0;i<=p.targetSeconds;i++){
            if(i%10==0)p.interaction(i*1000L);
            p.tick(i*1000L,100000+i*1000L,true);
        }
        // Interaction exactly at tick boundaries may conservatively lose intervals.
        for(int i=p.targetSeconds+1;!p.isComplete() && i<300;i++){
            if(i%10==0)p.interaction(i*1000L);
            p.tick(i*1000L,100000+i*1000L,true);
        }
        assertTrue(p.isComplete());
        long end=p.completedAt();
        p.functionUsed("later");p.tick(400000,500000,true);
        assertEquals(end,p.completedAt());assertEquals(2,p.functions().size());
    }
}
