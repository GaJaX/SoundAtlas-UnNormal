package app.soundatlas.ruckus;

import static app.soundatlas.kit.U.*;

import app.soundatlas.kit.Pen;

/** 道具。都以脚下为原点往上画，颜色是平的：一块亮面，一块暗面。 */
final class Props {
  static double[] cat(double[]... v) {
    int n = 0;
    for (double[] q : v) n += q.length;
    double[] o = new double[n];
    n = 0;
    for (double[] q : v) { System.arraycopy(q, 0, o, n, q.length); n += q.length; }
    return o;
  }

  /** 葱叶一根 */
  private static void blade(Pen c, double L, double bend, double x, double r, double col) {
    c.push(x, -L * .36, r + bend, 1);
    c.poly(a(-2.2, 0, -2.8, -L * .4, 0, -L * .68, 2.2, -L * .36, 2.2, 0), col);
    c.pop();
  }

  private static void wheel(Pen c, double x, double r, double turn) {
    c.disc(x, -r, r, 0xff26262c);
    c.disc(x, -r, r * .56, 0xff8b8a94);
    c.push(x, -r, turn, 1);
    c.line(a(-r * .5, 0, r * .5, 0), 0xff4b4a54, 1.6);
    c.line(a(0, -r * .5, 0, r * .5), 0xff4b4a54, 1.6);
    c.pop();
  }

  /** 场记板上那根杆 */
  private static void bar(Pen c, double r) {
    c.push(-22, -26, r, 1);
    c.poly(a(0, 0, 44, 0, 44, -7, 0, -7), 0xfff4eee8);
    for (int i = 0; i < 4; i++) c.poly(a(3 + i * 11, 0, 9 + i * 11, 0, 5 + i * 11, -7, -1 + i * 11, -7), 0xff2a2a30);
    c.pop();
  }

  static void fry(Pen c, double L, double col) {
    double[] f = new double[][] {a(0xfff7cb4d, 0xffdfa534), a(0xffffdb70, 0xffeab43e), a(0xffeebc42, 0xffcf952c)}[(int) (col % 3)];
    c.poly(a(-3.6, 0, -3.6, -L, .6, -L - 1.6, .6, 0), f[0]);
    c.poly(a(.6, 0, .6, -L - 1.6, 3.8, -L, 3.8, 0), f[1]);
  }

  static void fries(Pen c, int n, double shake) {
    c.shadowOf(38);
    c.poly(a(-29, -50, -20, -60, 20, -60, 29, -50, 22, -30, -22, -30), 0xff8b2720);
    for (int i = 0; i < 18; i++) {
      if (i >= n) {
        break;
      }
      double j = i * 7 % 18;
      double u = j % 9 / 8 - .5;
      boolean back = j > 8;
      c.push(u * 44, back ? -36 : -30, u * .62 + Math.sin(i * 5) * .1 + shake * Math.sin(i * 3) * .1, 1);
      {
        fry(c, 32 + i * 13 % 17 - Math.abs(u) * 14, i);
      }
      c.pop();
    }
    c.poly(a(-29, -50, -12, -42, 12, -42, 29, -50, 21, 0, -21, 0), 0xffdb4a3e);
    c.poly(a(6, -42, 12, -42, 29, -50, 21, 0, 4, 0), 0xffb93930);
    c.poly(a(-29, -50, -12, -42, -14, -30, -25, -28), 0xffef6a59);
    if (n <= 0) {
      c.line(a(-9, -16, -4, -20, 4, -20, 9, -16), 0xff7f221c, 3);
    }
  }

  static void saw(Pen c, double t, double hot) {
    double j = hot * 2;
    c.translate(Math.sin(t * 71) * j, Math.sin(t * 83) * j);
    c.shadowOf(34, .3);
    c.poly(a(-52, -24, 4, -27, 4, -12, -50, -13, -57, -18), 0xffb9bcc4);
    c.poly(a(-52, -18.5, 4, -19.5, 4, -12, -50, -13, -57, -18), 0xff8c9099);
    for (int i = 0; i < 9; i++) {
      double u = (i / 9.0 + (hot > .05 ? t * 5 : 0)) % 1 * 54;
      c.poly(a(-51 + u, -25, -48 + u, -28.5, -46 + u, -25), 0xffe9ebee);
      c.poly(a(0 - u, -12, -3 - u, -8.8, -5 - u, -12), 0xffd0d3d9);
    }
    c.poly(a(-2, -33, 24, -36, 37, -28, 38, -6, 6, -2, -2, -8), 0xffec7a3c);
    c.poly(a(24, -36, 37, -28, 38, -6, 22, -4), 0xffc65a27);
    c.poly(a(2, -33, 6, -44, 26, -47, 31, -36, 26, -35, 22, -41, 10, -39, 8, -33), 0xff2b2b31);
    c.poly(a(36, -26, 49, -25, 52, -12, 38, -8, 38, -12, 46, -14, 44, -20, 37, -20), 0xff34343b);
    c.disc(14, -18, 6.4, 0xff3a2a22);
    c.disc(14, -18, 2.6, 0xffd8a071);
  }

