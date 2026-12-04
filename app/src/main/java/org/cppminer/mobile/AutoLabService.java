package org.cppminer.mobile;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import java.io.IOException;

/** User-enabled foreground owner of the AL1 socket and CPU wake lock.
 *  The existing Activity controller remains alive while its window is stopped.
 *  Destroying that controller explicitly ends the lab session; never auto-start after process death.
 */
public final class AutoLabService extends Service {
    private static final String CHANNEL="andromining-autolab";
    private static final String STOP="org.andromining.mobile.AUTOLAB_STOP";
    private static final int NOTIFICATION=7510;
    private PowerManager.WakeLock wake;
    private AutoLabBridge bridge;
    private Runnable stopAction,closedAction;
    private boolean foreground=false;
    private final LocalBinder binder=new LocalBinder();
    public final class LocalBinder extends Binder { AutoLabService service(){return AutoLabService.this;} }

    private Notification notification(boolean running,boolean busy){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"AutoLab 调试模式",NotificationManager.IMPORTANCE_LOW));
        Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent show=PendingIntent.getActivity(this,7510,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,7511,new Intent(this,AutoLabService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Andromining · AutoLab")
            .setContentText(running?"后台计算中 · 注意散热":busy?"导入或封存日志中":"后台等待 ADB 载荷 · 支持熄屏")
            .setContentIntent(show).setOngoing(true).setOnlyAlertOnce(true);
        if(running||!busy)b.addAction(new Notification.Action.Builder(null,running?"停止挖矿":"关闭调试模式",stop).build());
        return b.build();
    }
    @Override public void onCreate(){
        super.onCreate();
        // Only created after explicit UI consent; no background FGS startup from PUT.
        if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION,notification(false,false),ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(NOTIFICATION,notification(false,false));
        foreground=true;
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&STOP.equals(intent.getAction())&&stopAction!=null)stopAction.run();
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i){return binder;}
    void enable(AutoLabBridge b,Runnable stop,Runnable closed)throws IOException{
        if(!foreground)throw new IOException("foreground service not ready");
        bridge=b;stopAction=stop;closedAction=closed;
        try{
            PowerManager pm=getSystemService(PowerManager.class);
            wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Andromining:AutoLab");
            wake.setReferenceCounted(false);wake.acquire();
            b.open();updateNotification(false,false);
        }catch(IOException|RuntimeException e){disable();throw new IOException("AutoLab activation failed",e);}
    }
    void updateNotification(boolean running,boolean busy){
        if(foreground)getSystemService(NotificationManager.class).notify(NOTIFICATION,notification(running,busy));
    }
    void disable(){
        stopAction=null;closedAction=null;
        if(bridge!=null){bridge.close();bridge=null;}
        if(wake!=null){if(wake.isHeld())wake.release();wake=null;}
    }
    @Override public void onDestroy(){
        Runnable closed=closedAction;disable();foreground=false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        if(closed!=null)closed.run();
        super.onDestroy();
    }
}
