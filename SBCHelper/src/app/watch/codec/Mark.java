package app.watch.codec;

import android.graphics.*;
import android.graphics.drawable.Drawable;

final class Mark extends Drawable {
    private final int size;
    private final String id;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Mark(String glyph,int color,int pixels){
        id=glyph;size=pixels;p.setColor(color);p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
        setBounds(0,0,pixels,pixels);
    }
    @Override public int getIntrinsicHeight(){return size;}
    @Override public int getIntrinsicWidth(){return size;}
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    private void path(Canvas c,float... points){
        Path line=new Path();line.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2)line.lineTo(points[i],points[i+1]);
        c.drawPath(line,p);
    }
    @Override public void draw(Canvas c){
        int save=c.save();
        c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);
        p.setStrokeWidth(2.1f);
        int original=p.getColor();
        switch(id){
        case "head":
            p.setStrokeWidth(2);c.drawArc(2,2.5f,22,22.5f,180,180,false,p);
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(1,11,6,20.5f,2.35f,2.35f,p);
            c.drawRoundRect(18,11,23,20.5f,2.35f,2.35f,p);
            p.setStyle(Paint.Style.STROKE);p.setColor(0xff72f2bd);
            p.setStrokeWidth(1.75f);
            c.drawLine(9,13.5f,9,16.5f,p);c.drawLine(12,10,12,20,p);c.drawLine(15,12,15,18,p);break;
        case "wave":
            p.setStrokeWidth(2.6f);
            c.drawLine(3,10,3,14,p);c.drawLine(7.5f,6,7.5f,18,p);c.drawLine(12,2.7f,12,21.3f,p);
            c.drawLine(16.5f,7,16.5f,17,p);c.drawLine(21,10.5f,21,13.5f,p);break;
        case "undo":
            c.drawArc(4,4,20,20,-145,287,false,p);path(c,4,3.4f,4,9,9.6f,9);break;
        case "refresh":
            c.drawArc(4,4,20,20,9,130,false,p);c.drawArc(4,4,20,20,189,130,false,p);
            path(c,14,8,19,8,19,3);path(c,10,16,5,16,5,21);break;
        case "bt":path(c,5,6,18,17,12,22,12,2,18,7,5,18);break;
        case "info":c.drawCircle(12,12,9,p);c.drawLine(12,11,12,16,p);c.drawPoint(12,7.5f,p);break;
        case "down":p.setStrokeWidth(2.7f);path(c,5,9,12,15,19,9);break;
        case "check":p.setStrokeWidth(2.9f);path(c,4,12,10,18,20,6);break;
        default:break;
        }
        p.setColor(original);c.restoreToCount(save);
    }
}