  static void tree(Pen c, double sway, double crack, boolean card, double sweat, double face, double look, double gulp) {
    c.shadowOf(34);
    c.poly(a(-10, 0, -8, -44, 8, -44, 11, 0), 0xff7a5e4c);
    c.poly(a(1, 0, 1, -44, 8, -44, 11, 0), 0xff5d4638);
    if (gulp > .02 && gulp < .98) {
      double y = -34 + (1 - gulp) * 30;
      c.beginPath();
      c.ellipse(0, y, 12.5, 6.5, 0, 0, TAU);
      c.ink(0xff7a5e4c);
      c.fill();
      c.beginPath();
      c.ellipse(5, y, 7.5, 6.5, 0, 0, TAU);
      c.ink(0xff5d4638);
      c.fill();
    }
    if (crack > 0) {
      c.alpha *= clamp(crack * 2);
      c.poly(a(-11, -13, -3, -16 - crack * 3, 1, -12, 10, -17, 3, -9 + crack * 3, -3, -12), 0xff1a1512);
      c.alpha /= clamp(crack * 2);
    }
    c.push(0, -34, sway, 1);
    {
      c.poly(a(-40, -6, -30, -24, -22, -22, -30, -40, -18, -40, -22, -58, -10, -56, 0, -82, 10, -56, 22, -58, 18, -40, 30, -40, 22, -22, 30, -24, 40, -6), 0xff4c8a5c);
      c.poly(a(0, -82, 10, -56, 22, -58, 18, -40, 30, -40, 22, -22, 30, -24, 40, -6, 2, -6), 0xff35694a);
      c.poly(a(-30, -24, -22, -22, -6, -20, -26, -12), 0xff66a673);
      c.poly(a(-18, -40, -8, -42, -14, -30), 0xff66a673);
      for (double s : a(-8, 7)) {
        if (Math.abs(look) > .2) {
          c.disc(s, -24, 4.3, 0xffe9f1e6);
        }
        c.disc(s + look, -24, 2.6, 0xff16241b);
      }
      if (face > .5) {
        c.beginPath();
        c.ellipse(0, -15, 3.4, 4.6, 0, 0, TAU);
        c.ink(0xff16241b);
        c.fill();
      } else {
        c.line(a(-4, -15, 0, -16.4, 4, -15), 0xff16241b, 1.8);
      }
      if (sweat > 0) {
        c.alpha *= sweat;
        c.poly(a(17, -34, 20, -28, 17, -25.5, 14, -28), 0xffa8d4ee);
        c.alpha /= sweat;
      }
    }
    c.pop();
    if (card) {
      c.line(a(-11, -42, 0, -26, 12, -42), 0xffe4574a, 2.4);
      c.push(0, -26, sway * -1.6, 1);
      {
        c.poly(a(-9, 0, 9, 0, 9, 22, -9, 22), 0xfff4eee8);
        c.poly(a(-9, 0, 9, 0, 9, 5, -9, 5), 0xff4f79b8);
        c.poly(a(-5.5, 17, -3.8, 10, 0, 7, 3.8, 10, 5.5, 17), 0xff4c8a5c);
        c.line(a(-5, 19.4, 5, 19.4), 0xffb9b0ae, 1.4);
      }
      c.pop();
    }
  }

  static void carton(Pen c) {
    c.poly(a(-16, 0, -16, -17, 9, -19, 9, -1), 0xffc69a68);
    c.poly(a(9, -1, 9, -19, 18, -15, 18, 2), 0xff9d7748);
    c.poly(a(-16, -17, -8, -23, 17, -23, 9, -19), 0xff7d5d38);
    c.push(-4, -18, -.2, 1);
    {
      c.poly(a(-3, 0, 3, 0, 2, -5, -2, -5), 0xffe4574a);
      c.poly(a(0, -5, -5, -13, 0, -11, 4, -15, 2, -5), 0xff66a673);
    }
    c.pop();
    c.poly(a(4, -19, 6, -31, 12, -30, 11, -19), 0xfff4eee8);
  }

