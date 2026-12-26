package cc.xiaosang.edc;

public final class Detents {
    private static final double THRESHOLD = 0.58;
    private static final double TWO_PI = 2.0 * Math.PI;

    private int index;

    public Detents(int initial) {
        this.index = initial;
    }

    public int index() {
        return index;
    }

    public boolean move(double position) {
        int next;
        if (position >= index + THRESHOLD) {
            double whole = Math.floor(position);
            next = (int) (position >= whole + THRESHOLD ? whole + 1 : whole);
        } else if (position <= index - THRESHOLD) {
            double whole = Math.ceil(position);
            next = (int) (position <= whole - THRESHOLD ? whole - 1 : whole);
        } else {
            return false;
        }
        if (index == next) return false;
        index = next;
        return true;
    }

    public static double turn(double fromRadians, double toRadians) {
        return Math.IEEEremainder(toRadians - fromRadians, TWO_PI);
    }
}
