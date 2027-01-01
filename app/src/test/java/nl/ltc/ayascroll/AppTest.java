package nl.ltc.ayascroll;
import static org.junit.Assert.*;
import android.net.Uri; import android.webkit.WebResourceResponse; import java.io.*; import java.util.zip.*; import org.junit.*; import org.junit.runner.RunWith; import org.robolectric.*;
@RunWith(RobolectricTestRunner.class)
public class AppTest {
  @Test public void start() throws Exception {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
    assertEquals(404, a.answer(H.u("audio/094005.mp3")).getStatusCode()); a.fetch("audio/094005.mp3"); WebResourceResponse r = a.answer(H.u("audio/094005.mp3")); assertEquals(200, r.getStatusCode()); int n = H.size(r); assertTrue(n > 20000);
    File f = new File(a.getFilesDir(), "audio/094005.mp3"); assertEquals(n, f.length()); long t = f.lastModified(); H.size(a.answer(H.u("audio/094005.mp3"))); assertEquals(t, f.lastModified());
    a.fetch("live/w/2/255"); a.fetch("live/t/94"); assertEquals(200, a.answer(H.u("live/w/2/255")).getStatusCode()); assertEquals(200, a.answer(H.u("live/t/94")).getStatusCode());
    File w = new File(a.getCacheDir(), "live/w_2_255"); assertTrue(w.length() > 1000); w.setLastModified(System.currentTimeMillis() - 8 * 24 * 3600 * 1000L); MainActivity.clean(w.getParentFile()); assertFalse(w.exists());
    assertEquals(404, a.answer(H.u("audio/999999.mp3")).getStatusCode()); assertFalse(new File(a.getFilesDir(), "audio/999999.mp3").exists());
    assertEquals(404, a.answer(H.u("../../geheim")).getStatusCode()); assertEquals(404, a.answer(H.u("audio/../../x")).getStatusCode());
    a.new Bridge().save("{\"n\":9}"); assertEquals(7, H.size(a.answer(H.u("state.json")))); a.new Bridge().bars(true); a.new Bridge().bars(false);
    a.onBackPressed(); System.out.println("alles goed");
  }
}
class H {
  static int size(WebResourceResponse r) throws Exception { return r.getData().readAllBytes().length; }
  static Uri u(String p) { return Uri.parse("https://" + MainActivity.HOST + "/" + p); }
}