  static void stump(Pen c, boolean card) {
    c.shadowOf(28);
    c.poly(a(-22, 0, -17, -8, -16, -26, 17, -26, 18, -8, 24, 0), 0xff6d5343);
    c.poly(a(3, 0, 3, -26, 17, -26, 18, -8, 24, 0), 0xff533e32);
    c.ink(0xffd8ae7d);
    c.beginPath();
    c.ellipse(.5, -26, 17, 6.6, 0, 0, TAU);
    c.fill();
    c.pen(0xffb1865a);
    c.width(1.3);
    for (double r : a(12, 7.6, 3.4)) {
      c.beginPath();
      c.ellipse(.5, -26, r, r * .39, 0, 0, TAU);
      c.stroke();
    }
    if (card) {
      c.line(a(-13, -28, -9, -14, -4, -28), 0xffe4574a, 2);
      c.poly(a(-15, -15, -3, -14, -4, 1, -16, 0), 0xfff4eee8);
      c.poly(a(-15, -15, -3, -14, -3.3, -10, -15.3, -11), 0xff4f79b8);
    }
  }

  static void plant(Pen c, double fear, double t) {
    double q = Math.sin(t * 48) * fear * 2.2;
    c.translate(q, 0);
    c.shadowOf(20);
    for (double[] q7 : new double[][] {a(-1.05, 30, 0), a(1.02, 29, 1), a(-.5, 38, 1), a(.52, 37, 0), a(.02, 43, 2)}) {
      double a = q7[0];
      double L = q7[1];
      double f = q7[2];
      c.push(0, -26, a + Math.sin(t * 1.4 + a * 3) * .05 + q * .03 - fear * a * .35, 1);
      {
        c.poly(a(0, 0, -7, -L * .5, 0, -L), a(0xff5fa06d, 0xff4c8a5c, 0xff79b984)[(int) (f)]);
        c.poly(a(0, 0, 7, -L * .5, 0, -L), a(0xff3f7a50, 0xff35694a, 0xff5a9a68)[(int) (f)]);
      }
      c.pop();
    }
    c.poly(a(-17, -28, 17, -28, 13, 0, -13, 0), 0xffd27a52);
    c.poly(a(3, -28, 17, -28, 13, 0, 2, 0), 0xffae5d3a);
    c.poly(a(-19, -31, 19, -31, 18, -24, -18, -24), 0xffe59167);
    double r = 2.3 + fear * 1.6;
    for (double s : a(-1, 1)) {
      c.disc(s * 6, -14, r + 1.7, 0xfffbf3ea);
      c.disc(s * 6 + (fear != 0 ? 0 : Math.sin(t * .7) * 1.4), -14, r * .72, 0xff241a17);
    }
    if (fear > .3) {
      c.beginPath();
      c.ellipse(0, -5.6, 2.6, 2.2, 0, 0, TAU);
      c.ink(0xff5a2a1a);
      c.fill();
    } else {
      c.line(a(-2.6, -6, 2.6, -6), 0xff5a2a1a, 1.6);
    }
  }

