package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import java.util.HashMap;
import java.util.Map;

/** 那只海鸥。每一块是一个多边形，顶点跟着骨头走；骨头全是弹簧。 */
public final class Bird {
  // 骨头：弹簧快慢、阻尼
  private static final String[] NAME = {"hx", "hy", "hr", "nx", "ny", "nr", "yaw", "jaw", "px", "py", "slant", "br", "by", "sq", "raise", "spread", "bend", "amp", "tail", "tuck", "shout"};
  private static final double[][] BONE = {{3.2, .72}, {3.2, .72}, {3.4, .66}, {4.2, .6}, {4.2, .6}, {4.2, .6}, {3.4, .8}, {11, .85}, {8, 1}, {8, 1}, {6, 1}, {2.4, .62}, {2.6, .6}, {4.6, .34}, {4, .7}, {3.6, .8}, {4, .5}, {3.2, .9}, {3, .38}, {3.6, .85}, {7, 1}};
  public static final int HX = 0, HY = 1, HR = 2, NX = 3, NY = 4, NR = 5, YAW = 6, JAW = 7, PX = 8, PY = 9, SLANT = 10, BR = 11, BY = 12, SQ = 13, RAISE = 14, SPREAD = 15, BEND = 16, AMP = 17, TAIL = 18, TUCK = 19, SHOUT = 20;

  private static double[] p(String s) {
    String[] q = s.split("[ ,]");
    double[] v = new double[q.length];
    for (int i = 0; i < v.length; i++) v[i] = Double.parseDouble(q[i]);
    return v;
  }

  private static final double[]
      LEG1 = p("277,269 294,269 288,306 255,306 243,298 270,293"), LEG2 = p("338,269 356,269 355,303 325,303 312,296 336,291"),
      TAIL1 = p("333,172 383,207 445,291 364,281 318,230"), TAIL2 = p("341,178 388,227 425,275 377,263 339,218"),
      BODY = p("270,137 310,141 347,166 389,224 377,257 344,278 288,281 251,268 221,243 216,201"), CHEST = p("219,147 274,110 304,145 272,192 270,232 294,280 254,271 217,240 204,194"),
      HEAD = p("197,94 205,67 227,42 263,34 293,43 312,62 320,89 310,115 288,136 264,157 223,154 200,127"), SHADE = p("280,39 308,58 320,87 310,115 275,149 245,155 266,118 287,90 293,61"),
      BEAKU = p("199,90 223,102 211,120 167,125 152,119 160,110 186,97"), BEAKL = p("209,111 215,114 208,121 174,127 155,120 192,118");
  private static final double[][] WING = {
    p("294,152 328,159 367,202 394,240 360,239 341,229 314,235 272,221 258,191"), p("328,173 364,205 396,242 359,235 328,219 304,197"), p("366,204 397,240 409,257 383,252 358,238 336,217 359,222"),
    p("322,227 340,222 383,264 347,255 325,242 311,233"), p("399,240 409,257 396,254 385,240"), p("359,251 383,264 369,261 357,254")
  };
  private static final double[] WINGC = a(0xff767681, 0xff575966, 0xff343640, 0xff343640, 0xffd6c9c5, 0xffd6c9c5);
  // 每个顶点听谁的：脖子占几成、头占几成，剩下归身子
  private static final double[]
      W_BODY = a(.6, .3, .5, .15, .1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, .35, 0), W_CHEST = a(.4, .5, 0, 1, .5, .35, .5, .05, 0, 0, 0, 0, 0, 0, 0, 0, .15, 0),
      W_HEAD = a(0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1, .08, .92, .25, .75, .45, .55, .3, .7, 0, 1), W_SHADE = a(0, 1, 0, 1, 0, 1, .08, .92, .38, .62, .3, .7, 0, 1, 0, 1, 0, 1);
  private static final double[] Y_HEAD = a(.3, .25, .1, 0, 0, 0, 0, 0, 0, 0, .2, .3), Y_SHADE = a(.4, 0, 0, 0, 0, .7, 1.2, 1.2, 1);
  private static final double[] B_CHEST = a(0, 0, 0, 0, 0, 0, .4, 1, 1.4), B_BODY = a(0, 0, 0, 0, 0, 0, 0, .4, 1, 1);
  private static final double NECKX = 268, NECKY = 122, TIPX = 152, TIPY = 120, SHOX = 286, SHOY = 168, AXIS = 35.4 * RAD, WLEN = 145;
  private static final Map<String, Integer> AT = new HashMap<>();

  static {
    for (int i = 0; i < NAME.length; i++) AT.put(NAME[i], i);
  }

