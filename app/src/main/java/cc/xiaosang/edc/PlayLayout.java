package cc.xiaosang.edc;

/** Stage coordinates in dp, excluding system insets and the mode bar. */
final class PlayLayout {
    static final int DOCK_HEIGHT=56;
    private static final int RESERVED=80;
    private static final float SPRING_SCALE=.88f;

    static float scale(Toy toy,float w,float h,boolean single) {
        float cap=switch(toy) {
            case KEY -> .71f;
            case SLIDE, BOLT -> .98f;
            case PRESS, SHUTTLE, TORSION -> SPRING_SCALE;
            default -> .89f;
        };
        float width=switch(toy) {
            case BOLT -> 212;
            case SLIDE -> 290;
            default -> 370;
        };
        float fit=Math.min(w/width,Math.max(1,h-RESERVED)/toy.frameHeight());
        return Math.min(cap*(single?1:1.17f),fit);
    }

    static float center(float h,float frame,boolean single) {
        return single?h-frame/2:(h-RESERVED)/2;
    }

    // Base navigation on the largest model so the arrows stay still when cycling toys.
    static float dockTop(float h,boolean single) {
        float available=Math.max(0,h-RESERVED);
        float largest=Toy.PRESS.frameHeight()*SPRING_SCALE;
        return single?Math.max(0,available-largest-12):available+8;
    }
}