  static void car(Pen c, double col, String kind, double honk, boolean brake) {
    double L = kind.equals("bus") ? 54 : (kind.equals("truck") ? 48 : 34);
    double w = kind.equals("bus") ? 19 : (kind.equals("truck") ? 18 : 16);
    double d = mixc(col, 0xff000000, .26);
    double l = mixc(col, 0xffffffff, .22);
    if (honk > .05) {
      for (double s : a(-1, 1)) {
        c.glow(s * (w - 5), -L + 2, 26, 0xffffeec2, honk * .5);
      }
    }
    c.slab(a(-w + 3, -L, w - 3, -L, w, -L + 8, w, L - 5, w - 3, L, -w + 3, L, -w, L - 5, -w, -L + 8), col, 8, 3);
    c.poly(a(0, -L, w - 3, -L, w, -L + 8, w, L - 5, w - 3, L, 0, L), d);
    if (kind.equals("truck")) {
      c.poly(a(-w + 2, -L + 25, w - 2, -L + 25, w - 2, L - 2, -w + 2, L - 2), 0xffd9d2cd);
      c.poly(a(0, -L + 25, w - 2, -L + 25, w - 2, L - 2, 0, L - 2), 0xffb8b0ad);
      c.poly(a(-w + 3.5, -L + 8, w - 3.5, -L + 8, w - 5, -L + 17, -w + 5, -L + 17), 0xff26313d);
    } else {
      c.poly(a(-w + 3, -L * .42, w - 3, -L * .42, w - 5, -L * .16, -w + 5, -L * .16), 0xff26313d);
      c.poly(a(-w + 5, -L * .16, w - 5, -L * .16, w - 5, L * .5, -w + 5, L * .5), l);
      c.poly(a(-w + 5, L * .5, w - 5, L * .5, w - 3.5, L * .7, -w + 3.5, L * .7), 0xff26313d);
      if (kind.equals("bus")) {
        for (int i = 0; i < 3; i++) {
          c.poly(a(-5, -L * .02 + i * 11, 5, -L * .02 + i * 11, 5, 6 - L * .02 + i * 11, -5, 6 - L * .02 + i * 11), d);
        }
      }
    }
    if (kind.equals("taxi")) {
      c.poly(a(-8, -4, 8, -4, 8, 3, -8, 3), 0xff2a2410);
      c.poly(a(-6, -2.6, 6, -2.6, 6, 1.6, -6, 1.6), 0xfffff2c0);
      for (int i = 0; i < 6; i++) {
        c.ink(i % 2 != 0 ? 0xffffffff : 0xff1f1a0a);
        c.fillRect(-w, -8 + i * 5, 2.6, 5);
        c.fillRect(w - 2.6, -8 + i * 5, 2.6, 5);
      }
    }
    for (double s : a(-1, 1)) {
      c.poly(a(s * (w - 3) - 3, -L + 1, s * (w - 3) + 2, -L + 1, s * (w - 3) + 2, -L + 5, s * (w - 3) - 3, -L + 5), honk > .05 ? 0xfffff6d8 : 0xffd6cba8);
      c.poly(a(s * (w - 4) - 3, L - 4, s * (w - 4) + 2, L - 4, s * (w - 4) + 2, L - .6, s * (w - 4) - 3, L - .6), brake ? 0xffff5a48 : 0xff7d2a24);
      if (brake) {
        c.glow(s * (w - 4), L, 15, 0xffff5a48, .4);
      }
    }
  }

  static void arm(Pen c, double t, boolean on, double s) {
    double beat = Math.max(0, Math.sin(t * (on ? 19 : 11))) * (Math.sin(t * 1.3) > -.3 ? 1 : 0);
    c.poly(a(s * 12, -3, s * 22, -1, s * 22, 4, s * 12, 3), 0xff4b5d86);
    c.push(s * 21, 1.5, s * (.25 - beat * .5), 1);
    {
      c.poly(a(0, -2.6, s * 7, -2.2, s * 7, 2.4, 0, 2.6), 0xffe2ad86);
      for (int i = 0; i < 3; i++) {
        c.poly(a(s * 6, -2.2 + i * 1.7, s * 10.5, -2 + i * 1.7, s * 10.5, -.9 + i * 1.7, s * 6, -.8 + i * 1.7), 0xffeec09c);
      }
    }
    c.pop();
  }

  static void light(Pen c, int go) {
    c.shadowOf(15);
    c.poly(a(-3.4, 0, -2.6, -44, 2.6, -44, 3.4, 0), 0xff4a4b55);
    c.poly(a(-13, -42, 13, -42, 13, -96, -13, -96), 0xfff0b93a);
    c.poly(a(2, -42, 13, -42, 13, -96, 2, -96), 0xffcc952a);
    double[][] arr9 = new double[][] {a(0xffff5a48, 0xff5a221d), a(0xffffd45c, 0xff5b4a1d), a(0xff5fe08a, 0xff1f4a31)};
    for (int i = 0; i < arr9.length; i++) {
      double[] q8 = arr9[i];
      double a = q8[0];
      double b = q8[1];
      boolean lit = i == go;
      double y = -86 + i * 17;
      if (lit) {
        c.glow(0, y, 32, a, .6);
      }
      c.disc(0, y, 6.6, lit ? a : b);
      if (lit) {
        c.disc(-1.8, y - 2, 1.9, 0xaaffffff);
      }
    }
  }

  static void bubble(Pen c, String text, double k) {
    c.scale(k, k);
    c.font(700, 17);
    double w = c.measure(text) / 2 + 11;
    c.slab(a(-w, -34, w, -36, w + 3, -8, 8, -7, -2, 3, -3, -7, -w - 2, -6), 0xfff4eee8, 8, 3);
    c.ink(0xff1b181b);
    c.fillText(text, 0, -20.6);
  }

