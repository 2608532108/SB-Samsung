package app.watch.codec;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothDevice;
import java.lang.reflect.Method;

final class Session {
    // One request to the connected headset. Do not write a persistent Bluetooth preference.
    static void request(BluetoothA2dp proxy, BluetoothDevice device, boolean automatic) throws Exception {
        String name=automatic ? "enableOptionalCodecs" : "disableOptionalCodecs";
        Method method=BluetoothA2dp.class.getMethod(name,BluetoothDevice.class);
        method.invoke(proxy,device);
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
