package org.daenyx.tv;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** One consistent optical size for all remote player actions. */
final class ControlIcon extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private String kind;
    ControlIcon(String kind){this.kind=kind;}
    void kind(String value){kind=value;invalidateSelf();}
    @Override public void draw(Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);p.setColor(0xFFF7F4ED);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
        if(kind.equals("Pause")){c.drawLine(8,5,8,19,p);c.drawLine(16,5,16,19,p);}else if(kind.equals("Resume")){Path path=new Path();path.moveTo(7,4);path.lineTo(19,12);path.lineTo(7,20);path.close();c.drawPath(path,p);}else if(kind.equals("Go live")){c.drawCircle(12,12,8,p);p.setStyle(Paint.Style.FILL);c.drawCircle(12,12,3,p);}else if(kind.equals("Guide")){c.drawRoundRect(3,4,21,20,2,2,p);c.drawLine(3,9,21,9,p);c.drawLine(9,9,9,20,p);c.drawLine(3,14,21,14,p);}else if(kind.equals("Audio")){for(int i=0;i<5;i++){float x=4+i*4,h=i%2==0?4:8;c.drawLine(x,12-h,x,12+h,p);}}else if(kind.equals("Subtitles")){c.drawRoundRect(2,5,22,19,3,3,p);p.setTextSize(9);p.setTypeface(Typeface.DEFAULT_BOLD);p.setStyle(Paint.Style.FILL);c.drawText("CC",5,15,p);}else{for(int i=0;i<3;i++){float y=6+i*6;c.drawLine(3,y,21,y,p);p.setStyle(Paint.Style.FILL);c.drawCircle(i%2==0?8:16,y,2.8f,p);p.setStyle(Paint.Style.STROKE);}}c.restore();}
    @Override public void setAlpha(int value){p.setAlpha(value);}
    @Override public void setColorFilter(ColorFilter value){p.setColorFilter(value);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