  private final double[][] s = new double[NAME.length][5]; // 现值、速度、目标、快慢、阻尼
  private double t = rnd(0, 9), ph = rnd(0, 6), blinkT = 9, blinkIn = rnd(.5, 3), blink;
  public double hz = 5, sleep, walk, stride, k = .2;
  public double air0; // 给外面存点东西
  public int dir;
  public Pen.Draw hold, wear;
  public Spring air;
  public double eat;

  public Bird() {
    for (int i = 0; i < s.length; i++) { s[i][3] = BONE[i][0]; s[i][4] = BONE[i][1]; }
    set(SQ, 1);
  }

  public Bird(double k) {
    this();
    this.k = k;
  }

  public void set(int b, double v) { s[b][0] = s[b][2] = v; s[b][1] = 0; }

  private void bone(int b, double v, double f, double z) {
    s[b][2] = v;
    s[b][3] = f > 0 ? f : BONE[b][0];
    s[b][4] = z > 0 ? z : BONE[b][1];
  }

  /** 成对写：骨头、目标、骨头、目标…… */
  public void aim(double... v) { aimAt(0, 0, v); }

  public void aimAt(double f, double z, double... v) {
    for (int i = 0; i < v.length; i += 2) bone((int) v[i], v[i + 1], f, z);
  }

  public void kick(int b, double v) { s[b][1] += v; }

  public double v(int b) { return s[b][0]; }

  public void blinkNow() { blinkIn = 0; }

  public void wings(boolean open) {
    if (open) aim(SPREAD, 1, RAISE, -52, AMP, 58, BEND, -6, TUCK, 1, TAIL, -16);
    else aimAt(3.4, .74, SPREAD, 0, RAISE, 0, AMP, 0, BEND, 0, TUCK, 0, TAIL, 0);
  }

  /** 嘴尖够到 (x, y) */
  public void reach(double x, double y, double deg, double f, double z) {
    double c = Math.cos(deg * RAD), q = Math.sin(deg * RAD), a = TIPX - NECKX, b = TIPY - NECKY;
    aimAt(f, z, HX, x - (a * c - b * q) - NECKX, HY, y - (a * q + b * c) - NECKY, HR, deg);
  }

  public void step(double dt) {
    t += dt;
    s[NX][2] = s[HX][0] * .55;
    s[NY][2] = s[HY][0] * .55;
    s[NR][2] = s[HR][0] * .4;
    int n = Math.max(1, (int) Math.ceil(dt * 90));
    double h = dt / n;
    for (double[] q : s) {
      double w = TAU * q[3];
      for (int i = 0; i < n; i++) {
        q[1] += (w * w * (q[2] - q[0]) - 2 * q[4] * w * q[1]) * h;
        q[0] += q[1] * h;
      }
    }
    ph += dt * hz * TAU;
    if ((blinkIn -= dt) < 0) { blinkT = 0; blinkIn = chance(.22) ? .26 : rnd(1.8, 5.2); }
    double b = blinkT += dt;
    blink = b < .07 ? b / .07 : b < .1 ? 1 : b < .24 ? 1 - (b - .1) / .14 : 0;
    stride += dt * walk * 9;
  }

  // ---------- 矩阵 ----------
  private static double[] mul(double[] m, double[] n) { return a(m[0] * n[0] + m[2] * n[1], m[1] * n[0] + m[3] * n[1], m[0] * n[2] + m[2] * n[3], m[1] * n[2] + m[3] * n[3], m[0] * n[4] + m[2] * n[5] + m[4], m[1] * n[4] + m[3] * n[5] + m[5]); }

  private static double[] rot(double deg, double x, double y) {
    double c = Math.cos(deg * RAD), q = Math.sin(deg * RAD);
    return a(c, q, -q, c, x - c * x + q * y, y - q * x - c * y);
  }

  private static double[] move(double x, double y) { return a(1, 0, 0, 1, x, y); }

  private static double[] grow(double sx, double sy, double x, double y) { return a(sx, 0, 0, sy, x - sx * x, y - sy * y); }

  private static double ax(double[] m, double x, double y) { return m[0] * x + m[2] * y + m[4]; }

  private static double ay(double[] m, double x, double y) { return m[1] * x + m[3] * y + m[5]; }

  // ---------- 画 ----------
  private final double[] out = new double[48];

  private void put(Pen c, int n, double col, boolean edge) {
    c.beginPath();
    c.moveTo(out[0], out[1]);
    for (int i = 2; i < n; i += 2) c.lineTo(out[i], out[i + 1]);
    c.closePath();
    c.fill(col);
    if (edge) { c.pen(col); c.width(.8); c.stroke(); }
  }

