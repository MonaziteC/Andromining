package org.cppminer.mobile;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Locale;

/** Read-only telemetry. No root, hidden APIs, thermal overrides or guessed units. */
final class ThermalMonitor {
    private final Context ctx;
    private final ArrayList<Zone> zones=new ArrayList<>();
    private long scannedAt=-60000;
    private long[] previousCpu;
    private static final class Zone {
        final File temp;
        final String type, group;
        Zone(File f,String t,String g){temp=f;type=t;group=g;}
    }
    static final class Peak {
        double value=Double.NaN;
        String type="-";
        void add(double v,String t){if(Double.isNaN(value)||v>value){value=v;type=t;}}
        String log(){return number(value)+"("+type+")";}
        String display(){return Double.isNaN(value)?"N/A":number(value)+" °C";}
    }
    static final class Sample {
        final Peak nsp=new Peak(),hvx=new Peak(),hmx=new Peak(),cpu=new Peak(),gpu=new Peak(),soc=new Peak(),skin=new Peak();
        long time;
        int thermal=-1,readable;
        double battery=Double.NaN,power=Double.NaN,bmPower=Double.NaN,cpuUse=Double.NaN,memUse=Double.NaN;
        String powerSource="unavailable";
        long sysfsCurrentRaw=Long.MIN_VALUE;
        String powerKind="unknown";
        long batteryCurrentRaw=Long.MIN_VALUE;
        int batteryMv=-1;
        String logLine(){
            return "[SUMMARY] SENSOR32 elapsed_ms="+time+" thermal="+thermal+" battery_c="+number(battery)
                +" nsp_c="+nsp.log()+" hvx_c="+hvx.log()+" hmx_c="+hmx.log()+" cpu_c="+cpu.log()+" gpu_c="+gpu.log()+" soc_c="+soc.log()
                +" skin_c="+skin.log()+" battery_net_w="+number(power)+" battery_state="+powerKind
                +" battery_power_source="+powerSource+" bm_standard_w="+number(bmPower)
                +" sysfs_current_raw="+(sysfsCurrentRaw==Long.MIN_VALUE?"NA":Long.toString(sysfsCurrentRaw))
                +" battery_mv="+batteryMv+" bm_current_raw="+(batteryCurrentRaw==Long.MIN_VALUE?"NA":Long.toString(batteryCurrentRaw))
                +" cpu_pct="+number(cpuUse)+" mem_pct="+number(memUse)+" zones_readable="+readable;
        }
        String display(){
            return "电池 "+temperature(battery)+" · Thermal "+thermalName(thermal)
                +"\nNPU "+nsp.display()+" · HVX "+hvx.display()+" · HMX "+hmx.display()+"\nCPU "+cpu.display()
                +"\nGPU "+gpu.display()+" · SoC "+soc.display()+" · 外壳 "+skin.display()
                +"\n电池净功率估算 "+(Double.isNaN(power)?"N/A":number(Math.abs(power))+" W · "+(power<0?"放电":power>0?"充电":"零净电流"))
                +"\n来源："+powerLabel(powerSource)+(powerSource.equals("bm_ma_assumed")?"（未校准；标准 µA 换算 "+number(bmPower)+" W）":"")
                +"\nCPU "+percent(cpuUse)+" · 内存 "+percent(memUse);
        }
    }
    ThermalMonitor(Context c){ctx=c.getApplicationContext();}
    private static String powerLabel(String source){
        switch(source){
            case "sysfs_ua":return "电池 sysfs（µA）";
            case "bm_ua":return "BatteryManager（µA）";
            case "bm_ma_assumed":return "BatteryManager（假设厂商返回 mA）";
            default:return "不可用";
        }
    }
    private static long readCurrent(File f){
        String raw=read(f);
        if(raw==null)return Long.MIN_VALUE;
        try{return Long.parseLong(raw);}catch(NumberFormatException e){return Long.MIN_VALUE;}
    }
    private static boolean usableCurrent(long v){
        return v!=Long.MIN_VALUE&&v!=Integer.MIN_VALUE&&v>=-20000000L&&v<=20000000L;
    }
    private static void estimatePower(Sample s,long raw,int mv,int status,int plugged){
        if(mv<2500||mv>6000)return;
        if(usableCurrent(raw)){
            s.batteryCurrentRaw=raw;
            s.bmPower=mv*(double)raw/1e9;
        }
        long sys=readCurrent(new File("/sys/class/power_supply/battery/current_now"));
        if(usableCurrent(sys))s.sysfsCurrentRaw=sys;
        // Linux power_supply ABI specifies microamps. Use a credible independent
        // battery reading first; don't mistake a vendor milliamp value for µA.
        if(usableCurrent(sys)&&Math.abs(sys)>=10000L){
            double a=Math.abs(mv*(double)sys/1e9);
            if(plugged==0&&status==BatteryManager.BATTERY_STATUS_DISCHARGING)s.power=-a;
            else if(status==BatteryManager.BATTERY_STATUS_CHARGING)s.power=a;
            else s.power=mv*(double)sys/1e9;
            s.powerSource="sysfs_ua";
        }else if(usableCurrent(raw)){
            s.power=s.bmPower;s.powerSource="bm_ua";
            // A few hundred to several thousand raw units during active unplugged
            // use may be a vendor mA deviation. Expose an explicit uncalibrated
            // estimate, not a measured NPU rail power or a verified unit.
            if(plugged==0&&status==BatteryManager.BATTERY_STATUS_DISCHARGING
                    &&raw<=-100&&raw>=-10000){
                s.power=mv*(double)raw/1e6;
                s.powerSource="bm_ma_assumed";
            }
        }
    }
    private static String number(double v){return Double.isFinite(v)?String.format(Locale.US,"%.2f",v):"NA";}
    private static String temperature(double v){return Double.isFinite(v)?number(v)+" °C":"N/A";}
    private static String percent(double v){return Double.isFinite(v)?number(v)+"%":"N/A";}
    private static String thermalName(int s){
        String[] names={"NONE","LIGHT","MODERATE","SEVERE","CRITICAL","EMERGENCY","SHUTDOWN"};
        return s>=0&&s<names.length?names[s]:"N/A";
    }
    private static String read(File f){
        try(BufferedReader r=new BufferedReader(new FileReader(f))){String s=r.readLine();return s==null?null:s.trim();}
        catch(Exception denied){return null;}
    }
    private static String group(String t){
        // socd and BCL are not temperature sources.
        if(t.contains("bcl")||t.equals("socd"))return null;
        if(t.startsWith("nsp")||t.startsWith("cdsp")||t.startsWith("npu")||t.startsWith("hexagon"))return "nsp";
        if(t.startsWith("cpu"))return "cpu";
        if(t.startsWith("gpu"))return "gpu";
        if(t.equals("soc")||t.startsWith("soc-")||t.startsWith("soc_")||t.startsWith("soc-thermal"))return "soc";
        if(t.startsWith("skin")||t.startsWith("shell"))return "skin";
        return null;
    }
    private void discover(long now){
        if(now-scannedAt<60000)return;
        scannedAt=now;zones.clear();
        File[] entries;
        try{entries=new File("/sys/class/thermal").listFiles(f->f.getName().startsWith("thermal_zone"));}
        catch(Exception denied){return;}
        if(entries==null)return;
        for(File f:entries){
            String raw=read(new File(f,"type"));if(raw==null)continue;
            String type=raw.toLowerCase(Locale.ROOT),g=group(type);
            if(g!=null)zones.add(new Zone(new File(f,"temp"),type.replaceAll("[^a-z0-9_-]","_"),g));
        }
    }
    private double cpuUtil(){
        String line=read(new File("/proc/stat"));if(line==null)return Double.NaN;
        try{
            String[] fields=line.split("\\s+");if(fields.length<9||!fields[0].equals("cpu"))return Double.NaN;
            long total=0,idle=0;
            for(int i=1;i<=8;i++){long v=Long.parseLong(fields[i]);total+=v;if(i==4||i==5)idle+=v;}
            long[] p=previousCpu;previousCpu=new long[]{total,idle};
            if(p==null||total<=p[0]||idle<p[1])return Double.NaN;
            double v=100.0*(1.0-(double)(idle-p[1])/(total-p[0]));
            return v>=0&&v<=100?v:Double.NaN;
        }catch(Exception e){return Double.NaN;}
    }
    synchronized Sample sample(){
        Sample s=new Sample();s.time=SystemClock.elapsedRealtime();
        discover(s.time);
        for(Zone z:zones){
            String raw=read(z.temp);if(raw==null)continue;
            try{
                double v=Double.parseDouble(raw)/1000.0; // Linux thermal ABI: millidegrees C
                if(!Double.isFinite(v)||v<-40||v>160)continue;
                s.readable++;
                switch(z.group){
                    case "nsp":s.nsp.add(v,z.type);if(z.type.contains("hvx"))s.hvx.add(v,z.type);if(z.type.contains("hmx"))s.hmx.add(v,z.type);break;
                    case "cpu":s.cpu.add(v,z.type);break;
                    case "gpu":s.gpu.add(v,z.type);break;
                    case "soc":s.soc.add(v,z.type);break;
                    case "skin":s.skin.add(v,z.type);break;
                }
            }catch(NumberFormatException ignored){}
        }
        try{
            PowerManager pm=ctx.getSystemService(PowerManager.class);
            if(Build.VERSION.SDK_INT>=29&&pm!=null)s.thermal=pm.getCurrentThermalStatus();
            Intent b=ctx.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(b!=null){
                int t=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
                int mv=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);
                int st=b.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
                if(t!=Integer.MIN_VALUE)s.battery=t/10.0;
                s.powerKind=st==BatteryManager.BATTERY_STATUS_CHARGING?"charging":st==BatteryManager.BATTERY_STATUS_DISCHARGING?"discharging":"other";
                BatteryManager bm=ctx.getSystemService(BatteryManager.class);
                long ua=bm==null?Long.MIN_VALUE:bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
                s.batteryMv=mv;
                estimatePower(s,ua,mv,st,b.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1));
            }
        }catch(Exception ignored){}
        try{
            ActivityManager am=ctx.getSystemService(ActivityManager.class);
            ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo();
            if(am!=null){am.getMemoryInfo(mi);if(mi.totalMem>0)s.memUse=100.0*(mi.totalMem-mi.availMem)/mi.totalMem;}
        }catch(Exception ignored){}
        s.cpuUse=cpuUtil();
        return s;
    }
}
