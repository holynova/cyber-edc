package cc.xiaosang.edc;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;

import static android.os.VibrationEffect.Composition.PRIMITIVE_CLICK;
import static android.os.VibrationEffect.Composition.PRIMITIVE_TICK;

final class Motor {
    interface Listener { void impact(Pulse p, float level, int echoDelay); }
    Listener listener;
    private final Context context;
    private final Vibrator vibrator;
    final boolean present, amplitude, click, tick;
    final Resonance resonance;
    private final Handler releases = new Handler(Looper.getMainLooper());
    private long next, releaseAt;
    private int width;
    private boolean media;
    private String last = "尚未试振";
    private Pulse.Driver driver;

    Motor(Context context) {
        this.context = context;
        vibrator = Build.VERSION.SDK_INT >= 31
                ? context.getSystemService(VibratorManager.class).getDefaultVibrator()
                : context.getSystemService(Vibrator.class);
        present = vibrator != null && vibrator.hasVibrator();
        amplitude = present && vibrator.hasAmplitudeControl();
        click = present && Build.VERSION.SDK_INT >= 31 && vibrator.areAllPrimitivesSupported(PRIMITIVE_CLICK);
        tick = present && Build.VERSION.SDK_INT >= 31 && vibrator.areAllPrimitivesSupported(PRIMITIVE_TICK);
        resonance = Resonance.read(vibrator);
    }

    private boolean enabled() {
        return present && (media || Build.VERSION.SDK_INT >= 33 || Settings.System.getInt(context.getContentResolver(),
                Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0);
    }

    void select(int mode, int width, boolean tuned, boolean media) {
        cancel();
        this.width = width;
        this.media = media;
        driver = Pulse.output(width, tuned && resonance != null, click && tick, amplitude, mode);
    }

    Pulse.Driver driver() {
        return driver;
    }

    String status() {
        if (!present) return "无振动器";
        if (!enabled()) return "系统触感已关";
        return driver().label + (media ? " · 媒体" : " · 触感");
    }

    void cancel() {
        if (present) vibrator.cancel();
        releases.removeCallbacksAndMessages(null);
        next = releaseAt = 0;
    }

    String lastRequest() { return last; }

    void play(Pulse pulse, int strength, int gap) {
        if (strength == 0 || !enabled()) {
            last = strength == 0 ? "力度已关闭" : status();
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now < next && (pulse == Pulse.STEP || pulse == Pulse.TOOTH || pulse == Pulse.MARK)) return;
        releases.removeCallbacksAndMessages(null);
        // A tap may end before the press has developed. Keep the primary impact intact.
        if (pulse == Pulse.UP && now < releaseAt) {
            releases.postAtTime(() -> play(pulse, strength, gap), releaseAt);
            return;
        }
        releaseAt = 0;
        while (true) {
            try {
                Pulse.Strike hit = pulse.strike(strength, gap, driver, width);
                send(effect(pulse, hit));
                int ms = switch (driver) {
                    case RESONANT -> resonance.total(hit.duration());
                    case BASIC -> width == 0 ? hit.fallbackMs() : hit.duration();
                    default -> hit.duration();
                };
                if (listener != null) listener.impact(pulse, hit.scale(), hit.echo() ? ms + hit.pause() : 0);
                last = switch (driver) {
                    case NATIVE -> (pulse.light() ? "TICK" : "CLICK") + " × " + Math.round(hit.scale()*100) + "%";
                    case BASIC -> "默认幅度 · " + ms + " ms";
                    case WAVE -> "振幅 " + hit.amplitude() + "/255 · " + ms + " ms";
                    case RESONANT -> resonance.hz() + " Hz · " + Math.round(hit.scale()*100) + "% · " + ms + " ms";
                };
                if (width > 0 && pulse == Pulse.DOWN) releaseAt = now + ms + 12;
                next = now + Math.max(driver == Pulse.Driver.BASIC ? 75 : 32, width > 0 ? ms + 8 : 0);
                return;
            } catch (IllegalArgumentException | UnsupportedOperationException unsupported) {
                if (driver == Pulse.Driver.BASIC) {
                    last = "系统拒绝振动请求";
                    return;
                }
                driver = driver.fallback(amplitude);
            }
        }
    }

    private VibrationEffect effect(Pulse pulse, Pulse.Strike hit) {
        if (driver == Pulse.Driver.RESONANT) return resonance.effect(hit);
        if (Build.VERSION.SDK_INT >= 31 && driver() == Pulse.Driver.NATIVE) {
            VibrationEffect.Composition sequence = VibrationEffect.startComposition()
                    .addPrimitive(pulse.light() ? PRIMITIVE_TICK : PRIMITIVE_CLICK, hit.scale());
            if (hit.echo()) sequence.addPrimitive(PRIMITIVE_TICK, hit.scale() * .30f, hit.pause());
            return sequence.compose();
        }
        if (driver() == Pulse.Driver.WAVE) {
            if (!hit.echo()) return VibrationEffect.createOneShot(hit.duration(), hit.amplitude());
            return VibrationEffect.createWaveform(new long[]{ hit.duration(), hit.pause(), 9 },
                    new int[]{ hit.amplitude(), 0, Math.max(1, Math.round(hit.amplitude() * .30f)) }, -1);
        }
        return VibrationEffect.createOneShot(width == 0 ? hit.fallbackMs() : hit.duration(), VibrationEffect.DEFAULT_AMPLITUDE);
    }

    private void send(VibrationEffect effect) {
        if (Build.VERSION.SDK_INT >= 33)
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(media ? VibrationAttributes.USAGE_MEDIA : VibrationAttributes.USAGE_TOUCH));
        else vibrator.vibrate(effect, new AudioAttributes.Builder()
                .setUsage(media ? AudioAttributes.USAGE_MEDIA : AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());
    }
}
