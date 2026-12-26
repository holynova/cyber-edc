package cc.xiaosang.edc;

import java.util.function.Consumer;

/** Signed degrees clockwise from noon. All times are monotonic milliseconds. */
final class SmartDial {
    final Toy toy;
    final int value, teeth, limit;
    private final Consumer<Pulse> output;
    private Detents ticks=new Detents(0);
    private double raw, angle, velocity, from, target;
    private int wall;
    private boolean flying, returning;
    private long last;

    SmartDial(Toy toy,int value,Consumer<Pulse> output) {
        if(!toy.dial()) throw new IllegalArgumentException("Not a rotary control");
        this.toy=toy;
        this.value=value;
        this.output=output;
        teeth=toy==Toy.DIAL ? value : toy==Toy.FLYWHEEL ? 24 : 0;
        limit=toy==Toy.RECOIL ? 120 : 0;
    }

    double angle() { return angle; }
    boolean flying() { return flying; }
    String readout() {
        if (teeth!=0 && !flying) {
            int n=Math.floorMod(ticks.index(),teeth)+1;
            return n<10?"0"+n:""+n;
        }
        long degrees=Math.round(angle);
        return (limit!=0 ? degrees : Math.floorMod(degrees,360))+"°";
    }

    void grab(long now) {
        raw=angle;
        last=now;
        velocity=0;
        returning=flying=false;
        if(teeth!=0) ticks=new Detents((int)Math.round(angle*teeth/360));
    }

    void cancel() {
        if(toy==Toy.RECOIL) { angle=0; wall=0; }
        grab(0);
        if(teeth!=0) raw=angle=ticks.index()*360.0/teeth;
    }

    void drag(double degrees,long now) {
        if(Math.abs(degrees)<.001) return;
        long elapsed=Math.max(1,now-last);
        double step=degrees;
        double speed=Math.max(-1.8,Math.min(1.8,step/Math.max(6,elapsed)));
        // Ignore a tiny reverse twitch at lift-off, but allow a deliberate reversal to brake.
        boolean reversed=velocity*speed<0 && Math.abs(step)>2;
        double mix=elapsed>110 || velocity==0 || reversed ? 1 : 1-Math.exp(-elapsed/55.0);
        velocity+=(speed-velocity)*mix;
        last=now;
        raw+=step;
        if(limit>0) {
            raw=Math.max(-limit,Math.min(limit,raw));
            int side=raw==limit?1:raw==-limit?-1:0;
            if(side!=0 && wall!=side) {
                wall=side;
                output.accept(Pulse.STOP);
            } else if(Math.abs(raw)<limit-5) wall=0;
        }
        angle=raw;
        if(teeth!=0) {
            boolean free=flying;
            if(toy==Toy.FLYWHEEL) flying=Math.abs(velocity)>(flying?.18:.48);
            boolean tooth=ticks.move(raw*teeth/360);
            if(!flying && (free || tooth))
                output.accept(free || ticks.index()%4==0 ? Pulse.MARK : Pulse.TOOTH);
            // Give each tooth a visible catch while keeping the finger's travel continuous.
            if(!flying) angle=.42*raw+.58*ticks.index()*360.0/teeth;
        }
    }

    /** Return animation duration. A zero duration leaves the shaft where it is. */
    int lift(long now) {
        from=angle;
        double v=now-last>85 ? 0 : velocity;
        if(toy==Toy.RECOIL) {
            returning=Math.abs(from)>=5;
            if(!returning) { angle=0; return 0; }
            return value;
        }
        if(teeth!=0 && (!flying || v==0)) {
            if(flying) output.accept(Pulse.MARK);
            flying=false;
            target=ticks.index()*360.0/teeth;
            return 105;
        }
        int ms=value*1000;
        target=from+v*ms/2;
        if(flying) target=Math.round(target*teeth/360)*360.0/teeth;
        return ms;
    }

    void frame(double u) {
        if(toy==Toy.RECOIL) {
            // Underdamped, single perceptible overshoot. Strike only on the first zero crossing.
            double t=7*u;
            angle=u>=1 ? 0 : from*Math.exp(-.75*t)*(Math.cos(t)+.75*Math.sin(t));
            if(returning && from*angle<=0) {
                returning=false;
                wall=0;
                output.accept(Pulse.MARK);
            }
        } else {
            angle=target+(from-target)*(1-u)*(1-u);
            if(flying && u>=1) {
                flying=false;
                ticks=new Detents((int)Math.round(target*teeth/360));
                output.accept(Pulse.MARK);
            }
        }
    }
}
