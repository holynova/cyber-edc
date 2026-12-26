package cc.xiaosang.edc;

enum Pulse {
    STEP(.76f, 12), STOP(1, 16), TOOTH(.42f, 9), MARK(.68f, 12), DOWN(.94f, 15), UP(.50f, 10);

    final float weight;
    final int millis;

    Pulse(float weight, int millis) {
        this.weight = weight;
        this.millis = millis;
    }

    boolean light() { return this == TOOTH || this == UP; }

    enum Driver {
        NATIVE("系统原语"), WAVE("调幅波形"), BASIC("默认幅度"), RESONANT("共振包络");
        final String label;
        Driver(String label) { this.label = label; }

        Driver fallback(boolean amplitude) {
            return (this == RESONANT || this == NATIVE) && amplitude ? WAVE : BASIC;
        }

        static Driver choose(boolean primitives, boolean amplitude, int preference) {
            if (preference == 0 && primitives) return NATIVE;
            return amplitude && preference != 2 ? WAVE : BASIC;
        }
    }

    // Width zero retains the original per-toy primitive and weight curve.
    static Driver output(int width, boolean resonance, boolean primitives, boolean amplitude, int mode) {
        if (width == 0) return Driver.choose(primitives, amplitude, mode);
        if (resonance) return Driver.RESONANT;
        return amplitude ? Driver.WAVE : Driver.BASIC;
    }

    record Strike(float scale, int duration, int pause) {
        int amplitude() { return Math.max(1, Math.round(scale * 255)); }
        int fallbackMs() { return 13 + Math.round(scale * 19); }
        boolean echo() { return pause > 0; }
    }

    Strike strike(int strength, int gap, Driver driver, int width) {
        if (width == 0) return strike(strength, gap, driver);
        // Accents change duration, so even a dial tooth can reach full amplitude.
        int duration = switch (this) {
            case STOP, MARK -> Math.min(Toy.MAX_WIDTH, width + 2);
            case UP -> Math.max(Toy.MIN_WIDTH, width - 2);
            default -> width;
        };
        float scale = strength / 100f;
        if (driver == Driver.BASIC) duration = Math.round(12 + (duration - 12) * scale);
        return new Strike(scale, duration, this == STOP && driver != Driver.BASIC ? gap : 0);
    }

    Strike strike(int strength, int gap, Driver driver) {
        return new Strike(weight * strength / 100f, millis, this == STOP && driver != Driver.BASIC ? gap : 0);
    }
}