  static void scallion(Pen c, double L, double bend) {
    blade(c, L, bend, -1.8, -.26, 0xff4f9a55);
    blade(c, L, bend, 2, .3, 0xff3f8547);
    blade(c, L, bend, 0, .02, 0xff6cb863);
    c.poly(a(-3, 0, -2.4, -L * .4, 2.4, -L * .4, 3, 0), 0xffeef0dc);
    c.poly(a(.4, 0, .4, -L * .4, 2.4, -L * .4, 3, 0), 0xffcdd8b4);
    c.beginPath();
    c.ellipse(0, -1.4, 4, 3.4, 0, 0, TAU);
    c.ink(0xfff8f7ec);
    c.fill();
    c.line(a(-2, 1.4, -3.4, 5.4), 0xffdfd9c4, 1);
    c.line(a(0, 2, .4, 6), 0xffdfd9c4, 1);
    c.line(a(2, 1.4, 3.6, 5), 0xffdfd9c4, 1);
  }

  static void bag(Pen c, int n, double k) {
    c.shadowOf(38);
    int m = Math.min(n, 26);
    for (int i = 0; i < m; i++) {
      double u = i * 11 % 26 / 25.0 - .5;
      c.push(u * 42, -36, u * 1.5 + Math.sin(i * 7) * .16 + k * Math.sin(i) * .1, 1);
      {
        scallion(c, 50 + i * 17 % 22, u * .3);
      }
      c.pop();
    }
    c.line(a(-15, -46, -13, -68, 13, -68, 15, -46), 0xffd8463c, 4);
    c.poly(a(-32, -48, 32, -48, 28, 0, -28, 0), 0xfff2ece6);
    c.save();
    c.beginPath();
    c.moveTo(-32, -48);
    c.lineTo(32, -48);
    c.lineTo(28, 0);
    c.lineTo(-28, 0);
    c.closePath();
    c.clip();
    for (int i = 0; i < 6; i++) {
      c.ink(i % 2 != 0 ? 0xff3f6fb5 : 0xffd8463c);
      c.alpha = .82;
      c.fillRect(-32 + i * 11.6, -48, 5, 48);
    }
    c.alpha = .55;
    for (int i = 0; i < 4; i++) {
      c.ink(i % 2 != 0 ? 0xffd8463c : 0xff3f6fb5);
      c.fillRect(-32, -44 + i * 12, 64, 4.4);
    }
    c.alpha = .16;
    c.ink(0xff000000);
    c.fillRect(8, -48, 30, 48);
    c.restore();
  }

  static void stall(Pen c, int kind, double hot) {
    c.shadowOf(42);
    double[] a = kind != 0 ? a(0xff4f9a55, 0xfff2ece6) : a(0xffe0554a, 0xfff2ece6);
    c.line(a(-36, 0, -36, -58), 0xff6d6a74, 3, true);
    c.line(a(36, 0, 36, -58), 0xff565460, 3, true);
    c.poly(a(-40, -26, 40, -26, 37, 0, -37, 0), 0xff8a6446);
    c.poly(a(2, -26, 40, -26, 37, 0, 2, 0), 0xff6c4c34);
    for (int i = 0; i < 9; i++) {
      double x = -33 + i * 8.2;
      if (kind != 0) {
        c.poly(a(x - 5, -26, x - 3, -34, x + 2, -35.5, x + 6, -28, x + 5, -25), i % 2 != 0 ? 0xff8fc97a : 0xff6cb863);
      } else {
        c.disc(x, -29.5, 5, i % 2 != 0 ? 0xffe8604c : 0xffd1483a);
        c.disc(x, -33.4, 1.4, 0xff4f9a55);
      }
    }
    if (kind != 0) {
      c.line(a(0, -58, 0, -50), 0xff3a3a42, 1.6);
      c.poly(a(-11, -41, -5, -51, 5, -51, 11, -41), 0xffe0453a);
      c.glow(0, -38, 26, 0xffffd890, .5);
    }
    double s = 1 + hot * .06;
    c.push(0, -58, Math.sin(hot * 9) * .02, s);
    {
      for (int i = 0; i < 6; i++) {
        double x = -45 + i * 15;
        c.poly(a(x + 4, -20, x + 17, -20, x + 15, 0, x, 0), a[i % 2]);
        c.beginPath();
        c.ellipse(x + 7.5, 0, 7.5, 5.4, 0, 0, Math.PI);
        c.ink(mixc(a[i % 2], 0xff000000, .16));
        c.fill();
      }
    }
    c.pop();
  }

