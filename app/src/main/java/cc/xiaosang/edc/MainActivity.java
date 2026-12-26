package cc.xiaosang.edc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

public final class MainActivity extends Activity {
    private static final int BODY = 0xff141519, PANEL = 0xff25272d, LINE = 0xff393b43,
            TEXT = 0xfff4f2ee, MUTED = 0xffafb1ba, ACCENT = 0xffff673c, WARM = 0xffff976f;
    private static final String[] TABS = {"场景", "参数", "电机", "配方"};
    private final List<Pattern> presets = Scenes.presets();
    private Foley foley;
    private LabMotor motor;
    private SharedPreferences prefs;
    private Pattern pattern;
    private boolean ordinary,largeText;
    private int tab, step, selected = -1;
    private LinearLayout tabs, content;
    private ScrollView scroll;
    private ScopeView scope;
    private TextView title, route, time, rate, playButton;
    private Pattern.Signal signal;
    private final Runnable finishPlayback = () -> playButton.setText("试振");

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private GradientDrawable plate(int color, int rim, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setStroke(Math.max(1,dp(1)/2),rim);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private void surface(View v, int color, int rim, int radius) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x38ffffff),
                plate(color,rim,radius),null));
        v.setFocusable(true);
    }

    private LinearLayout box(boolean vertical) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    private TextView text(String value, int size, int tint, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(tint);
        v.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private TextView button(String label, Runnable action) {
        TextView v = text(label,14,TEXT,false);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));
        v.setPadding(dp(3),dp(6),dp(3),dp(6));
        surface(v,PANEL,LINE,11);
        v.setOnClickListener(view -> action.run());
        return v;
    }

    private TextView choice(String label, boolean selected, Runnable action) {
        TextView v = button(label,action);
        if (selected) {
            v.setSelected(true);
            v.setTextColor(WARM);
            v.setTypeface(Typeface.DEFAULT_BOLD);
            surface(v,0xff3e2924,0xffca5e3a,11);
        }
        return v;
    }

    private TextView transport(LinearLayout row, int icon, String label, boolean primary, Runnable action) {
        LinearLayout key = box(false);
        key.setGravity(Gravity.CENTER);
        int tint = primary ? BODY : TEXT;
        surface(key,primary ? ACCENT : PANEL,primary ? 0xffff946e : LINE,14);
        key.setOnClickListener(v -> action.run());
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(tint);
        key.addView(glyph,dp(21),dp(21));
        TextView title = text(label,16,tint,true);
        title.setPadding(dp(7),0,0,0);
        key.addView(title,-2,-2);
        cell(row,key);
        return title;
    }

    private void cell(LinearLayout row, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        if (row.getChildCount() > 0) lp.leftMargin = dp(8);
        row.addView(v, lp);
    }

    private LinearLayout row() {
        LinearLayout r = box(false);
        r.setPadding(0,dp(4),0,dp(4));
        r.setMinimumHeight(dp(56));
        content.addView(r,-1,-2);
        return r;
    }

    private void heading(String name) {
        LinearLayout line = box(false);
        line.setPadding(0,dp(16),0,dp(8));
        TextView v = text(name,15,TEXT,true);
        line.addView(v,-2,-2);
        View rule = new View(this);
        rule.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,1,1);
        lp.leftMargin = dp(12);
        line.addView(rule,lp);
        content.addView(line,-1,-2);
    }

    private void note(String value) {
        TextView v = text(value,13,MUTED,false);
        v.setPadding(0,dp(5),0,dp(8));
        v.setLineSpacing(dp(3),1);
        content.addView(v,-1,-2);
    }

    private void message(String value) {
        Toast.makeText(this,value,Toast.LENGTH_SHORT).show();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("motor-lab", MODE_PRIVATE);
        motor = new LabMotor(this);
        foley = new Foley(this);
        restore("current");
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        var config=getResources().getConfiguration();
        largeText=config.fontScale>1.25f || config.screenWidthDp<350;
        boolean compact=config.screenHeightDp<600 || largeText;
        LinearLayout root = box(true);
        root.setBackgroundColor(BODY);
        root.setPadding(dp(18),0,dp(18),dp(12));
        if (Build.VERSION.SDK_INT >= 30) root.setOnApplyWindowInsetsListener((v,insets) -> {
            var inset = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(inset.left+dp(18),inset.top,inset.right+dp(18),inset.bottom+dp(12));
            return insets;
        });
        LinearLayout header = box(false);
        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_back);
        back.setContentDescription("返回玩具");
        back.setImageTintList(ColorStateList.valueOf(TEXT));
        surface(back,PANEL,LINE,24);
        back.setOnClickListener(v -> finish());
        header.addView(back,dp(48),dp(48));
        TextView name = text("调试台",19,TEXT,true);
        name.setPadding(dp(5),0,0,0);
        cell(header,name);
        ImageButton sound = new ImageButton(this);
        surface(sound,PANEL,LINE,24);
        foley.bind(sound);
        header.addView(sound,dp(48),dp(48));
        root.addView(header,-1,dp(compact ? 60 : 72));

        LinearLayout screen = box(true);
        screen.setBackground(plate(0xff0d0e11,LINE,18));
        screen.setPadding(dp(16),dp(8),dp(16),dp(8));
        title = text("",18,TEXT,true);
        route = text("",12,MUTED,false);
        time = text("",12,MUTED,false);
        time.setTypeface(Typeface.MONOSPACE);
        rate = text("",12,MUTED,false);
        readouts(screen,title,route);
        scope = new ScopeView(this);
        screen.addView(scope,-1,dp(compact?56:76));
        readouts(screen,time,rate);
        if (!compact) root.addView(screen,-1,-2);

        tabs = box(false);
        root.addView(tabs,-1,dp(56));
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        content = box(true);
        content.setPadding(0,dp(4),0,dp(12));
        if (compact) {
            LinearLayout stack = box(true);
            stack.addView(screen,-1,-2);
            stack.addView(content,-1,-2);
            scroll.addView(stack,-1,-2);
        } else scroll.addView(content,-1,-2);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer = box(false);
        footer.setPadding(0,dp(12),0,0);
        playButton = transport(footer,R.drawable.ic_play,"试振",true,this::play);
        transport(footer,R.drawable.ic_stop,"停止",false,this::stop);
        root.addView(footer,-1,dp(66));
        setContentView(root);
        showTab(state == null ? 0 : state.getInt("tab"));
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("tab",tab);
        super.onSaveInstanceState(out);
    }

    private boolean basic() { return ordinary || !motor.amplitude(); }

    private void readouts(LinearLayout screen,TextView left,TextView right) {
        LinearLayout line=box(largeText);
        line.setPadding(0,dp(4),0,dp(4));
        if(largeText) line.addView(left,-1,-2);
        else line.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        line.addView(right,-2,-2);
        screen.addView(line,-1,-2);
    }

    private void restore(String key) {
        try {
            pattern = Pattern.decode(prefs.getString(key,presets.get(Scenes.WINDOW.ordinal()).encode()));
        } catch (IllegalArgumentException invalid) {
            pattern = Pattern.decode(presets.get(Scenes.WINDOW.ordinal()).encode());
        }
        ordinary = prefs.getBoolean(key+".basic",false);
        motor.touch = prefs.getBoolean(key+".touch",false);
        int wanted = prefs.getInt(key+".id",-1);
        motor.select(-1);
        for (int id : motor.ids) if (id == wanted && motor.ids.length > 1) motor.select(id);
        selected = -1;
        for (int i=0; i<presets.size(); i++)
            if (pattern.encode().equals(presets.get(i).encode())) selected = i;
        step = 0;
    }

    private void save(String key) {
        prefs.edit().putString(key,pattern.encode()).putBoolean(key+".basic",basic())
                .putBoolean(key+".touch",motor.touch).putInt(key+".id",motor.selected).apply();
    }

    private void update() {
        signal = pattern.render(basic());
        scope.display(signal,false);
        title.setText(pattern.name);
        route.setText(String.format(Locale.ROOT,"%s · %s",basic() ? "普通振动" : "调幅波形",motor.touch ? "触感" : "媒体"));
        time.setText(String.format(Locale.ROOT,"%d ms  /  %d 轮",signal.total(),pattern.loops));
        time.setTextColor(signal.total() > Pattern.MAX_MS ? ACCENT : MUTED);
        rate.setText(pattern.loops > 1
                ? String.format(Locale.ROOT,"%.2f 轮/秒",signal.hz())
                : pattern.steps.size()+" 段");
        save("current");
    }

    private void stop() {
        motor.stop();
        foley.stop();
        playButton.removeCallbacks(finishPlayback);
        finishPlayback.run();
        if (signal != null) scope.display(signal,false);
    }

    private void runEffect(Runnable action, int duration) {
        stop();
        try {
            action.run();
            playButton.setText("重播");
            playButton.postDelayed(finishPlayback,duration);
        } catch (IllegalStateException | IllegalArgumentException | UnsupportedOperationException e) {
            message(e.getMessage() == null ? "系统拒绝了该参数组合" : e.getMessage());
        }
    }

    private void play() {
        runEffect(() -> {
            motor.play(signal);
            foley.scene(pattern.name,signal);
            scope.display(signal,true);
        },signal.total());
    }

    @Override protected void onResume() { super.onResume(); foley.refresh(); }

    @Override protected void onDestroy() { foley.release(); super.onDestroy(); }

    @Override protected void onPause() {
        stop();
        super.onPause();
    }

    private void showTab(int index) {
        stop();
        tab = index;
        tabs.removeAllViews();
        for (int i=0;i<TABS.length;i++) {
            int n = i;
            boolean active = tab == i;
            LinearLayout item = box(true);
            surface(item,BODY,BODY,10);
            item.setOnClickListener(v -> showTab(n));
            item.setSelected(active);
            TextView label = text(TABS[i],15,active ? TEXT : MUTED,active);
            label.setGravity(Gravity.CENTER);
            item.addView(label,-1,dp(48));
            View line = new View(this);
            line.setBackground(plate(active ? ACCENT : LINE,0,2));
            item.addView(line,-1,active ? dp(3) : 1);
            cell(tabs,item);
        }
        scroll.scrollTo(0,0);
        renderTab();
    }

    private void renderTab() {
        content.removeAllViews();
        update();
        switch (tab) {
            case 0 -> patterns();
            case 1 -> parameters();
            case 2 -> hardware();
            case 3 -> slots();
        }
    }

    private void patterns() {
        heading("自然与天气");
        int columns=largeText?2:4;
        for (int i=0; i<presets.size(); i+=columns) {
            if (i==Scenes.IDLE.ordinal()) heading("驾驶");
            if (i==Scenes.values().length) heading("基础测试");
            LinearLayout r = row();
            for (int j=i;j<Math.min(i+columns,presets.size());j++) {
                int n = j;
                TextView v = choice(presets.get(n).name,n == selected,() -> {
                    stop();
                    pattern = Pattern.decode(presets.get(n).encode());
                    step = 0;
                    selected = n;
                    renderTab();
                    play();
                });
                v.setTextSize(13);
                cell(r,v);
            }
        }
        note("点选场景即可试振。手机静音或设为振动时不播放音效。");
        heading("输出方式");
        modes();
        note(basic() ? "普通振动按系统默认力度开关。非零振幅同强，渐变会合并为长振。"
                : "振幅可调范围为 0–255。场景中的 Hz 表示每秒重复次数，马达频率在「电机」里单独测试。");
    }

    private void modes() {
        LinearLayout r = row();
        cell(r,choice("调幅波形",!basic(),() -> {
            if (!motor.amplitude()) { message("这个电机没有开放调幅"); return; }
            stop(); ordinary=false; renderTab();
        }));
        cell(r,choice("普通振动",basic(),() -> {
            stop(); ordinary=true; renderTab();
        }));
    }

    private void editNumber(String label,int value,int low,int high,IntConsumer apply) {
        EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setText(String.format(Locale.ROOT,"%d",value));
        field.setGravity(Gravity.CENTER);
        field.setTypeface(Typeface.MONOSPACE);
        field.selectAll();
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(label+"  "+low+"–"+high)
                .setView(field).setNegativeButton("取消",null).setPositiveButton("确定",null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                int input = Integer.parseInt(field.getText().toString());
                if (input < low || input > high) throw new NumberFormatException();
                dialog.dismiss();
                apply.accept(input);
            } catch (NumberFormatException invalid) { field.setError("请输入 "+low+" 到 "+high); }
        });
    }

    private void slider(String label,int value,int low,int high,String suffix,IntConsumer apply) {
        LinearLayout r = row();
        TextView caption=text(label,14,TEXT,true);
        if(largeText)cell(r,caption);
        else r.addView(caption,dp(76),-1);
        SeekBar bar = new SeekBar(this);
        bar.setMax(high-low);
        bar.setProgress(value-low);
        bar.setContentDescription(label);
        bar.setThumbTintList(ColorStateList.valueOf(TEXT));
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(LINE));
        if(!largeText)cell(r,bar);
        TextView readout = button(value+suffix,() ->
            editNumber(label,bar.getProgress()+low,low,high,v -> bar.setProgress(v-low)));
        readout.setTypeface(Typeface.MONOSPACE);
        readout.setTextColor(WARM);
        if(largeText) {
            readout.setMinWidth(dp(96));
            r.addView(readout,-2,-2);
            content.addView(bar,-1,dp(48));
        } else r.addView(readout,dp(84),-1);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar b) { stop(); }
            public void onStopTrackingTouch(SeekBar b) {}
            public void onProgressChanged(SeekBar b,int raw,boolean user) {
                int v = low + raw;
                readout.setText(String.format(Locale.ROOT,"%d%s",v,suffix));
                apply.accept(v);
            }
        });
    }

    private void changed() {
        stop();
        if (selected >= 0 && Scenes.bed(pattern.name)==Scenes.Bed.NONE && !pattern.name.equals("自定义连振")) pattern.name = "自定义";
        selected = -1;
        update();
    }

    private void setStep(int a,int on,int off) {
        pattern.steps.set(step,new Pattern.Step(a,on,off));
        changed();
    }
    private Pattern.Step current() { return pattern.steps.get(step); }

    private void parameters() {
        LinearLayout nav = row();
        cell(nav,button("上一段",() -> {
            step = Math.floorMod(step-1,pattern.steps.size()); renderTab();
        }));
        TextView number = text((step+1)+"/"+pattern.steps.size(),14,TEXT,true);
        number.setGravity(Gravity.CENTER);
        cell(nav,number);
        cell(nav,button("下一段",() -> {
            step = (step+1)%pattern.steps.size(); renderTab();
        }));
        if (basic()) note("普通振动只有开关。要比较振幅，请在「电机」里选调幅波形。");
        slider("振幅",current().amplitude(),0,255,"",v -> setStep(v,current().on(),current().off()));
        slider("振动时长",current().on(),1,5000," ms",v -> setStep(current().amplitude(),v,current().off()));
        slider("停顿",current().off(),0,5000," ms",v -> setStep(current().amplitude(),current().on(),v));
        LinearLayout edit = row();
        cell(edit,button("复制此段",() -> {
            if (pattern.steps.size() >= Pattern.MAX_STEPS) { message("最多 64 段"); return; }
            Pattern.Step old = current();
            pattern.steps.add(++step,old); changed(); renderTab();
        }));
        cell(edit,button("删除此段",() -> {
            if (pattern.steps.size() == 1) { message("至少保留一段"); return; }
            pattern.steps.remove(step); step = Math.max(0,step-1); changed(); renderTab();
        }));
        cell(largeText?row():edit,button("设定频率",this::rhythm));
        heading("整组参数");
        slider("总力度",pattern.gain,0,100,"%",v -> { pattern.gain=v; changed(); });
        slider("重复轮数",pattern.loops,1,100," 轮",v -> { pattern.loops=v; changed(); });
        slider("播放速度",pattern.speed,25,400,"%",v -> { pattern.speed=v; changed(); });
        note("点右侧数值可精确输入。末段停顿只用于衔接下一轮。单次最多 30 秒。");
        LinearLayout foot = row();
        cell(foot,button("复制配方",this::copy));
        cell(foot,button("存到配方  ›",() -> showTab(3)));
    }

    private void rhythm() {
        stop();
        LinearLayout layout = box(true);
        layout.setPadding(dp(22),dp(12),dp(22),0);
        layout.addView(text("将当前配方换成单段连振，保留本段振幅和总力度。",14,MUTED,false));
        EditText frequency = new EditText(this), duty = new EditText(this);
        for (EditText v : new EditText[]{frequency,duty}) v.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        frequency.setText("5");
        duty.setText(String.format(Locale.ROOT,"%d",50));
        layout.addView(text("每秒次数  0.2–50 Hz",14,TEXT,true));
        layout.addView(frequency);
        layout.addView(text("振动占比  5–95%",14,TEXT,true));
        layout.addView(duty);
        ScrollView form=new ScrollView(this);
        form.addView(layout,-1,-2);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("连振节奏").setView(form)
                .setNegativeButton("取消",null).setPositiveButton("生成",null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                double hz = Double.parseDouble(frequency.getText().toString());
                double ratio = Double.parseDouble(duty.getText().toString());
                int cycles = pattern.loops == 1 ? (int)Math.max(2,Math.round(hz*2)) : pattern.loops;
                pattern.setRhythm(step,hz,ratio,cycles);
                step=0; changed(); renderTab(); dialog.dismiss();
            } catch (IllegalArgumentException invalid) { message("频率需在 0.2–50，占比需在 5–95"); }
        });
    }

    private void hardware() {
        heading("设备与通道");
        note(motor.info());
        if (motor.ids.length > 1) {
            LinearLayout devices = row();
            deviceButton(devices,-1);
            for (int id : motor.ids) deviceButton(devices,id);
        }
        if (motor.ids.length == 1)
            note("系统只开放一个振动器 ID。普通振动用默认幅度，调幅波形可自定幅度，两者共用该通道。");
        else if (motor.ids.length == 0) note("未获得独立振动器 ID，仅尝试系统默认通道。");
        else note("系统默认是统一入口。选择 ID 可单独测试对应振动器。");
        modes();
        LinearLayout usage = row();
        for (boolean touch : new boolean[]{false,true}) {
            boolean active = motor.touch == touch;
            cell(usage,choice(touch?"触感反馈":"媒体振动",active,() -> {
                stop(); motor.touch=touch; renderTab();
            }));
        }
        note("两种用途均遵循系统设置。若振感偏弱，可比较两种用途，再检查手机的振动强度。");
        heading("独立测试");
        LinearLayout tests = row();
        cell(tests,button("默认幅度 500 ms",() -> probe(true)));
        cell(largeText?row():tests,button("满幅 500 ms",() -> probe(false)));
        cell(largeText?row():tests,button("系统重击",() -> runEffect(motor::heavy,250)));
        note("上面三键使用固定参数。底部试振播放当前配方，停止键可中断所有测试。");
        heading("电机频率");
        LabMotor.Range range = motor.range();
        if (range == null) {
            note("需要 Android 16 及支持频率包络的电机。当前只能在「参数」里更改每秒振动次数。");
            return;
        }
        note("可用范围 "+range.low()+"–"+range.high()+" Hz。起止频率相同为定频，不同则线性扫频。");
        int center = (range.low()+range.high())/2;
        int[] settings = {center,center,255,range.minTime(),Math.max(range.minTime(),Math.min(400,range.maxTime())),range.minTime()};
        String[] names = {"起始频率","结束频率","峰值振幅","起振时间","扫频时间","衰减时间"};
        for (int i=0;i<settings.length;i++) {
            int index=i;
            String key = "sweep."+motor.selected+"."+i;
            int lo=i<2?range.low():i==2?1:range.minTime();
            int hi=i<2?range.high():i==2?255:range.maxTime();
            settings[i]=Math.max(lo,Math.min(hi,prefs.getInt(key,settings[i])));
            slider(names[i],settings[i],lo,hi,i<2?" Hz":i==2?"":" ms",v -> {
                settings[index]=v;
                prefs.edit().putInt(key,v).apply();
            });
        }
        LinearLayout sweep = row();
        cell(sweep,button("单独试频",() -> runEffect(() ->
                motor.sweep(settings[0],settings[1],settings[2],settings[3],settings[4],settings[5]),
                settings[3]+settings[4]+settings[5])));
        cell(sweep,button("复制频率参数",() -> clipboard(motor.info()+"\n"+outputName()+"\n"
                +settings[0]+" → "+settings[1]+" Hz，峰值 "+settings[2]+"，起振 / 扫频 / 衰减 ms "
                +settings[3]+" / "+settings[4]+" / "+settings[5])));
    }

    private void probe(boolean plain) {
        if (!plain && !motor.amplitude()) { message("设备未开放调幅"); return; }
        Pattern.Signal test = new Pattern("电机测试",1,255,500,0).render(plain);
        runEffect(() -> motor.play(test),500);
    }

    private void deviceButton(LinearLayout devices,int id) {
        boolean active = motor.selected==id;
        cell(devices,choice(id==-1?"系统默认":"ID "+id,active,() -> {
            stop(); motor.select(id); renderTab();
        }));
    }

    private String outputName() {
        return motor.label()+" · "+(motor.touch?"触感":"媒体");
    }

    private void clipboard(String value) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("赛博 EDC",value));
        if (Build.VERSION.SDK_INT < 33) message("已复制");
    }

    private void copy() {
        clipboard(motor.info()+"\n"+outputName()+" · "+(basic()?"普通振动":"调幅波形")+"\n"+pattern.description());
    }

    private void slots() {
        note("保存会记录整组参数、输出方式和电机选择。点配方名称载入，点击底部试振播放。");
        for (int i=1;i<=6;i++) {
            String key = "slot"+i;
            boolean exists = prefs.contains(key);
            String label = prefs.getString(key+".name","空位");
            LinearLayout slot = row();
            TextView saved = button(String.format(Locale.ROOT,"%02d  %s",i,label),() -> {
                if (!exists) { message("点击右侧存入当前配方"); return; }
                stop(); restore(key); showTab(1);
            });
            saved.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            saved.setPadding(dp(16),0,dp(12),0);
            saved.setTextColor(exists ? TEXT : MUTED);
            saved.setMaxLines(2);
            saved.setEllipsize(TextUtils.TruncateAt.END);
            cell(slot,saved);
            slot.addView(new View(this),dp(8),1);
            slot.addView(button(exists?"覆盖":"存入",() -> {
                EditText input = new EditText(this);
                input.setSingleLine();
                input.setText(exists ? label : pattern.name);
                input.selectAll();
                new AlertDialog.Builder(this).setTitle(exists?"覆盖「"+label+"」":"配方名称")
                        .setView(input).setNegativeButton("取消",null)
                        .setPositiveButton("保存",(d,which) -> {
                            String name = input.getText().toString().trim();
                            save(key);
                            prefs.edit().putString(key+".name",name.isEmpty()?pattern.name:name).apply();
                            renderTab();
                        }).show();
            }),dp(80),-1);
        }
        heading("当前配方");
        cell(row(),button("复制完整参数",this::copy));
        note(outputName()+"\n"+pattern.description());
    }
}
