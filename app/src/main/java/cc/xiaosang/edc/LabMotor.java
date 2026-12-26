package cc.xiaosang.edc;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;

import java.util.Locale;
import java.util.Arrays;

final class LabMotor {
    private final Context context;
    final int[] ids;
    private Vibrator device;
    int selected = -1;
    boolean touch;

    LabMotor(Context context) {
        this.context = context;
        ids = Build.VERSION.SDK_INT >= 31
                ? context.getSystemService(VibratorManager.class).getVibratorIds() : new int[0];
        select(-1);
    }

    void select(int id) {
        stop();
        selected = id;
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager manager = context.getSystemService(VibratorManager.class);
            device = id == -1 ? manager.getDefaultVibrator() : manager.getVibrator(id);
        } else device = context.getSystemService(Vibrator.class);
    }

    boolean present() { return device != null && device.hasVibrator(); }
    boolean amplitude() { return present() && device.hasAmplitudeControl(); }
    void stop() { if (present()) device.cancel(); }

    String label() {
        return selected == -1 ? "系统默认通道" : "振动器 ID " + selected;
    }

    String info() {
        String model = Build.MODEL.equalsIgnoreCase("V2419A") ? "X200 Pro mini · V2419A" : Build.MODEL;
        String result = model + " · Android " + Build.VERSION.RELEASE;
        if (!present()) return result + "\n没有可用的振动器";
        result += "\n" + (Build.VERSION.SDK_INT >= 31 ? "可控振动器 " + ids.length + " 个 · ID " + Arrays.toString(ids) : "系统不支持单独枚举")
                + (amplitude() ? " · 支持调幅" : " · 仅开关");
        if (Build.VERSION.SDK_INT >= 34) {
            float hz = device.getResonantFrequency();
            if (Float.isFinite(hz)) result += String.format(Locale.ROOT,"\n共振频率 %.1f Hz", hz);
        }
        return result;
    }

    private void send(VibrationEffect effect) {
        if (!present()) throw new IllegalStateException("没有可用的振动器");
        stop();
        if (Build.VERSION.SDK_INT >= 33) {
            int usage = touch ? VibrationAttributes.USAGE_TOUCH : VibrationAttributes.USAGE_MEDIA;
            device.vibrate(effect, VibrationAttributes.createForUsage(usage));
        } else {
            if (touch && Settings.System.getInt(context.getContentResolver(),
                    Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0)
                throw new IllegalStateException("系统触感已关闭");
            device.vibrate(effect, new AudioAttributes.Builder()
                    .setUsage(touch ? AudioAttributes.USAGE_ASSISTANCE_SONIFICATION : AudioAttributes.USAGE_MEDIA).build());
        }
    }

    void play(Pattern.Signal signal) {
        if (signal.silent()) throw new IllegalArgumentException("当前振幅为零");
        if (signal.total() > Pattern.MAX_MS) throw new IllegalArgumentException("单次最多 30 秒，请减少轮数或时长");
        if (signal.durations().length == 1)
            send(VibrationEffect.createOneShot(signal.total(), signal.levels()[0]));
        else send(VibrationEffect.createWaveform(signal.durations(), signal.levels(), -1));
    }

    void heavy() {
        if (Build.VERSION.SDK_INT >= 29) send(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK));
        else throw new IllegalStateException("系统重击需要 Android 10 或更高版本");
    }

    record Range(int low, int high, int minTime, int maxTime) {}

    Range range() {
        return range(device);
    }

    static Range range(Vibrator device) {
        if (Build.VERSION.SDK_INT < 36 || device == null || !device.hasVibrator()
                || !device.areEnvelopeEffectsSupported()) return null;
        var profile = device.getFrequencyProfile();
        if (profile == null) return null;
        var info = device.getEnvelopeEffectInfo();
        int low = (int)Math.ceil(profile.getMinFrequencyHz());
        int high = (int)Math.floor(profile.getMaxFrequencyHz());
        int min = (int) Math.max(1, info.getMinControlPointDurationMillis());
        int max = (int) Math.min(5000, info.getMaxControlPointDurationMillis());
        return low > 0 && high >= low && max >= min && info.getMaxSize() >= 3
                ? new Range(low,high,min,max) : null;
    }

    void sweep(int from, int to, int level, int attack, int hold, int decay) {
        if (Build.VERSION.SDK_INT < 36 || range() == null) throw new IllegalStateException("设备未开放频率控制");
        float amplitude = level / 255f;
        send(new VibrationEffect.WaveformEnvelopeBuilder().setInitialFrequencyHz(from)
                .addControlPoint(amplitude, from, attack)
                .addControlPoint(amplitude, to, hold)
                .addControlPoint(0, to, decay).build());
    }
}
