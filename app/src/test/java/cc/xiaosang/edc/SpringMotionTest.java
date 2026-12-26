package cc.xiaosang.edc;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class SpringMotionTest {
    @Test public void threeDialsAndThreeSpringsHaveIndependentControls() {
        int rotary=0, springs=0;
        for(Toy toy:Toy.values()) {
            if(toy.dial()) rotary++;
            if(toy.spring()) springs++;
            assertTrue(toy.choices.length==2 || toy.choices.length==4);
            for(int n:toy.choices)assertFalse(toy.label(n).isEmpty());
        }
        assertEquals(3,rotary);
        assertEquals(3,springs);
        assertEquals(Toy.RECOIL,Toy.restore("DIAL","SPRING"));
        assertEquals(Toy.FLYWHEEL,Toy.restore("DIAL","FLY"));
        assertEquals(Toy.DIAL,Toy.restore("DIAL","STOPS"));
        assertEquals(Toy.DIAL,Toy.restore("SWITCH","FLY"));
        assertEquals(Toy.SLIDE,Toy.restore("SLIDE","FLY"));
    }

    @Test public void favoritesLeadTheGalleryAndRestoreByName() {
        Toy[] order=Toy.values();
        assertArrayEquals(new Toy[]{Toy.SLIDE,Toy.KEY,Toy.SPINNER,Toy.PRESS,Toy.RETURN},
                java.util.Arrays.copyOf(order,5));
        for(Toy toy:order) assertEquals(toy,Toy.restore(toy.name(),""));
    }

    @Test public void ridgesTrackDragAcrossZeroAndFrameSeam() {
        assertEquals(0,Toy.rollerFrame(0));
        assertEquals(1,Toy.rollerFrame(1.0/12));
        assertEquals(11,Toy.rollerFrame(-1.0/12));
        for(int i=-36;i<=36;i++)assertEquals(Math.floorMod(i,12),Toy.rollerFrame(i/12.0));
    }

    @Test public void axesRespectStopsAndEachHasADistinctPeriod() {
        assertEquals(0,SpringMotion.limit(Toy.PRESS,-1),0);
        assertEquals(-1,SpringMotion.limit(Toy.TORSION,-2),0);
        assertEquals(-.67,SpringMotion.limit(Toy.SHUTTLE,-.67),0);
        for(Toy t:List.of(Toy.PRESS,Toy.TORSION,Toy.SHUTTLE))assertEquals(1,SpringMotion.limit(t,2),0);
        assertTrue(SpringMotion.period(Toy.PRESS)<SpringMotion.period(Toy.SHUTTLE));
        assertTrue(SpringMotion.period(Toy.SHUTTLE)<SpringMotion.period(Toy.TORSION));
    }

    @Test public void galleryUsesTheExactRelaxedCoils() {
        for(Toy toy:List.of(Toy.PRESS,Toy.SHUTTLE)) {
            int rest=SpringMotion.restLength(toy);
            assertEquals(rest,SpringMotion.coilLength(SpringMotion.coilFrame(rest)));
        }
        assertEquals(240,SpringMotion.restLength(Toy.PRESS));
        assertEquals(176,SpringMotion.restLength(Toy.SHUTTLE));
    }

    @Test public void longCoilsStayWithinRenderedPitchesAndClearBothStops() {
        for(Toy toy:List.of(Toy.PRESS,Toy.SHUTTLE))for(int count:toy.choices) {
            SpringMotion motion=new SpringMotion(1,count);
            for(int step=0;step<=1000;step++) {
                float offset=(float)(motion.at(step/1000.0)*SpringMotion.travel(toy));
                float rest=SpringMotion.restLength(toy);
                checkPitch(rest-offset);
                if(toy==Toy.SHUTTLE) checkPitch(rest+offset);
                else assertTrue(Math.abs(SpringMotion.PRESS_REST+offset)+25<SpringMotion.END-8);
            }
        }
        assertTrue(SpringMotion.travel(Toy.TORSION)+36<150);
    }

    private void checkPitch(float length) {
        assertTrue(length>=64);
        int frame=SpringMotion.coilFrame(length);
        assertTrue(Math.abs(length-SpringMotion.coilLength(frame))<=8);
    }

    @Test public void everyCycleReversesAndLosesEnergyBeforeRest() {
        for(int count=2;count<=5;count++)for(double start:new double[]{-1,-.41,.32,1}) {
            SpringMotion motion=new SpringMotion(start,count);
            assertEquals(start,motion.at(0),0);
            double last=start;
            for(int i=1;i<2*count;i++) {
                double next=motion.at(i/(2.0*count));
                assertTrue(last*next<0);
                assertTrue(Math.abs(next)<Math.abs(last));
                last=next;
            }
            assertEquals(0,motion.at(1),0);
        }
    }

    @Test public void crossingsWeakenDoNotDoubleFireOrReplayAfterFrameDrops() {
        SpringMotion motion=new SpringMotion(1,5);
        assertNull(motion.strike(0));
        assertEquals(Pulse.MARK,motion.strike(.07));
        assertNull(motion.strike(.08));
        assertEquals(Pulse.TOOTH,motion.strike(.38));
        assertNull(motion.strike(.39));
        assertEquals(Pulse.UP,motion.strike(.57));
        assertNull(motion.strike(.97));
        assertNull(motion.strike(1));
        assertNull(new SpringMotion(.08,3).strike(.12));
    }
}
