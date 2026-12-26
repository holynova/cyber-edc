package cc.xiaosang.edc;

import org.junit.Test;
import static cc.xiaosang.edc.Pulse.*;
import static cc.xiaosang.edc.Pulse.Driver.*;
import static org.junit.Assert.*;

public class PulseTest {
    @Test public void selectsOnlyAvailableEffects() {
        assertEquals(NATIVE, Driver.choose(true, true, 0));
        assertEquals(WAVE, Driver.choose(true, true, 1));
        assertEquals(WAVE, Driver.choose(false, true, 0));
        assertEquals(BASIC, Driver.choose(false, false, 0));
        assertEquals(BASIC, Driver.choose(true, true, 2));
    }

    @Test public void failedPrimitivesPreserveAmplitudeWhenPossible() {
        assertEquals(WAVE, NATIVE.fallback(true));
        assertEquals(BASIC, NATIVE.fallback(false));
        assertEquals(BASIC, WAVE.fallback(true));
    }

    @Test public void onlyEndStopsHaveASecondImpact() {
        for (Pulse p : Pulse.values()) assertEquals(p == STOP, p.strike(65, 24, NATIVE).echo());
        assertEquals(24, STOP.strike(65, 24, WAVE).pause());
        assertFalse(STOP.strike(65, 24, BASIC).echo());
        assertFalse(STOP.strike(65, 0, NATIVE).echo());
    }

    @Test public void recognizableAccents() {
        assertEquals(166, STOP.strike(65, 0, WAVE).amplitude());
        assertTrue(STEP.strike(65, 0, WAVE).amplitude() < 166);
        assertTrue(DOWN.strike(65, 0, BASIC).fallbackMs() > UP.strike(65, 0, BASIC).fallbackMs());
        assertTrue(TOOTH.strike(65, 0, NATIVE).scale() < MARK.strike(65, 0, NATIVE).scale());
    }

    @Test public void enhancedModesReachFullAmplitudeWithoutChangingLegacyWeights() {
        for (int width : new int[]{40, 80, 150}) {
            for (Pulse p : Pulse.values()) {
                assertEquals(255, p.strike(100, 24, WAVE, width).amplitude());
                assertEquals(128, p.strike(50, 24, WAVE, width).amplitude());
                assertEquals(p == STOP, p.strike(100, 24, WAVE, width).echo());
                assertEquals(p.strike(100, 24, NATIVE), p.strike(100, 24, NATIVE, 0));
            }
            for (Pulse p : new Pulse[]{TOOTH, STEP, DOWN})
                assertEquals(width, p.strike(100, 0, WAVE, width).duration());
        }
    }

    @Test public void fullPowerAccentsUseTiming() {
        assertEquals(42, MARK.strike(100, 0, WAVE, 40).duration());
        assertEquals(46, STOP.strike(100, 0, WAVE, 44).duration());
        assertEquals(34, UP.strike(50, 0, WAVE, 36).duration());
        assertEquals(60, STOP.strike(100, 0, WAVE, 59).duration());
        assertEquals(30, UP.strike(100, 0, WAVE, 31).duration());
        assertEquals(150, DOWN.strike(100, 0, BASIC, 150).duration());
        assertTrue(DOWN.strike(50, 0, BASIC, 150).duration() < 150);
        assertFalse(STOP.strike(100, 24, BASIC, 150).echo());
    }

    @Test public void enhancedModePrefersWaveAndFallsBackByCapability() {
        assertEquals(WAVE, Pulse.output(80, false, true, true, 0));
        assertEquals(BASIC, Pulse.output(150, false, true, false, 0));
        assertEquals(RESONANT, Pulse.output(40, true, true, true, 0));
        assertEquals(NATIVE, Pulse.output(0, true, true, true, 0));
        assertEquals(WAVE, RESONANT.fallback(true));
        assertEquals(BASIC, RESONANT.fallback(false));
    }

    @Test public void envelopeRespectsDeviceTimingBounds() {
        Resonance resonance = new Resonance(160f, 10, 100);
        assertEquals(30, resonance.total(20));
        assertEquals(80, resonance.total(80));
        assertEquals(120, resonance.total(150));
    }
}
