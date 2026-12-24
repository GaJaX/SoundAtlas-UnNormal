package app.soundatlas.kit;

import java.util.Random;

/** 零碎的数学。颜色也用 double 装：int 放得进去，画图的参数就能全是一种类型。 */
public final class U {
  public static final double TAU = Math.PI * 2, RAD = Math.PI / 180;
  public static final Random RNG = new Random();

  private U() {}

  public static double[] a(double... v) { return v; }

  public static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

  public static double clamp(double v, double a, double b) { return v < a ? a : v > b ? b : v; }

  public static double lerp(double a, double b, double t) { return a + (b - a) * t; }

  public static double smooth(double a, double b, double v) {
    double t = clamp((v - a) / (b - a));
    return t * t * (3 - 2 * t);
  }

  public static double rnd(double a, double b) { return a + RNG.nextDouble() * (b - a); }

  public static double pick(double... v) { return v[RNG.nextInt(v.length)]; }

  public static boolean chance(double p) { return RNG.nextDouble() < p; }

  public static double hash1(double i) {
    double s = Math.sin(i * 127.1 + 3.7) * 43758.5453;
    return s - Math.floor(s);
  }

  /** 按帧长折算的平滑：每 1/60 秒走掉 k，刷新率再高也是一个手感 */
  public static double ease(double k, double dt) { return 1 - Math.pow(1 - k, dt * 60); }

  public static double rgb(double r, double g, double b, double a) {
    return (int) Math.round(clamp(a) * 255) << 24 | (int) r << 16 | (int) g << 8 | (int) b;
  }

  public static double rgba(double col, double a) {
    return (int) Math.round(clamp(a) * 255) << 24 | (int) col & 0xffffff;
  }

  public static double mixc(double a, double b, double t) {
    int p = (int) a, q = (int) b, o = 0;
    for (int s = 0; s < 32; s += 8) o |= (int) Math.round(lerp(p >>> s & 255, q >>> s & 255, clamp(t))) << s;
    return o;
  }

  /** 固定种子的随机：布景每次画出来都一样 */
  public static final class Seed {
    private int s;

    public Seed(int seed) { s = seed; }

    public double next() {
      s += 0x6D2B79F5;
      int t = (s ^ s >>> 15) * (1 | s);
      t = t + ((t ^ t >>> 7) * (61 | t)) ^ t;
      return ((t ^ t >>> 14) & 0xffffffffL) / 4294967296.0;
    }
  }
}
