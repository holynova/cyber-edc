package cc.xiaosang.edc;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ToyActivity extends Activity {
    private static final int INK=0xfff4f2ee, MUTED=0xffafb1ba, TRAY=0xff2c2e34, PAPER=0xff1e2025,
            BODY=0xff141519, HOT=0xffff673c, WARM=0xffff956d;
    private static final int[] GAPS={0,24,42,65};
    private final ExecutorService loader=Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;
    private Motor motor;
    private ToyView surface;
    private Toy toy;
    private boolean single;
    private Desk desk;
    private FrameLayout stage;
    private LinearLayout dock;
    private TextView dualMode,singleMode;
    private int gap,width;
    private Foley foley;
    private boolean media,tuned;
    private TextView title;
    private volatile int galleryId;
    private LinearLayout controls;

    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }

    private GradientDrawable pill(int color,int radius) {
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }
    private void key(View v,int color,int radius,Runnable action) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff),pill(color,radius),pill(INK,radius)));
        v.setFocusable(true);
        v.setOnClickListener(x->action.run());
    }
    private LinearLayout box(boolean column) {
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(column?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER);
        return v;
    }
    private TextView label(String s,int size,int color,boolean bold) {
        TextView v=new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        if(bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    private void grow(LinearLayout row,View v) {
        row.addView(v,new LinearLayout.LayoutParams(0,-1,1));
    }
    private int longestName(TextView label) {
        float width=0;
        for(Toy t:Toy.values()) width=Math.max(width,label.getPaint().measureText(t.name));
        return (int)Math.ceil(width);
    }

    private ImageButton icon(int id,String name,Runnable action) {
        ImageButton v=new ImageButton(this);
        v.setImageResource(id);
        v.setContentDescription(name);
        if(id!=R.drawable.ic_sound)v.setTooltipText(name);
        key(v,id==R.drawable.ic_tune || id==R.drawable.ic_grid?0x16ffffff:Color.TRANSPARENT,24,action);
        return v;
    }
    private void style(TextView v,boolean active) {
        v.setTextColor(active?BODY:INK);
        v.setTypeface(active?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff),pill(active?HOT:TRAY,12),null));
        v.setSelected(active);
    }
    private void button(LinearLayout row,String name,boolean active,Runnable action) {
        TextView v=label(name,14,INK,false);
        style(v,active);
        v.setFocusable(true);
        v.setOnClickListener(x->action.run());
        v.setMinHeight(dp(48));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(2),dp(3),dp(2),dp(3));
        row.addView(v,lp);
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs=getSharedPreferences("tuning",MODE_PRIVATE);
        foley=new Foley(this);
        gap=prefs.getInt("gap",24);
        motor=new Motor(this);
        motor.listener=(pulse,scale,echoDelay)->foley.toy(toy,pulse,scale,echoDelay);
        media=prefs.getBoolean("media",false);
        tuned=prefs.getBoolean("tuned",false)&&motor.resonance!=null;
        single=prefs.getBoolean("oneHanded",false);
        LinearLayout root=box(true);
        desk=new Desk(getResources().getDisplayMetrics().density);
        root.setBackground(desk);
        if(Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,insets)->{
                Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(b.left,b.top,b.right,b.bottom);
                return insets;
            });
        }
        int screen=getResources().getConfiguration().screenWidthDp;
        int gutter=dp(screen<360?10:18);
        FrameLayout bar=new FrameLayout(this);
        LinearLayout header=box(false);
        header.setPadding(gutter,0,gutter,0);
        bar.addView(header,-1,-1);
        LinearLayout modes=box(false);
        modes.setBackground(pill(0x19ffffff,26));
        modes.setPadding(dp(3),dp(3),dp(3),dp(3));
        dualMode=mode(modes,"双手",false);
        singleMode=mode(modes,"单手",true);
        header.addView(modes,-2,-2);
        grow(header,new View(this));
        ImageButton sound=icon(R.drawable.ic_sound,"音效",()->{});
        foley.bind(sound);
        header.addView(sound,dp(48),dp(48));

        stage=new FrameLayout(this);
        surface=new ToyView(this,loader);
        stage.addView(surface,-1,-1);
        dock=box(false);
        ImageButton gallery=icon(R.drawable.ic_grid,"玩具箱",this::gallery);
        dock.addView(gallery,dp(48),dp(48));
        title=label("",18,INK,true);
        key(title,Color.TRANSPARENT,22,this::gallery);
        int dockWidth=Math.min(dp(396),dp(screen)-2*gutter);
        boolean arrows=dockWidth>=dp(208)+longestName(title);
        if(arrows)arrow(dock,-1);
        grow(dock,title);
        if(arrows)arrow(dock,1);
        ImageButton tune=icon(R.drawable.ic_tune,"手感",this::tuning);
        tune.setColorFilter(WARM);
        dock.addView(tune,dp(48),dp(48));
        stage.addView(dock,new FrameLayout.LayoutParams(dockWidth,dp(PlayLayout.DOCK_HEIGHT),Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        bindSwipes(stage);
        ImageButton exit=icon(R.drawable.ic_exit,"显示控制栏",()->{});
        exit.setOnClickListener(v->setFocusMode(header,v,false));
        FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END|Gravity.CENTER_VERTICAL);
        corner.rightMargin=gutter;
        bar.addView(exit,corner);
        exit.setVisibility(View.GONE);
        header.addView(icon(R.drawable.ic_full,"隐藏控制栏",()->setFocusMode(header,exit,true)),dp(48),dp(48));
        root.addView(bar,-1,dp(72));
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        stage.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->positionControls());
        updateMode();
        setContentView(root);
        Toy selected=Toy.restore(prefs.getString("toy",Toy.SLIDE.name()),prefs.getString("dial.mode",""));
        migrateDials(selected);
        selectToy(selected);
    }

    private void setFocusMode(View header,View exit,boolean focus) {
        header.setVisibility(focus?View.INVISIBLE:View.VISIBLE);
        dock.setVisibility(header.getVisibility());
        exit.setVisibility(focus?View.VISIBLE:View.GONE);
    }

    private TextView mode(LinearLayout modes,String name,boolean oneHand) {
        TextView v=label(name,14,INK,true);
        v.setPadding(dp(12),0,dp(12),0);
        v.setMinWidth(dp(62));
        v.setContentDescription(name+"模式");
        v.setFocusable(true);
        v.setOnClickListener(b->{
            if(single==oneHand)return;
            surface.release();
            motor.cancel();
            foley.stop();
            single=oneHand;
            prefs.edit().putBoolean("oneHanded",single).apply();
            updateMode();
        });
        modes.addView(v,-2,dp(48));
        return v;
    }

    private void updateMode() {
        for(TextView v:new TextView[]{dualMode,singleMode}) {
            boolean active=(v==singleMode)==single;
            v.setSelected(active);
            v.setTextColor(active?INK:MUTED);
            v.setBackground(pill(active?0xff47494e:Color.TRANSPARENT,24));
        }
        surface.setSingleHanded(single);
        positionControls();
    }

    private void positionControls() {
        int h=stage.getHeight();
        if(h==0)return;
        float density=getResources().getDisplayMetrics().density;
        dock.setTranslationY(density*PlayLayout.dockTop(h/density,single));
        desk.illuminate(stage.getWidth(),h+dp(72),single);
    }

    private void migrateDials(Toy selected) {
        if(prefs.getBoolean("splitDials",false))return;
        SharedPreferences.Editor edit=prefs.edit().remove("dial.mode").putString("toy",selected.name());
        for(Toy dial:new Toy[]{Toy.RECOIL,Toy.FLYWHEEL}) {
            String old=dial==Toy.RECOIL?"DIAL.SPRING":"DIAL.FLY";
            edit.putInt(dial.name()+".setting",prefs.getInt(old,dial.initial())).remove(old);
            edit.putInt(dial.name()+".width",Toy.width(prefs.getInt("DIAL.width",Toy.DEFAULT_WIDTH)));
        }
        edit.putBoolean("splitDials",true).apply();
    }

    private void selectToy(Toy selected) {
        motor.cancel();
        toy=selected;
        prefs.edit().putString("toy",toy.name()).apply();
        title.setText(toy.name);
        title.setContentDescription(toy.name+"，打开玩具箱");
        foley.stop();
        width=Toy.width(prefs.getInt(toy.name()+".width",Toy.DEFAULT_WIDTH));
        motor.select(0,width,tuned,media);
        surface.setToy(toy,setting(),this::play);
        refresh();
    }

    private void step(int delta) {
        Toy[] toys=Toy.values();
        selectToy(toys[Math.floorMod(toy.ordinal()+delta,toys.length)]);
    }

    // Only unclaimed downs outside the mechanism reach the parent. A toy drag never changes toys.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private void bindSwipes(FrameLayout stage) {
        stage.setOnTouchListener(new View.OnTouchListener() {
            private float x,y;
            private boolean tracking;
            @Override public boolean onTouch(View v,MotionEvent event) {
                switch(event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN -> {
                        x=event.getX();
                        y=event.getY();
                        tracking=surface.outside(x-surface.getLeft(),y-surface.getTop());
                    }
                    case MotionEvent.ACTION_UP -> {
                        float dx=event.getX()-x,dy=event.getY()-y;
                        if(tracking && Math.abs(dx)>dp(56) && Math.abs(dx)>Math.abs(dy)*2)
                            step(dx<0?1:-1);
                        tracking=false;
                    }
                    case MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> tracking=false;
                }
                return true;
            }
        });
    }

    private void arrow(LinearLayout row,int delta) {
        ImageButton v=icon(delta<0?R.drawable.ic_left:R.drawable.ic_right,
                delta<0?"上一个玩具":"下一个玩具",
                ()->step(delta));
        v.setColorFilter(MUTED);
        row.addView(v,dp(48),dp(48));
    }

    private Dialog sheet(String name,LinearLayout body) {
        surface.release();
        motor.cancel();
        foley.stop();
        Dialog dialog=new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout content=box(true);
        content.setPadding(dp(16),dp(8),dp(16),dp(21));
        LinearLayout heading=box(false);
        TextView text=label(name,21,INK,true);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setPadding(dp(6),0,0,0);
        heading.setMinimumHeight(dp(56));
        heading.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        heading.addView(icon(R.drawable.ic_close,"关闭",dialog::dismiss),dp(48),dp(48));
        content.addView(heading,-1,-2);
        ScrollView scroll=new ScrollView(this);
        scroll.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
        scroll.addView(body,-1,-2);
        content.addView(scroll,-1,-2);
        dialog.setContentView(content);
        Window w=dialog.getWindow();
        GradientDrawable bg=pill(PAPER,0);
        float r=dp(26);
        bg.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
        w.setBackgroundDrawable(bg);
        w.setGravity(Gravity.BOTTOM);
        w.setDimAmount(.58f);
        w.setLayout(-1,-2);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        return dialog;
    }

    private void gallery() {
        LinearLayout grid=box(true);
        Dialog dialog=sheet("玩具箱",grid);
        int id=++galleryId;
        dialog.setOnDismissListener(d->{if(id==galleryId)galleryId++;});
        int preferred=longestName(label("",14,INK,true))+dp(20);
        int columns=Math.max(1,Math.min(3,(getResources().getDisplayMetrics().widthPixels-dp(32))/Math.max(preferred,dp(90))));
        LinearLayout row=null;
        for(Toy t:Toy.values()) {
            if(t.ordinal()%columns==0) {
                row=box(false);
                grid.addView(row,-1,-2);
            }
            LinearLayout card=box(true);
            key(card,t==toy?0xff44302b:TRAY,16,()->{dialog.dismiss();selectToy(t);});
            card.setSelected(t==toy);
            ImageView preview=new ImageView(this);
            card.addView(preview,-1,dp(78));
            card.setPadding(dp(4),dp(8),dp(4),dp(9));
            card.addView(label(t.name,14,t==toy?WARM:INK,true),-1,-2);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMargins(dp(3),dp(3),dp(3),dp(3));
            row.addView(card,lp);
            int count=prefs.getInt(t.name()+".setting",t.initial());
            loader.execute(()->{
                if(id!=galleryId)return;
                HardwareArt art=new HardwareArt(getAssets(),t,count,true);
                Bitmap b=Bitmap.createBitmap(280,280,Bitmap.Config.ARGB_8888);
                Canvas c=new Canvas(b);
                c.translate(140,140);
                float k=280f/t.frameHeight();
                c.scale(k,k);
                int start=t==Toy.SLIDE?count/2:0;
                art.draw(c,t,count,start,start,0,0,0,new double[3]);
                runOnUiThread(()->{if(dialog.isShowing())preview.setImageBitmap(b);});
            });
        }
        while(row.getChildCount()<columns) grow(row,new View(this));
    }

    private void tuning() {
        controls=box(true);
        Dialog dialog=sheet("手感",controls);
        dialog.setOnDismissListener(d->controls=null);
        refresh();
    }

    private void timing() {
        LinearLayout heading=box(false);
        heading.setPadding(dp(6),dp(14),dp(6),dp(4));
        TextView caption=label("脉宽",16,INK,true);
        caption.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        heading.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=label(getString(R.string.width_ms,width),17,WARM,true);
        heading.addView(value,-2,-2);
        controls.addView(heading,-1,-2);
        LinearLayout row=box(false);
        SeekBar bar=new SeekBar(this);
        bar.setContentDescription("脉宽，30 至 60 毫秒");
        bar.setMin(Toy.MIN_WIDTH);
        bar.setMax(Toy.MAX_WIDTH);
        bar.setProgress(width);
        bar.setKeyProgressIncrement(1);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar v) { }
            public void onProgressChanged(SeekBar v,int ms,boolean user) {
                width=ms;
                value.setText(getString(R.string.width_ms,ms));
                prefs.edit().putInt(toy.name()+".width",width).apply();
                motor.select(0,width,tuned,media);
            }
            public void onStopTrackingTouch(SeekBar v) { play(primary()); }
        });
        for(int delta:new int[]{-1,1}) {
            TextView adjust=label(delta<0?"−":"+",23,INK,false);
            adjust.setContentDescription(delta<0?"减少一毫秒":"增加一毫秒");
            key(adjust,TRAY,24,()->{bar.setProgress(width+delta);play(primary());});
            row.addView(adjust,dp(48),dp(48));
            if(delta<0)grow(row,bar);
        }
        controls.addView(row,-1,dp(50));
        LinearLayout ends=box(false);
        ends.setPadding(dp(6),0,dp(6),dp(14));
        ends.addView(label("30 ms",13,MUTED,false),-2,-2);
        grow(ends,new View(this));
        ends.addView(label("60 ms",13,MUTED,false),-2,-2);
        controls.addView(ends,-1,-2);
    }
    private int setting() { return prefs.getInt(toy.name()+".setting", toy.initial()); }

    private void preference(String name,String value,Runnable action) {
        LinearLayout row=box(false);
        row.setMinimumHeight(dp(56));
        row.setPadding(dp(12),dp(9),dp(8),dp(9));
        TextView text=label(name,16,INK,false);
        text.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        if(value!=null)row.addView(label(value,15,WARM,true),-2,-2);
        ImageView arrow=new ImageView(this);
        arrow.setImageResource(R.drawable.ic_right);
        arrow.setColorFilter(MUTED);
        row.addView(arrow,dp(24),dp(24));
        key(row,TRAY,14,action);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(6);
        controls.addView(row,lp);
    }

    private String optionLabel(int n,boolean echo) {
        if(echo)return n==0?"关":n+" ms";
        return "ms".equals(toy.unit)?n+" ms":toy.label(n);
    }

    private void choose(boolean echo) {
        LinearLayout list=box(true);
        Dialog picker=sheet(echo?"尾击":toy.option,list);
        for(int n:echo?GAPS:toy.choices) {
            RadioButton item=new RadioButton(this);
            item.setText(optionLabel(n,echo));
            item.setTextSize(17);
            item.setMinHeight(dp(56));
            item.setPadding(dp(12),dp(6),dp(12),dp(6));
            boolean checked=n==(echo?gap:setting());
            item.setChecked(checked);
            item.setTextColor(checked?WARM:INK);
            item.setOnClickListener(v->{
                picker.dismiss();
                motor.cancel();
                foley.stop();
                if(echo) {
                    gap=n;
                    prefs.edit().putInt("gap",gap).apply();
                } else {
                    prefs.edit().putInt(toy.name()+".setting",n).apply();
                    surface.setToy(toy,n,this::play);
                }
                refresh();
                play(echo?Pulse.STOP:toy==Toy.KEY?Pulse.UP:primary());
            });
            list.addView(item,-1,-2);
        }
    }

    private void refresh() {
        if(controls==null)return;
        controls.removeAllViews();
        description(controls,toy.hint);
        preference(toy.option,optionLabel(setting(),false),()->choose(false));
        if(toy==Toy.SLIDE && motor.driver()!=Pulse.Driver.BASIC)
            preference("尾击",optionLabel(gap,true),()->choose(true));
        timing();
        preference("马达设置",null,this::hardware);
        preference("调试台",null,()->startActivity(new Intent(this,MainActivity.class)));
        TextView reset=label("恢复默认",15,MUTED,false);
        reset.setMinHeight(dp(52));
        key(reset,Color.TRANSPARENT,15,()->{
            SharedPreferences.Editor edit=prefs.edit().remove(toy.name()+".width").remove(toy.name()+".setting");
            if(toy==Toy.SLIDE) { gap=24; edit.remove("gap"); }
            edit.apply();
            selectToy(toy);
            play(primary());
        });
        controls.addView(reset,-1,-2);
    }

    private Pulse primary() {
        return switch (toy) {
            case SLIDE -> Pulse.STEP;
            case DIAL, RECOIL, FLYWHEEL -> Pulse.TOOTH;
            case KEY, POP, PRESS, SHUTTLE, TORSION -> Pulse.DOWN;
            default -> Pulse.STEP;
        };
    }

    private void play(Pulse p) {
        int power = p == Pulse.UP && toy == Toy.KEY ? setting() : 100;
        if(toy.spring() && p==Pulse.TOOTH)power=72;
        if(toy.spring() && p==Pulse.UP)power=43;
        Pulse.Driver before = motor.driver();
        int echo=toy==Toy.SLIDE ? gap : toy.dial() && p==Pulse.STOP ? 24 : 0;
        motor.play(p, power, echo);
        if (before != motor.driver()) refresh();
    }

    private static String support(boolean value) { return value ? "支持" : "未检出"; }

    private void hardware() {
        surface.release();
        motor.cancel();
        foley.stop();
        String model = Build.MANUFACTURER + "  " + Build.MODEL;
        if (Build.MODEL.equalsIgnoreCase("V2419A")) model += " · X200 Pro mini · X 轴线性马达（官方规格）";
        String details = model + "  /  Android " + Build.VERSION.RELEASE +
                "\n振动器 " + support(motor.present) + "    调幅 " + support(motor.amplitude) +
                "\nCLICK " + support(motor.click) + "    TICK " + support(motor.tick) +
                "\n上次请求   " + motor.lastRequest();
        LinearLayout body = box(true);
        body.setPadding(dp(4), dp(8), dp(4), dp(4));
        description(body, details+"\n当前输出 "+motor.status());
        description(body, "振动用途 · 强度受系统设置影响");
        TextView request = label("", 14, INK, true);
        LinearLayout usage = box(false);
        for (boolean useMedia : new boolean[]{false, true}) {
            button(usage, useMedia ? "媒体振动" : "触感反馈", media == useMedia, () -> {
                media = useMedia;
                prefs.edit().putBoolean("media", media).apply();
                applyAndTest(request);
                for (int i = 0; i < usage.getChildCount(); i++) {
                    TextView choice = (TextView) usage.getChildAt(i);
                    style(choice, i == (media ? 1 : 0));
                }
            });
        }
        body.addView(usage, -1, -2);
        description(body, motor.amplitude
                ? "增强档直接控制振幅。100% 请求 255，脉宽越长，主振持续越久。"
                : "系统未开放普通波形调幅，默认幅度下用时长区分力度。");
        if (motor.resonance != null) {
            CheckBox carrier = new CheckBox(this);
            carrier.setText("共振包络 · " + motor.resonance.hz() + " Hz");
            carrier.setChecked(tuned);
            carrier.setOnCheckedChangeListener((v, value) -> {
                tuned = value;
                prefs.edit().putBoolean("tuned", tuned).apply();
                applyAndTest(request);
            });
            carrier.setMinHeight(dp(48));
            body.addView(carrier, -1, -2);
        } else description(body, "系统未开放可用的共振包络。频率由驱动控制。");
        body.addView(request, -1, -2);
        TextView test=label("试振",16,BODY,true);
        key(test,HOT,24,()->test(request));
        body.addView(test,-1,dp(48));
        sheet("马达设置",body);
    }

    private void applyAndTest(TextView request) {
        motor.select(0, width, tuned, media);
        test(request);
    }

    private void test(TextView request) {
        motor.cancel();
        motor.play(primary(), 100, 0);
        request.setText(getString(R.string.motor_request, motor.status(), motor.lastRequest()));
        refresh();
    }

    private void description(LinearLayout body, String text) {
        TextView info = label(text, 14, MUTED, false);
        info.setPadding(0, dp(8), 0, dp(8));
        info.setGravity(Gravity.START);
        body.addView(info, -1, -2);
    }

    @Override protected void onResume() {
        super.onResume();
        foley.refresh();
        refresh();
    }

    @Override protected void onDestroy() { loader.shutdownNow(); foley.release(); super.onDestroy(); }

    @Override protected void onPause() {
        surface.release();
        motor.cancel();
        foley.stop();
        super.onPause();
    }
}