  static void crowd(Pen c, double t, double hot) {
    c.shadowOf(40);
    double[][] h = new double[][] {a(-26, -4, 0xff3f6fb5, 0xff2a2326), a(22, -5, 0xff8d5a86, 0xff8e8a90), a(-4, -8, 0xffd98a4c, 0xff2f2624), a(-16, 4, 0xff5f8a62, 0xff4a3a30), a(12, 5, 0xffc75348, 0xff27242a), a(32, 5, 0xff4e8a93, 0xffd8cfc8)};
    for (int i = 0; i < h.length; i++) {
      double[] q10 = h[i];
      double x = q10[0];
      double y = q10[1];
      double a = q10[2];
      double b = q10[3];
      c.push(x, y - Math.abs(Math.sin(t * 7 + i)) * hot * 5, 0, 1);
      {
        c.poly(a(-12, 0, -11, -14, -5, -19, 5, -19, 11, -14, 12, 0), a);
        c.poly(a(1, 0, 1, -19, 5, -19, 11, -14, 12, 0), mixc(a, 0xff000000, .2));
        c.disc(0, -26, 8, b);
        c.poly(a(0, -34, 6, -31.5, 8, -26, 5.6, -20.4, 0, -18), mixc(b, 0xff000000, .25));
      }
      c.pop();
    }
  }

  static void trike(Pen c, double t, double go) {
    c.shadowOf(42);
    c.push(0, Math.sin(t * 34) * go * 1.2, 0, 1);
    {
      c.poly(a(-2, -13, 40, -13, 42, -34, -4, -34), 0xff4f79b8);
      c.poly(a(20, -13, 40, -13, 42, -34, 20, -34), 0xff3a5f97);
      for (int i = 0; i < 5; i++) {
        c.poly(a(2 + i * 8, -34, 4 + i * 8, -44 - i % 2 * 4, 9 + i * 8, -43, 10 + i * 8, -34), i % 2 != 0 ? 0xff8fc97a : 0xff6cb863);
      }
      c.line(a(-4, -16, -30, -18, -34, -42), 0xffc9c4c8, 3);
      c.line(a(-40, -44, -27, -41), 0xff2b2b31, 4);
      c.poly(a(-20, -24, -6, -26, -6, -21, -20, -19), 0xff2b2b31);
      c.poly(a(-22, -24, -10, -26, -9, -46, -20, -47), 0xffe59167);
      c.disc(-16, -53, 7, 0xffcaa27f);
      c.poly(a(-25, -54, -21, -61, -11, -61, -7, -54), 0xffe8d59c);
      c.line(a(-18, -42, -32, -41), 0xffcaa27f, 4);
    }
    c.pop();
    wheel(c, -34, 10, go * t * 9);
    wheel(c, 8, 10, go * t * 9);
    wheel(c, 33, 10, go * t * 9);
  }

  static void crates(Pen c, double t, double hot) {
    c.shadowOf(34);
    double[][] arr13 = new double[][] {a(0xffd8463c, 0, 0), a(0xff3f6fb5, 3, 1), a(0xff4f9a55, -2, 2)};
    for (int i11 = 0; i11 < arr13.length; i11++) {
      double[] q12 = arr13[i11];
      double col = q12[0];
      double x = q12[1];
      double i = q12[2];
      c.push(x + Math.sin(t * 9 + i) * hot * i * 2, -i * 17, Math.sin(t * 8 + i) * hot * .03 * i, 1);
      {
        c.poly(a(-25, 0, -26, -16, 26, -16, 25, 0), col);
        c.poly(a(4, 0, 4, -16, 26, -16, 25, 0), mixc(col, 0xff000000, .2));
        for (int k = 0; k < 4; k++) {
          c.poly(a(-21 + k * 12, -4, -21 + k * 12, -11, -13 + k * 12, -11, -13 + k * 12, -4), mixc(col, 0xff000000, .5));
        }
      }
      c.pop();
    }
    c.push(36, 0, .16 + Math.sin(t * 6) * hot * .3, 1);
    {
      c.line(a(0, -8, 0, -62), 0xffc69a68, 3.4);
      c.poly(a(-5, -16, 5, -16, 11, 1, -11, 1), 0xffe8d59c);
      c.poly(a(1, -16, 5, -16, 11, 1, 1, 1), 0xffc9b06c);
    }
    c.pop();
  }

