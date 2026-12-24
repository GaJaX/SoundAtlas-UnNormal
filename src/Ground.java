package app.soundatlas.ruckus;

import static app.soundatlas.kit.U.*;

import app.soundatlas.kit.Pen;
import app.soundatlas.kit.U;

/** 五个场景的地面：黑灰纸片，一层压一层。只有捣乱的东西有颜色。每个场景只画一次，存成位图。 */
final class Ground {
  private static U.Seed R0 = new U.Seed(77);

  static void draw(int scene, Pen c, double W, double H) {
    R0 = new U.Seed(77 + scene);
    switch (scene) {
      case 0: harbor(c, W, H); break;
      case 1: forest(c, W, H); break;
      case 2: cross(c, W, H); break;
      case 3: market(c, W, H); break;
      default: studio(c, W, H);
    }
  }

  private static double[] fit(double W, double H, double[] v) {
    double[] o = new double[v.length];
    for (int i = 0; i < o.length; i++) o[i] = v[i] * (i % 2 == 0 ? W : H);
    return o;
  }

  /** 两条斜路的坐标系里，(u, v) 落在屏幕哪儿 */
  private static double[] skew(double cx, double cy, double... uv) {
    double c1 = Math.cos(-.34), s1 = Math.sin(-.34), c2 = Math.cos(1.28), s2 = Math.sin(1.28), det = c1 * s2 - s1 * c2;
    double[] o = new double[uv.length];
    for (int i = 0; i < o.length; i += 2) {
      o[i] = cx + (uv[i] * s2 - uv[i + 1] * s1) / det;
      o[i + 1] = cy + (c1 * uv[i + 1] - c2 * uv[i]) / det;
    }
    return o;
  }

  /** 一个街角：人行道、台面、四乘四的房顶 */
  private static void corner(Pen c, double cx, double cy, int a, int b, int k, double f, double t) {
    c.slab(skew(cx, cy, 72 * a, 72 * b, 72 * a, 900 * b, 900 * a, 900 * b, 900 * a, 72 * b), f, 20, 5);
    c.slab(skew(cx, cy, 92 * a, 92 * b, 92 * a, 900 * b, 900 * a, 900 * b, 900 * a, 92 * b), t, 12, 3);
    double[] tone = a(0xff3b3c45, 0xff42434d, 0xff363740);
    for (int i = 0; i < 4; i++)
      for (int j = 0; j < 4; j++) {
        double q = 116 + i * 74, r = 116 + j * 74, q2 = q + 56, r2 = r + 56;
        c.slab(skew(cx, cy, q * a, r * b, q * a, r2 * b, q2 * a, r2 * b, q2 * a, r * b), tone[(i + j * 2 + k) % 3], 7, 2);
      }
  }

  /** 刷了漆的山 */
  private static void hill(Pen c, double W, double H, double y, double a, double f, double k) {
    double[] p = new double[24];
    p[0] = -20;
    p[1] = H * .75;
    for (int i = 0; i <= 9; i++) {
      p[2 * i + 2] = i / 9.0 * (W + 40) - 20;
      p[2 * i + 3] = H * (y + a * Math.sin(i * 1.7 + k) + a * .7 * Math.sin(i * 3.1 + k * 2));
    }
    p[22] = W + 20;
    p[23] = H * .75;
    c.slab(p, f, 18, 5);
  }

  /** 山后面撑着的木条 */
  private static void prop(Pen c, double x, double y, double h) {
    c.line(a(x, y, x + 16, y + h), 0xff5c5148, 4, true);
    c.line(a(x + 3, y + h * .55, x + 30, y + h), 0xff4a423b, 3, true);
    c.line(a(x - 4, y + h, x + 36, y + h), 0xff5c5148, 4, true);
  }

