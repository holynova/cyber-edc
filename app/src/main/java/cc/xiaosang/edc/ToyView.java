package cc.xiaosang.edc;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

final class ToyView extends View {
    private Consumer<Pulse> output;
    private HardwareArt art;
    private final java.util.concurrent.Executor executor;
    private volatile int generation;
    private final ValueAnimator motion = ValueAnimator.ofFloat(0,1);
    private Toy toy;
    private Detents detents;
    private SmartDial dial;
    private int count, pointer=-1, column, sector=-1, bubbles;
    private double pos, anchor, lastAngle, speed;
    private long lastTime;
    private boolean smallGear, locked, blocked, manual, horizontal;
    private float stickX, stickY, startX, startY;
    private final double[] rolls = new double[3];
    private final Runnable flip = () -> { bubbles=0; invalidate(); };

    ToyView(Context context) { this(context,Runnable::run); }
    ToyView(Context context,java.util.concurrent.Executor executor) {
        super(context);
        this.executor=executor;
        setFocusable(true);
        setClickable(true);
    }
    private void load(Toy next,int n) {
        if(art!=null && next==toy && (next!=Toy.GEARS || n==count)) return;
        art=null;
        int ticket=++generation;
        var assets=getResources().getAssets();
        executor.execute(() -> {
            if(ticket!=generation)return;
            HardwareArt loaded=new HardwareArt(assets,next,n,false);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                if(ticket!=generation)return;
                art=loaded;
                setAlpha(0); animate().alpha(1).setDuration(135).start();
                invalidate();
            });
        });
    }

    void setToy(Toy toy,int value,Consumer<Pulse> output) {
        release();
        load(toy,value);
        this.toy=toy;
        this.output=output;
        count=value;
        dial=toy.dial()?new SmartDial(toy,value,output):null;
        pos=toy==Toy.SLIDE ? count/2 : 0;
        detents=new Detents((int)pos);
        locked=false;
        bubbles=0;
        java.util.Arrays.fill(rolls,0);
        describe();
        invalidate();
    }
    private void describe() {
        String state=switch(toy) {
            case KEY -> pointer==-1?"已松开":"已按下";
            case SLIDE -> "第 "+(detents.index()+1)+" 档";
            case DIAL, RECOIL, FLYWHEEL -> dial.readout();
            default -> toy.hint;
        };
        setContentDescription(toy.name+"，"+state);
    }
    private boolean single;
    void setSingleHanded(boolean value) {
        single=value;
        invalidate();
    }

    private float scale() {
        float d=getResources().getDisplayMetrics().density;
        return d*PlayLayout.scale(toy,getWidth()/d,getHeight()/d,single);
    }

    private float centerY() {
        float d=getResources().getDisplayMetrics().density;
        return d*PlayLayout.center(getHeight()/d,scale()*toy.frameHeight()/d,single);
    }

    boolean outside(float x,float y) {
        float k=scale();
        return Math.abs(x-getWidth()*.5f)>k*163 || Math.abs(y-centerY())>k*toy.frameHeight()*.5f;
    }

    @Override protected void onMeasure(int w,int h) {
        setMeasuredDimension(MeasureSpec.getSize(w),resolveSize(getMinimumHeight(),h));
    }
    @Override protected void onDraw(Canvas c) {
        if(art==null) return;
        c.translate(getWidth()/2f,centerY());
        c.scale(scale(),scale());
        if(toy.dial()) art.smartDial(c,dial);
        else art.draw(c,toy,count,detents.index(),(float)pos,stickX,stickY,bubbles,rolls);
    }
    private void emit(Pulse pulse) { output.accept(pulse); }

    private void move(double value) {
        pos=value;
        if (detents.move(value)) {
            int i=detents.index();
            if (toy==Toy.SLIDE) emit(i==0 || i==count-1 ? Pulse.STOP : Pulse.STEP);
            else emit(i%4==0 ? Pulse.MARK : Pulse.TOOTH);
            describe();
        }
        invalidate();
    }
    private void animate(long ms, boolean linear, DoubleConsumer frame) {
        motion.cancel();
        motion.removeAllUpdateListeners();
        motion.setInterpolator(linear ? new LinearInterpolator() : new DecelerateInterpolator());
        motion.setDuration(ms);
        motion.addUpdateListener(a -> { frame.accept(a.getAnimatedFraction()); invalidate(); });
        motion.start();
    }
    private void settle(double target, int ms) {
        double from=pos;
        animate(ms,false,u -> pos=from+(target-from)*u);
    }
    void release() {
        motion.cancel();
        removeCallbacks(flip);
        pointer=-1;
        sector=-1;
        stickX=stickY=0;
        if (toy!=null) {
            pos=switch(toy) {
                case DIAL, RECOIL, FLYWHEEL -> { dial.cancel(); yield 0; }
                case KEY, RETURN, PENDULUM, STICK -> 0;
                case BOLT -> locked?2:0;
                case PRESS, SHUTTLE, TORSION -> 0;
                case POP, ROLLS -> 0;
                default -> detents.index();
            };
            if (toy==Toy.RETURN) detents=new Detents(0);
            if (toy==Toy.POP && Integer.bitCount(bubbles)==count*count) bubbles=0;
            describe();
            invalidate();
        }
        interceptParent(false);
    }
    private void interceptParent(boolean disallow) {
        if(getParent()!=null) getParent().requestDisallowInterceptTouchEvent(disallow);
    }

    private double angle(float x,float y) {
        if(toy==Toy.GEARS) {
            float center=smallGear?58:-51;
            x-=center; y-=center;
        }
        return Math.hypot(x,y)<24 ? Double.NaN : Math.atan2(y,x);
    }
    private boolean begin(float x,float y,long now) {
        double distance=Math.hypot(x,y);
        if (Math.abs(x)>163 || Math.abs(y)>(toy.spring()?245:toy==Toy.SLIDE?188:174)) return false;
        switch(toy) {
            case DIAL, RECOIL, FLYWHEEL, RATCHET, RETURN -> { if(distance<30 || distance>156) return false; }
            case SPINNER, KEY, STICK -> { if(distance>151) return false; }
            case SLIDE -> { if(Math.abs(x)>109) return false; }
            case GEARS -> {
                smallGear=Math.hypot(x-58,y-58)<74;
                if(!smallGear && Math.hypot(x+51,y+51)>100) return false;
            }
            case PRESS -> { if(Math.abs(x)>144)return false; }
            case SHUTTLE -> { if(Math.abs(x)>122)return false; }
            case TORSION -> { if(Math.abs(x)>150)return false; }
            case BOLT -> { if(Math.abs(x)>96 || Math.abs(y)>144) return false; }
            case ROLLS -> { if(Math.abs(x)>137 || Math.abs(y)>121) return false; }
        }
        motion.cancel();
        startX=x; startY=y;
        lastTime=now; lastAngle=angle(x,y); speed=0; blocked=false;
        switch(toy) {
            case DIAL, RECOIL, FLYWHEEL -> dial.grab(now);
            case SLIDE -> anchor=y-HardwareArt.sliderOffset((float)pos,count);
            case KEY -> { pos=1; emit(Pulse.DOWN); }
            case SPINNER -> { if(distance<30) emit(Pulse.STOP); }
            case ROLLS -> {
                column=x< -44?0:x>44?2:1;
                anchor=rolls[column];
                detents=new Detents((int)Math.round(anchor));
            }
            case BOLT -> anchor=pos;
            case POP, STICK, PENDULUM -> drag(x,y,now);
            case PRESS, SHUTTLE, TORSION -> {
                manual=false;
                detents=new Detents((int)Math.round(Math.abs(pos)*4));
                float side=toy==Toy.SHUTTLE?y:x;
                double direction=toy!=Toy.PRESS && (pos<-.04 || (Math.abs(pos)<=.04 && side<0))?-1:1;
                double from=pos;
                animate(SpringMotion.CHARGE_MS,true,u->charge(from+(direction-from)*u));
            }
        }
        return true;
    }
    private void charge(double displacement) {
        pos=displacement;
        if(detents.move(Math.abs(pos)*4))
            emit(detents.index()==4?Pulse.STOP:Pulse.STEP);
    }

    private void drag(float x,float y,long now) {
        switch(toy) {
            case SLIDE -> move(Math.min(count-1,Math.max(0,(y-anchor+HardwareArt.TRAVEL)*(count-1)/(2*HardwareArt.TRAVEL))));
            case DIAL, RECOIL, FLYWHEEL, SPINNER, RATCHET, GEARS, RETURN -> {
                double angle=angle(x,y);
                if(Double.isFinite(angle) && Double.isFinite(lastAngle)) {
                    double radians=Detents.turn(lastAngle,angle);
                    double turn=radians/(2*Math.PI);
                    switch(toy) {
                        case DIAL, RECOIL, FLYWHEEL -> dial.drag(Math.toDegrees(radians),now);
                        case GEARS -> move(pos+Toy.gearTurn(turn,smallGear)*count);
                        case SPINNER -> {
                            double delta=turn*6;
                            if (Math.abs(delta)>.002) {
                                speed=.35*speed+.65*delta/Math.max(6,now-lastTime);
                                lastTime=now;
                            }
                            move(pos+delta);
                        }
                        case RATCHET -> {
                            double target=Toy.ratchet(pos,turn*24,count,detents.index());
                            if (turn*count<-.001 && target==pos && !blocked) { emit(Pulse.STOP); blocked=true; }
                            if(turn*count>0) blocked=false;
                            move(target);
                        }
                        case RETURN -> {
                            double target=Math.max(0,Math.min(9,pos+turn*12));
                            if (target==9 && pos<9) emit(Pulse.STOP);
                            pos=target;
                            detents.move(pos);
                        }
                    }
                }
                lastAngle=angle;
            }
            case PENDULUM -> pos=Math.max(-1.38,Math.min(1.38,Math.atan2(x,Math.max(2,y+85))));
            case PRESS, SHUTTLE, TORSION -> {
                // Lock the first deliberate direction. The shuttle also accepts the old sideways swipe.
                if(!manual) horizontal=toy==Toy.TORSION ||
                        (toy==Toy.SHUTTLE && Math.abs(x-startX)>Math.abs(y-startY));
                double travel=horizontal?x-startX:y-startY;
                if(!manual && Math.abs(travel)>5) {
                    motion.cancel();
                    manual=true;
                    anchor=pos;
                }
                if(manual) {
                    double range=SpringMotion.travel(toy);
                    charge(SpringMotion.limit(toy,anchor+travel/range));
                }
            }
            case STICK -> {
                double r=Math.hypot(x,y), k=Math.min(1,77/Math.max(1,r));
                stickX=(float)(x*k); stickY=(float)(y*k);
                int next=r>45 ? Toy.sector(x,y,count) : -1;
                if(sector!=next) { sector=next; emit(next<0?Pulse.STEP:Pulse.MARK); }
            }
            case BOLT -> {
                double old=pos;
                if(locked) {
                    if(x-startX< -42) { locked=false; anchor=pos=1; startY=y; startX=x; emit(Pulse.STEP); }
                } else {
                    pos=Math.max(0,Math.min(1,anchor+(y-startY)/162));
                    if(pos>=.93 && x-startX>41) { pos=2; locked=true; startX=x; emit(Pulse.STOP); }
                    else if(pos>=.93 && old<.93) emit(Pulse.STEP);
                }
            }
            case POP -> {
                int col=(int)Math.floor((x+128)*count/256), row=(int)Math.floor((y+128)*count/256);
                if(col<0 || col>=count || row<0 || row>=count) break;
                int mask=1<<(row*count+col);
                if((bubbles&mask)==0) {
                    bubbles|=mask;
                    boolean done=Integer.bitCount(bubbles)==count*count;
                    emit(done?Pulse.STOP:Pulse.STEP);
                    if(done) postDelayed(flip,420);
                }
            }
            case ROLLS -> {
                rolls[column]=anchor+(y-startY)/count;
                if(detents.move(rolls[column])) emit(column==1?Pulse.MARK:Pulse.TOOTH);
            }
        }
    }
    private void end(long now) {
        double from=pos;
        switch(toy) {
            case PRESS, SHUTTLE, TORSION -> {
                motion.cancel();
                if(Math.abs(from)<.06) { pos=0; break; }
                SpringMotion rebound=new SpringMotion(from,count);
                animate((long)SpringMotion.period(toy)*count,true,u->{
                    pos=rebound.at(u);
                    Pulse hit=rebound.strike(u);
                    if(hit!=null)emit(hit);
                });
            }
            case KEY -> { emit(Pulse.UP); settle(0,105); }
            case SPINNER -> {
                double v=now-lastTime>100?0:Math.max(-.032,Math.min(.032,speed));
                if(Math.abs(v)<.001) settle(detents.index(),110);
                else {
                    int ms=count*1000;
                    double target=Math.round(from+v*ms/2);
                    animate(ms,false,u -> move(from+(target-from)*u));
                }
            }
            case RETURN -> animate((long)Math.max(1,from*count),true,u -> move(from*(1-u)));
            case PENDULUM -> {
                double frequency=10*Math.sqrt(115.0/count);
                animate(3400,true,u -> {
                    double t=u*3.4;
                    double value=u>=1 ? 0 : from*Math.cos(frequency*t)*Math.exp(-1.22*t);
                    if(value*pos<0 && Math.abs(from)*Math.exp(-1.22*t)>.085) emit(Pulse.MARK);
                    pos=value;
                });
            }
            case STICK -> {
                float a=stickX,b=stickY;
                if(sector!=-1) emit(Pulse.STOP);
                sector=-1;
                animate(140,false,u -> { stickX=(float)(a*(1-u)); stickY=(float)(b*(1-u)); });
            }
            case BOLT -> {
                if(!locked) animate(count,false,u -> {
                    pos=from*(1-u);
                    if(u>=1 && from>.1) emit(Pulse.STOP);
                });
            }
            case ROLLS -> {
                double start=rolls[column],target=detents.index();
                animate(100,false,u -> rolls[column]=start+(target-start)*u);
            }
            case DIAL, RECOIL, FLYWHEEL -> {
                int ms=dial.lift(now);
                if(ms>0) animate(ms,true,u -> {
                    dial.frame(u);
                    if(u>=1) describe();
                });
            }
            case RATCHET, GEARS, SLIDE -> settle(detents.index(),105);
            default -> { }
        }
    }
    @Override public boolean performClick() {
        super.performClick();
        if (pointer!=-1) return true;
        motion.cancel();
        switch(toy) {
            case SLIDE -> move((detents.index()+1)%count);
            case RATCHET -> move(detents.index()+count);
            case DIAL, RECOIL, FLYWHEEL -> {
                dial.grab(0);
                double delta=dial.teeth>0?360.0/dial.teeth:dial.limit>0?dial.limit*2:45;
                dial.drag(dial.limit>0 && dial.angle()>0 ? -delta : delta,120);
                end(220);
                describe();
            }
            case SPINNER, GEARS -> move(detents.index()+1);
            case PRESS, SHUTTLE, TORSION -> { pos=1; end(0); }
            case BOLT -> { locked=!locked; pos=locked?2:0; emit(Pulse.STOP); }
            case POP -> {
                int i=Integer.numberOfTrailingZeros(~bubbles);
                if(i<count*count) drag(-128+(i%count+.5f)*256/count,-128+(i/count+.5f)*256/count,0);
            }
            case PENDULUM -> { pos=1; end(0); }
            case RETURN -> { pos=6; detents.move(pos); end(0); }
            case STICK -> { drag(75,0,0); end(0); }
            case ROLLS -> { rolls[1]+=1; emit(Pulse.MARK); }
            case KEY -> { pos=1; emit(Pulse.DOWN); end(0); }
        }
        invalidate();
        return true;
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if(art==null)return false;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_CANCEL) { release(); return true; }
        if(action==MotionEvent.ACTION_POINTER_DOWN) return true;
        int n=action==MotionEvent.ACTION_DOWN ? 0 : e.findPointerIndex(pointer);
        if(n<0) return true;
        if(action==MotionEvent.ACTION_POINTER_UP && e.getActionIndex()!=n) return true;
        float x=(e.getX(n)-getWidth()/2f)/scale(), y=(e.getY(n)-centerY())/scale();
        if(action==MotionEvent.ACTION_DOWN) {
            if(!begin(x,y,e.getEventTime())) return false;
            pointer=e.getPointerId(n); interceptParent(true);
        } else {
            drag(x,y,e.getEventTime());
            if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_POINTER_UP) {
                if(toy==Toy.KEY) performClick();
                pointer=-1; interceptParent(false);
                end(e.getEventTime());
            }
        }
        describe(); invalidate();
        return true;
    }
}
