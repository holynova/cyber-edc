package cc.xiaosang.edc;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** A stationary matte surface with a soft pool of light behind the mechanism. */
final class Desk extends Drawable {
    private final Paint light=new Paint(), grain=new Paint();
    private final float density;

    Desk(float density) {
        this.density=density;
        Bitmap tile=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);
        Random rng=new Random(73);
        for(int y=0;y<128;y++) for(int x=0;x<128;x++) {
            int v=rng.nextInt(13)-6;
            tile.setPixel(x,y,v<0?(-v*4)<<24:(v<<24)|0xffffff);
        }
        grain.setShader(new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT));
    }

    void illuminate(int width,int height,boolean single) {
        light.setShader(new RadialGradient(width*.46f,height*(single?.76f:.49f),
                Math.min(440*density,width*1.05f),
                new int[]{0xff414349,0xff27292e,0xff15161a},new float[]{0,.57f,1},Shader.TileMode.CLAMP));
        invalidateSelf();
    }
    @Override public void draw(Canvas canvas) {
        canvas.drawRect(getBounds(),light);
        canvas.drawRect(getBounds(),grain);
    }
    @Override public void setAlpha(int value) { light.setAlpha(value); grain.setAlpha(value); }
    @Override public void setColorFilter(ColorFilter filter) { light.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
