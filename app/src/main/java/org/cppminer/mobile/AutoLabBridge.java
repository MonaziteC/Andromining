package org.cppminer.mobile;

import android.content.Context;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.*;

// ADB forward localabstract: endpoint; no device TCP listener or exported component.
final class AutoLabBridge {
    static final String SOCKET="org.andromining.mobile.autolab";
    static final long MAX_AMP=256L*1024*1024;
    private final File root;
    interface Receiver { void receive(String id,File amp); }
    interface LogWriter { void write(OutputStream out)throws IOException; }
    private final Receiver receiver;
    private LocalServerSocket listener;
    private volatile String secret="",active="";
    private ExecutorService workers;
    AutoLabBridge(Context c,Receiver r){root=new File(c.getFilesDir(),"autolab");receiver=r;}
    boolean enabled(){return !secret.isEmpty();}
    String token(){return secret;}
    boolean busy(){return !active.isEmpty();}
    String activeId(){return active;}
    private static String hex(byte[] bytes){StringBuilder out=new StringBuilder();for(byte b:bytes)out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}
    synchronized void open()throws IOException{
        if(enabled())return;
        if(!root.isDirectory()&&!root.mkdirs())throw new IOException("autolab storage unavailable");
        LocalServerSocket server=new LocalServerSocket(SOCKET);
        byte[] random=new byte[32];new SecureRandom().nextBytes(random);
        secret=hex(random);listener=server;
        ExecutorService pool=new ThreadPoolExecutor(2,4,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(8));
        workers=pool;
        new Thread(()->{
            while(listener==server&&!serverClosed(server)){
                try{
                    LocalSocket socket=server.accept();
                    try{pool.execute(()->serve(socket));}catch(RejectedExecutionException e){socket.close();}
                }catch(IOException e){break;}
            }
        },"autolab-listener").start();
    }
    private synchronized boolean serverClosed(LocalServerSocket s){return listener!=s;}
    synchronized void close(){
        secret="";
        if(listener!=null)try{listener.close();}catch(IOException ignored){}
        listener=null;
        if(workers!=null){workers.shutdown();workers=null;}
    }
    private static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,95}")&&!id.contains("..");}
    private File task(String id){return new File(root,id);}
    private File meta(String id){return new File(task(id),"status.json");}
    private JSONObject read(String id){
        try(FileInputStream in=new FileInputStream(meta(id));ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){bytes.write(b,0,n);if(bytes.size()>65536)throw new IOException("status too large");}
            return new JSONObject(bytes.toString("UTF-8"));
        }catch(Exception e){return new JSONObject();}
    }
    private static void atomic(File dest,byte[] bytes)throws IOException{
        File tmp=new File(dest.getParentFile(),dest.getName()+".tmp");
        try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);out.getFD().sync();}
        if(!tmp.renameTo(dest))throw new IOException("atomic rename failed");
    }
    private synchronized void update(String id,String phase,String reason,Integer code,Boolean complete,String session)throws IOException{
        try{
            JSONObject j=read(id);j.put("protocol","1.0");j.put("task_id",id);j.put("state",phase);
            if(reason!=null)j.put("reason",reason);if(code!=null)j.put("exit_code",code);if(complete!=null)j.put("log_complete",complete);
            if(session!=null)j.put("session",session);j.put("updated_ms",System.currentTimeMillis());
            if("COMPLETED".equals(phase)||"FAILED".equals(phase)||"PARTIAL".equals(phase))j.put("log_bytes",new File(task(id),"result.log").length());
            atomic(meta(id),j.toString().getBytes(StandardCharsets.UTF_8));
        }catch(org.json.JSONException e){throw new IOException(e);}
    }
    private synchronized boolean reserve(String id)throws IOException{
        if(!enabled()||busy()||!validId(id)||task(id).exists())return false;
        if(!task(id).mkdir())throw new IOException("task directory unavailable");
        active=id;
        try{update(id,"RECEIVING",null,null,null,null);}catch(IOException e){active="";throw e;}
        return true;
    }
    String claimManual(){
        String id="manual-"+UUID.randomUUID();
        try{return reserve(id)?id:null;}catch(IOException e){return null;}
    }
    void phase(String id,String state){try{update(id,state,null,null,null,null);}catch(IOException e){android.util.Log.e("AutoLab","state write failed",e);}}
    void session(String id,String session){try{update(id,"STARTING",null,null,null,session);}catch(IOException e){android.util.Log.e("AutoLab","session write failed",e);}}
    void fail(String id,String reason){finish(id,-1,reason,true,out->out.write(("[AUTOLAB] "+reason+"\n").getBytes(StandardCharsets.UTF_8)));}
    void finish(String id,int code,String reason,boolean complete,LogWriter writer){
        File dir=task(id),tmp=new File(dir,"result.log.part"),dest=new File(dir,"result.log");
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){
                if(!complete)out.write("[AUTOLAB] PARTIAL: native log writer termination not confirmed\n".getBytes(StandardCharsets.UTF_8));
                writer.write(out);
                out.write(("\n[AUTOLAB] END exit_code="+code+" reason="+reason+"\n").getBytes(StandardCharsets.UTF_8));out.getFD().sync();
            }
            if(!tmp.renameTo(dest))throw new IOException("result rename failed");
            update(id,!complete?"PARTIAL":code==0?"COMPLETED":"FAILED",reason,code,complete,null);
        }catch(IOException e){android.util.Log.e("AutoLab","result publication failed",e);try{update(id,"EXPORT_ERROR",e.toString(),code,false,null);}catch(IOException ignored){}}
        finally{synchronized(this){if(active.equals(id))active="";}}
    }
    private static String line(InputStream in)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();
        for(int i=0;i<1024;i++){int c=in.read();if(c<0)throw new EOFException();if(c==10)return b.toString("UTF-8");if(c==13)throw new IOException("bad header");b.write(c);}
        throw new IOException("header too long");
    }
    private static void send(OutputStream out,String s)throws IOException{out.write((s+"\n").getBytes(StandardCharsets.UTF_8));out.flush();}
    private void serve(LocalSocket socket){
        String reserved=null;File part=null;
        try(LocalSocket c=socket){
            c.setSoTimeout(30000);
            InputStream in=new BufferedInputStream(c.getInputStream());OutputStream out=new BufferedOutputStream(c.getOutputStream());
            String[] h=line(in).split(" ",-1);
            String current=secret;
            if(h.length<3||!h[0].equals("AL1")||current.isEmpty()||!MessageDigest.isEqual(current.getBytes(StandardCharsets.US_ASCII),h[1].getBytes(StandardCharsets.US_ASCII))){send(out,"ERR AUTH");return;}
            String op=h[2];
            if(op.equals("PING")&&h.length==3){send(out,"OK "+(busy()?active:"IDLE"));return;}
            if(h.length<4||!validId(h[3])){send(out,"ERR ID");return;}
            String id=h[3];
            if(op.equals("STATUS")&&h.length==4){JSONObject j=read(id);send(out,j.length()==0?"ERR NOT_FOUND":"OK "+j);return;}
            if(op.equals("GET")&&h.length==4){
                JSONObject j=read(id);String state=j.optString("state");File f=new File(task(id),"result.log");
                if(!(state.equals("COMPLETED")||state.equals("FAILED")||state.equals("PARTIAL"))||!f.isFile()){send(out,"ERR NOT_READY");return;}
                send(out,"OK "+f.length());try(FileInputStream data=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=data.read(b))!=-1)out.write(b,0,n);}out.flush();return;
            }
            if(!op.equals("PUT")||h.length!=6||!h[5].matches("[0-9a-f]{64}")){send(out,"ERR COMMAND");return;}
            long size=Long.parseLong(h[4]);if(size<=0||size>MAX_AMP){send(out,"ERR SIZE");return;}
            if(!reserve(id)){send(out,"ERR BUSY_OR_DUPLICATE");return;}reserved=id;
            part=new File(task(id),"payload.amp.part");MessageDigest sha=MessageDigest.getInstance("SHA-256");
            send(out,"READY");
            try(FileOutputStream file=new FileOutputStream(part)){
                byte[] b=new byte[65536];long left=size;
                while(left>0){int n=in.read(b,0,(int)Math.min(b.length,left));if(n<0)throw new EOFException("short AMP");file.write(b,0,n);sha.update(b,0,n);left-=n;}
                file.getFD().sync();
            }
            if(!hex(sha.digest()).equals(h[5]))throw new IOException("AMP_SHA256_MISMATCH");
            if(!current.equals(secret))throw new IOException("BRIDGE_DISABLED");
            File amp=new File(task(id),"payload.amp");if(!part.renameTo(amp))throw new IOException("AMP rename failed");
            part=null;update(id,"QUEUED",null,null,null,null);
            receiver.receive(id,amp);reserved=null;send(out,"OK "+id);
        }catch(Exception e){if(part!=null)part.delete();if(reserved!=null)fail(reserved,e.toString());}
    }
}
