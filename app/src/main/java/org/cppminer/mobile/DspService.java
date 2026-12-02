package org.cppminer.mobile;
import java.io.File;
public final class DspService extends GpuService {
    private static native int nativeRunDsp(String[] args,String kernels,String log,String workdir);
    private static void trace(String logfile,String msg){
        try(java.io.FileWriter w=new java.io.FileWriter(logfile,true)){w.write("[PAYLOAD] "+msg+"\n");}
        catch(java.io.IOException ignored){}
    }
    @Override protected int invokeNative(String[] args,String logfile,String payloadDir){
        String stage="VALIDATE";
        try {
            File root=new File(getFilesDir(),"payloads").getCanonicalFile();
            File dir=new File(payloadDir).getCanonicalFile();
            if(!root.equals(dir.getParentFile()))throw new java.io.IOException("invalid payload directory");
            PayloadStore.Payload p=new PayloadStore.Payload(dir);
            String error=p.compatibility();if(error!=null)throw new java.io.IOException(error);
            trace(logfile,"VALIDATE "+p.title()+" commit="+p.source);
            p.verify();
            stage="HOST_LOAD";
            trace(logfile,"HASH/ELF PASS; HOST_LOAD "+p.entry);
            System.load(new File(dir,p.entry).getCanonicalPath());
            stage="JNI_ENTRY";trace(logfile,"HOST_LOAD PASS; JNI_ENTRY");
            int rc=nativeRunDsp(args,new File(dir,"kernels").getAbsolutePath(),logfile,dir.getAbsolutePath());
            trace(logfile,"JNI_EXIT rc="+rc);return rc;
        }catch(Throwable ex){throw new IllegalStateException(stage+": "+ex,ex);}
    }
}
