package app.watch.codec;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothDevice;
import java.lang.reflect.Method;

final class Session {
    static final int PREF_UNKNOWN=-1, PREF_DISABLED=0, PREF_ENABLED=1;

    // One request to the connected headset, for this connection only.
    static void request(BluetoothA2dp proxy, BluetoothDevice device, boolean automatic) throws Exception {
        String name=automatic ? "enableOptionalCodecs" : "disableOptionalCodecs";
        Method method=BluetoothA2dp.class.getMethod(name,BluetoothDevice.class);
        method.invoke(proxy,device);
    }
    // The per-device optional-codec default stored by the Bluetooth stack. Android reads it
    // again whenever the headset connects, so saving it before a change lets us restore it.
    static int optionalPreference(BluetoothA2dp proxy, BluetoothDevice device) throws Exception {
        return (Integer)BluetoothA2dp.class.getMethod("isOptionalCodecsEnabled",BluetoothDevice.class).invoke(proxy,device);
    }
    // Writes the per-device default. PREF_DISABLED makes Android disable optional codecs
    // automatically on every future connection (PREF_ENABLED turns that behaviour back on).
    static void setOptionalPreference(BluetoothA2dp proxy, BluetoothDevice device, int value) throws Exception {
        BluetoothA2dp.class.getMethod("setOptionalCodecsEnabled",BluetoothDevice.class,int.class).invoke(proxy,device,value);
    }
    static String report(boolean automatic,String result){
        if(automatic) return result==null?"已请求恢复，请重连耳机":"系统已回报 "+result+"，可重连耳机";
        if(result==null)return "未收到编码确认，请先试听";
        return "SBC".equals(result) ? "已确认 SBC，请试听" : "系统回报 "+result+"，未切到 SBC";
    }
    static String reason(Throwable error){
        Throwable c=Codec.cause(error);
        if(c instanceof SecurityException) return "系统拒绝切换 · SecurityException";
        if(c instanceof NoSuchMethodException) return "系统未提供此接口 · NoSuchMethod";
        return "请求失败 · "+c.getClass().getSimpleName();
    }
    static String failure(int code, CharSequence message){
        String detail=message==null?"":message.toString().trim();
        detail=detail.replaceAll("(?i)(?:[0-9a-f]{2}:){5}[0-9a-f]{2}","[设备地址]");
        if(detail.isEmpty())detail="系统未返回原因";
        return "关联失败"+(code==-1?"":" ("+code+")")+" · "+detail;
    }
}
