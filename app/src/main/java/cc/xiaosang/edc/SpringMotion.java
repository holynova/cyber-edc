package cc.xiaosang.edc;

/** Displacement is signed, in fractions of travel. Release starts with zero velocity. */
final class SpringMotion {
    static final int CHARGE_MS=720;
    // Blender design units. The same travel drives touch and the rendered mechanism.
    static final int END=208, PRESS_REST=-48, PRESS_INSET=16, SHUTTLE_INSET=32;
    static final int PRESS_TRAVEL=144, SHUTTLE_TRAVEL=112, ARM_RADIUS=284, ARC=20;
    static final int COIL_FRAMES=20;

    static int coilLength(int frame) { return 48+16*frame; }
    static int coilFrame(float length) {
        return Math.min(COIL_FRAMES-1,Math.max(0,Math.round((length-48)/16)));
    }
    static int restLength(Toy toy) {
        return toy==Toy.PRESS?END-PRESS_REST-PRESS_INSET:END-SHUTTLE_INSET;
    }
    static double travel(Toy toy) {
        return switch(toy) {
            case PRESS -> PRESS_TRAVEL;
            case SHUTTLE -> SHUTTLE_TRAVEL;
            case TORSION -> ARM_RADIUS*Math.sin(Math.toRadians(ARC));
            default -> throw new IllegalArgumentException();
        };
    }

    private static final double DECAY=3.2;
    private final double start,omega;
    private final int cycles;
    private int crossing;

    SpringMotion(double start,int cycles) {
        this.start=start;
        this.cycles=cycles;
        omega=cycles*2*Math.PI;
    }

    static double limit(Toy toy,double position) {
        return Math.max(toy==Toy.PRESS?0:-1,Math.min(1,position));
    }

    static int period(Toy toy) {
        return switch(toy) {
            case PRESS -> 330;
            case SHUTTLE -> 380;
            case TORSION -> 460;
            default -> throw new IllegalArgumentException();
        };
    }

    double at(double u) {
        if(u>=1) return 0;
        return start*Math.exp(-DECAY*u)*(Math.cos(omega*u)+DECAY/omega*Math.sin(omega*u));
    }

    // Strike at an equilibrium crossing, never queue a burst after dropped frames.
    Pulse strike(double u) {
        int n=(int)Math.floor((omega*u+Math.PI/2-Math.atan(DECAY/omega))/Math.PI);
        if(n<=crossing || n>2*cycles || u>=1) return null;
        crossing=n;
        double speed=Math.abs(start)*Math.exp(-DECAY*u);
        if(speed<.095) return null;
        return speed>.47?Pulse.MARK:speed>.23?Pulse.TOOTH:Pulse.UP;
    }
}
