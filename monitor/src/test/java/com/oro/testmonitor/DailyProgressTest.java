package com.oro.testmonitor;
import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class DailyProgressTest {
    @Test public void formatMinSec() {
        org.junit.Assert.assertEquals("3:45", DailyProgress.formatMinSec(225));
        org.junit.Assert.assertEquals("2:00", DailyProgress.formatMinSec(120));
        org.junit.Assert.assertEquals("7:00", DailyProgress.formatMinSec(420));
        org.junit.Assert.assertEquals("0:05", DailyProgress.formatMinSec(5));
    }
    @Test public void randomTargets() {
        Random r = new Random(42);
        int min=Integer.MAX_VALUE,max=0;
        for(int i=0;i<20000;i++){
            int t=DailyProgress.fresh("2026-12-08",r).targetSeconds;
            assertTrue(t>=120 && t<=420 && t%5==0);
            min=Math.min(min,t);max=Math.max(max,t);
        }
        // Весь диапазон 2-7 минут достижим: крайние значения выпадают.
        assertEquals(120,min);
        assertEquals(420,max);
    }
    @Test(expected=IllegalArgumentException.class) public void targetOver7MinutesRejected() {
        new DailyProgress("2026-12-08",425,0,0,new java.util.ArrayList<>());
    }
    @Test public void oldTargetsStillValid() {
        new DailyProgress("2026-12-08",180,0,0,new java.util.ArrayList<>());
    }
    @Test public void noInactivityPauseAndOfflineStops() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(1));
        // Датчик бездействия отключён: касаний нет совсем, время всё равно идёт.
        for(int i=0;i<=40;i++) p.tick(i*1000L,100000+i*1000L,true);
        assertEquals(40000,p.activeMs());
        assertFalse(p.isIdle(41000));
        // Пропал интернет (или погас экран): интервал не засчитывается.
        p.tick(41000,141000,false);
        assertEquals(40000,p.activeMs());
        p.tick(42000,142000,true);
        assertEquals(40000,p.activeMs());
        p.tick(43000,143000,true);
        assertEquals(41000,p.activeMs());
    }
    @Test public void completionFrozen() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(2));
        p.functionUsed("open");p.functionUsed("open");p.functionUsed("save");
        for(int i=0;i<=p.targetSeconds;i++) p.tick(i*1000L,100000+i*1000L,true);
        assertTrue(p.isComplete());
        long end=p.completedAt();
        p.functionUsed("later");p.tick(400000,500000,true);
        assertEquals(end,p.completedAt());assertEquals(2,p.functions().size());
    }

    @Test public void resumeDoesNotCreditBackground() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(3));
        p.tick(0,100000,true);
        p.tick(1000,101000,true);
        p.pause();
        p.tick(60000,160000,true);
        p.tick(61000,161000,true);
        // Минута в фоне не засчитана; после возврата засчитана только секунда на экране.
        assertEquals(2000,p.activeMs());
    }
    @Test public void frozenMetadataSurvivesReconstruction() {
        DailyProgress p=new DailyProgress("2026-12-08",120,120000,123456,
            java.util.Arrays.asList("open","save"));
        p.freezeMetadata("Demo","1.0","Europe/Berlin");
        p.freezeMetadata("Changed","2.0","UTC");
        assertEquals("Demo",p.completedName());
        assertEquals("1.0",p.completedVersion());
        assertEquals("Europe/Berlin",p.completedZone());
        assertEquals(123456,p.completedAt());
        assertEquals(0,p.remainingSeconds());
    }
    @Test public void stalledUiDoesNotCreditLongGap() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(4));
        p.tick(0,100000,true);
        p.tick(10000,110000,true);
        assertEquals(0,p.activeMs());
    }

    @Test public void editionFrozenAtCompletion() {
        DailyProgress p=new DailyProgress("2026-12-08",120,120000,123456,
            java.util.Collections.emptyList());
        p.freezeMetadata("Demo","1.0","UTC","FREE");
        p.freezeMetadata("Demo","1.0","UTC","PRO");
        assertEquals("FREE",p.completedEdition());
        DailyProgress restored=new DailyProgress(p.day,p.targetSeconds,p.activeMs(),
            p.completedAt(),p.functions());
        restored.freezeMetadata(p.completedName(),p.completedVersion(),p.completedZone(),p.completedEdition());
        assertEquals("FREE",restored.completedEdition());
    }
    @Test public void optionalEditionIsNotInvented() {
        DailyProgress p=new DailyProgress("2026-12-08",120,120000,123456,
            java.util.Collections.emptyList());
        p.freezeMetadata("Demo","1.0","UTC","UNSPECIFIED");
        assertEquals("",p.completedEdition());
    }

    @Test public void dayNumberOnlyForCompletedProgress() {
        DailyProgress p=DailyProgress.fresh("2026-12-08",new Random(5));
        p.freezeDayNumber(1);
        assertEquals(0,p.completedDayNumber());
    }
    @Test public void completedDayNumberIsImmutable() {
        DailyProgress p=new DailyProgress("2026-12-08",120,120000,123456,
            java.util.Collections.emptyList());
        p.freezeDayNumber(3);
        p.freezeDayNumber(4);
        assertEquals(3,p.completedDayNumber());
        DailyProgress restored=new DailyProgress(p.day,p.targetSeconds,p.activeMs(),
            p.completedAt(),p.functions());
        restored.freezeDayNumber(p.completedDayNumber());
        assertEquals(3,restored.completedDayNumber());
    }
}
