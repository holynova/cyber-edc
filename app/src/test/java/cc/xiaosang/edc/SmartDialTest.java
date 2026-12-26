package cc.xiaosang.edc;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import static cc.xiaosang.edc.Toy.*;

public class SmartDialTest {
    private final List<Pulse> events = new ArrayList<>();

    private SmartDial dial(Toy mode,int value) {
        SmartDial d=new SmartDial(mode,value,events::add);
        d.grab(0);
        return d;
    }

    @Test public void detentsIgnoreJitterAndSkipBacklogsInBothDirections() {
        SmartDial d=dial(DIAL,24);
        d.drag(9,100);
        d.drag(-1,120);
        d.drag(1,130);
        assertEquals("02",d.readout());
        assertEquals(1,events.size());
        d.drag(-69,210);
        assertEquals("21",d.readout());
        assertEquals(List.of(Pulse.TOOTH,Pulse.MARK),events);
    }

    @Test public void bothEndsLatchWithoutAccumulatingExcessTravel() {
        SmartDial d=dial(RECOIL,400);
        d.drag(160,150);
        d.drag(60,210);
        d.drag(-2,300);
        assertEquals(118,d.angle(),0);
        d.drag(2,340);
        assertEquals(1,events.size());
        d.drag(-100,480);
        d.drag(-150,600);
        assertEquals(-120,d.angle(),0);
        assertEquals(List.of(Pulse.STOP,Pulse.STOP),events);
    }

    @Test public void springOvershootsAndSettlesWithASingleImpactEvenIfFramesDrop() {
        for(int side:new int[]{-1,1}) {
            events.clear();
            SmartDial d=dial(RECOIL,400);
            d.drag(side*70,200);
            assertEquals(400,d.lift(220));
            d.frame(.5);
            assertTrue(side*d.angle()<0);
            d.frame(1);
            assertEquals(0,d.angle(),0);
            assertEquals(List.of(Pulse.MARK),events);
            d.grab(800);
            d.drag(-side*60,950);
            d.lift(960);
            d.frame(1);
            assertEquals(2,events.size());
        }
    }

    @Test public void liftTwitchDoesNotKillMomentumButHoldingStillDoes() {
        SmartDial d=dial(FLYWHEEL,2);
        d.drag(72,80);
        d.drag(-.4,89);
        assertEquals(2000,d.lift(91));
        assertTrue(events.isEmpty());
        d.frame(.25);
        d.grab(601);
        d.drag(-60,680);
        assertEquals(105,d.lift(900));
        assertEquals(List.of(Pulse.MARK),events);
    }

    @Test public void flywheelDisengagesAtSpeedThenCatchesOneTooth() {
        SmartDial d=dial(FLYWHEEL,2);
        d.drag(15,200);
        assertEquals(List.of(Pulse.TOOTH),events);
        d.drag(50,240);
        assertTrue(d.flying());
        assertEquals(2000,d.lift(250));
        d.frame(.8);
        assertEquals(1,events.size());
        d.frame(1);
        assertFalse(d.flying());
        assertEquals(0,d.angle()%15,0);
        assertEquals(List.of(Pulse.TOOTH,Pulse.MARK),events);
    }
}