  private static void harbor(Pen c, double W, double H) {
    c.ink(0xff0e0e11);
    c.fillRect(0, 0, W, H);
    for (double[][] q1 : new double[][][] {new double[][] {a(-.2, .86, .1, .79, .42, .83, .7, .77, 1.2, .8, 1.2, -.1, -.2, -.1), a(0xff121216)}, new double[][] {a(-.2, .8, .06, .73, .3, .76, .62, .7, 1.2, .73, 1.2, -.1, -.2, -.1), a(0xff16161a)}, new double[][] {a(-.2, .72, .1, .67, .4, .7, .75, .63, 1.2, .66, 1.2, -.1, -.2, -.1), a(0xff1a1a1f)}}) {
      c.paper(fit(W, H, q1[0]), q1[1][0]);
    }
    c.slab(fit(W, H, a(-.1, .3, .22, .27, 1.1, .21, 1.1, .56, .74, .585, .77, .8, .3, .83, .27, .615, -.1, .64)), 0xff26262c, 22, 6);
    c.save();
    c.beginPath();
    double[] q = fit(W, H, a(-.1, .3, .22, .27, 1.1, .21, 1.1, .56, .74, .585, .77, .8, .3, .83, .27, .615, -.1, .64));
    c.moveTo(q[0], q[1]);
    for (int i = 2; i < q.length; i += 2) {
      c.lineTo(q[i], q[i + 1]);
    }
    c.clip();
    for (int i = 0; i < 40; i++) {
      double y = H * (.2 + i * .0245);
      c.line(a(-20, y + 24, W + 20, y - 26), i % 3 != 0 ? 0xff1f1f25 : 0xff1b1b20, 1.6);
    }
    for (int i = 0; i < 46; i++) {
      double y = H * (.21 + R0.next() * .6);
      double x = R0.next() * W;
      c.line(a(x, y, x + 1, y + 17), 0xff1d1d22, 1.4);
    }
    c.restore();
    c.slab(fit(W, H, a(-.1, .12, .3, .145, .55, .1, 1.1, .13, 1.1, .25, .22, .305, -.1, .33)), 0xff303037, 18, 5);
    c.slab(fit(W, H, a(-.1, 0, .4, .05, 1.1, -.02, 1.1, .1, .6, .115, .3, .1, -.1, .09)), 0xff393a42, 18, 5);
    for (double[] q2 : new double[][] {a(.33, .8), a(.72, .775), a(.06, .615)}) {
      double x = q2[0];
      double y = q2[1];
      c.push(x * W, y * H, 0, 1);
      {
        c.shadowOf(13, .4);
        c.poly(a(-8, 0, -7, -13, 7, -13, 8, 0), 0xff4b4b55);
        c.poly(a(-10, -12, -8, -19, 8, -19, 10, -12), 0xff63636f);
        c.poly(a(0, 0, 0, -13, 7, -13, 8, 0), 0xff3c3c45);
      }
      c.pop();
    }
  }

  private static void forest(Pen c, double W, double H) {
    c.ink(0xff131514);
    c.fillRect(0, 0, W, H);
    double cx = W * .5;
    double cy = H * .6;
    double[] tone = a(0xff181b1a, 0xff1c201e, 0xff202523, 0xff252a28, 0xff2a302d, 0xff303733, 0xff363e3a, 0xff3d4641, 0xff454f49);
    for (int i = 0; i < 17; i++) {
      double r = Math.pow(1 - i / 17.0, 1.12) * H * .74 + 12;
      double[] a = new double[52];
      for (int k = 0; k < 26; k++) {
        double q = k / 26.0 * TAU;
        double w = 1 + .055 * Math.sin(q * 3 + i * .35) + .03 * Math.sin(q * 7 + i) + .05 * Math.cos(q - 1);
        a[2 * k] = cx + Math.cos(q) * r * w;
        a[2 * k + 1] = cy + Math.sin(q) * r * w * .94;
      }
      c.paper(a, tone[(int) (Math.min(8, Math.floor(i / 17.0 * 9.4)))], i % 3 != 0 ? 5 : 13, i % 3 != 0 ? 1 : 3, .5);
    }
    c.line(a(cx + 16, cy - 8, cx + 92, cy - 60, cx + 150, cy - 74, cx + 260, cy - 150), 0xff141716, 3);
    c.line(a(cx - 20, cy + 14, cx - 70, cy + 64, cx - 128, cy + 84), 0xff171a19, 2.4);
  }