  private void wing(Pen c, double[] q, double[] B, double ox, double oy, double raise, double bend, double spread, double col, boolean edge) {
    double C0 = Math.cos(AXIS), S0 = Math.sin(AXIS);
    for (int i = 0; i < q.length; i += 2) {
      double dx = q[i] - SHOX, dy = q[i + 1] - SHOY, u = dx * C0 + dy * S0, w = dy * C0 - dx * S0, r = u / WLEN;
      double len = u > 0 ? u * (1 + spread * .85) : u, wid = w * (1 - spread * .12), th = AXIS + (raise * smooth(-.22, .2, r) + bend * r * Math.abs(r)) * RAD, C = Math.cos(th), Z = Math.sin(th);
      double x = SHOX + ox + C * len - Z * wid, y = SHOY + oy + Z * len + C * wid;
      out[i] = ax(B, x, y);
      out[i + 1] = ay(B, x, y);
    }
    put(c, q.length, col, edge);
  }

  private void leg(Pen c, double[] q, double[] B, double[] R, double hx, double d, double phase, double air, double col) {
    double st = Math.sin(stride + phase) * walk;
    double[] L = mul(B, mul(rot(-62 * air + d * air, hx, 269), grow(1, 1 - .25 * air, hx, 269))), D = mul(R, rot(st * 24, hx, 269));
    for (int i = 0; i < q.length; i += 2) {
      double x = q[i], y = q[i + 1];
      if (i < 4) { out[i] = ax(B, x, y); out[i + 1] = ay(B, x, y); }
      else { out[i] = lerp(ax(D, x, y), ax(L, x, y), air); out[i + 1] = lerp(ay(D, x, y), ay(L, x, y), air); }
    }
    put(c, q.length, col, true);
  }

  private void skin(Pen c, double[] q, double[] w, double[] turn, double[] breath, double[] B, double[] N, double[] H, double yaw, double br, double low, boolean chest, double col) {
    for (int i = 0; i < q.length; i += 2) {
      int k = i / 2;
      double x = q[i], y = q[i + 1];
      if (turn != null) x += yaw * turn[k];
      if (chest && k > 6) { x += low * (k - 7) * 17 + low * 3; y += low * (k - 7) * 24 + low * 4; }
      if (breath != null) x -= br * breath[k];
      double n = w[i], h = w[i + 1], r = 1 - n - h, X = ax(B, x, y) * r, Y = ay(B, x, y) * r;
      if (n != 0) { X += ax(N, x, y) * n; Y += ay(N, x, y) * n; }
      if (h != 0) { X += ax(H, x, y) * h; Y += ay(H, x, y) * h; }
      out[i] = X;
      out[i + 1] = Y;
    }
    put(c, q.length, col, true);
  }

  private void beak(Pen c, double[] q, double[] m, double[] H, double sh, double yaw, double col) {
    for (int i = 0; i < q.length; i += 2) beakAt(m, H, q[i], q[i + 1], sh, yaw, i);
    put(c, q.length, col, true);
  }

  private void beakAt(double[] m, double[] H, double x, double y, double sh, double yaw, int i) {
    double X = 214 + (ax(m, x, y) - 214) * sh + yaw, Y = ay(m, x, y);
    out[i] = ax(H, X, Y);
    out[i + 1] = ay(H, X, Y);
  }

  public void draw(Pen c, double x, double y, double k, int dir) { draw(c, x, y, k, dir, 0); }

