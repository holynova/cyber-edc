package cc.xiaosang.edc;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.TextView;
import android.widget.ImageButton;
import android.view.View;

import java.util.HashMap;
import java.util.Map;

final class Foley {
    private final SoundPool pool = new SoundPool.Builder().setMaxStreams(8)
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<Integer,Integer> ids = new HashMap<>();
    private final int[] streams = new int[8];
    private int cursor, ambience;
    private final SharedPreferences prefs;
    private final AudioManager audio;
    private View toggle;

    Foley(Context context) {
        prefs = context.getSharedPreferences("foley", Context.MODE_PRIVATE);
        audio = context.getSystemService(AudioManager.class);
        for (int resource : new int[]{R.raw.tick,R.raw.clack,R.raw.snap,R.raw.ding,R.raw.drop,
                R.raw.rain,R.raw.surf,R.raw.road,R.raw.forest})
            ids.put(resource, pool.load(context,resource,1));
    }
    void bind(View button) {
        toggle = button;
        toggle.setOnClickListener(v -> {
            stop();
            prefs.edit().putBoolean("enabled",!enabled()).apply();
            refresh();
            if (enabled()) hit(R.raw.tick,.35f,1);
        });
        refresh();
    }
    private boolean enabled() { return prefs.getBoolean("enabled",true); }
    void refresh() {
        if(toggle instanceof TextView text) text.setText(enabled() ? "音效 开" : "音效 关");
        if(toggle instanceof ImageButton icon) {
            icon.setImageResource(enabled()?R.drawable.ic_sound:R.drawable.ic_mute);
            icon.setContentDescription(enabled()?"关闭音效":"开启音效");
        }
        toggle.setSelected(enabled());
    }
    private boolean audible() {
        return enabled() && audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL
                && audio.getStreamVolume(AudioManager.STREAM_MUSIC)>0;
    }
    private void hit(int sound,float gain,float rate) {
        if (!audible()) return;
        streams[cursor] = pool.play(ids.get(sound),gain,gain,1,0,rate);
        cursor = (cursor+1) % streams.length;
    }
    void toy(Toy t, Pulse p, float scale, int echoDelay) {
        int sample = switch (t) {
            case SHUTTLE, GEARS, RATCHET, ROLLS, RETURN -> R.raw.tick;
            case DIAL, RECOIL, FLYWHEEL -> switch(p) {
                case STOP -> R.raw.clack;
                case DOWN -> R.raw.snap;
                default -> R.raw.tick;
            };
            case TORSION, PENDULUM, SPINNER -> R.raw.ding;
            case POP, STICK -> R.raw.snap;
            default -> R.raw.clack;
        };
        float rate=switch(t) {
            case DIAL, RECOIL, FLYWHEEL -> p==Pulse.STEP?.58f:p==Pulse.STOP?.78f:1;
            case GEARS, PRESS -> .74f;
            case SPINNER, POP, RATCHET -> 1.34f;
            case PENDULUM, BOLT -> .61f;
            default -> 1;
        };
        hit(sample,(t.spring()?.32f:.42f)*scale,rate*(p==Pulse.UP?1.3f:p==Pulse.MARK?.86f:1));
        if (echoDelay>0) handler.postDelayed(() -> hit(R.raw.tick,.15f,1.28f),echoDelay);
    }
    void scene(String name,Pattern.Signal signal) {
        if (!audible()) return;
        Scenes.Bed bed = Scenes.bed(name);
        int sample = switch(bed) {
            case RAIN -> R.raw.rain;
            case SURF -> R.raw.surf;
            case FOREST -> R.raw.forest;
            case ROAD -> R.raw.road;
            case NONE -> 0;
        };
        long epoch = SystemClock.uptimeMillis();
        if (sample!=0) ambience=pool.play(ids.get(sample),.25f,.25f,2,-1,1);
        int sound = switch(bed) {
            case RAIN, SURF -> R.raw.drop;
            case ROAD -> R.raw.snap;
            case FOREST -> name.equals("风吹树叶") ? R.raw.drop : R.raw.tick;
            default -> R.raw.clack;
        };
        long time=0,last=-40;
        for (int i=0; i<signal.levels().length; i++) {
            int level=signal.levels()[i];
            if (level!=0 && time-last>=40) {
                float strength=level<0?1:level/255f;
                float rate=bed==Scenes.Bed.ROAD?.55f+strength*.5f:.85f+(i%7)*.085f;
                long at=epoch+time;
                handler.postAtTime(() -> {
                    if (SystemClock.uptimeMillis()-at>55) return;
                    if (bed==Scenes.Bed.ROAD && ambience!=0) pool.setRate(ambience,.6f+strength*.68f);
                    hit(sound,(bed==Scenes.Bed.ROAD?.19f:.38f)*strength,rate);
                },at);
                last=time;
            }
            time+=signal.durations()[i];
        }
        handler.postAtTime(this::stop,epoch+signal.total()+65);
    }
    void stop() {
        handler.removeCallbacksAndMessages(null);
        if (ambience!=0) pool.stop(ambience);
        ambience=0;
        for (int stream:streams) if(stream!=0) pool.stop(stream);
    }
    void release() { stop(); pool.release(); }
}
