package nl.ltc.ayascroll;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;

/** Bestanden ophalen en bewaren. Bewust zonder Android, zodat het los te testen is. */
class Store {
  static final int TOTAL = 6236;
  static final int[] AYAHS = {7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6};
  static final String PACK = "000_versebyverse.zip";
  static final int PACK_SIZE = 1503371701;
  static long spare = 200_000_000; // zoveel ruimte blijft vrij, zodat je voortgang altijd bewaard kan worden
  static long patience = 600_000; // zo lang (ms) wacht de download op internet voor hij stopt
  static String base = "https://www.everyayah.com/data/Yasser_Ad-Dussary_128kbps/";

  /** Geeft het bewaarde bestand, of haalt het op als het er niet is of te oud is. */
  static File keep(File f, String url, long max) throws IOException {
    synchronized (f.getPath().intern()) {
      if (f.length() > 0 && System.currentTimeMillis() - f.lastModified() < max) return f;
      f.delete();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(8000);
      c.setReadTimeout(20000);
      if (c.getResponseCode() != 200) { c.disconnect(); throw new IOException("HTTP " + c.getResponseCode()); }
      long size = c.getContentLengthLong(), got;
      try (InputStream in = c.getInputStream()) { got = write(in, f); }
      if (size >= 0 && got != size) { f.delete(); throw new IOException("onvolledig"); }
      return f;
    }
  }

  static File audio(File dir, String name) throws IOException { return keep(new File(dir, name), base + name, Long.MAX_VALUE); }

  /** Schrijft eerst naar een hulpbestand, zodat een afgebroken download nooit half blijft staan. */
  static long write(InputStream in, File f) throws IOException {
    f.getParentFile().mkdirs();
    File t = new File(f.getPath() + ".tmp");
    long all = 0;
    boolean ok = false;
    try {
      try (FileOutputStream o = new FileOutputStream(t)) {
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; all += n) o.write(b, 0, n);
        o.getFD().sync(); // eerst echt op de schijf, anders kan het bestand na stroomuitval leeg zijn
      }
      ok = t.renameTo(f);
    } finally { if (!ok) t.delete(); }
    if (!ok) throw new IOException("rename");
    return all;
  }

  static int count(File dir) {
    String[] l = dir.list((d, n) -> n.endsWith(".mp3") && new File(d, n).length() > 0);
    return l == null ? 0 : l.length;
  }

  static String[] names() {
    String[] l = new String[TOTAL];
    int i = 0;
    for (int s = 0; s < 114; s++) for (int a = 1; a <= AYAHS[s]; a++) l[i++] = String.format(java.util.Locale.ROOT, "%03d%03d.mp3", s + 1, a);
    return l;
  }

  /**
   * Haalt alles op wat nog ontbreekt, in grote stukken uit het ene pakketbestand van EveryAyah.
   * Dat bestand is niet ingepakt, dus elk vers staat er op een vaste plek in: index geeft begin, lengte en controlegetal.
   * Gaat na een onderbreking verder waar het was.
   */
  static class Loader {
    static final int PART = 8_000_000;
    volatile boolean run = true;
    volatile String msg = "";
    final AtomicInteger done = new AtomicInteger();
    private final AtomicInteger next = new AtomicInteger();
    private volatile long last; // wanneer er voor het laatst een vers binnenkwam
    private final int[] index;
    private final String[] names = names();
    private volatile boolean loose; // pakket veranderd of onbruikbaar: dan los per vers

    Loader(InputStream in) throws IOException {
      index = new int[TOTAL * 3];
      try (DataInputStream d = new DataInputStream(new BufferedInputStream(in))) { for (int i = 0; i < index.length; i++) index[i] = d.readInt(); }
    }

    void all(File dir, int threads, long pause) throws InterruptedException {
      dir.mkdirs();
      done.set(count(dir));
      last = System.nanoTime();
      File[] old = dir.listFiles((d, n) -> n.endsWith(".tmp") && new File(d, n).lastModified() < System.currentTimeMillis() - 3600_000); // alleen oude resten, niet wat nu binnenkomt
      if (old != null) for (File f : old) f.delete();
      // Groepen van ongeveer 8 MB met verzen die achter elkaar in het pakket staan
      int[] from = new int[TOTAL + 1];
      int n = 0;
      for (int i = 0, a = 0; i < TOTAL; i++) if (i == 0 || end(i) - index[a * 3] > PART) { from[n++] = i; a = i; }
      from[n] = TOTAL;
      int groups = n;
      Thread[] t = new Thread[threads];
      for (int k = 0; k < threads; k++) (t[k] = new Thread(() -> {
        for (int g; run && (g = next.getAndIncrement()) < groups; ) group(dir, from[g], from[g + 1], pause);
      })).start();
      for (Thread x : t) x.join();
      run = false;
    }

    private long end(int i) { return (long) index[i * 3] + index[i * 3 + 1]; }

    private void group(File dir, int a, int b, long pause) {
      while (run) {
        while (a < b && new File(dir, names[a]).length() > 0) a++;
        while (b > a && new File(dir, names[b - 1]).length() > 0) b--;
        if (a == b) return;
        if (full(dir)) return;
        try {
          if (loose) { audio(dir, names[a]); ok(); } else part(dir, a, b);
        } catch (IOException e) {
          if (full(dir)) return;
          long idle = (System.nanoTime() - last) / 1_000_000;
          if (idle > Math.min(8000, patience)) msg = "No internet";
          if (idle > patience) run = false;
          try { Thread.sleep(pause); } catch (InterruptedException x) { return; }
        }
      }
    }

    private void ok() { done.incrementAndGet(); last = System.nanoTime(); if (run) msg = ""; }

    private boolean full(File dir) {
      if (dir.getUsableSpace() >= spare) return false;
      msg = "Phone is full";
      run = false;
      return true;
    }

    private void part(File dir, int a, int b) throws IOException {
      long at = index[a * 3];
      HttpURLConnection c = (HttpURLConnection) new URL(base + PACK).openConnection();
      c.setConnectTimeout(8000);
      c.setReadTimeout(20000);
      c.setRequestProperty("Range", "bytes=" + at + "-" + (end(b - 1) - 1));
      c.setRequestProperty("Accept-Encoding", "identity");
      try {
        int code = c.getResponseCode();
        if (code == 200 || code == 404 || code == 416 || code == 206 && !String.valueOf(c.getHeaderField("Content-Range")).endsWith("/" + PACK_SIZE)) { loose = true; return; }
        if (code != 206) throw new IOException("HTTP " + code);
        try (InputStream in = new BufferedInputStream(c.getInputStream(), 65536)) {
          for (int i = a; i < b && run && !full(dir); i++) {
            for (long skip = index[i * 3] - at; skip > 0; ) { long k = in.skip(skip); if (k <= 0) { if (in.read() < 0) throw new EOFException(); k = 1; } skip -= k; }
            byte[] data = new byte[index[i * 3 + 1]];
            for (int p = 0, k; p < data.length; p += k) if ((k = in.read(data, p, data.length - p)) < 0) throw new EOFException();
            at = end(i);
            CRC32 crc = new CRC32();
            crc.update(data);
            if ((int) crc.getValue() != index[i * 3 + 2]) { loose = true; return; }
            File f = new File(dir, names[i]);
            if (f.length() == 0) { synchronized (f.getPath().intern()) { write(new ByteArrayInputStream(data), f); } ok(); }
          }
        }
      } finally { c.disconnect(); }
    }
  }
}