  static void fan(Pen c, double t, double hot) {
    c.shadowOf(26);
    c.line(a(-17, 0, 0, -26, 17, 0), 0xff4b4b55, 4);
    c.line(a(0, 0, 0, -30), 0xff6a6a76, 4);
    c.push(0, -52, 0, 1);
    {
      c.disc(0, 0, 29, 0xff23242a);
      c.push(0, 0, t * (1.4 + hot * 26), 1);
      {
        for (int i = 0; i < 3; i++) {
          c.push(0, 0, i * TAU / 3, 1);
          {
            c.poly(a(0, 0, 6, -10, 14, -23, 2, -25, -5, -12), hot > .3 ? 0xaa8fb6cf : 0xff7ea6bf);
          }
          c.pop();
        }
      }
      c.pop();
      c.pen(0xffa4a4b0);
      c.width(2.6);
      c.beginPath();
      c.arc(0, 0, 29, 0, TAU);
      c.stroke();
      c.width(1.1);
      for (double r : a(21, 13)) {
        c.beginPath();
        c.arc(0, 0, r, 0, TAU);
        c.stroke();
      }
      for (int i = 0; i < 8; i++) {
        c.line(a(Math.cos(i * TAU / 8) * 6, Math.sin(i * TAU / 8) * 6, Math.cos(i * TAU / 8) * 29, Math.sin(i * TAU / 8) * 29), 0xffa4a4b0, 1.1);
      }
      c.disc(0, 0, 5.4, 0xffe0554a);
    }
    c.pop();
  }

  static void tin(Pen c, double t, double hot) {
    c.shadowOf(34);
    c.line(a(-32, 0, -28, -84), 0xff5c5148, 4, true);
    c.line(a(32, 0, 28, -84), 0xff4a423b, 4, true);
    c.line(a(-34, -84, 34, -84), 0xff5c5148, 5, true);
    c.line(a(-16, -84, -16, -74), 0xff8b8a94, 1.5);
    c.line(a(16, -84, 16, -74), 0xff8b8a94, 1.5);
    int n = 8;
    double[][] L = new double[n + 1][], Rr = new double[n + 1][];
    for (int i = 0; i <= n; i++) {
      double y = -75 + i * 7.6;
      double w = Math.sin(i * 1.05 + t * 30) * hot * i * 1.35;
      L[i] = a(-22 + w, y);
      Rr[i] = a(22 + w, y);
    }
    for (int i = 0; i < n; i++) {
      c.poly(cat(L[i], Rr[i], Rr[i + 1], L[i + 1]), mixc(0xffaab3c0, i % 2 != 0 ? 0xffdfe6ee : 0xff7f8894, .3 + .3 * Math.sin(i + t * 30 * (hot > .05 ? 1 : 0)) + .15));
    }
    c.poly(cat(L[n], Rr[n], a(Rr[n][0], Rr[n][1] + 3, L[n][0], L[n][1] + 3)), 0xff6b7480);
  }

  static void drum(Pen c, double t, double hot) {
    c.shadowOf(28);
    c.push(0, 0, Math.sin(t * 40) * hot * .04, 1);
    {
      c.poly(a(-22, 0, -22, -50, 22, -50, 22, 0), 0xff4f79b8);
      c.poly(a(5, 0, 5, -50, 22, -50, 22, 0), 0xff3a5f97);
      for (double y : a(-17, -34)) {
        c.poly(a(-23.4, y, 23.4, y, 23.4, y - 3.4, -23.4, y - 3.4), 0xff6b93cd);
      }
      c.ink(0xff12151b);
      c.beginPath();
      c.ellipse(0, -50, 22, 8, 0, 0, TAU);
      c.fill();
      c.pen(0xff6b93cd);
      c.width(3);
      c.stroke();
    }
    c.pop();
    for (int i = 0; i < 3; i++) {
      double p = (t * .8 + i / 3.0) % 1;
      if (hot < .05) {
        break;
      }
      c.pen(rgb(214, 226, 244, (1 - p) * hot));
      c.width(2);
      c.beginPath();
      c.ellipse(0, -54 - p * 40, 14 + p * 20, 5 + p * 7, 0, 0, TAU);
      c.stroke();
    }
  }

