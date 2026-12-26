package android.bluetooth;
public class BluetoothCodecConfig {
 public static final int SOURCE_CODEC_TYPE_SBC=0,SOURCE_CODEC_TYPE_AAC=1,CODEC_PRIORITY_HIGHEST=1000000;
 public int type,priority;
 public BluetoothCodecConfig(int t){type=t;}
 public int getCodecType(){return type;}
 public BluetoothCodecType getExtendedCodecType(){return new BluetoothCodecType();}
 public static class Builder {
  int t,p;
  public Builder setCodecType(int x){t=x;return this;}
  public Builder setCodecPriority(int x){p=x;return this;}
  public BluetoothCodecConfig build(){BluetoothCodecConfig c=new BluetoothCodecConfig(t);c.priority=p;return c;}
 }
}
