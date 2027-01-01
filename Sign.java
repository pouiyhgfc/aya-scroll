import com.android.apksig.*; import java.io.*; import java.security.*; import java.security.cert.*; import java.util.*;
public class Sign { public static void main(String[] a) throws Exception {
  KeyStore k=KeyStore.getInstance("PKCS12"); char[] p=a[3].toCharArray(); k.load(new FileInputStream(a[2]),p); String n=k.aliases().nextElement();
  new ApkSigner.Builder(List.of(new ApkSigner.SignerConfig.Builder("AYA",(PrivateKey)k.getKey(n,p),List.of((X509Certificate)k.getCertificate(n))).build()))
    .setInputApk(new File(a[0])).setOutputApk(new File(a[1])).setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(true).build().sign();
  ApkVerifier.Result r=new ApkVerifier.Builder(new File(a[1])).build().verify(); System.out.println("handtekening geldig: "+r.isVerified()+" v2="+r.isVerifiedUsingV2Scheme()+" v3="+r.isVerifiedUsingV3Scheme()+" "+r.getErrors());
}}
