package nl.ltc.ayascroll;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Toont de pagina uit de app zelf en haalt alleen recitatie, woordbetekenis en timing van internet. */
public class MainActivity extends Activity {
  static final String HOST = "appassets.androidplatform.net"; // gereserveerd adres, gaat nooit het internet op
  static final long WEEK = 7L * 24 * 3600 * 1000;
  static final String NOTIFY = "android.permission.POST_NOTIFICATIONS";
  private final ExecutorService pool = Executors.newFixedThreadPool(4);
  private WebView web;

  @Override protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    web = new WebView(this);
    web.setBackgroundColor(Color.parseColor("#0f1f19"));
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setTextZoom(100);
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(false);
    web.addJavascriptInterface(new Bridge(), "App");
    web.setWebViewClient(new Client());
    setContentView(web, new ViewGroup.LayoutParams(-1, -1));
    web.loadUrl("https://" + HOST + "/index.html");
  }

  @Override protected void onStart() {
    super.onStart();
    clean(new File(getCacheDir(), "live"));
  }

  @Override protected void onResume() {
    super.onResume();
    web.evaluateJavascript("window.enter&&enter()", null);
  }

  @Override protected void onPause() {
    super.onPause();
    web.evaluateJavascript("window.leave&&leave()", null);
  }

  @Override protected void onDestroy() {
    pool.shutdownNow();
    web.destroy();
    super.onDestroy();
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("!!(window.goBack&&goBack())", r -> { if (!"true".equals(r)) moveTaskToBack(true); });
  }

  /** Wat de pagina aan Android mag vragen. */
  class Bridge {
    @JavascriptInterface public void save(String json) {
      synchronized (MainActivity.class) {
        try { Store.write(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)), new File(getFilesDir(), "state.json")); } catch (IOException ignored) { }
      }
    }
    @JavascriptInterface public void want(String p) {
      pool.execute(() -> {
        boolean ok = true;
        try { fetch(p); } catch (IOException | RuntimeException e) { ok = false; }
        String js = "got(" + org.json.JSONObject.quote(p) + "," + ok + ")";
        runOnUiThread(() -> { if (!isDestroyed()) web.evaluateJavascript(js, null); });
      });
    }
    @JavascriptInterface public String offline() {
      Store.Loader l = Offline.loader;
      boolean run = l != null && l.run;
      return "{\"run\":" + run + ",\"done\":" + (run && l.done.get() > 0 ? l.done.get() : Store.count(new File(getFilesDir(), "audio"))) + ",\"msg\":\"" + (l == null ? "" : l.msg) + "\"}";
    }
    @JavascriptInterface public void download(boolean on) {
      runOnUiThread(() -> {
        if (!on) { if (Offline.loader != null) Offline.loader.run = false; return; }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(NOTIFY) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[] {NOTIFY}, 1);
        startForegroundService(new Intent(MainActivity.this, Offline.class));
      });
    }
    @JavascriptInterface public void bars(boolean light) {
      runOnUiThread(() -> {
        int c = Color.parseColor(light ? "#fbf6e9" : "#0f1f19");
        getWindow().setStatusBarColor(c);
        getWindow().setNavigationBarColor(c);
        getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
      });
    }
  }

  class Client extends WebViewClient {
    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
      Uri u = r.getUrl();
      if (HOST.equals(u.getHost())) return false;
      if ("https".equals(u.getScheme())) try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (RuntimeException ignored) { }
      return true;
    }
    @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
      return HOST.equals(r.getUrl().getHost()) ? answer(r.getUrl()) : reply(403, "text/plain", new ByteArrayInputStream(new byte[0]));
    }
  }

  WebResourceResponse answer(Uri u) {
    String p = u.getPath() == null ? "" : u.getPath().substring(1);
    try {
      if (p.matches("audio/\\d{6}\\.mp3")) {
        String n = p.substring(6);
        return reply(200, "audio/mpeg", saved(new File(getFilesDir(), "audio/" + n)));
      }
      if (p.matches("live/w/\\d{1,3}/\\d{1,3}")) {
        return reply(200, "application/json", new FileInputStream(live(p)));
      }
      if (p.matches("live/t/\\d{1,3}")) {
        return reply(200, "application/json", new FileInputStream(live(p)));
      }
      if (p.equals("state.json")) {
        File f = new File(getFilesDir(), "state.json");
        return reply(200, "application/json", f.length() > 2 ? new FileInputStream(f) : getAssets().open("www/start.json"));
      }
      return reply(200, type(p), getAssets().open("www/" + p));
    } catch (IOException e) {
      return reply(404, "text/plain", new ByteArrayInputStream(new byte[0]));
    }
  }

  private static InputStream saved(File f) throws IOException {
    if (f.length() == 0) throw new IOException("leeg"); // dan haalt de pagina het opnieuw op
    return new FileInputStream(f);
  }

  private File live(String p) { return new File(getCacheDir(), "live/" + p.substring(5).replace('/', '_')); }

  /** Haalt één bestand van internet. Gebeurt los van de pagina, zodat bewaarde verzen nooit hoeven te wachten. */
  void fetch(String p) throws IOException {
    String[] x = p.split("/");
    if (p.matches("audio/\\d{6}\\.mp3")) Store.audio(new File(getFilesDir(), "audio"), x[1]);
    else if (p.matches("live/w/\\d{1,3}/\\d{1,3}")) Store.keep(live(p), "https://api.quran.com/api/v4/verses/by_key/" + x[2] + ":" + x[3] + "?language=en&words=true", WEEK);
    else if (p.matches("live/t/\\d{1,3}")) Store.keep(live(p), "https://api.qurancdn.com/api/qdc/audio/reciters/97/audio_files?chapter=" + x[2] + "&segments=true", WEEK);
    else throw new IOException("onbekend");
  }

  static void clean(File dir) {
    File[] l = dir.listFiles();
    if (l != null) for (File f : l) if (System.currentTimeMillis() - f.lastModified() > WEEK) f.delete();
  }

  static String type(String p) {
    if (p.endsWith(".html")) return "text/html";
    if (p.endsWith(".json")) return "application/json";
    if (p.endsWith(".ttf")) return "font/ttf";
    return p.endsWith(".woff2") ? "font/woff2" : "application/octet-stream";
  }

  static WebResourceResponse reply(int code, String type, InputStream in) {
    return new WebResourceResponse(type, type.startsWith("text") || type.endsWith("json") ? "utf-8" : null, code, code == 200 ? "OK" : "Not available",
        Collections.singletonMap("Cache-Control", "no-store"), in);
  }
}
