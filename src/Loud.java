package app.soundatlas.ruckus;

import java.util.Arrays;

/** 每段录音每 20 毫秒有多响，按它自己的高点折成 0 到 1。画面照着这个张嘴。 */
final class Loud {
  private final float[][] env;

  Loud(Stage s) {
    env = new float[s.bank.length][];
    int hop = Stage.RATE / 50;
    for (int k = 0; k < env.length; k++) {
      short[] a = s.bank[k];
      float[] e = env[k] = new float[Math.max(1, a.length / hop)];
      for (int i = 0; i + 1 <= a.length / hop; i++) {
        double q = 0;
        for (int j = 0; j < hop; j += 4) { double v = a[i * hop + j]; q += v * v; }
        e[i] = (float) Math.sqrt(q / (hop / 4));
      }
      float[] o = e.clone();
      Arrays.sort(o);
      float hi = Math.max(3, o[(int) ((o.length - 1) * .97)]);
      for (int i = 0; i < e.length; i++) e[i] = Math.min(1, e[i] / hi);
    }
  }

  double at(Stage.Voice v) {
    float[] e = env[v.key];
    int i = (int) (v.offset + v.pos) / (Stage.RATE / 50);
    double edge = Math.min(1, Math.min(v.age, v.end - v.age) / (double) Math.max(1, v.fade));
    return i < 0 || i >= e.length ? 0 : e[i] * Math.max(0, edge * (2 - edge));
  }
}
