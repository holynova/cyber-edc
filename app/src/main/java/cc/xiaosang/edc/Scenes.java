package cc.xiaosang.edc;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

enum Scenes {
    DRIZZLE("绵绵细雨", Bed.RAIN), WINDOW("雨打窗", Bed.RAIN), SHOWER("阵雨", Bed.RAIN), ROOF("檐下滴水", Bed.RAIN),
    TIDE("海浪", Bed.SURF), STREAM("溪流", Bed.SURF), LEAVES("风吹树叶", Bed.FOREST), THUNDER("远雷", Bed.RAIN),
    PEBBLES("水漂", Bed.SURF), HAIL("冰雹", Bed.RAIN), HOOVES("马蹄", Bed.FOREST), WOOD("啄木鸟", Bed.FOREST),
    IDLE("怠速", Bed.ROAD), DRIVE("加速换挡", Bed.ROAD), BRIDGE("桥面接缝", Bed.ROAD), GRAVEL("碎石路", Bed.ROAD);

    enum Bed {RAIN, SURF, FOREST, ROAD, NONE}
    final String title;
    final Bed bed;
    Scenes(String title, Bed bed) { this.title=title; this.bed=bed; }
    static Bed bed(String name) {
        if (name.equals("雨点")) return Bed.RAIN;
        for (Scenes s : values()) if (s.title.equals(name)) return s.bed;
        return Bed.NONE;
    }

    // Fixed seeds keep previews, editing and saved recipes reproducible.
    Pattern pattern() {
        Random r = new Random(738L + ordinal());
        Pattern p = new Pattern(title, 1);
        int n = switch (this) {
            case ROOF, BRIDGE -> 16;
            case THUNDER, PEBBLES, WOOD -> 32;
            case IDLE, DRIVE, GRAVEL, SHOWER -> 60;
            default -> 48;
        };
        for (int i=0; i<n; i++) {
            int a, gap;
            int phase = i%8;
            double swell = .5-.5*Math.cos(2*Math.PI*(i%16)/16);
            switch (this) {
                case DRIZZLE -> { a=95+r.nextInt(100); gap=85+r.nextInt(225); }
                case WINDOW -> { a=i%5==0?255:145+r.nextInt(90); gap=phase==1?38:65+r.nextInt(245); }
                case SHOWER -> { a=110+(int)(125*swell)+r.nextInt(21); gap=40+(int)(235*(1-swell))+r.nextInt(44); }
                case ROOF -> { a=i%2==0?255:138; gap=i%2==0?104:740+r.nextInt(540); }
                case TIDE -> { a=86+(int)(169*swell); gap=i%16==15?920:65+(int)(155*(1-swell)); }
                case STREAM -> { a=100+r.nextInt(105); gap=52+r.nextInt(90); }
                case LEAVES -> { a=80+(int)(109*swell)+r.nextInt(45); gap=phase==7?540+r.nextInt(470):40+r.nextInt(105); }
                case THUNDER -> { a=255-phase*21; gap=phase==7?1500+r.nextInt(950):22+phase*11; }
                case PEBBLES -> { a=252-phase*22; gap=phase==7?980:320-phase*43; }
                case HAIL -> { a=198+r.nextInt(58); gap=r.nextInt(6)==0?370:27+r.nextInt(108); }
                case HOOVES -> { a=i%4==0?255:205; gap=switch(i%4){case 0->70;case 1->134;case 2->55;default->305;}; }
                case WOOD -> { a=246-phase*7; gap=phase==7?1000+r.nextInt(480):52-phase*4; }
                case IDLE -> { a=i%3==0?194:146; gap=74+r.nextInt(10); }
                case DRIVE -> { int gear=i%15; a=155+gear*7; gap=gear==14?310:150-gear*9; }
                case BRIDGE -> { a=i%2==0?255:211; gap=i%2==0?128:870; }
                case GRAVEL -> { a=106+r.nextInt(150); gap=30+r.nextInt(123); }
                default -> throw new AssertionError();
            }
            p.steps.add(new Pattern.Step(a, 36+r.nextInt(5)+r.nextInt(5), gap));
        }
        return p;
    }

    static List<Pattern> presets() {
        List<Pattern> result = new ArrayList<>();
        for (Scenes s : values()) result.add(s.pattern());
        result.addAll(Pattern.presets());
        return result;
    }
}
