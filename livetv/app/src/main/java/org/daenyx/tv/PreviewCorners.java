package org.daenyx.tv;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Rounded preview cutout above the independent native video surface. */
final class PreviewCorners extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    PreviewCorners(Context c){super(c);paint.setColor(Color.BLACK);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onDraw(Canvas canvas){path.reset();path.setFillType(Path.FillType.EVEN_ODD);path.addRect(0,0,getWidth(),getHeight(),Path.Direction.CW);float radius=12*getResources().getDisplayMetrics().density;path.addRoundRect(0,0,getWidth(),getHeight(),radius,radius,Path.Direction.CW);canvas.drawPath(path,paint);}
}
