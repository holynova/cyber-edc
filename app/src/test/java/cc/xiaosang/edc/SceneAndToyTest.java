package cc.xiaosang.edc;

import org.junit.Test;
import java.util.HashSet;
import java.util.Arrays;
import static org.junit.Assert.*;

public class SceneAndToyTest {
    @Test public void newPresetsKeepPulseWidthsAndHaveDifferentRhythms() {
        HashSet<String> rhythms=new HashSet<>();
        for (Pattern p:Scenes.presets()) {
            if (Scenes.bed(p.name)==Scenes.Bed.NONE) continue;
            assertEquals(100,p.gain);
            assertTrue(rhythms.add(Arrays.toString(p.render(false).durations())));
            for (Pattern.Step step:p.steps) {
                assertTrue(step.on()>=36 && step.on()<=44);
                assertTrue(step.off()>0);
            }
            assertEquals(p.encode(),Pattern.decode(p.encode()).encode());
            assertTrue(p.render(false).total()<=Pattern.MAX_MS);
        }
        assertEquals(17,rhythms.size());
        assertEquals(36,Scenes.presets().size());
    }

    @Test public void everySceneIsReproducibleAndSavedWithSoundMapping() {
        for (Scenes scene:Scenes.values()) {
            Pattern p=scene.pattern();
            assertEquals(p.encode(),scene.pattern().encode());
            assertEquals(scene.bed,Scenes.bed(Pattern.decode(p.encode()).name));
        }
    }

    @Test public void toysMigrateWideProfilesAndKeepFullMainImpacts() {
        assertEquals(17,Toy.values().length);
        assertEquals(40,Toy.DEFAULT_WIDTH);
        for(int old:new int[]{-1,0,29,61,80,150}) assertEquals(40,Toy.width(old));
        for(int width=30;width<=60;width++) {
            assertEquals(width,Toy.width(width));
            for(Pulse.Driver driver:Pulse.Driver.values()) {
                assertEquals(width,Pulse.TOOTH.strike(100,0,driver,width).duration());
                for(Pulse p:Pulse.values()) {
                    Pulse.Strike hit=p.strike(100,0,driver,width);
                    assertTrue(hit.duration()>=30 && hit.duration()<=60);
                    assertEquals(255,hit.amplitude());
                }
            }
        }
    }

    @Test public void pawlLocksBehindEachCrossedToothInEitherDirection() {
        for(int sign:new int[]{1,-1}) {
            assertEquals(0,Toy.ratchet(0,-sign*.8,sign,0),0);
            assertEquals(sign*1.5,Toy.ratchet(0,sign*1.5,sign,0),0);
            assertEquals(sign,Toy.ratchet(sign*1.3,-sign*2,sign,sign),0);
        }
    }
    @Test public void meshedGearsReverseDirectionAndMatchToothTravel() {
        assertEquals(-.75,Toy.gearTurn(1,true),.0001);
        assertEquals(1,Toy.gearTurn(1,false),0);
        assertEquals(-12,Toy.gearTurn(1,true)*16,.0001);
    }
    @Test public void joystickWrapsAcrossRightEdge() {
        assertEquals(0,Toy.sector(70,-1,8));
        assertEquals(0,Toy.sector(70,1,8));
        assertEquals(2,Toy.sector(0,70,8));
        assertEquals(4,Toy.sector(-70,0,8));
    }
}
