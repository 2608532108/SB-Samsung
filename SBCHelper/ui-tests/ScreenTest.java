package app.watch.codec;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.content.Intent;
import android.bluetooth.*;
import org.robolectric.shadow.api.Shadow;
import android.view.*;
import android.widget.*;
import android.os.SystemClock;
import java.util.concurrent.TimeUnit;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, manifest=Config.NONE,qualifiers="zh-rCN-w213dp-h213dp-round-watch-360dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenTest {
 Main a;
 Dial s;
 int w;
 void create(int size){
   w=size;
   a=Robolectric.buildActivity(Main.class).setup().get();
   s=a.scroll;a.width=size;
   System.out.println(a.getResources().getDisplayMetrics());
 }
 void layout(){
   int spec=View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY);
   s.measure(spec,spec);s.layout(0,0,w,w);
 }
 void shot(String file)throws Exception{
  layout(); Bitmap b=Bitmap.createBitmap(w,w,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);Path path=new Path();path.addCircle(w/2f,w/2f,w/2f,Path.Direction.CW);c.clipPath(path);c.drawColor(Color.BLACK);
  c.translate(0,-s.getScrollY());s.draw(c);
  b.compress(Bitmap.CompressFormat.PNG,100,new java.io.FileOutputStream(file+".png"));
  System.out.println(file+" scroll="+s.getScrollY()+" max="+s.max());
  for(int i=0;i<s.list.getChildCount();i++){
    View child=s.list.getChildAt(i);
    if(child.getTop()-s.getScrollY()<w && child.getBottom()-s.getScrollY()>0)
      System.out.println(i+" "+child.getTop()+".."+child.getBottom()+" "+(child instanceof TextView?((TextView)child).getText():child.getContentDescription()));
  }
 }
 void input(int action, int x,int y,long start,long offset){
   MotionEvent event=MotionEvent.obtain(start,start+offset,action,x,y,0);
   s.dispatchTouchEvent(event);event.recycle();
 }
 View button(String label){
   for(int i=0;i<s.list.getChildCount();i++){
     View v=s.list.getChildAt(i);
     if(label.equals(v.getContentDescription()))return v;
   }
   return null;
 }
 @Test public void persist()throws Exception{
    create(480);
    Shadows.shadowOf(a.getApplication()).grantPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
    Shadows.shadowOf(a.adapter).setEnabled(true);
    BluetoothA2dp proxy=Shadow.newInstanceOf(BluetoothA2dp.class);
    a.onServiceConnected(BluetoothProfile.A2DP,proxy);
    BluetoothDevice headset=a.adapter.getRemoteDevice("00:11:22:33:44:55");
    Shadows.shadowOf(headset).setName("OPPO Enco Free4");
    Shadows.shadowOf(proxy).addDevice(headset,BluetoothProfile.STATE_CONNECTED);
    for(int original : new int[]{Session.PREF_ENABLED, Session.PREF_UNKNOWN}){
      Session.setOptionalPreference(proxy,headset,original);
      a.render();layout();
      View pin=button("固定 SBC");
      assertNotNull(pin);assertTrue(pin.performClick());assertTrue(a.busy);
      assertEquals(Session.PREF_DISABLED,Session.optionalPreference(proxy,headset));
      assertTrue(a.pinned(headset));
      assertEquals(original,a.pinnedDefault(headset));
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(3700,TimeUnit.MILLISECONDS);
      assertFalse(a.busy);
      shot("fixed"+(original==1?"":"-unknown"));
      s.scrollTo(0,330);shot("fixed-mid"+(original==1?"":"-unknown"));
      s.scrollTo(0,s.max());shot("fixed-end"+(original==1?"":"-unknown"));s.scrollTo(0,0);
      View restore=button("恢复默认");
      assertNotNull(restore);assertTrue(restore.performClick());
      assertEquals(original,Session.optionalPreference(proxy,headset));
      assertFalse(a.pinned(headset));
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(3700,TimeUnit.MILLISECONDS);
      assertFalse(a.busy);
      assertTrue(a.note.contains("恢复默认"));
      shot("restored"+(original==1?"":"-unknown"));
    }
 }
 @Test public void devices()throws Exception {
    create(480);
    Shadows.shadowOf(a.getApplication()).grantPermissions(android.Manifest.permission.BLUETOOTH_CONNECT);
    Shadows.shadowOf(a.adapter).setEnabled(true);
    BluetoothA2dp proxy=Shadow.newInstanceOf(BluetoothA2dp.class);
    a.onServiceConnected(BluetoothProfile.A2DP,proxy);
    shot("empty");
    BluetoothDevice headset=a.adapter.getRemoteDevice("00:11:22:33:44:55");
    Shadows.shadowOf(headset).setName("OPPO Enco Free4");
    Shadows.shadowOf(proxy).addDevice(headset,BluetoothProfile.STATE_CONNECTED);
    a.render();layout();
    assertEquals("headset",a.page);
    assertEquals("尝试 SBC",a.stack.getChildAt(3).getContentDescription());
    assertTrue(a.stack.getChildAt(3).performClick());
    assertTrue(a.busy);
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(3700,TimeUnit.MILLISECONDS);
    assertFalse(a.busy);assertTrue(a.warning);
    shot("noresult");
    assertTrue(a.stack.getChildAt(3).performClick());
    assertTrue(a.busy);
    BluetoothCodecConfig cfg=new BluetoothCodecConfig.Builder().setCodecType(0).build();
    BluetoothCodecStatus status=new BluetoothCodecStatus.Builder().setCodecConfig(cfg).build();
    a.updates.onReceive(a,new Intent(Main.CONFIG).putExtra(BluetoothDevice.EXTRA_DEVICE,headset)
        .putExtra(BluetoothCodecStatus.EXTRA_CODEC_STATUS,status));
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(3700,TimeUnit.MILLISECONDS);
    assertFalse(a.busy);assertFalse(a.warning);assertTrue(a.note.contains("已确认 SBC"));
    shot("confirmed");
    assertTrue(a.stack.getChildAt(4).performClick());assertTrue(a.busy);
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(3700,TimeUnit.MILLISECONDS);
    assertFalse(a.busy);assertTrue(a.note.contains("恢复"));
    Shadows.shadowOf(proxy).removeDevice(headset);a.render();layout();
    assertNull(a.chosen);assertEquals("no-device",a.page);
 }
 @Test public void large()throws Exception{
  create(480);
  shot("permission");
  a.controls("OPPO Enco Free4",null,false);shot("main");assertTrue(s.list.getChildAt(4).getBottom()<w);
  s.scrollTo(0,456);shot("menu");
  s.scrollTo(0,0);a.message("已确认 SBC，请试听",false);
  a.controls("OPPO Enco Free4","SBC",true);shot("success");
  a.waiting("正在尝试 SBC");shot("busy");
  a.help=true;a.helpPage();shot("help");
 }
 @Test @Config(qualifiers="zh-rCN-w192dp-h192dp-round-watch-360dpi") public void small()throws Exception{
   create(432);a.controls("OPPO Enco Free4",null,false);shot("small");assertTrue(s.list.getChildAt(4).getBottom()<w);
   a.controls("A Bluetooth headset with a very long display name 12345678900000",null,false);shot("long");
 }
 @Test @Config(qualifiers="zh-rCN-w192dp-h192dp-round-watch-360dpi") public void text()throws Exception{
   RuntimeEnvironment.setFontScale(1.30f);
   create(432);
   a.controls("OPPO Enco Free4",null,false);shot("largefont");assertTrue(s.list.getChildAt(4).getBottom()<w);
   a.message("未收到编码确认，请先试听",true);
   a.controls("OPPO Enco Free4",null,false);shot("unknown");
   s.scrollTo(0,s.max());shot("largeend");
 }
 @Test public void moves()throws Exception{
   create(480);a.controls("OPPO Enco Free4",null,false);layout();
   long t=SystemClock.uptimeMillis();
   input(0,245,270,t,0);input(2,246,212,t,30);input(2,244,85,t,80);input(1,244,81,t,100);
   assertTrue("drag scroll",s.getScrollY()>0);assertFalse(a.busy);assertFalse(a.warning);
   int before=s.getScrollY();
   a.controls("OPPO Enco Free4","SBC",true);layout();
   assertEquals(before,s.getScrollY());
   s.resetPosition();layout();
   MotionEvent.PointerCoords coords=new MotionEvent.PointerCoords();
   coords.setAxisValue(MotionEvent.AXIS_SCROLL,-1f);
   MotionEvent.PointerProperties pointer=new MotionEvent.PointerProperties();pointer.id=0;
   MotionEvent twist=MotionEvent.obtain(t,t+5,MotionEvent.ACTION_SCROLL,1,new MotionEvent.PointerProperties[]{pointer},
       new MotionEvent.PointerCoords[]{coords},0,0,1f,1f,0,0,InputDevice.SOURCE_ROTARY_ENCODER,0);
   assertTrue(a.dispatchGenericMotionEvent(twist));twist.recycle();
   Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(180,TimeUnit.MILLISECONDS);
   assertTrue("rotary input",s.getScrollY()>0);
   a.help=true;a.helpPage();layout();
   input(0,50,215,t,500);input(2,160,212,t,550);input(1,260,200,t,610);
   assertFalse(a.help);assertFalse(a.isFinishing());
 }
}
