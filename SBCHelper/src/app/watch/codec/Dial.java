package app.watch.codec;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.animation.*;
import android.view.animation.DecelerateInterpolator;

/** One vertical scroll surface. System edge gestures stay available. */
final class Dial extends ScrollView {
    final LinearLayout list;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds=new RectF();
    private final int slop;
    private float startX,startY;
    private boolean swiping,locked;
    private VelocityTracker velocity;
    private final Runnable back;
    private ValueAnimator rotary;
    private int goal;
    private long lastRotation;
    private final float density;
    private final Runnable settle=()->{if(!isInTouchMode())requestFocus();};
    Dial(Context c,Runnable back){
        super(c);
        this.back=back;
        density=getResources().getDisplayMetrics().density;
        slop=ViewConfiguration.get(c).getScaledTouchSlop();
        setBackgroundColor(Color.BLACK);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setVerticalScrollBarEnabled(false);
        setFillViewport(false);
        setFocusableInTouchMode(true);
        list=new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setGravity(Gravity.CENTER_HORIZONTAL);
        addView(list,new ScrollView.LayoutParams(-1,-2));
        setDescendantFocusability(FOCUS_BEFORE_DESCENDANTS);
        post(settle);
    }
    int max(){return Math.max(0,list.getHeight()-getHeight());}
    private void stopRotary(){
        if(rotary!=null)rotary.cancel();
        lastRotation=0;
    }
    boolean turn(float units){
        if(units==0 || max()==0)return false;
        long now=android.os.SystemClock.uptimeMillis();
        int from=getScrollY();
        if(rotary==null || !rotary.isRunning() || now-lastRotation>170 ||
                (goal-from)*units<0)goal=from;
        lastRotation=now;
        float step=Math.max(18*density,getHeight()*.12f);
        int by=Math.round(Math.min(getHeight()*.65f,Math.abs(units)*step)*Math.signum(units));
        goal=Math.min(max(),Math.max(0,goal+by));
        if(rotary!=null)rotary.cancel();
        rotary=ValueAnimator.ofInt(from,goal);
        rotary.setDuration(115);rotary.setInterpolator(new DecelerateInterpolator());
        rotary.addUpdateListener(a->scrollTo(0,(int)a.getAnimatedValue()));
        rotary.start();return true;
    }
    void resetPosition(){
        stopRotary();fling(0);scrollTo(0,0);requestFocus();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int type=e.getActionMasked();
        if(type==MotionEvent.ACTION_DOWN){
            stopRotary();animate().cancel();setTranslationX(0);setAlpha(1);
            startX=e.getX();startY=e.getY();swiping=false;locked=false;
            if(velocity!=null)velocity.recycle();
            velocity=VelocityTracker.obtain();
        }
        if(velocity!=null)velocity.addMovement(e);
        float dx=e.getX()-startX+(swiping?getTranslationX():0);
        float dy=e.getY()-startY;
        if(!locked && type==MotionEvent.ACTION_MOVE && (Math.abs(dy)>slop || Math.abs(dx)>slop)){
            locked=true;
            if(dx>slop && dx>Math.abs(dy)*1.6f && e.getPointerCount()==1){
                swiping=true;
                MotionEvent cancel=MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);cancel.recycle();
            }
        }
        if(swiping){
            if(type==MotionEvent.ACTION_MOVE){
                setTranslationX(Math.max(0,dx)*.72f);
                setAlpha(1-.45f*Math.min(1,Math.max(0,dx)/getWidth()));
            }
            if(type==MotionEvent.ACTION_UP || type==MotionEvent.ACTION_CANCEL){
                float speed=0;
                if(velocity!=null){
                    velocity.computeCurrentVelocity(1000);speed=velocity.getXVelocity();
                    velocity.recycle();velocity=null;
                }
                boolean leave=type==MotionEvent.ACTION_UP &&
                    (dx>getWidth()*.36f || (dx>getWidth()*.16f && speed>650*density));
                swiping=false;
                if(leave){setAlpha(1);setTranslationX(0);back.run();}
                else animate().translationX(0).alpha(1).setDuration(150).start();
            }
            return true;
        }
        if((type==MotionEvent.ACTION_UP || type==MotionEvent.ACTION_CANCEL) && velocity!=null){
            velocity.recycle();velocity=null;
        }
        return super.dispatchTouchEvent(e);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);curve();
    }
    @Override protected void onScrollChanged(int l,int t,int oldL,int oldT){
        super.onScrollChanged(l,t,oldL,oldT);curve();
    }
    private void curve(){
        if(list==null || getHeight()==0)return;
        float half=getHeight()/2f;
        for(int i=0;i<list.getChildCount();i++){
            View child=list.getChildAt(i);
            float mid=(child.getTop()+child.getBottom())*.5f-getScrollY();
            float edge=Math.abs(mid-half)/half;
            float k=Math.max(0,Math.min(1,(edge-.52f)/.53f));
            float scale=1-(child.isClickable()?.21f:.06f)*k*k;
            // Keep the shoulders of a capsule inside the round glass as it nears the rim.
            if(child.isClickable() && edge>.36f){
                float cy=Math.abs(mid-half);
                float rad=child.getHeight()*.5f, run=child.getWidth()*.5f-rad;
                float available=half-3*density;
                if(Math.hypot(run*scale,cy)+rad*scale>available){
                    float lo=.76f,hi=scale;
                    for(int n=0;n<8;n++){
                        float test=(lo+hi)*.5f;
                        if(Math.hypot(run*test,cy)+rad*test<=available)lo=test;else hi=test;
                    }
                    scale=lo;
                }
            }
            child.setScaleX(scale);child.setScaleY(scale);
            child.setAlpha(1-(child.isClickable()?.79f:.5f)*k*k);
        }
    }
    @Override protected void dispatchDraw(Canvas c){
        super.dispatchDraw(c);
        if(max()==0)return;
        int save=c.save();
        c.translate(0,getScrollY());
        float r=Math.min(getWidth(),getHeight())*.5f-3.3f*density;
        float x=getWidth()*.5f,y=getHeight()*.5f;
        bounds.set(x-r,y-r,x+r,y+r);
        paint.setStrokeWidth(2.25f*density);
        paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xff29303a); c.drawArc(bounds,-22,44,false,paint);
        float length=Math.max(9f,44f*getHeight()/list.getHeight());
        paint.setColor(0xffcad2df);
        c.drawArc(bounds,-22+(44-length)*getScrollY()/max(),length,false,paint);
        c.restoreToCount(save);
    }
    @Override protected void onDetachedFromWindow(){
        stopRotary();removeCallbacks(settle);
        if(velocity!=null){velocity.recycle();velocity=null;}
        super.onDetachedFromWindow();
    }
}
