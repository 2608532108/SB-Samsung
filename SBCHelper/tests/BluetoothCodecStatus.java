package android.bluetooth;
import java.util.*;
public class BluetoothCodecStatus {
 public BluetoothCodecConfig current=new BluetoothCodecConfig(9);
 public List<BluetoothCodecConfig> caps=new ArrayList<>();
 public BluetoothCodecConfig getCodecConfig(){return current;}
 public boolean allowed=true;
 public List<BluetoothCodecConfig> getCodecsSelectableCapabilities(){return caps;}
 public boolean isCodecConfigSelectable(BluetoothCodecConfig c){return allowed;}
}
