package android.bluetooth;
public class BluetoothA2dp {
 public BluetoothCodecStatus state=new BluetoothCodecStatus();
 public boolean denied;
 public int count;
 public boolean optional=true,refuse=false;
 public int optionalPref=-1;
 public void enableOptionalCodecs(BluetoothDevice d){if(refuse)throw new SecurityException();optional=true;}
 public void disableOptionalCodecs(BluetoothDevice d){if(refuse)throw new SecurityException();optional=false;}
 public BluetoothCodecStatus getCodecStatus(BluetoothDevice d){if(denied)throw new SecurityException();return state;}
 public void setCodecConfigPreference(BluetoothDevice d,BluetoothCodecConfig c){count++;state.current=c;}
 public int isOptionalCodecsEnabled(BluetoothDevice d){if(denied)throw new SecurityException();return optionalPref;}
 public void setOptionalCodecsEnabled(BluetoothDevice d,int value){if(denied)throw new SecurityException();optionalPref=value;}
}
