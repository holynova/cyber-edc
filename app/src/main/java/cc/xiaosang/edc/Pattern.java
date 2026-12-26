package cc.xiaosang.edc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

final class Pattern {
    record Step(int amplitude, int on, int off) {
        Step {
            if (amplitude < 0 || amplitude > 255 || on < 1 || on > 5000 || off < 0 || off > 5000)
                throw new IllegalArgumentException("振幅 0–255，振动 1–5000 ms，间隔 0–5000 ms");
        }
    }

    record Signal(long[] durations, int[] levels, int total, int period) {
        double hz() { return 1000.0 / period; }
        boolean silent() {
            for (int level : levels) if (level != 0) return false;
            return true;
        }
    }

    static final int MAX_MS = 30000;
    static final int MAX_STEPS = 64;
    final ArrayList<Step> steps = new ArrayList<>();
    int gain = 100, speed = 100, loops;
    String name;

    Pattern(String name, int loops, int... triples) {
        this.name = name;
        this.loops = loops;
        for (int i = 0; i < triples.length; i += 3)
            steps.add(new Step(triples[i], triples[i+1], triples[i+2]));
    }

    private int time(int ms) { return ms == 0 ? 0 : Math.max(1, Math.round(100f * ms / speed)); }

    Signal render(boolean basic) {
        int capacity = steps.size() * loops * 2;
        long[] ms = new long[capacity];
        int[] values = new int[capacity];
        int size = 0, total = 0, period = 0;
        for (Step step : steps) period += time(step.on) + time(step.off);
        for (int i = 0; i < loops; i++) {
            for (int j = 0; j < steps.size(); j++) {
                Step step = steps.get(j);
                int level = Math.round(step.amplitude * gain / 100f);
                if (basic && level > 0) level = -1;
                int on = time(step.on);
                if (size > 0 && values[size - 1] == level) ms[size - 1] += on;
                else {
                    values[size] = level;
                    ms[size++] = on;
                }
                total += on;
                if (step.off > 0 && (i < loops - 1 || j < steps.size() - 1)) {
                    int off = time(step.off);
                    if (values[size - 1] == 0) ms[size - 1] += off;
                    else ms[size++] = off;
                    total += off;
                }
            }
        }
        return new Signal(Arrays.copyOf(ms, size), Arrays.copyOf(values, size), total, period);
    }

    void setRhythm(int index, double hz, double duty, int cycles) {
        if (!(hz >= .2 && hz <= 50 && duty >= 5 && duty <= 95 && cycles >= 1 && cycles <= 100))
            throw new IllegalArgumentException();
        int period = (int)Math.round(1000 / hz);
        int on = (int)Math.round(period * duty / 100);
        Step pulse = new Step(steps.get(index).amplitude, on, period-on);
        steps.clear();
        steps.add(pulse);
        loops = cycles;
        speed = 100;
        name = "自定义连振";
    }

    String encode() {
        StringJoiner result = new StringJoiner(";");
        result.add(name).add(gain + "," + speed + "," + loops);
        for (Step s : steps) result.add(s.amplitude + "," + s.on + "," + s.off);
        return result.toString();
    }

    static Pattern decode(String encoded) {
        String[] parts = encoded.split(";");
        if (parts.length < 3 || parts.length > MAX_STEPS + 2) throw new IllegalArgumentException();
        int[] header = triple(parts[1]);
        Pattern p = new Pattern(parts[0], header[2]);
        p.gain = header[0];
        p.speed = header[1];
        if (p.gain < 0 || p.gain > 100 || p.speed < 25 || p.speed > 400 || p.loops < 1 || p.loops > 100)
            throw new IllegalArgumentException();
        for (int i = 2; i < parts.length; i++) {
            int[] item = triple(parts[i]);
            p.steps.add(new Step(item[0], item[1], item[2]));
        }
        return p;
    }

    private static int[] triple(String s) {
        String[] fields = s.split(",");
        if (fields.length != 3) throw new IllegalArgumentException();
        return new int[]{Integer.parseInt(fields[0]), Integer.parseInt(fields[1]), Integer.parseInt(fields[2])};
    }

    String description() {
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT, "%s · 总力度 %d%% · 速度 %d%% · %d 轮", name, gain, speed, loops));
        text.append("\n振幅 / 振动 ms / 间隔 ms");
        for (Step s : steps) text.append("\n").append(s.amplitude).append(" / ").append(s.on).append(" / ").append(s.off);
        return text.toString();
    }

    static List<Pattern> presets() {
        return Arrays.asList(
            new Pattern("直接强振", 1, 255,350,150),
            new Pattern("短促", 1, 255,60,90),
            new Pattern("长振", 1, 255,1500,500),
            new Pattern("轻触", 1, 80,120,100),
            new Pattern("双击", 1, 255,120,95, 185,90,400),
            new Pattern("三重击", 1, 255,130,90, 255,130,90, 255,260,550),
            new Pattern("心跳", 4, 245,100,100, 158,85,545),
            new Pattern("回声", 2, 255,160,90, 170,110,110, 95,90,130, 52,65,400),
            new Pattern("慢拍 2 Hz", 6, 255,200,300),
            new Pattern("连击 5 Hz", 10, 255,110,90),
            new Pattern("密震 10 Hz", 20, 255,60,40),
            new Pattern("细震 20 Hz", 40, 255,25,25),
            new Pattern("渐强", 2, 35,130,0, 66,130,0, 92,130,0, 120,130,0, 158,130,0, 202,130,0, 255,210,250),
            new Pattern("渐弱", 2, 255,200,0, 215,150,0, 175,130,0, 120,120,0, 76,120,0, 35,120,340),
            new Pattern("呼吸", 3, 32,160,0, 70,160,0, 112,160,0, 160,160,0, 210,160,0, 255,200,0, 210,160,0, 160,160,0, 112,160,0, 70,160,0, 32,160,210),
            new Pattern("强弱交替", 5, 255,125,85, 92,125,85),
            new Pattern("加速", 2, 255,80,330, 255,80,230, 255,80,155, 255,80,95, 255,80,55, 255,80,25, 255,80,480),
            new Pattern("弹跳", 2, 255,125,320, 220,90,220, 182,70,135, 134,60,75, 95,40,32, 60,32,400),
            new Pattern("雨点", 3, 155,36,168, 230,41,41, 178,38,245, 255,44,48, 136,39,74, 210,42,253),
            new Pattern("长短交错", 2, 255,340,80, 167,60,65, 167,60,65, 255,220,280)
        );
    }
}