  static void dryer(Pen c, double t, double hot) {
    c.shadowOf(22);
    c.line(a(0, 0, 0, -32), 0xff5a5a66, 4);
    c.line(a(-14, 0, 14, 0), 0xff5a5a66, 4);
    c.push(0, -48, Math.sin(t * 36) * hot * .05, 1);
    {
      c.poly(a(4, 8, 16, 6, 21, 34, 11, 36), 0xffc94f7c);
      c.poly(a(-6, -17, 20, -17, 28, -8, 28, 5, 18, 13, -6, 11), 0xffef7ea6);
      c.poly(a(-6, -2, 28, -2, 28, 5, 18, 13, -6, 11), 0xffd8608b);
      c.poly(a(-36, -11, -6, -15, -6, 9, -36, 6), 0xfff49bbb);
      c.poly(a(-36, -2, -6, -2, -6, 9, -36, 6), 0xffd8608b);
      c.poly(a(-41, -13, -35, -13, -35, 8, -41, 8), 0xff2b2b31);
      c.disc(17, -3, 6, 0xff8d2f52);
      if (hot > .06) {
        for (int i = 0; i < 5; i++) {
          double p = (t * 1.9 + i / 5.0) % 1;
          c.line(a(-46 - p * 58, -10 + i * 4.4, -46 - p * 58 - 16, -10 + i * 4.4 + (i - 2) * 2.2), rgb(238, 226, 230, (1 - p) * hot), 2);
        }
      }
    }
    c.pop();
  }

  static void can(Pen c, double t, double hot) {
    c.shadowOf(32);
    c.line(a(-22, 0, -7, -62), 0xffc69a68, 4, true);
    c.line(a(22, 0, 8, -62), 0xff9d7748, 4, true);
    for (double[] q14 : new double[][] {a(-14, 19), a(-29, 15), a(-44, 12)}) {
      double y = q14[0];
      double w = q14[1];
      c.line(a(-w, y, w, y), 0xffb98d5c, 4, true);
    }
    c.poly(a(-13, -62, 14, -62, 14, -66, -13, -66), 0xffd8ab75);
    c.push(6, -66, -.12 - hot * .5, 1);
    {
      c.poly(a(-14, 0, -16, -24, 13, -24, 11, 0), 0xff58a4a0);
      c.poly(a(1, 0, 1, -24, 13, -24, 11, 0), 0xff3f827f);
      c.line(a(11, -5, 23, -12, 20, -24, 10, -22), 0xff3f827f, 3.6);
      c.poly(a(-15, -8, -36, -24, -34, -28, -15, -16), 0xff58a4a0);
      c.poly(a(-41, -21, -34, -31, -31, -28, -37, -19), 0xff7fc4bf);
    }
    c.pop();
    if (hot > .04) {
      for (int i = 0; i < 15; i++) {
        double p = (t * 1.5 + hash1(i)) % 1;
        double x = -40 - hash1(i + 9) * 30;
        double y0 = -74 + hash1(i + 3) * 10;
        c.line(a(x - p * 6, y0 + p * 72, x - p * 6 - 1.4, y0 + p * 72 + 8), rgb(168, 206, 226, (1 - p * .6) * clamp(hot * 1.6)), 1.8);
      }
    }
  }

  static void chair(Pen c, double flip, double t) {
    c.shadowOf(34);
    c.line(a(-22, 0, 20, -30), 0xffc69a68, 4, true);
    c.line(a(22, 0, -20, -30), 0xff9d7748, 4, true);
    c.poly(a(-24, -30, 24, -30, 22, -35, -22, -35), 0xffe4574a);
    c.line(a(-23, -30, -23, -66), 0xffc69a68, 4, true);
    c.line(a(23, -30, 23, -66), 0xff9d7748, 4, true);
    c.poly(a(-25, -48, 25, -48, 25, -66, -25, -66), 0xffe4574a);
    c.poly(a(4, -48, 25, -48, 25, -66, 4, -66), 0xffbf4137);
    c.font(700, 14);
    c.ink(0xfffbeee4);
    c.fillText("你", 0, -56.6);
    c.push(20, -66, .08 + flip * .5 + Math.sin(t * 1.2) * .02, 1);
    {
      c.line(a(0, 26, 0, -34), 0xffd8d2d4, 2.6);
      double u = 1 - flip * 2;
      for (int i = 0; i < 6; i++) {
        double x0 = -42 + i * 14;
        c.poly(a(0, -34 - (20) * u, x0, -34 - (-2 + Math.sin(i / 5.0 * 3)) * u, x0 + 7, -34 - (-6) * u, x0 + 14, -34 - (-2) * u), i % 2 != 0 ? 0xfff7cb4d : 0xffe2a92f);
      }
    }
    c.pop();
  }

  static void clap(Pen c, String n, double snap) {
    c.poly(a(-22, 0, 22, 0, 22, -26, -22, -26), 0xff2a2a30);
    c.font(700, 15);
    c.ink(0xfff4eee8);
    c.fillText(n, 0, -12);
    bar(c, 0);
    c.push(0, -7, 0, 1);
    {
      bar(c, -.42 * (1 - snap));
    }
    c.pop();
  }
}
