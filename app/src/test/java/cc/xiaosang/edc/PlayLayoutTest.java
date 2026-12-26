package cc.xiaosang.edc;

import org.junit.Test;
import static org.junit.Assert.*;

public class PlayLayoutTest {
    @Test public void navigationDoesNotOverlapAnyToy() {
        for(Toy toy:Toy.values())for(int w:new int[]{320,360,412,600})
            for(int h:new int[]{176,410,500,640,770,990})
                for(boolean single:new boolean[]{false,true}) {
                    float height=toy.frameHeight()*PlayLayout.scale(toy,w,h,single);
                    float center=PlayLayout.center(h,height,single);
                    float dock=PlayLayout.dockTop(h,single);
                    assertTrue(center-height/2>=-.001f);
                    assertTrue(center+height/2<=h+.001f);
                    assertTrue(dock>=0 && dock+PlayLayout.DOCK_HEIGHT<=h);
                    if(single) assertTrue(dock+PlayLayout.DOCK_HEIGHT<center-height/2);
                    else assertTrue(dock>center+height/2);
                }
    }

    @Test public void oneHandMovesEveryToyDownAndRespectsSizeCaps() {
        for(Toy toy:Toy.values()) {
            float small=PlayLayout.scale(toy,412,754,true);
            float large=PlayLayout.scale(toy,412,754,false);
            assertTrue(small<=large);
            assertEquals(small,PlayLayout.scale(toy,412,1100,true),.001);
            float low=PlayLayout.center(754,small*toy.frameHeight(),true);
            float middle=PlayLayout.center(754,large*toy.frameHeight(),false);
            assertTrue(low>middle);
            assertEquals(337,middle,.001);
        }
    }
}
