package cc.xiaosang.edc;

import org.junit.Test;
import static org.junit.Assert.*;

public class DetentsTest {
    @Test public void hoveringDoesNotChatter() {
        Detents d = new Detents(0);
        for (double x : new double[]{.46,.51,.48,.53,.49,.51}) assertFalse(d.move(x));
        assertTrue(d.move(.58));
        assertEquals(1, d.index());
        assertFalse(d.move(.46));
        assertTrue(d.move(.41));
        assertEquals(0, d.index());
    }

    @Test public void rapidFlickEndsOnTheLastCrossedNotch() {
        Detents d = new Detents(0);
        assertTrue(d.move(3.54));
        assertEquals(3, d.index());
        assertTrue(d.move(16.58));
        assertEquals(17, d.index());
        assertFalse(d.move(16.54));
        assertTrue(d.move(-16.58));
        assertEquals(-17, d.index());
    }

    @Test public void crossingTheSeamDoesNotSpinAFullTurn() {
        double a = Math.toRadians(179);
        assertEquals(2, Math.toDegrees(Detents.turn(a, -a)), 1e-9);
        assertEquals(-2, Math.toDegrees(Detents.turn(-a, a)), 1e-9);
    }
}
