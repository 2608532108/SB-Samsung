package app.watch.codec;
import android.bluetooth.*;
public class Check {
 public static void main(String[] args)throws Exception {
  BluetoothDevice d=new BluetoothDevice();
  BluetoothA2dp a=new BluetoothA2dp();
  BluetoothCodecStatus s=Codec.read(a,d);
  assert "LHDC".equals(Codec.name(s.current));
  assert Codec.build(null,0)==null;
  assert Codec.build(s,0)==null;
  s.caps.add(new BluetoothCodecConfig(0));
  s.caps.add(new BluetoothCodecConfig(9));
  assert Codec.build(s,9)==null;
  assert Codec.build(s,1)==null;
  try{Codec.request(a,d,1);throw new AssertionError();} catch(IllegalArgumentException expected){}
  assert a.count==0;
  Codec.request(a,d,0);
  assert a.count==1 && s.current.type==0 && s.current.priority==1000000;
  s.caps.add(new BluetoothCodecConfig(1));
  s.allowed=false;
  assert Codec.build(s,1)==null;
  s.allowed=true;
  Codec.request(a,d,1);
  assert a.count==2 && Codec.name(s.current).equals("AAC");
  a.denied=true;
  try{Codec.request(a,d,0);throw new AssertionError();}catch(Exception e){assert Codec.cause(e) instanceof SecurityException;}
  assert a.count==2;
  // CDM read is still denied. The independent session request can succeed or be denied.
  Session.request(a,d,false);
  assert !a.optional;
  Session.request(a,d,true);
  assert a.optional;
  a.refuse=true;
  try{Session.request(a,d,false);throw new AssertionError();}catch(Exception e){assert Session.reason(e).contains("SecurityException");}
  assert a.optional;
  assert Session.report(false,null).contains("未收到");
  assert Session.report(false,"SBC").contains("已确认");
  assert Session.report(false,"LHDC").contains("未切到");
  assert !Session.report(true,"SBC").contains("已确认");
  assert Session.failure(8,null).contains("8");
  assert !Session.failure(4,"failed 01:AA:dc:11:98:32").contains("01:AA");
  a.denied=false;
  a.optionalPref=1;
  assert Session.optionalPreference(a,d)==1;
  Session.setOptionalPreference(a,d,0);
  assert a.optionalPref==0;
  Session.setOptionalPreference(a,d,-1);
  assert a.optionalPref==-1;
  System.out.println("PASS: independent SBC session, restore, rejection, no report, codec mismatch and error details");
  System.out.println("PASS: model codec availability, change, refusal, and permission tests");
  System.out.println("PASS: saved optional-codec default can be read and restored");
 }
}
