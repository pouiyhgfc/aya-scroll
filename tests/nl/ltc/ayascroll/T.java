package nl.ltc.ayascroll;
import java.io.*; import java.net.*; import java.nio.file.*; import com.sun.net.httpserver.*; import java.util.*; import java.util.concurrent.*;
public class T {
  static Store.Loader L() throws Exception { return new Store.Loader(new FileInputStream("app/src/main/assets/pakket.bin")); }
  static Thread go(Store.Loader l, File d, int ms){ Thread t=new Thread(()->{try{l.all(d,6,ms);}catch(Exception e){e.printStackTrace();}}); t.start(); return t; }
  static boolean good=true;
  static void must(boolean b,String s){ if(!b){good=false;System.out.println("FOUT: "+s);} }
  static void check(String s, File src, File dir, Store.Loader l) throws Exception { long bad=0; for(String f:Store.names()) if(Files.mismatch(new File(src,f).toPath(),new File(dir,f).toPath())!=-1) bad++; System.out.println(s+": "+l.done.get()+" verzen, fout "+bad+", restanten "+Arrays.stream(dir.list()).filter(f->f.endsWith(".tmp")).count()+" "+l.msg); must(bad==0&&l.done.get()==6236,s); }
  public static void main(String[] a) throws Exception {
    File src=new File(System.getProperty("mp3","dl/all")), zip=new File(System.getProperty("zip","dl/all.zip")), dir=new File("/tmp/off"); boolean[] off={false},gone={false}; Random q=new Random(1); int[] hits={0};
    if(a.length==0){ HttpServer s=HttpServer.create(new InetSocketAddress("127.0.0.1",8150),0); s.setExecutor(Executors.newFixedThreadPool(12));
    s.createContext("/",x->{ int k; synchronized(q){hits[0]++;k=q.nextInt(100);} try{ String p=x.getRequestURI().getPath().substring(1); if(off[0]||k<5){x.sendResponseHeaders(503,-1);return;}
      if(!p.endsWith(".zip")){byte[] b=Files.readAllBytes(new File(src,p).toPath());x.sendResponseHeaders(200,b.length);x.getResponseBody().write(b);return;} if(gone[0]){x.sendResponseHeaders(404,-1);return;}
      String[] r=x.getRequestHeaders().getFirst("Range").substring(6).split("-"); long f=Long.parseLong(r[0]),n=Long.parseLong(r[1])-f+1; x.getResponseHeaders().add("Content-Range","bytes "+r[0]+"-"+r[1]+"/"+zip.length()); x.sendResponseHeaders(206,n);
      try(RandomAccessFile z=new RandomAccessFile(zip,"r")){z.seek(f);byte[] b=new byte[65536];long left=k<25?n/2:n;OutputStream o=x.getResponseBody();while(left>0&&!off[0]){int c=z.read(b,0,(int)Math.min(b.length,left));o.write(b,0,c);left-=c;}} } catch(IOException e){} finally{x.close();} }); s.start(); Store.base="http://127.0.0.1:8150/";
      Store.patience=400;
      // begin zoals op zijn telefoon: al een paar honderd verzen verspreid bewaard
      dir.mkdirs(); String[] n=Store.names(); for(int i=0;i<900;i+=1) Files.copy(new File(src,n[i*(i%3+1)%6236]).toPath(),new File(dir,n[i*(i%3+1)%6236]).toPath(),StandardCopyOption.REPLACE_EXISTING);
      Store.Loader l=L(); Thread t=go(l,dir,5); while(l.done.get()<2500) Thread.sleep(1); l.run=false; t.join(); System.out.println("gepauzeerd bij "+Store.count(dir));
      Store.Loader m=L(); t=go(m,dir,5); while(m.done.get()<4000) Thread.sleep(1); off[0]=true; t.join(); System.out.println("netwerk weg: "+m.msg+" bij "+Store.count(dir)); must(m.msg.equals("No internet"),"melding"); off[0]=false;
      Store.Loader z=L(); z.all(dir,6,5); check("klaar",src,dir,z); System.out.println("aanvragen in totaal "+hits[0]);
      // lege bestanden tellen niet mee en worden hersteld; bij een volle telefoon blijft er ruimte over
      for(int i=0;i<5;i++) new FileOutputStream(new File(dir,n[i*1000])).close(); must(Store.count(dir)==6231,"lege bestanden tellen"); new File(dir,"oud.tmp").createNewFile(); new File(dir,"oud.tmp").setLastModified(1); new File(dir,"nieuw.tmp").createNewFile();
      Store.spare=Long.MAX_VALUE; Store.Loader v=L(); v.all(dir,6,5); must(v.msg.equals("Phone is full")&&Store.count(dir)==6231&&!new File(dir,"oud.tmp").exists()&&new File(dir,"nieuw.tmp").delete(),"volle telefoon"); Store.spare=200_000_000;
      Store.Loader u=L(); u.all(dir,6,5); check("lege bestanden hersteld",src,dir,u);
      // korte storing: gaat vanzelf verder
      for(int i=0;i<3000;i++) new File(dir,n[i]).delete(); Store.patience=60000; Store.Loader k=L(); t=go(k,dir,5); while(k.done.get()<4000) Thread.sleep(1); off[0]=true; Thread.sleep(9000); System.out.println("korte storing: "+k.msg+", loopt nog "+k.run); must(k.run&&k.msg.equals("No internet"),"wachten"); off[0]=false; t.join(); check("na korte storing",src,dir,k); must(k.msg.isEmpty(),"melding weg");
      for(int i=0;i<6236;i+=9) new File(dir,n[i]).delete(); gone[0]=true; Store.Loader y=L(); y.all(dir,6,5); check("zonder pakketbestand, los",src,dir,y);
      for(int i=0;i<300;i++) new File(dir,n[i]).delete(); gone[0]=false; byte[] b=Files.readAllBytes(Path.of("app/src/main/assets/pakket.bin")); b[11]^=1; Store.Loader w=new Store.Loader(new ByteArrayInputStream(b)); w.all(dir,6,5); check("verkeerd controlegetal",src,dir,w);
    } else { dir.mkdirs(); Store.Loader l=L(); long t0=System.nanoTime(); Thread t=go(l,dir,2000); int sec=Integer.parseInt(a[0]); while(l.run&&(System.nanoTime()-t0)/1e9<sec) Thread.sleep(50); double d=(System.nanoTime()-t0)/1e9; l.run=false; t.join(); long z=0; for(File f:dir.listFiles()) z+=f.length(); System.out.printf("echt internet: %d verzen, %.0f MB in %.0f s = %.1f MB/s %s%n",l.done.get(),z/1e6,d,z/1e6/d,l.msg); }
    System.exit(good?0:1); }}
