package app.soundatlas.ruckus;

import java.io.*;

class Check {
  public static void main(String[] args) throws Exception {
    short[] block = new short[480];
    byte[] bytes = new byte[960];
    for (int i = 0; i < 5; i++) {
      Stage s = new Stage(i, 2026);
      s.load(path -> new FileInputStream("assets/" + path));
      s.language = true;
      int peak = 0, quiet = 0, max = 0, overlap = 0;
      double total = 0;
      try (OutputStream out =
          new BufferedOutputStream(new FileOutputStream("build/" + i + ".raw"))) {
        for (int t = 0; t < 6000; t++) {
          s.render(block);
          int n = 0;
          for (Stage.Voice v : s.voices) if (v.data != null) n++;
          max = Math.max(max, n);
          if (n >= 3) overlap++;
          double energy = 0;
          for (int j = 0; j < 480; j++) {
            int a = block[j];
            peak = Math.max(peak, Math.abs(a));
            energy += a * a;
            bytes[2 * j] = (byte) a;
            bytes[2 * j + 1] = (byte) (a >> 8);
          }
          total += energy;
          if (energy < 480 * 58 * 58) quiet++;
          out.write(bytes);
        }
      }
      System.out.printf(
          "%d peak %.1f RMS %.1f quiet %.2f%% >=3 voices %.1f%% max %d events %d repeats %d%n",
          i,
          20 * Math.log10(peak / 32768.),
          10 * Math.log10(total / 2880000 / 1073741824),
          quiet / 60.,
          overlap / 60.,
          max,
          s.events,
          s.repeat);
      if (peak > Stage.TOP || quiet > 300 || s.dropped > 0) throw new AssertionError();
      s.points[0].place(.1f, .2f);
      s.points[2].deleted = true;
      s.master = 1;
      s.density = 1;
      for (int t = 0; t < 6000; t++) {
        s.render(block);
        for (short a : block) if (Math.abs(a) > Stage.TOP) throw new AssertionError();
      }
      if (s.dropped > 0 || s.points[2].sounding || Math.abs(s.points[0].x - .1f) > .01)
        throw new AssertionError();
      s.master = 0;
      for (int t = 0; t < 250; t++) s.render(block);
      for (short a : block) if (a != 0) throw new AssertionError();
    }
  }
}
