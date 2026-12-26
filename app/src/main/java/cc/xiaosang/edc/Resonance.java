package cc.xiaosang.edc;

import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Optional, device-reported carrier. No guessed frequency for unprofiled actuators. */
record Resonance(float hz, int min, int max) {
    static Resonance read(Vibrator device) {
        LabMotor.Range range = LabMotor.range(device);
        if (Build.VERSION.SDK_INT < 36 || range == null) return null;
        float hz = device.getResonantFrequency();
        if (!Float.isFinite(hz) || hz < range.low() || hz > range.high()
                || device.getEnvelopeEffectInfo().getMaxSize() < 6) return null;
        return new Resonance(hz, range.minTime(), range.maxTime());
    }

    int hold(int duration) {
        return Math.max(min, Math.min(max, duration - 2 * min));
    }

    int total(int duration) { return 2 * min + hold(duration); }

    VibrationEffect effect(Pulse.Strike hit) {
        if (Build.VERSION.SDK_INT < 36) throw new UnsupportedOperationException();
        var sequence = new VibrationEffect.WaveformEnvelopeBuilder().setInitialFrequencyHz(hz)
                .addControlPoint(hit.scale(), hz, min)
                .addControlPoint(hit.scale(), hz, hold(hit.duration()))
                .addControlPoint(0, hz, min);
        if (hit.echo()) {
            sequence.addControlPoint(0, hz, Math.max(min, Math.min(max, hit.pause())))
                    .addControlPoint(hit.scale() * .3f, hz, min)
                    .addControlPoint(0, hz, min);
        }
        return sequence.build();
    }
}