  private static void cross(Pen c, double W, double H) {
    c.ink(0xff17181c);
    c.fillRect(0, 0, W, H);
    c.save();
    c.translate(W * .5, H * .575);
    for (double[] q3 : new double[][] {a(-.34, 1), a(1.28, 1)}) {
      double r = q3[0];
      double w = q3[1];
      c.save();
      c.rotate(r);
      c.ink(0xff1e1f24);
      c.fillRect(-60, -H, 120, H * 2);
      c.dash(18, 16);
      c.line(a(0, -H, 0, H), 0xff3a3b43, 2, true);
      c.dash();
      c.restore();
    }
    for (double[] q4 : new double[][] {a(-.34, -1), a(-.34, 1), a(1.28, -1), a(1.28, 1)}) {
      double r = q4[0];
      double s = q4[1];
      c.save();
      c.rotate(r);
      c.ink(0xff43444d);
      for (int i = -3; i <= 3; i++) {
        c.fillRect(i * 16 - 5, s * 88 - 15, 10, 30);
      }
      c.restore();
    }
    c.restore();
    double cx = W * .5;
    double cy = H * .575;
    corner(c, cx, cy, 1, 1, 0, 0xff26272d, 0xff2e2f37);
    corner(c, cx, cy, -1, 1, 1, 0xff26272d, 0xff2c2d35);
    corner(c, cx, cy, 1, -1, 2, 0xff26272d, 0xff30313a);
    corner(c, cx, cy, -1, -1, 3, 0xff26272d, 0xff2e2f37);
  }

  private static void market(Pen c, double W, double H) {
    c.ink(0xff18181c);
    c.fillRect(0, 0, W, H);
    for (int i = -1; i < 14; i++) {
      for (int j = -2; j < 30; j++) {
        c.ink(a(0xff1b1b20, 0xff1e1e23, 0xff1c1c21)[(i * 3 + j * 5 + 30) % 3]);
        c.fillRect(i * 34 + j % 2 * 17, j * 30, 32.6, 28.6);
      }
    }
    for (double[] q5 : new double[][] {a(-20, 0, W + 40, 178, 0xff2a2a31), a(-30, H * .335, 92, H * .17, 0xff25252b), a(W - 60, H * .36, 100, H * .17, 0xff27272d), a(-20, H * .72, 120, 120, 0xff24242a), a(W - 96, H * .7, 130, 130, 0xff26262c)}) {
      double x = q5[0];
      double y = q5[1];
      double w = q5[2];
      double h = q5[3];
      double f = q5[4];
      c.slab(a(x, y, x + w, y - 5, x + w + 3, y + h, x - 3, y + h + 4), f, 18, 6);
      for (int i = 0; i < w / 26; i += 2) {
        c.ink(rgb(255, 255, 255, .032));
        c.fillRect(x + i * 26, y, 26, h);
      }
    }
    for (int i = 0; i < 26; i++) {
      c.push(R0.next() * W, H * (.25 + R0.next() * .58), R0.next() * 6, .6 + R0.next() * .5);
      {
        c.poly(a(-6, 0, -2, -3, 6, -1, 3, 3), a(0xff2f3a33, 0xff33302f, 0xff38413a)[i % 3]);
      }
      c.pop();
    }
  }

  private static void studio(Pen c, double W, double H) {
    c.wash(0, 0, W, H, a(0, .7, 1), a(0xff26272d, 0xff17171b, 0xff17171b));
    hill(c, W, H, .25, .028, 0xff2f3037, .4);
    hill(c, W, H, .32, .034, 0xff383940, 2);
    c.slab(a(-10, H * .455, W + 10, H * .435, W + 10, H * 1.02, -10, H * 1.02), 0xff1d1d22, 22, -4);
    hill(c, W, H, .4, .02, 0xff42434b, 4.2);
    c.ink(0xff1d1d22);
    c.fillRect(-10, H * .47, W + 20, H);
    prop(c, W * .08, H * .425, H * .05);
    prop(c, W * .5, H * .41, H * .065);
    prop(c, W * .84, H * .415, H * .06);
    for (int i = 0; i < 12; i++) {
      c.line(a(-10, H * (.49 + i * .036), W + 10, H * (.482 + i * .037)), 0xff19191d, 1.5);
    }
    for (double[] q6 : new double[][] {a(.3, .62), a(.68, .69), a(.5, .79)}) {
      double x = q6[0];
      double y = q6[1];
      c.line(a(x * W - 8, y * H - 5, x * W + 8, y * H + 5), 0xff4c4a50, 4, true);
      c.line(a(x * W + 8, y * H - 5, x * W - 8, y * H + 5), 0xff4c4a50, 4, true);
    }
    c.beginPath();
    c.ellipse(W * .5, H * .9, W * .62, 70, 0, Math.PI * 1.05, Math.PI * 1.95);
    c.pen(0xff33333a);
    c.width(4);
    c.stroke();
    c.beginPath();
    c.ellipse(W * .5, H * .92, W * .62, 70, 0, Math.PI * 1.05, Math.PI * 1.95);
    c.stroke();
  }
}
