package cc.xiaosang.edc;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

public final class ScopeView extends View {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trace = new Path();
    private final float density;
    private Pattern.Signal signal;
    private long start = -1;

    public ScopeView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }

    void display(Pattern.Signal s, boolean playing) {
        if (s != signal) {
            signal = s;
            traceSignal();
        }
        start = playing ? SystemClock.uptimeMillis() : -1;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
        if (h > 0) fill.setShader(new LinearGradient(0,0,0,h,
                0xbaff673c,0x18ff673c,Shader.TileMode.CLAMP));
        traceSignal();
    }

    // Cache the actual step boundaries so only the playback cursor moves each frame.
    private void traceSignal() {
        trace.rewind();
        if (signal == null || getWidth() == 0 || getHeight() == 0) return;
        float floor = getHeight() - 5*density;
        float range = floor - 5*density;
        float scale = (getWidth() - 2*density) / signal.total();
        float x = density;
        trace.moveTo(x,floor);
        long elapsed = 0;
        for (int i=0; i<signal.levels().length; i++) {
            int level = signal.levels()[i];
            float y = floor - (level < 0 ? 1 : level / 255f) * range;
            trace.lineTo(x,y);
            elapsed += signal.durations()[i];
            x = density + elapsed*scale;
            trace.lineTo(x,y);
        }
        trace.lineTo(x,floor);
    }

    @Override protected void onDraw(Canvas c) {
        if (signal == null) return;
        float w = getWidth(), h = getHeight();
        float top = 5*density, floor = h - top;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1);
        pen.setColor(0xff33363d);
        for (int i=0; i<=12; i++) c.drawLine(w*i/12,top,w*i/12,floor,pen);
        for (int i=0; i<=4; i++) {
            float y = top + (floor-top)*i/4;
            c.drawLine(0,y,w,y,pen);
        }
        c.drawPath(trace,fill);
        pen.setColor(0xffff794e);
        pen.setStrokeWidth(1.25f*density);
        c.drawPath(trace,pen);
        if (start < 0) return;
        float progress = (SystemClock.uptimeMillis()-start)/(float)signal.total();
        if (progress < 1) {
            float x = density + (w-2*density)*progress;
            pen.setColor(0xfff4f2ee);
            c.drawLine(x,top,x,floor,pen);
            pen.setStyle(Paint.Style.FILL);
            c.drawCircle(x,top,2.5f*density,pen);
            postInvalidateOnAnimation();
        }
    }
}
