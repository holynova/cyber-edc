package cc.xiaosang.edc;

import org.junit.Test;
import static org.junit.Assert.*;

public class PatternTest {
    @Test public void allPresetsArePlayableAndEditable() {
        for (Pattern p : Pattern.presets()) {
            Pattern copy = Pattern.decode(p.encode());
            assertEquals(p.description(), copy.description());
            for (boolean basic : new boolean[]{true,false}) {
                Pattern.Signal s = copy.render(basic);
                assertFalse(s.silent());
                assertTrue(s.total() <= Pattern.MAX_MS);
                assertEquals(s.durations().length, s.levels().length);
                long sum = 0;
                for (long d : s.durations()) { assertTrue(d > 0); sum += d; }
                assertEquals(sum, s.total());
            }
        }
    }
    @Test public void plainVibrationKeepsGapsAndDropsTrailingPause() {
        Pattern p = new Pattern("双拍",2, 128,80,20, 255,30,100);
        assertArrayEquals(new long[]{80,20,30,100,80,20,30}, p.render(true).durations());
        assertArrayEquals(new int[]{-1,0,-1,0,-1,0,-1}, p.render(true).levels());
        assertEquals(360, p.render(true).total());
    }
    @Test public void fullScaleAndSilence() {
        Pattern p = Pattern.presets().get(0);
        assertArrayEquals(new int[]{255}, p.render(false).levels());
        assertEquals(350,p.render(false).total());
        p.gain = 0;
        assertTrue(p.render(true).silent());
        assertTrue(p.render(false).silent());
    }
    @Test public void frequencyIsRepeatRate() {
        Pattern p = new Pattern("测试", 10, 255,60,40);
        assertEquals(10,p.render(false).hz(),0);
        p.speed = 200;
        assertEquals(20,p.render(false).hz(),0);
        assertEquals(480,p.render(false).total());
    }
    @Test public void contiguousBinarySegmentsMerge() {
        Pattern p = new Pattern("阶梯", 1, 20,60,0, 230,170,0);
        assertArrayEquals(new long[]{230}, p.render(true).durations());
        assertArrayEquals(new int[]{20,230}, p.render(false).levels());
    }
    @Test public void dutyCyclePreservesSelectedLevel() {
        Pattern p = new Pattern("节奏",1, 80,10,200, 120,90,0);
        p.setRhythm(1, 4, 20, 2);
        assertArrayEquals(new long[]{50,200,50}, p.render(false).durations());
        assertArrayEquals(new int[]{120,0,120}, p.render(false).levels());
        assertEquals(4,p.render(false).hz(),0);
    }
    @Test public void extremeValidRhythmsHaveBothPhases() {
        Pattern p = Pattern.presets().get(0);
        p.setRhythm(0,50,95,2);
        assertArrayEquals(new long[]{19,1,19}, p.render(false).durations());
        p.setRhythm(0,.2,5,2);
        assertArrayEquals(new long[]{250,4750,250}, p.render(false).durations());
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsOutOfRange() {
        Pattern.decode("坏数据;100,100,1;256,40,0");
    }
}
