package org.cppminer.mobile;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.*;
import java.io.*;
import java.util.concurrent.*;

public class GpuService extends Service {
    static final int START=1, FINISHED=2, ATTACH=3;
    private static final String CHANNEL="andromining-extreme";
    private static final int NOTIFICATION=7502;
    private boolean started,extreme,terminating;
    private ExtremeSession session;
    private Messenger client;
    private PowerManager.WakeLock wake;
    private ScheduledExecutorService watchdog;
    private final Handler main=new Handler(Looper.getMainLooper());
    private static native int nativeRun(String[] args,String kernels,String log,String workdir);
    protected int invokeNative(String[] args,String logfile,String payloadDir) {
        System.loadLibrary("cppminer_gpu");
        return nativeRun(args,new File(getFilesDir(),"kernels").getAbsolutePath(),logfile,getFilesDir().getAbsolutePath());
    }
    private void reply(Messenger to,int rc,String error){
        if(to==null)return;
        try{Message r=Message.obtain(null,FINISHED,rc,0);Bundle b=new Bundle();b.putString("error",error);r.setData(b);to.send(r);}
        catch(RemoteException ignored){}
    }
    private void launch(String[] args,String logfile,String payloadDir){
        if(started||terminating)return;started=true;
        new Thread(()->{
            int rc=70;String error="";
            try{
                if(args==null||logfile==null||payloadDir==null)throw new IOException("invalid engine arguments");
                try(FileWriter w=new FileWriter(logfile,true)){w.write("[JNI] Loading native engine through application linker namespace\n");}
                rc=invokeNative(args,logfile,payloadDir);
            }catch(Throwable ex){error=ex.toString();if(logfile!=null)try(PrintWriter w=new PrintWriter(new FileWriter(logfile,true))){w.println("[JNI] "+error);ex.printStackTrace(w);}catch(IOException ignored){}}
            final int result=rc;final String failure=error;
            main.post(()->{
                if(terminating)return;
                if(extreme)finishExtreme(result,failure.isEmpty()?"引擎退出 "+result:failure);
                else reply(client,result,failure);
            });
        },"payload-native-miner").start();
    }
    private final Messenger messenger=new Messenger(new Handler(Looper.getMainLooper()){
        @Override public void handleMessage(Message msg){
            Bundle b=msg.getData();
            if(msg.what==ATTACH){
                String token=b.getString("token","");
                if(extreme&&started&&!terminating&&session!=null&&session.token.equals(token)){
                    client=msg.replyTo;
                }else{
                    // A process killed by Android must never be restarted by a UI attach.
                    if(!started&&!extreme)ExtremeSession.clear(GpuService.this,token);
                    reply(msg.replyTo,-1,"后台会话已结束");
                }
                return;
            }
            if(msg.what!=START||started||extreme||terminating)return;
            client=msg.replyTo;launch(b.getStringArray("args"),b.getString("log"),b.getString("payloadDir"));
        }
    });
    private Notification notification(String token){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"极限模式挖矿",NotificationManager.IMPORTANCE_LOW));
        Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent show=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Intent stop=new Intent(this,getClass()).setAction(ExtremeSession.STOP).putExtra("token",token);
        PendingIntent end=PendingIntent.getService(this,0,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Andromining · 极限模式").setContentText("正在后台高负荷挖矿 · 注意散热")
            .setContentIntent(show).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(null,"停止挖矿",end).build()).build();
    }
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null)return START_NOT_STICKY;
        String action=i.getAction(),token=i.getStringExtra("token");
        if(ExtremeSession.STOP.equals(action)){
            if(extreme&&session!=null&&session.token.equals(token))finishExtreme(0,"通知栏手动停止");
            else if(!started)stopSelf();
            return START_NOT_STICKY;
        }
        if(!ExtremeSession.START.equals(action))return START_NOT_STICKY;
        if(started||terminating)return START_NOT_STICKY;
        // Foreground service is explicitly user-started; never restarted automatically.
        ExtremeSession s=ExtremeSession.read(this);
        if(s==null||!s.token.equals(token)){
            // Even a stale startForegroundService request must satisfy Android's
            // foreground deadline before shutting down.
            if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION,notification(token),ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(NOTIFICATION,notification(token));
            stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY;
        }
        session=s;extreme=true;
        try{
            if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION,notification(token),ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(NOTIFICATION,notification(token));
            PowerManager pm=getSystemService(PowerManager.class);
            wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Andromining:Extreme");wake.setReferenceCounted(false);wake.acquire();
            ThermalMonitor tm=new ThermalMonitor(this);
            // Same thermal/battery safety limits as the ordinary UI; the service
            // owns them even if the task is swiped away or screen is off.
            ThermalMonitor.Sample first=tm.sample();
            if(overheat(first)){finishExtreme(-3,"过热保护：未启动");return START_NOT_STICKY;}
            ExtremeSession.append(s.logDir(this),"[APP] EXTREME_FOREGROUND START");
            watchdog=Executors.newSingleThreadScheduledExecutor();
            watchdog.scheduleWithFixedDelay(()->{
                try{
                    ThermalMonitor.Sample sample=tm.sample();
                    ExtremeSession.append(s.logDir(this),sample.logLine()+" mining=1 extreme=1");
                    if(overheat(sample))main.post(()->finishExtreme(-3,"过热保护：已停止"));
                }catch(Exception ex){android.util.Log.e("Andromining","Thermal watchdog",ex);}
            },0,2,TimeUnit.SECONDS);
            launch(i.getStringArrayExtra("args"),new File(s.logDir(this),"engine.log").getAbsolutePath(),s.payloadDir(this).getAbsolutePath());
        }catch(Throwable ex){finishExtreme(-1,"后台启动失败："+ex);}
        return START_NOT_STICKY;
    }
    private static boolean overheat(ThermalMonitor.Sample s){
        return s.thermal>=PowerManager.THERMAL_STATUS_SEVERE||(Double.isFinite(s.battery)&&s.battery>=45.0);
    }
    private void releaseResources(){
        if(watchdog!=null){watchdog.shutdownNow();watchdog=null;}
        if(wake!=null){if(wake.isHeld())wake.release();wake=null;}
        if(extreme)stopForeground(STOP_FOREGROUND_REMOVE);
    }
    private void finishExtreme(int rc,String reason){
        if(terminating)return;terminating=true;
        if(session!=null){
            ExtremeSession.append(session.logDir(this),"[APP] EXTREME_STOP "+reason);
            ExtremeSession.clear(this,session.token);
        }
        reply(client,rc,reason);releaseResources();stopSelf();
        // Native entry is blocking; isolate termination to :dsp/:gpu only.
        android.os.Process.killProcess(android.os.Process.myPid());
    }
    @Override public IBinder onBind(Intent i){return messenger.getBinder();}
    @Override public boolean onUnbind(Intent i){
        if(!extreme)android.os.Process.killProcess(android.os.Process.myPid());
        return false;
    }
    @Override public void onDestroy(){
        if(session!=null){
            ExtremeSession.append(session.logDir(this),"[APP] EXTREME_DESTROY");
            ExtremeSession.clear(this,session.token);
        }
        releaseResources();super.onDestroy();android.os.Process.killProcess(android.os.Process.myPid());
    }
}
