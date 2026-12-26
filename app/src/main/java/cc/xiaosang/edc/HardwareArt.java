package cc.xiaosang.edc;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Cycles passes are centered on their mechanical axes at four pixels per design unit. */
final class HardwareArt {
    static final float TRAVEL=105;
    private static final int HOT=0xffff713d, WHITE=0xffedece6;
    private static final String[] CAPS={"ivory","slate","orange"};
    private final Map<String,Bitmap> parts=new HashMap<>();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF();
    private final int sample;
    private final String big, small, grip;
    private final Bitmap[] frames=new Bitmap[SpringMotion.COIL_FRAMES];

    HardwareArt(AssetManager assets,Toy toy,int n,boolean thumbnail) {
        sample=thumbnail?4:1;
        grip=toy==Toy.FLYWHEEL?"fly_grip":toy==Toy.RECOIL?"recoil_grip":"dial_grip";
        big="gear_88_"+n;
        small="gear_66_"+(n*3/4);
        String names=switch(toy) {
            case SLIDE -> "slide_body slide_tab";
            case DIAL, RECOIL -> "dial_base "+grip+" dial_index";
            case FLYWHEEL -> "dial_base "+grip;
            case KEY -> "key_body key_cap";
            case SPINNER -> "spinner spinner_hub";
            case RATCHET -> "ratchet_body ratchet_wheel ratchet_hub pawl";
            case GEARS -> "gear_body "+big+" "+small;
            case RETURN -> "return_body return_plate return_stop";
            case PENDULUM -> "pendulum_body pendulum_rod pendulum_bob pendulum_pivot";
            case PRESS -> "press_body press_handle";
            case SHUTTLE -> "shuttle_body shuttle_car";
            case TORSION -> "torsion_body torsion_arm torsion_hub";
            case STICK -> "stick_body stick_boot stick_cap";
            case BOLT -> "bolt_body bolt_pin";
            case POP -> "pop_body pop_ivory_in pop_ivory_out pop_slate_in pop_slate_out pop_orange_in pop_orange_out";
            case ROLLS -> "rolls_body";
        };
        for(String name:names.split(" ")) parts.put(name,decode(assets,name));
        if(toy==Toy.ROLLS) for(int i=0;i<(thumbnail?1:12);i++)
            frames[i]=decode(assets,"roll_"+(i<10?"0":"")+i);
        if(toy==Toy.PRESS || toy==Toy.SHUTTLE)
            for(int i=0;i<frames.length;i++) {
                if(!thumbnail || i==SpringMotion.coilFrame(SpringMotion.restLength(toy)))
                    frames[i]=decode(assets,"coil_"+SpringMotion.coilLength(i));
            }
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    private Bitmap decode(AssetManager assets,String name) { return decode(assets,name,sample); }

    static Bitmap decode(AssetManager assets,String name,int sample) {
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inSampleSize=sample;
        try(InputStream s=assets.open("parts/"+name+".webp")) {
            Bitmap b=BitmapFactory.decodeStream(s,null,opts);
            if(b==null) throw new IllegalStateException(name);
            return b;
        } catch(IOException e) { throw new IllegalStateException(name,e); }
    }

    private void layer(Canvas c,String name) { place(c,parts.get(name),0,0); }
    private void place(Canvas c,String name,float x,float y) { place(c,parts.get(name),x,y); }
    private void place(Canvas c,Bitmap b,float x,float y) {
        float w=b.getWidth()*sample/8f, h=b.getHeight()*sample/8f;
        bounds.set(x-w,y-h,x+w,y+h);
        paint.setAlpha(255);
        c.drawBitmap(b,null,bounds,paint);
    }
    private void rotor(Canvas c,String name,float x,float y,float angle) {
        c.save(); c.translate(x,y); c.rotate(angle); layer(c,name); c.restore();
    }
    private void line(Canvas c,float x,float y,float xx,float yy,float width,int color) {
        paint.setColor(color); paint.setStrokeWidth(width); c.drawLine(x,y,xx,yy,paint);
    }
    private void type(Canvas c,String text,float x,float y,float size,int color) {
        paint.setTextSize(size); paint.setColor(color); c.drawText(text,x,y,paint);
    }
    private void arc(Canvas c,float radius,float start,float sweep,float width,int color) {
        paint.setColor(color); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(width);
        c.drawArc(-radius,-radius,radius,radius,start-90,sweep,false,paint);
        paint.setStyle(Paint.Style.FILL);
    }
    static float sliderOffset(float index,int count) { return TRAVEL*(2*index/(count-1)-1); }

    void smartDial(Canvas c,SmartDial d) {
        layer(c,"dial_base");
        float a=(float)d.angle();
        int span=d.limit;
        int count=d.teeth>0&&!d.flying()?d.teeth:60;
        for(int i=0;i<count;i++) {
            float tick=i*360f/count;
            if(span>0 && Math.abs(Math.IEEEremainder(tick,360))>span)continue;
            c.save(); c.rotate(tick);
            boolean major=i%(d.teeth>0&&!d.flying()?4:5)==0;
            boolean near=Math.abs(Math.IEEEremainder(a-tick,360))<180f/count;
            line(c,0,-129,0,major?-118:-123,major?2.5f:1.35f,near?HOT:major?WHITE:0xff898b91);
            c.restore();
        }
        if(span>0) {
            arc(c,135,-span,2*span,2,0xff898b91);
            arc(c,135,0,a,3,HOT);
            for(int sign:new int[]{-1,1}) {
                c.save(); c.rotate(sign*span);
                line(c,0,-141,0,-116,4,HOT); c.restore();
            }
        }
        if(d.toy==Toy.DIAL) layer(c,grip);
        else rotor(c,grip,0,0,a);
        if(d.toy!=Toy.FLYWHEEL) {
            c.save(); c.rotate(a); place(c,"dial_index",0,-75); c.restore();
        }
        String number=d.readout();
        float size=Math.min(34,122f/number.length());
        type(c,number,0,-4+size*.34f,size,WHITE);
        type(c,d.flying()?"滑行":d.toy.dialTitle(),0,24,10,HOT);
    }

    private void coil(Canvas c,float x,float start,float end) {
        float length=end-start;
        int frame=SpringMotion.coilFrame(length);
        c.save();
        c.translate(x,(start+end)*.5f);
        c.scale(1,length/SpringMotion.coilLength(frame));
        place(c,frames[frame],0,0);
        c.restore();
    }

    void draw(Canvas c,Toy toy,int n,int index,float pos,float x,float y,int bubbles,double[] rolls) {
        c.save();
        switch(toy) {
            case SLIDE -> {
                layer(c,"slide_body");
                for(int i=0;i<n;i++) {
                    float t=sliderOffset(i,n);
                    paint.setColor(0xff09090a); c.drawCircle(0,t,6,paint);
                    paint.setColor(0xff424449); c.drawCircle(0,t,3.5f,paint);
                    line(c,-116,t,-106,t,2,index==i?HOT:0xff686b72);
                    type(c,"0"+(i+1),119,t+4,12,index==i?HOT:0xff8e9098);
                }
                place(c,"slide_tab",0,sliderOffset(pos,n));
            }
            case DIAL, RECOIL, FLYWHEEL -> smartDial(c,new SmartDial(toy,n,p->{}));
            case KEY -> {
                layer(c,"key_body"); c.translate(0,4*pos); c.scale(1-.055f*pos,1-.055f*pos);
                layer(c,"key_cap");
            }
            case SPINNER -> { rotor(c,"spinner",0,0,pos*60); layer(c,"spinner_hub"); }
            case RATCHET -> {
                layer(c,"ratchet_body");
                c.save(); c.rotate(pos*15); c.scale(n,1); layer(c,"ratchet_wheel"); c.restore();
                layer(c,"ratchet_hub");
                c.scale(n,1);
                float recoil=(float)Math.abs(Math.sin(pos*Math.PI));
                place(c,"pawl",-30,-114-5*recoil);
                arc(c,23,-55,155,3,0xff141519);
                line(c,23,6,15,0,3,0xff141519); line(c,23,6,28,-2,3,0xff141519);
            }
            case GEARS -> {
                layer(c,"gear_body");
                rotor(c,big,-51,-51,45+pos*360/n);
                rotor(c,small,58,58,225+(.5f-pos)*360/(n*3/4));
            }
            case RETURN -> {
                layer(c,"return_body"); rotor(c,"return_plate",0,0,30*pos);
                place(c,"return_stop",110,-26);
                type(c,"0"+Math.round(pos),0,10,31,WHITE);
            }
            case PENDULUM -> {
                layer(c,"pendulum_body"); c.translate(0,-85); c.rotate((float)-Math.toDegrees(pos));
                c.save(); c.scale(1,n/166f); place(c,"pendulum_rod",0,83); c.restore();
                place(c,"pendulum_bob",0,n); layer(c,"pendulum_pivot");
            }
            case PRESS -> {
                layer(c,"press_body");
                float handle=SpringMotion.PRESS_REST+SpringMotion.PRESS_TRAVEL*pos;
                for(int sign=-1;sign<=1;sign+=2)
                    coil(c,84*sign,handle+SpringMotion.PRESS_INSET,SpringMotion.END);
                place(c,"press_handle",0,handle);
            }
            case SHUTTLE -> {
                layer(c,"shuttle_body");
                float car=SpringMotion.SHUTTLE_TRAVEL*pos;
                coil(c,0,-SpringMotion.END,car-SpringMotion.SHUTTLE_INSET);
                coil(c,0,car+SpringMotion.SHUTTLE_INSET,SpringMotion.END);
                place(c,"shuttle_car",0,car);
            }
            case TORSION -> {
                layer(c,"torsion_body");
                c.translate(0,-124);
                c.rotate(-SpringMotion.ARC*pos);
                place(c,"torsion_arm",0,SpringMotion.ARM_RADIUS/2f);
                layer(c,"torsion_hub");
            }
            case STICK -> {
                layer(c,"stick_body");
                for(int i=0;i<n;i++) {
                    boolean on=Math.hypot(x,y)>45&&Toy.sector(x,y,n)==i;
                    c.save(); c.rotate(i*360f/n);
                    line(c,115,0,123,0,4,on?HOT:WHITE); c.restore();
                }
                place(c,"stick_boot",x*.56f,y*.56f); place(c,"stick_cap",x,y);
            }
            case BOLT -> {
                layer(c,"bolt_body");
                place(c,"bolt_pin",-23+47*Math.max(0,pos-1),-91+162*Math.min(1,pos));
            }
            case POP -> {
                layer(c,"pop_body");
                float pitch=256f/n;
                for(int i=0;i<n*n;i++) {
                    c.save(); c.translate(-128+(i%n+.5f)*pitch,-128+(i/n+.5f)*pitch);
                    c.scale(pitch/100,pitch/100);
                    layer(c,"pop_"+CAPS[i/n%3]+((bubbles&(1<<i))==0?"_out":"_in"));
                    c.restore();
                }
            }
            case ROLLS -> {
                layer(c,"rolls_body");
                for(int i=0;i<3;i++) {
                    int frame=Toy.rollerFrame(rolls[i]);
                    place(c,frames[frame],(i-1)*88,0);
                }
            }
        }
        c.restore();
    }
}
