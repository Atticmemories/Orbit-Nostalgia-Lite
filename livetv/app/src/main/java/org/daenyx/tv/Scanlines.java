package org.daenyx.tv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Static CRT texture: no animation or background work on the old TV. */
final class Scanlines extends View {
    private final Paint paint=new Paint();
    Scanlines(Context context){super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onDraw(Canvas canvas){
        paint.setColor(0x50000000);
        float spacing=3*getResources().getDisplayMetrics().density;
        for(float y=0;y<getHeight();y+=spacing)canvas.drawLine(0,y,getWidth(),y,paint);
        if(isShown()){float sweep=(android.os.SystemClock.uptimeMillis()%2400)/2400f*getHeight();paint.setColor(0x24E8C75E);canvas.drawRect(0,sweep,getWidth(),sweep+spacing*5,paint);postInvalidateDelayed(80);}
    }
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);if(visibility==VISIBLE)invalidate();}
}
