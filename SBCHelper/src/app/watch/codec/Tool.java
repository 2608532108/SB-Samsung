package app.watch.codec;

import android.bluetooth.*;
import android.content.Context;
import android.os.*;
import java.util.List;

// Optional, explicitly invoked adb shell command. No Android component calls this class.
// No background service, no shell command execution, no persistent settings.
public final class Tool implements BluetoothProfile.ServiceListener {
    private final String mode;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Tool(String m){mode=m;}
    private static void end(String s,int code){
        System.out.println(s);System.out.flush();System.exit(code);
    }
    private static void error(Throwable t){
        end("Unavailable: "+Codec.cause(t).getClass().getSimpleName(),2);
    }
    public static void main(String[] args){
        if(args.length!=1 || !("status".equals(args[0])||"sbc".equals(args[0])||"aac".equals(args[0]))){
            end("Usage: status | sbc | aac",2);return;
        }
        try{
            if(Looper.getMainLooper()==null)Looper.prepareMainLooper();
            // Bootstrap framework services in this one-shot Android shell process.
            Class<?> cls=Class.forName("android.app.ActivityThread");
            Object thread=cls.getMethod("systemMain").invoke(null);
            Context system=(Context)cls.getMethod("getSystemContext").invoke(thread);
            Context shell=system.createPackageContext("com.android.shell",0);
            BluetoothManager manager=shell.getSystemService(BluetoothManager.class);
            BluetoothAdapter adapter=manager==null ? null : manager.getAdapter();
            if(adapter==null || !adapter.isEnabled()){end("Bluetooth unavailable.",2);return;}
            Tool job=new Tool(args[0]);
            job.handler.postDelayed(()->end("Timed out waiting for Bluetooth.",2),14000);
            if(!adapter.getProfileProxy(shell,job,BluetoothProfile.A2DP)){
                end("A2DP unavailable.",2);return;
            }
            Looper.loop();
        }catch(Throwable t){error(t);}
    }
    @Override public void onServiceDisconnected(int p){end("A2DP disconnected.",2);}
    @Override public void onServiceConnected(int p,BluetoothProfile proxy){
        try{
            BluetoothA2dp audio=(BluetoothA2dp)proxy;
            List<BluetoothDevice> list=audio.getConnectedDevices();
            if(list.size()!=1){
                end("Connect exactly one A2DP headset to this watch. Found: "+list.size(),2);return;
            }
            BluetoothDevice d=list.get(0);
            BluetoothCodecStatus state=Codec.read(audio,d);
            if(state==null || state.getCodecConfig()==null){end("No codec. Play music from watch and retry.",2);return;}
            System.out.println("Current: "+Codec.name(state.getCodecConfig()));
            System.out.println("Available: "+Codec.options(state));
            if(mode.equals("status")){end("Read only.",0);return;}
            int target="sbc".equals(mode)?Codec.SBC:Codec.AAC;
            if(state.getCodecConfig().getCodecType()==target){end("Already selected.",0);return;}
            if(Codec.build(state,target)==null){end("Codec unavailable.",2);return;}
            Codec.request(audio,d,target);
            handler.postDelayed(()->report(audio,d,target,2),1400);
        }catch(Throwable t){error(t);}
    }
    private void report(BluetoothA2dp audio,BluetoothDevice d,int target,int attempts){
        try{
            BluetoothCodecStatus state=Codec.read(audio,d);
            BluetoothCodecConfig c=state==null ? null : state.getCodecConfig();
            if(c!=null && c.getCodecType()==target){end("Verified: "+Codec.name(c),0);return;}
            if(attempts>0)handler.postDelayed(()->report(audio,d,target,attempts-1),1400);
            else end("Change not confirmed. Current: "+Codec.name(c),1);
        }catch(Throwable t){error(t);}
    }
}