  /** 脚尖落在 (x, y)，k 是大小，dir = -1 朝右 */
  public void draw(Pen c, double x, double y, double k, int dir, double lean) {
    double air = clamp(v(TUCK)), br = Math.sin(t * 1.7), amp = v(AMP), flap = Math.sin(ph);
    c.save();
    c.translate(x, y);
    c.rotate(lean);
    c.scale(k * dir, k);
    c.translate(-300, -306);
    double[] R = grow(1 / Math.sqrt(Math.max(.3, v(SQ))), v(SQ), 300, 306);
    double py = lerp(288, 215, air);
    double[] B = mul(R, mul(move(0, v(BY) + br * .7 - amp * .13 * Math.sin(ph - .7) + Math.abs(Math.sin(stride)) * -4 * walk), rot(v(BR), 300, py)));
    double[] H = mul(B, mul(move(v(HX) + Math.sin(t * .9) * .7 + Math.sin(stride * 2) * 7 * walk, v(HY) + br * .5), rot(v(HR) - v(BR) * air * .8, NECKX, NECKY)));
    double[] N = mul(B, mul(move(v(NX), v(NY)), rot(v(NR), 285, 170)));
    double low = clamp(v(HY) / 60, 0, 1.2), yaw = v(YAW) * 11, spread = v(SPREAD), raise = v(RAISE) + amp * flap, bend = v(BEND) + amp * .75 * Math.sin(ph - 1.15);
    if (spread > .06) { // 身后那只翅膀
      wing(c, WING[0], B, -14, -10, raise - 12, bend - 6, spread, 0xff4d5059, false);
      wing(c, WING[2], B, -14, -10, raise - 12, bend - 6, spread, 0xff272831, false);
    }
    leg(c, LEG1, B, R, 285, 0, 0, air, 0xffcfc4bd);
    leg(c, LEG2, B, R, 347, 6, Math.PI, air, 0xffb9aea8);
    double[] T2 = mul(B, rot(v(TAIL) + Math.sin(t * 1.1) * .5, 335, 195)), tw = a(.25, .7, 1, 1, .35);
    for (int j = 0; j < 2; j++) {
      double[] q = j == 0 ? TAIL1 : TAIL2;
      for (int i = 0; i < q.length; i += 2) {
        out[i] = lerp(ax(B, q[i], q[i + 1]), ax(T2, q[i], q[i + 1]), tw[i / 2]);
        out[i + 1] = lerp(ay(B, q[i], q[i + 1]), ay(T2, q[i], q[i + 1]), tw[i / 2]);
      }
      put(c, q.length, j == 0 ? 0xff272831 : 0xff4d5059, true);
    }
    skin(c, BODY, W_BODY, null, B_BODY, B, N, H, yaw, br, low, false, 0xffb1aeb0);
    skin(c, CHEST, W_CHEST, null, B_CHEST, B, N, H, yaw, br, low, true, 0xffddd5ce);
    skin(c, HEAD, W_HEAD, Y_HEAD, null, B, N, H, yaw, br, low, false, 0xffefdfce);
    skin(c, SHADE, W_SHADE, Y_SHADE, null, B, N, H, yaw, br, low, false, 0xffcbbfb8);
    double jaw = v(JAW), sh = 1 - .2 * clamp(v(YAW));
    double[] up = rot(jaw * 10, 222, 104), dn = rot(-jaw * 25, 214, 112);
    if (jaw > .03) {
      beakAt(up, H, 212, 112, sh, yaw, 0);
      beakAt(up, H, 170, 122, sh, yaw, 2);
      beakAt(dn, H, 186, 121, sh, yaw, 4);
      beakAt(dn, H, 209, 115, sh, yaw, 6);
      put(c, 8, 0xff7c3038, false);
    }
    if (hold != null) {
      beakAt(dn, H, 172, 122, sh, yaw, 0);
      c.push(out[0], out[1], (v(HR) - 8) * RAD, 1);
      hold.draw(c);
      c.pop();
    }
    beak(c, BEAKU, up, H, sh, yaw, 0xffedc087);
    beak(c, BEAKL, dn, H, sh, yaw, 0xffc6805e);
    // 眼睛
    c.save();
    c.transform(mul(H, move(yaw * .95, 0)));
    c.disc(228, 83, 9, 0xffd5a278);
    c.disc(226 + v(PX), 84 + v(PY), 5, 0xff292127);
    c.disc(224.6 + v(PX), 82.3 + v(PY), 1.5, 0xfff8e9db);
    double shut = Math.max(Math.max(blink, sleep), v(SLANT) * .4), sl = v(SLANT) * 5, top = 72.5 + shut * 20.5;
    if (shut > .02 || sl > .3) {
      c.poly(a(216, 70, 240, 70, 240, top - sl * .6, 228, top + 1, 216, top + sl), 0xffefdfce);
      if (shut > .55) c.poly(a(216, 88, 227, 92.4, 239, 88.6, 227, 95.4), 0xff8d7468);
    }
    c.restore();
    for (int i = 0; i < WING.length; i++) wing(c, WING[i], B, 0, 0, raise, bend, spread, WINGC[i], true);
    double shout = clamp(v(SHOUT));
    if (shout > .05) {
      c.push(ax(H, 138, 118), ay(H, 138, 118), (v(HR) - v(BR)) * RAD, 1);
      c.alpha *= shout;
      c.line(a(-14, 0, -38, 0), 0xfff7cb4d, 7, true);
      c.line(a(-11, -15, -29, -28), 0xfff7cb4d, 7, true);
      c.line(a(-11, 15, -29, 28), 0xfff7cb4d, 7, true);
      c.pop();
    }
    if (wear != null) {
      c.save();
      c.transform(H);
      wear.draw(c);
      c.restore();
    }
    c.restore();
  }
}
