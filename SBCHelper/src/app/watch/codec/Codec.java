package app.watch.codec;

import android.bluetooth.*;
import java.lang.reflect.*;
import java.util.*;

final class Codec {
    static final int SBC = BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC;
    static final int AAC = BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC;

    // Resolve the system API at runtime. Android still checks Bluetooth permission and
    // the association between this app and this particular headset for each request.
    static BluetoothCodecStatus read(BluetoothA2dp a, BluetoothDevice d) throws Exception {
        Method m = BluetoothA2dp.class.getMethod("getCodecStatus", BluetoothDevice.class);
        return (BluetoothCodecStatus)m.invoke(a, d);
    }
    static BluetoothCodecConfig build(BluetoothCodecStatus state, int target) {
        if (state == null || state.getCodecConfig() == null || (target != SBC && target != AAC))
            return null;
        for (BluetoothCodecConfig c : state.getCodecsSelectableCapabilities()) {
            if (c.getCodecType() != target) continue;
            BluetoothCodecConfig result = new BluetoothCodecConfig.Builder()
                .setCodecType(target).setCodecPriority(BluetoothCodecConfig.CODEC_PRIORITY_HIGHEST).build();
            if (state.isCodecConfigSelectable(result)) return result;
        }
        return null;
    }
    static void request(BluetoothA2dp a, BluetoothDevice d, int target) throws Exception {
        BluetoothCodecConfig cfg = build(read(a,d), target);
        if (cfg == null) throw new IllegalArgumentException("当前连接无法选择该编码");
        BluetoothA2dp.class.getMethod("setCodecConfigPreference", BluetoothDevice.class,
                BluetoothCodecConfig.class).invoke(a,d,cfg);
    }
    static String name(BluetoothCodecConfig c) {
        if (c == null) return "未知";
        if (c.getCodecType()==SBC) return "SBC";
        if (c.getCodecType()==AAC) return "AAC";
        BluetoothCodecType type = c.getExtendedCodecType();
        return type == null ? "其他编码" : type.getCodecName();
    }
    static String options(BluetoothCodecStatus state) {
        Set<String> names = new LinkedHashSet<>();
        for (BluetoothCodecConfig c: state.getCodecsSelectableCapabilities()) names.add(name(c));
        return String.join(" · ", names);
    }
    static Throwable cause(Throwable t) {
        while (t instanceof InvocationTargetException && t.getCause()!=null) t=t.getCause();
        return t;
    }
}
