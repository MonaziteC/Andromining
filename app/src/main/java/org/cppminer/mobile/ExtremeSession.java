package org.cppminer.mobile;

import android.content.Context;
import android.util.AtomicFile;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Cross-process session descriptor. No wallet/pool credentials or executable data. */
final class ExtremeSession {
    static final String START="org.andromining.mobile.EXTREME_START";
    static final String STOP="org.andromining.mobile.EXTREME_STOP";
    final String token,payload,logs;
    final int port;
    ExtremeSession(String token,String payload,String logs,int port){
        this.token=token;this.payload=payload;this.logs=logs;this.port=port;
    }
    static ExtremeSession create(PayloadStore.Payload p,File logs,int port){
        return new ExtremeSession(UUID.randomUUID().toString(),p.dir.getName(),logs.getName(),port);
    }
    private static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),"extreme-session.json"));}
    static synchronized ExtremeSession read(Context c){
        try{
            byte[] bytes=file(c).readFully();if(bytes.length>4096)return null;
            JSONObject j=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
            String t=j.getString("token"),p=j.getString("payload"),l=j.getString("logs");int port=j.getInt("port");
            if(!t.matches("[0-9a-f-]{36}")||!p.matches("[A-Za-z0-9_.-]+")||p.startsWith(".")||!l.matches("Andromining-[A-Za-z0-9_.-]+\\.session")||port<1||port>65535)return null;
            return new ExtremeSession(t,p,l,port);
        }catch(Exception e){return null;}
    }
    synchronized void save(Context c)throws IOException{
        AtomicFile f=file(c);FileOutputStream out=null;
        try{
            JSONObject j=new JSONObject();j.put("token",token);j.put("payload",payload);j.put("logs",logs);j.put("port",port);
            out=f.startWrite();out.write(j.toString().getBytes(StandardCharsets.UTF_8));f.finishWrite(out);
        }catch(Exception e){if(out!=null)f.failWrite(out);throw new IOException("无法保存后台会话",e);}
    }
    static synchronized void clear(Context c,String token){
        ExtremeSession existing=read(c);
        if(existing!=null&&existing.token.equals(token))file(c).delete();
    }
    File payloadDir(Context c){return new File(new File(c.getFilesDir(),"payloads"),payload);}
    File logDir(Context c){return new File(new File(c.getFilesDir(),"logs"),logs);}
    static void append(File dir,String msg){
        try(FileOutputStream out=new FileOutputStream(new File(dir,"app.log"),true)){
            out.write((msg+" app_timestamp_ms="+System.currentTimeMillis()+"\n").getBytes(StandardCharsets.UTF_8));
        }catch(IOException e){android.util.Log.e("Andromining","Background event log",e);}
    }
}
