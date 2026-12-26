package app.watch.codec;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.companion.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.List;

public final class Main extends Activity implements BluetoothProfile.ServiceListener {
    static final int MINT=0xff84bfff, WHITE=0xfff4fafa, MUTED=0xffadb5c2, AMBER=0xffffcd8b;
    final Handler main = new Handler(Looper.getMainLooper());
    BluetoothAdapter adapter;
    BluetoothA2dp audio;
    BluetoothDevice chosen;
    boolean binding, busy, destroyed, foreground;
    Dial scroll;
    boolean help, permissionRequested;
    int previousY;
    String page="";
    static final int GREEN=0xff73efb8;
    LinearLayout stack;
    int width;
    int operation;
    String note="";
    boolean warning;
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    static final String CONFIG="android.bluetooth.a2dp.profile.action.CODEC_CONFIG_CHANGED";
    boolean registered;
    BluetoothDevice lastDevice;
    String lastCodec;
    int reports;
    SharedPreferences stored;
    final Runnable refresh=()->{ if(!destroyed && foreground && !busy && !help)render(); };
    final BroadcastReceiver updates=new BroadcastReceiver(){
        @Override public void onReceive(Context context, Intent intent){
            if(destroyed)return;
            try{
                BluetoothDevice device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if(device==null)return;
                if(CONFIG.equals(intent.getAction())){
                    BluetoothCodecStatus st=intent.getParcelableExtra(BluetoothCodecStatus.EXTRA_CODEC_STATUS);
                    if(st==null || st.getCodecConfig()==null)return;
                    lastCodec=Codec.name(st.getCodecConfig());lastDevice=device;reports++;
                }else if(intent.getIntExtra(BluetoothProfile.EXTRA_STATE,-1)!=BluetoothProfile.STATE_CONNECTED){
                    if(device.equals(lastDevice)){lastCodec=null;lastDevice=null;}
                    if(device.equals(chosen))message("",false);
                }
                if(!busy && foreground && !help){
                    if(device.equals(chosen) && CONFIG.equals(intent.getAction()) && !note.isEmpty())message("",false);
                    main.removeCallbacks(refresh);main.postDelayed(refresh,350);
                }
            }catch(RuntimeException ignored){}
        }
    };
    void listen(){
        if(registered)return;
        IntentFilter filter=new IntentFilter(CONFIG);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        try{
            registerReceiver(updates,filter,Manifest.permission.BLUETOOTH_CONNECT,main,Context.RECEIVER_EXPORTED);
            registered=true;
        }catch(Exception ignored){}
    }
    void session(BluetoothDevice d,boolean automatic){
        try{
            if(audio==null || !audio.getConnectedDevices().contains(d)){
                message("耳机已断开，请重连",true);render();return;
            }
            int before=reports;
            lastDevice=null;lastCodec=null;
            Session.request(audio,d,automatic);
            busy=true;
            waiting(automatic?"正在恢复自动":"正在尝试 SBC");
            main.postDelayed(()->{
                if(destroyed)return;
                String result=null;
                try{
                    BluetoothCodecStatus st=Codec.read(audio,d);
                    if(st!=null && st.getCodecConfig()!=null)result=Codec.name(st.getCodecConfig());
                }catch(Exception ignored){}
                if(result==null && reports!=before && d.equals(lastDevice))result=lastCodec;
                busy=false;
                if(!automatic && "SBC".equals(result))scroll.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
                message(Session.report(automatic,result),automatic?result==null:!"SBC".equals(result));
                render();
            },3500);
        }catch(Exception e){message(Session.reason(e),true);render();}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        width=getResources().getDisplayMetrics().widthPixels;
        stored=getSharedPreferences("sbc_defaults",MODE_PRIVATE);
        if(Build.VERSION.SDK_INT<35){
            TextView msg=new TextView(this);
            msg.setGravity(Gravity.CENTER); msg.setText("需要 Android 15 或更高版本的手表");
            msg.setPadding(width/6,0,width/6,0);setContentView(msg);return;
        }
        scroll=new Dial(this,this::goBack);
        stack=scroll.list;
        setContentView(scroll);
        scroll.requestFocus();
        BluetoothManager bm=getSystemService(BluetoothManager.class);
        adapter=bm==null ? null : bm.getAdapter();
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e){
        if(scroll!=null && e.getActionMasked()==MotionEvent.ACTION_SCROLL){
            float value=e.getAxisValue(MotionEvent.AXIS_SCROLL);
            if(value==0)value=e.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if(scroll.turn(-value))return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }
    @Override public void onBackPressed(){goBack();}
    void goBack(){
        if(help){
            help=false;render();
            scroll.post(()->scroll.scrollTo(0,Math.min(scroll.max(),previousY)));
        }else finish();
    }
    void header(String key){
        if(!page.equals(key)){page=key;scroll.resetPosition();}
        stack.removeAllViews();
        stack.setPadding(0,Math.round(width*.062f),0,Math.round(width*.28f));
    }
    LinearLayout.LayoutParams layout(float w,int h,int space){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Math.round(w*width),h);
        lp.bottomMargin=space;return lp;
    }
    void icon(String id,int tone,int pixels,int below){
        ImageView graphic=new ImageView(this);
        graphic.setImageDrawable(new Mark(id,tone,pixels));
        graphic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        stack.addView(graphic,layout(.45f,pixels,below));
    }
    void startPage(String title){
        header(title);
        icon("head",MINT,Math.round(width*.125f),dp(3));
        label(title,14,MINT,true);
    }
    TextView label(String text,int size,int color,boolean bold) {
        TextView t=new TextView(this);
        t.setText(text);t.setGravity(Gravity.CENTER);t.setTextSize(size);
        t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF,bold?660:440,false));
        t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);
        stack.addView(t,layout(.77f,-2,dp(5)));
        return t;
    }
    void action(String text,boolean primary,Runnable run){
        String id="";
        switch(text){
            case "尝试 SBC":id="wave";break;
            case "恢复自动":id="undo";break;
            case "蓝牙设置":id="bt";break;
            case "重新检测":id="refresh";break;
            case "使用帮助":id="info";break;
        }
        final String glyph=id;
        final boolean large=id.equals("wave")||id.equals("undo");
        LinearLayout pill=new LinearLayout(this);
        pill.setGravity(Gravity.CENTER);pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setMinimumHeight(Math.max(dp(48),Math.round(width*(large?.224f:.211f))));
        pill.setPadding(dp(8),dp(4),dp(8),dp(4));
        int ink=primary?0xff061c36:WHITE;
        if(!glyph.isEmpty()){
            ImageView mark=new ImageView(this);
            int size=dp(large?18:17);
            mark.setImageDrawable(new Mark(glyph,primary?ink:(large?WHITE:MINT),size));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(size,size);
            lp.rightMargin=dp(7);pill.addView(mark,lp);
        }
        TextView title=new TextView(this);
        title.setText(text);title.setTextColor(ink);title.setTextSize(large?16:15);
        title.setTypeface(Typeface.create(Typeface.SANS_SERIF,650,false));
        title.setGravity(Gravity.CENTER);title.setIncludeFontPadding(false);
        title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        pill.addView(title,new LinearLayout.LayoutParams(-2,-2));
        pill.setFocusable(true);pill.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        pill.setContentDescription(text);
        pill.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(v,info);info.setClassName("android.widget.Button");
            }
        });
        for(int i=0;i<pill.getChildCount();i++)pill.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable bg=new GradientDrawable();
        bg.setCornerRadius(width);
        if(primary)bg.setColors(new int[]{0xff95d3ff,0xff72b4ff});
        else bg.setColor(0xff24262b);
        bg.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
        pill.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(primary?0x40173759:0x42ffffff),bg,null));
        pill.setOnClickListener(v->{
            if(!busy){v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);run.run();}
        });
        stack.addView(pill,layout(large?.80f:.79f,-2,dp(5)));
    }
    void waiting(String title){
        header("wait");
        stack.setPadding(0,Math.round(width*.24f),0,dp(15));
        int size=Math.round(width*.205f);
        FrameLayout dial=new FrameLayout(this);
        ImageView waveform=new ImageView(this);
        waveform.setImageDrawable(new Mark("wave",GREEN,Math.round(size*.47f)));
        waveform.setScaleType(ImageView.ScaleType.CENTER);
        dial.addView(waveform,new FrameLayout.LayoutParams(-1,-1));
        ProgressBar progress=new ProgressBar(this);
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(MINT));
        dial.addView(progress,new FrameLayout.LayoutParams(-1,-1));
        stack.addView(dial,layout(.205f,size,dp(9)));
        label(title,17,WHITE,true);label("请保持手表播放音乐",13,MUTED,false);
    }
    void helpPage(){
        startPage("使用帮助");
        label("先播放，再切换",16,WHITE,true);
        label("让耳机直连手表，调低音量，用手表播放音乐，点「尝试 SBC」。",13,MUTED,false);
        label("等约 4 秒后试听。没有编码回报时，也可以暂停再播放。",13,MUTED,false);
        label("下次连接",16,WHITE,true);
        label("「尝试 SBC」和「恢复自动」只影响本次连接。重连后若又无声，可再试一次。",13,MUTED,false);
        label("想以后重连都用 SBC，点「固定 SBC」。固定前会读取并保存系统当前的默认参数；点「恢复默认」按保存的值还原。",13,MUTED,false);
        label("适用范围",16,WHITE,true);
        label("仅适用于经典蓝牙媒体音频。手机遥控、通话和 LE Audio 不适用。关联耳机是可选操作。",13,MUTED,false);
        action("返回",true,this::goBack);
    }
    void controls(String name,String codec,boolean direct){
        header("headset");
        boolean compact=width<dp(201);
        stack.setPadding(0, Math.round(width*(compact?.044f:.053f)),0,Math.round(width*.31f));
        icon("head",MINT,Math.round(width*(compact?.102f:.12f)),dp(1));
        TextView device=label(name,17,WHITE,true);
        device.setMaxLines(1);device.setEllipsize(android.text.TextUtils.TruncateAt.END);
        device.setAutoSizeTextTypeUniformWithConfiguration(13,compact?16:17,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        device.setLayoutParams(layout(.74f,-2,0));
        String status=codec==null?"已连接":(direct?"当前编码  ":"上次回报  ")+codec;
        if(!note.isEmpty())status=note;
        boolean detail=status.length()>13;
        if(detail)status="请查看下方详情";
        if(note.startsWith("未收到编码确认")){status="编码未确认，请试听";detail=false;}
        if(note.startsWith("已请求恢复")){status="请重连耳机";detail=false;}
        if(note.startsWith("关联失败"))status="未关联，可尝试 SBC";
        if(note.startsWith("系统拒绝切换"))status="系统拒绝切换";
        if(note.startsWith("系统未提供"))status="系统不支持";
        TextView result=label(status,compact?12:13,warning?AMBER:GREEN,false);
        result.setLayoutParams(layout(.77f,-2,dp(compact?3:5)));
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        final BluetoothDevice d=chosen;
        action("尝试 SBC",true,()->session(d,false));
        action("恢复自动",false,()->session(d,true));
        if(pinned(d)){
            int original=pinnedDefault(d);
            String originalCodec=stored.getString("codec."+address(d),null);
            label("已固定 SBC · 重连后自动生效",12,GREEN,false);
            label("已保存默认 · 可选编码 "+(original==Session.PREF_ENABLED?"开":original==Session.PREF_DISABLED?"关":"未设定")
                +(originalCodec==null?"":" · "+originalCodec),12,MUTED,false);
            action("恢复默认",false,()->restoreDefault(d));
        }else{
            action("固定 SBC",false,()->pin(d));
        }
        icon("down",MUTED,Math.round(width*.076f),dp(10));
        if(detail)label(note,13,warning?AMBER:GREEN,false);
        label("设备选项",14,MINT,true);
        if(name.length()>18)label(name,13,MUTED,false);
        retry();settings();action("使用帮助",false,()->{previousY=scroll.getScrollY();help=true;helpPage();});
    }
    void message(String text,boolean error){
        note=text; warning=error;
    }
    String address(BluetoothDevice d){
        String a=d.getAddress();
        return a==null?"":a.toUpperCase(java.util.Locale.ROOT);
    }
    boolean pinned(BluetoothDevice d){
        return d!=null && stored.getBoolean("fixed."+address(d),false);
    }
    int pinnedDefault(BluetoothDevice d){
        return d==null?Integer.MIN_VALUE:stored.getInt("default."+address(d),Integer.MIN_VALUE);
    }
    void pin(BluetoothDevice d){
        if(d==null || audio==null || !audio.getConnectedDevices().contains(d)){
            message("耳机已断开，请重连",true);render();return;
        }
        try{
            int original=Session.optionalPreference(audio,d);   // 设置前读取系统当前的默认参数
            String originalCodec=null;
            try{
                BluetoothCodecStatus st=Codec.read(audio,d);
                if(st!=null && st.getCodecConfig()!=null)originalCodec=Codec.name(st.getCodecConfig());
            }catch(Exception ignored){}
            Session.setOptionalPreference(audio,d,Session.PREF_DISABLED);
            stored.edit().putInt("default."+address(d),original)
                .putString("codec."+address(d),originalCodec)
                .putBoolean("fixed."+address(d),true).apply();
            session(d,false);
        }catch(Exception e){
            message("无法固定 SBC · "+Session.reason(e),true);render();
        }
    }
    void restoreDefault(BluetoothDevice d){
        int original=pinnedDefault(d);
        if(original==Integer.MIN_VALUE){message("没有保存的默认设置",true);render();return;}
        if(audio==null || !audio.getConnectedDevices().contains(d)){
            message("耳机已断开，请重连",true);render();return;
        }
        try{
            Session.setOptionalPreference(audio,d,original);
        }catch(Exception e){
            message("恢复失败 · "+Session.reason(e),true);render();return;
        }
        stored.edit().remove("default."+address(d)).remove("codec."+address(d))
            .remove("fixed."+address(d)).apply();
        boolean automatic=original!=Session.PREF_DISABLED;
        int before=reports;
        lastDevice=null;lastCodec=null;
        try{Session.request(audio,d,automatic);}
        catch(Exception e){message("已恢复默认，请重连耳机",false);render();return;}
        busy=true;
        waiting("正在恢复默认");
        main.postDelayed(()->{
            if(destroyed)return;
            String result=null;
            try{
                BluetoothCodecStatus st=Codec.read(audio,d);
                if(st!=null && st.getCodecConfig()!=null)result=Codec.name(st.getCodecConfig());
            }catch(Exception ignored){}
            if(result==null && reports!=before && d.equals(lastDevice))result=lastCodec;
            busy=false;
            message("已恢复默认设置"+(result==null?"":" · 当前 "+result),false);
            render();
        },3500);
    }
    void retry(){
        action("重新检测",false,()->{scroll.resetPosition();message("",false);render();});
    }
    void settings(){action("蓝牙设置",false,this::openSettings);}
    void openSettings(){
            try{startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));}
            catch(Exception e){Toast.makeText(this,"请从手表设置打开蓝牙",Toast.LENGTH_SHORT).show();}
    }
    @Override public void onResume(){
        super.onResume(); if(scroll==null)return; foreground=true;
        if(!busy && !help && "headset".equals(page) && !warning)message("",false);
        if(!busy)render();
    }
    @Override public void onPause(){foreground=false;super.onPause();}
    @Override public void onDestroy(){
        destroyed=true; main.removeCallbacksAndMessages(null);
        if(registered)unregisterReceiver(updates);
        if(audio!=null)adapter.closeProfileProxy(BluetoothProfile.A2DP,audio);
        super.onDestroy();
    }
    @Override public void onServiceConnected(int profile,BluetoothProfile p){
        if(destroyed){adapter.closeProfileProxy(profile,p);return;}
        binding=false; audio=(BluetoothA2dp)p; if(!busy && foreground)render();
    }
    @Override public void onServiceDisconnected(int profile){
        audio=null;binding=false;lastDevice=null;lastCodec=null;message("",false);
        if(!destroyed && foreground && !busy && !help){
            startPage("SBC 助手");label("蓝牙服务已断开",15,WHITE,true);retry();settings();
        }
    }
    CompanionDeviceManager manager(){
        if(!getPackageManager().hasSystemFeature(PackageManager.FEATURE_COMPANION_DEVICE_SETUP)) return null;
        return getSystemService(CompanionDeviceManager.class);
    }
    AssociationInfo link(CompanionDeviceManager mgr,BluetoothDevice d) {
        if(mgr!=null)for(AssociationInfo i:mgr.getMyAssociations()){
            if(i.getDeviceMacAddress()!=null && d.getAddress().equalsIgnoreCase(i.getDeviceMacAddress().toString()))return i;
        }
        return null;
    }
    String deviceName(BluetoothDevice d){
        String s=d.getName();
        return s==null||s.trim().isEmpty() ? "蓝牙耳机" : s;
    }
    void render(){
        if(destroyed || help || busy || scroll==null)return;
        int savedY=scroll.getScrollY();
        String previous=page;
        try{
            if(adapter==null){startPage("SBC 助手");label("蓝牙不可用",15,WHITE,true);return;}
            if(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){
                header("permission");icon("head",MINT,Math.round(width*.14f),dp(3));label("连接附近设备",17,WHITE,true);
                label("允许访问附近设备，才能识别耳机和切换编码。",13,MUTED,false);
                action("允许访问",true,()->{
                    permissionRequested=true;
                    requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},1);
                });
                if(permissionRequested)action("应用权限",false,()->{
                    try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}
                    catch(Exception e){Toast.makeText(this,"请从手表设置打开应用权限",Toast.LENGTH_SHORT).show();}
                });return;
            }
            listen();
            if(!adapter.isEnabled()){startPage("SBC 助手");label("请打开蓝牙",17,WHITE,true);action("蓝牙设置",true,this::openSettings);retry();return;}
            if(audio==null){
                startPage("SBC 助手");
                if(!binding){
                    binding=adapter.getProfileProxy(this,this,BluetoothProfile.A2DP);
                    if(binding)main.postDelayed(()->{if(audio==null)binding=false;},5000);
                }
                label(binding?"正在读取耳机…":"无法连接音频服务",15,WHITE,true);retry();settings();return;
            }
            List<BluetoothDevice> devices=audio.getConnectedDevices();
            if(chosen!=null && !devices.contains(chosen)){chosen=null;lastDevice=null;lastCodec=null;message("",false);}
            if(devices.isEmpty()){
                header("no-device");icon("head",MINT,Math.round(width*.14f),dp(3));
                label("请连接耳机",17,WHITE,true);
                label("请在手表蓝牙设置中连接耳机，开启媒体音频。",13,MUTED,false);
                action("蓝牙设置",true,this::openSettings);retry();return;
            }
            if(chosen==null && devices.size()==1)chosen=devices.get(0);
            if(chosen==null){
                startPage("SBC 助手");label("选择耳机",16,WHITE,true);
                for(BluetoothDevice device:devices)action(deviceName(device),false,()->{chosen=device;message("",false);render();});
                retry();return;
            }
            final BluetoothDevice d=chosen;
            BluetoothCodecStatus state=null;
            try{state=Codec.read(audio,d);}catch(Exception ignored){}
            boolean known=state!=null && state.getCodecConfig()!=null;
            controls(deviceName(d),known?Codec.name(state.getCodecConfig()):d.equals(lastDevice)?lastCodec:null,known);
            if(!registered)label("无法接收编码通知，请试听",12,AMBER,false);
            if(known){
                if(state.getCodecConfig().getCodecType()!=Codec.AAC && Codec.build(state,Codec.AAC)!=null)
                    action("尝试 AAC",false,()->change(d,Codec.AAC));
                if(state.getCodecConfig().getCodecType()!=Codec.SBC && Codec.build(state,Codec.SBC)!=null)
                    action("关联模式 SBC",false,()->change(d,Codec.SBC));
                label("可用 · "+Codec.options(state),12,MUTED,false);
            }
            advanced(d,known);
            if(devices.size()>1)action("换一副耳机",false,()->{chosen=null;message("",false);render();});
            label("SBC 助手  1.2.1",12,MUTED,false);
        }catch(Exception e){startPage("SBC 助手");label("无法读取设备",16,WHITE,true);label(Codec.cause(e).getClass().getSimpleName(),12,AMBER,false);retry();settings();}
        finally{
            if(previous.equals(page) && savedY!=scroll.getScrollY())
                scroll.post(()->{if(previous.equals(page))scroll.scrollTo(0,Math.min(savedY,scroll.max()));});
        }
    }
    void advanced(BluetoothDevice d,boolean known){
        try{
            CompanionDeviceManager cdm=manager();
            if(cdm==null)return;
            AssociationInfo assoc=link(cdm,d);
            if(assoc!=null)action("解除应用关联",false,()->{
                try{cdm.disassociate(assoc.getId());message("已解除应用关联",false);}
                catch(Exception ex){message("请在系统设置取消关联",true);}render();
            });
            else if(!known){
                label("可选 · 关联后尝试读取编码或选择 AAC",12,MUTED,false);
                action("关联耳机",false,()->associate(cdm,d));
            }
        }catch(Exception ignored){}
    }
    void associate(CompanionDeviceManager cdm,BluetoothDevice d){
        final int seq=++operation;
        busy=true; startPage("关联耳机");label("等待系统确认…",14,WHITE,true);
        try{
            AssociationRequest req=new AssociationRequest.Builder().setSingleDevice(true)
                .addDeviceFilter(new BluetoothDeviceFilter.Builder().setAddress(d.getAddress()).build()).build();
            cdm.associate(req,getMainExecutor(),new CompanionDeviceManager.Callback(){
                @Override public void onAssociationPending(IntentSender intent){
                    if(destroyed || seq!=operation)return;
                    try{startIntentSenderForResult(intent,2,null,0,0,0);}
                    catch(Exception ex){finishLink(seq,"无法打开系统关联页");}
                }
                @Override public void onAssociationCreated(AssociationInfo a){finishLink(seq,"");}
                @Override public void onFailure(CharSequence s){finishLink(seq,Session.failure(-1,s));}
                public void onFailure(int code,CharSequence s){finishLink(seq,Session.failure(code,s));}
            });
            main.postDelayed(()->finishLink(seq,"未收到关联确认，请重试"),45000);
        }catch(Exception ex){finishLink(seq,Session.failure(-1,ex.getClass().getSimpleName()));}
    }
    void finishLink(int seq,String error){
        if(destroyed || operation!=seq)return;
        operation++;busy=false;message(error,!error.isEmpty());render();
    }
    @Override protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(request==2 && busy){
            final int seq=operation;
            main.postDelayed(()->finishLink(seq,result==RESULT_OK?"":"关联窗口已关闭 · "+result),600);
        }
    }
    @Override public void onRequestPermissionsResult(int req,String[] perms,int[] results){
        super.onRequestPermissionsResult(req,perms,results); if(req==1)render();
    }
    void change(BluetoothDevice d,int target){
        try{
            Codec.request(audio,d,target);
            busy=true; startPage("SBC 助手");label("正在核对编码…",15,WHITE,true);
            main.postDelayed(()->verify(d,target,0),1200);
        }catch(Exception e){
            message("切换请求失败 · "+Codec.cause(e).getClass().getSimpleName(),true);render();
        }
    }
    void verify(BluetoothDevice d,int target,int retry){
        if(destroyed)return;
        boolean ok=false;
        try{BluetoothCodecStatus s=Codec.read(audio,d);
            ok=s!=null && s.getCodecConfig()!=null && s.getCodecConfig().getCodecType()==target;}
        catch(Exception ignored){}
        if(!ok && retry<2){main.postDelayed(()->verify(d,target,retry+1),1300);return;}
        busy=false;message(ok?"切换已确认，请试听":"未确认切换，请检查当前编码",!ok);render();
    }
}
