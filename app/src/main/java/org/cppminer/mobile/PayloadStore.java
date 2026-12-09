package org.cppminer.mobile;
import android.content.Context;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

final class PayloadStore {
    private static final long MAX_BYTES=256L*1024*1024;
    private static String read(File f)throws IOException{
        if(!f.isFile()||f.length()>65536)throw new IOException("manifest missing/oversized");
        try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>65536)throw new IOException("manifest too large");}return out.toString("UTF-8");}
    }
    private static File safe(File root,String name)throws IOException{
        if(!name.matches("[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*")||Arrays.asList(name.split("/")).contains("..")||Arrays.asList(name.split("/")).contains("."))throw new IOException("unsafe path");
        File f=new File(root,name).getCanonicalFile();if(!f.getPath().startsWith(root.getCanonicalPath()+File.separator))throw new IOException("unsafe path");return f;
    }
    private static String sha(File f)throws IOException{
        try(InputStream in=new FileInputStream(f)){MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)md.update(b,0,n);StringBuilder s=new StringBuilder();for(byte x:md.digest())s.append(String.format(Locale.US,"%02x",x&255));return s.toString();}catch(java.security.GeneralSecurityException e){throw new IOException(e);}
    }
    static final class Payload {
        final File dir;final JSONObject m,files;final String id,version,coin,backend,entry,unit,miner,source,walletPattern;final boolean nativeRate;
        Payload(File dir)throws IOException,JSONException{
            this.dir=dir.getCanonicalFile();m=new JSONObject(read(new File(dir,"manifest.json")));
            if(m.getInt("payload_api")!=1)throw new IOException("ABI_MISMATCH");
            id=m.getString("id");version=m.getString("version");coin=m.getString("coin");backend=m.getString("backend");entry=m.getString("entry");unit=m.getString("rate_unit");miner=m.getString("stats_miner");source=m.getString("source_commit");walletPattern=m.optString("wallet_pattern","");nativeRate=m.optBoolean("legacy_rate512",false);files=m.getJSONObject("files");
            if(!id.matches("[A-Za-z0-9_-]{1,80}")||!version.matches("[A-Za-z0-9_.-]{1,60}")||!entry.endsWith(".so")||!files.has(entry)||!m.getString("jni").equals("DspService.nativeRunDsp"))throw new IOException("invalid payload metadata");
            safe(dir,entry);
        }
        String title(){return coin+" · "+backend+" · "+version;}
        String compatibility(){
            if(!Arrays.asList(Build.SUPPORTED_ABIS).contains(m.optString("abi")))return "ARCH_MISMATCH: "+m.optString("abi");
            JSONArray soc=m.optJSONArray("soc");
            if(soc!=null&&soc.length()>0){String actual=Build.VERSION.SDK_INT>=31?Build.SOC_MODEL:Build.HARDWARE;boolean ok=false;for(int i=0;i<soc.length();i++)ok|=soc.optString(i).equalsIgnoreCase(actual);if(!ok)return "PLATFORM_MISMATCH: "+actual+" / "+soc;}
            return null;
        }
        String[] args(String pool,String wallet,int port)throws JSONException{
            JSONArray a=m.getJSONArray("args");String[] result=new String[a.length()];
            for(int i=0;i<result.length;i++){String x=a.getString(i);result[i]=x.equals("$POOL")?pool:x.equals("$WALLET")?wallet:x.equals("$PORT")?Integer.toString(port):x;}
            return result;
        }
        void verify()throws IOException,JSONException{
            Set<String> expected=new HashSet<>();
            Iterator<String> keys=files.keys();while(keys.hasNext()){String k=keys.next();File f=safe(dir,k);String digest=files.getString(k);if(!digest.matches("[0-9a-f]{64}")||!f.isFile()||!sha(f).equals(digest))throw new IOException("HASH_MISMATCH: "+k);expected.add(k);}
            Set<String> actual=new HashSet<>();collect(dir,dir,actual);actual.remove("manifest.json");if(!actual.equals(expected))throw new IOException("unexpected/missing payload entries");
            try(RandomAccessFile f=new RandomAccessFile(safe(dir,entry),"r")){byte[] h=new byte[20];f.readFully(h);if(h[0]!=127||h[1]!='E'||h[2]!='L'||h[3]!='F'||h[4]!=2||h[5]!=1||h[16]!=3||h[17]!=0||(h[18]&255)!=183||h[19]!=0)throw new IOException("ARCH_MISMATCH: ARM64 ELF required");}
            String dsp=m.optString("dsp_arch","");
            if(!dsp.isEmpty())for(String k:expected)if(k.endsWith("_skel.so")||k.endsWith("libworker_pool.so")){try(RandomAccessFile f=new RandomAccessFile(safe(dir,k),"r")){byte[] h=new byte[40];f.readFully(h);int flags=(h[36]&255)|((h[37]&255)<<8);int want=dsp.equals("v69")?0x69:dsp.equals("v75")?0x75:dsp.equals("v79")?0x79:-1;if(h[0]!=127||h[1]!='E'||h[2]!='L'||h[3]!='F'||h[4]!=1||h[5]!=1||h[16]!=3||h[17]!=0||(h[18]&255)!=164||h[19]!=0||(flags&0xfff)!=want)throw new IOException("ARCH_MISMATCH: "+k);}}
        }
    }
    private static void collect(File root,File f,Set<String> out)throws IOException{
        if(f.isDirectory()){File[] entries=f.listFiles();if(entries==null)throw new IOException("cannot list");for(File e:entries)collect(root,e,out);}
        else out.add(root.toURI().relativize(f.toURI()).getPath());
    }
    static List<File> installedDirs(Context c){
        File[] dirs=new File(c.getFilesDir(),"payloads").listFiles(d->!d.getName().startsWith(".")&&
                (d.isDirectory()||java.nio.file.Files.isSymbolicLink(d.toPath())));
        ArrayList<File> out=new ArrayList<>();if(dirs!=null)Collections.addAll(out,dirs);
        out.sort((a,b)->NaturalOrder.compare(a.getName(),b.getName()));return out;
    }
    static List<Payload> list(Context c){
        ArrayList<Payload> out=new ArrayList<>();
        for(File d:installedDirs(c))if(!java.nio.file.Files.isSymbolicLink(d.toPath()))try{out.add(new Payload(d));}catch(Exception ignored){}
        out.sort((a,b)->{int n=NaturalOrder.compare(a.id,b.id);if(n==0)n=NaturalOrder.compare(a.version,b.version);return n!=0?n:NaturalOrder.compare(a.dir.getName(),b.dir.getName());});return out;
    }
    private static void removeTree(File f)throws IOException{
        if(!f.exists()&&!java.nio.file.Files.isSymbolicLink(f.toPath()))return;
        if(!java.nio.file.Files.isSymbolicLink(f.toPath())&&f.isDirectory()){
            // Imported contents may be sealed read-only. Restore directory access only
            // inside a quarantined subtree; never follow symlinks.
            f.setReadable(true,true);f.setWritable(true,true);f.setExecutable(true,true);
            File[] entries=f.listFiles();if(entries==null)throw new IOException("无法读取 "+f.getName());
            for(File e:entries)removeTree(e);
        }
        if(!f.delete()&&(f.exists()||java.nio.file.Files.isSymbolicLink(f.toPath())))throw new IOException("无法删除 "+f.getName());
    }
    static synchronized void deleteInstalled(Context c,File target)throws IOException{
        File root=new File(c.getFilesDir(),"payloads").getCanonicalFile();
        File entry=new File(root,target.getName());
        if(!root.equals(target.getAbsoluteFile().getParentFile().getCanonicalFile())||target.getName().startsWith("."))
            throw new IOException("非法载荷目录");
        ExtremeSession active=ExtremeSession.read(c);
        if(active!=null)throw new IOException("请先停止后台挖矿");
        if(!entry.exists()&&!java.nio.file.Files.isSymbolicLink(entry.toPath()))return;
        File trash=new File(root,".delete-"+UUID.randomUUID());
        if(!entry.renameTo(trash))throw new IOException("无法移除载荷目录");
        try{removeTree(trash);}catch(IOException e){throw new IOException("载荷已移出列表，但残留文件清理失败："+e.getMessage(),e);}
    }
    static synchronized void cleanTrash(Context c)throws IOException{
        File root=new File(c.getFilesDir(),"payloads");
        if(!root.exists())return;
        if(ExtremeSession.read(c)!=null)throw new IOException("请先停止后台挖矿");
        File[] dirs=root.listFiles(d->d.getName().startsWith(".delete-")||d.getName().startsWith(".import-"));
        if(dirs==null)throw new IOException("无法读取载荷目录");
        ArrayList<String> failures=new ArrayList<>();
        for(File d:dirs)try{removeTree(d);}catch(IOException e){failures.add(d.getName()+": "+e.getMessage());}
        if(!failures.isEmpty())throw new IOException(String.join("\n",failures));
    }
    static synchronized Payload install(Context c,InputStream raw)throws IOException,JSONException{
        File root=new File(c.getFilesDir(),"payloads");if(!root.isDirectory()&&!root.mkdirs())throw new IOException("cannot create payload store");
        File tmp=new File(root,".import-"+UUID.randomUUID());if(!tmp.mkdir())throw new IOException("cannot create staging directory");
        try{
            long total=0;int count=0;Set<String> seen=new HashSet<>();
            try(ZipInputStream z=new ZipInputStream(raw)){ZipEntry e;byte[] b=new byte[65536];while((e=z.getNextEntry())!=null){if(++count>512)throw new IOException("too many entries");String name=e.getName();if(e.isDirectory()){safe(tmp,name.substring(0,name.length()-1));continue;}if(!seen.add(name))throw new IOException("duplicate entry");File f=safe(tmp,name);File parent=f.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("mkdir failed");
                try(FileOutputStream out=new FileOutputStream(f)){if(!f.setReadOnly())throw new IOException("cannot seal file");int n;while((n=z.read(b))!=-1){total+=n;if(total>MAX_BYTES)throw new IOException("payload too large");out.write(b,0,n);}}
            }}
            Payload p=new Payload(tmp);p.verify();String key=p.id+"-"+p.version+"-"+sha(new File(tmp,"manifest.json")).substring(0,12);File dest=safe(root,key);
            if(dest.exists()){try{Payload old=new Payload(dest);old.verify();return old;}catch(Exception bad){throw new IOException("同名载荷已损坏，请先在管理界面删除后重新导入",bad);}}
            if(!tmp.renameTo(dest))throw new IOException("atomic install failed");return new Payload(dest);
        }finally{try{removeTree(tmp);}catch(IOException e){android.util.Log.e("Andromining","Import staging cleanup failed",e);}}
    }
}
