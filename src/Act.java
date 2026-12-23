package app.soundatlas.ruckus;

import static app.soundatlas.kit.U.*;

import app.soundatlas.kit.Bird;
import app.soundatlas.kit.Pen;
import app.soundatlas.kit.Spring;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** 一个场景：谁在哪、在干什么、手里拿着什么。声音不归它管，它只看 Stage 演到第几段、谁正响着。 */
abstract class Act {
  static final int[] NONE = {};
  final Show o;
  final Stage s;
  final Show.Spot[] p;
  /** 每样东西大概多宽（半宽） */
  final int[] half;
  /** 中间那位占多大：半宽、往上、往下 */
  final double[] you;

  Act(Show o, int[] half, double... you) {
    this.o = o;
    s = o.stage;
    p = o.spots;
    this.half = half;
    this.you = you;
  }

  static Act of(int n, Show o) {
    switch (n) {
      case 0: return new Fries(o);
      case 1: return new Tree(o);
      case 2: return new Jam(o);
      case 3: return new Leek(o);
      default: return new Film(o);
    }
  }

  /** 引擎演到第 i 段 */
  abstract void phase(int i);

  /** 标题下面那句 */
  abstract String sub();

  /** 往前走 dt，把要画的一件件交给 o.add */
  abstract void list(double dt);

  void tidy() {}

  double youY() { return o.fy(.6) + 34; }

  static double go(double a, double b, double k, double dt) { return lerp(a, b, ease(k, dt)); }

  // ---------- 海港：五只海鸥，一盒薯条 ----------
  static final class Fries extends Act {
    int n = 18, heist = -1, sneak = -1;
    double heistT, sneakT, wait = 1.2, shy, empty, shake, was;
    boolean hit;
    final Spring drop = new Spring(0, 2.4, .5);
    final Bird[] bird = new Bird[5];

    Fries(Show o) {
      super(o, new int[] {30, 30, 30, 30, 28}, 34, 64, 6);
      double[] k = {.25, .225, .24, .23, .2};
      for (int i = 0; i < 5; i++) {
        bird[i] = new Bird(k[i]);
        bird[i].air = new Spring(0, 1.8, .9);
      }
    }

    void phase(int i) {
      if (p[i].gone()) return;
      if (n > 0 && (i == 3 || chance(.35))) { heist = i; heistT = 0; hit = false; }
      if (i == 2) o.knock(p[i].fx(), p[i].fy(), .35);
    }

    String sub() { return n > 0 ? "还剩 " + n + " 根" : "一根没剩"; }

    void tidy() {
      n = 18;
      for (Bird b : bird) { b.hold = null; b.eat = 0; }
    }

    void list(double dt) {
      if (n <= 0 && (empty += dt) > 4.5) { n = 18; empty = 0; drop.v = -o.H * .6; drop.d = 0; o.caption(); }
      drop.step(dt);
      double Y = youY(), X = o.W / 2;
      if (drop.v > -4 && was < -30) o.knock(X, Y, .5);
      was = drop.v < -30 ? drop.v : drop.v > -4 ? 0 : was;
      shake = go(shake, 0, .1, dt);
      // 没开播：总有一只装作路过，蹭过来两步，被看见就抬头望天，再蹭回去。薯条盒往另一边躲
      if (o.live || o.held >= 0 || o.calm) { sneak = -1; wait = 1; }
      else if (sneak >= 0) { if ((sneakT += dt) > 3.4) { sneak = -1; wait = rnd(.5, 1.6); } }
      else if ((wait -= dt) < 0) {
        int i = RNG.nextInt(5);
        if (!p[i].gone()) { sneak = i; sneakT = 0; }
      }
      double se = sneak >= 0 ? smooth(0, 1.2, sneakT) * (1 - smooth(2.3, 3.3, sneakT)) : 0, side = sneak < 0 ? 0 : p[sneak].fx() >= X ? 1 : -1;
      shy = go(shy, -side * se * .1, .12, dt);
      o.add(Y, -1, c -> {
        c.push(X, Y + Math.min(0, drop.v), shy, 1);
        Props.fries(c, n, shake);
        c.pop();
      });
      for (int i = 0; i < 5; i++) one(i, dt, X, Y, se);
    }

    private void one(int i, double dt, double X, double Y, double se) {
      Show.Spot a = p[i];
      Bird b = bird[i];
      if (a.gone()) return;
      boolean fly = o.live || o.held == i, panic = o.held == i, me = sneak == i;
      b.air.to = fly ? 1 : 0;
      b.air.step(dt);
      double x = a.fx(), y = a.fy() + 30, L = a.lv, near = 0, mt = me ? sneakT : 0;
      if (me) { x += (X - x) * .3 * se; y += (Y - 20 - y) * .14 * se; }
      b.walk = go(b.walk, me && (mt < 1.1 || mt > 2.4 && mt < 3.2) ? .7 : 0, .2, dt);
      if (heist == i) {
        heistT += dt / 1.25;
        near = Math.pow(Math.max(0, Math.sin(clamp(heistT) * Math.PI)), 1.4);
        x = lerp(x, X + (x > X ? 34 : -34), near);
        y = lerp(y, Y - 26, near);
        if (!hit && heistT > .5) {
          hit = true;
          if (n > 0) {
            n--;
            shake = 1;
            b.hold = c -> { c.push(0, 0, 1.3, 2.6); Props.fry(c, 17, 1); c.pop(); };
            b.eat = 1.7;
            o.caption();
            if (chance(.5)) o.bit("fry", X, Y - 50, rnd(-90, 90), rnd(-260, -160)).spin(rnd(-7, 7)).floor(Y + rnd(4, 40));
          }
        }
        if (heistT >= 1) heist = -1;
      }
      int dir = x > X ? 1 : -1;
      if (b.dir == 0 || Math.abs(x - X) > 18) b.dir = dir;
      if (b.eat > 0 && (b.eat -= dt) <= 0) { b.eat = 0; b.hold = null; }
      if (fly) {
        b.aim(Bird.SPREAD, 1, Bird.RAISE, near > .3 ? -78 : -50, Bird.AMP, panic ? 74 : 46, Bird.BEND, -6, Bird.TUCK, 1, Bird.TAIL, -14, Bird.BR, near > .3 ? 14 : -8);
        b.hz = panic ? 9.5 : 3.6 + i * .24 + near * 3;
      } else if (b.v(Bird.SPREAD) > .1) {
        b.wings(false);
        b.aim(Bird.BR, 0);
      }
      if (panic) b.aimAt(8, 0, Bird.HR, 26, Bird.HY, -8, Bird.JAW, .9, Bird.SHOUT, 1, Bird.YAW, Math.sin(o.T * 8) > 0 ? 1 : 0);
      else if (b.eat > 0) b.aimAt(9, 0, Bird.JAW, .16 + .2 * Math.max(0, Math.sin(b.eat * 16)), Bird.HR, 14, Bird.HY, -6, Bird.SHOUT, 0);
      else if (me && mt > 1.2 && mt < 2.5) b.aimAt(5, 0, Bird.HR, 20, Bird.HY, -10, Bird.HX, 6, Bird.YAW, 1, Bird.PX, 2, Bird.PY, -3, Bird.JAW, 0, Bird.SHOUT, 0);
      else if (me) b.aimAt(4, 0, Bird.HR, -14, Bird.HY, 14, Bird.HX, -8, Bird.JAW, 0, Bird.SHOUT, 0, Bird.PX, -4, Bird.PY, 1, Bird.YAW, 0);
      else if (L > .06) b.aimAt(9, .8, Bird.HR, 14 + L * 22, Bird.HY, -6 - L * 8, Bird.JAW, .15 + L, Bird.SHOUT, L > .32 ? 1 : 0, Bird.PX, 0);
      else { // 没事干的时候，五只都盯着薯条
        double ang = Math.atan2(y - 60 - (Y - 46), Math.max(30, Math.abs(x - X))) / RAD;
        b.aimAt(3, 0, Bird.HR, clamp(ang * .7, -40, 34), Bird.HY, ang < 0 ? 10 : -4, Bird.JAW, 0, Bird.SHOUT, 0, Bird.PX, -3, Bird.PY, ang > 0 ? -2 : 2, Bird.YAW, 0);
        if (!o.live && chance(dt * .12)) { b.kick(Bird.TAIL, 300); b.blinkNow(); }
      }
      b.step(dt);
      double up = b.air.v * (30 + 6 * Math.sin(o.T * 1.7 + i)), fx = x, fy = y;
      a.at(x, y - 34 - up, 74);
      o.add(y, i, c -> {
        c.push(fx, fy, 0, 1);
        c.shadowOf(24 - up * .2, .36 - up * .004);
        c.pop();
        b.draw(c, fx, fy - up, b.k, b.dir);
      });
    }
  }

  // ---------- 森林 ----------
  static final class Tree extends Act {
    int n, who;
    double fall, fv, gone, crack, fear, gulp, cough, wait = 1;
    boolean down;
    final Spring inn = new Spring(0, 2, .55);
    final Bird rider = new Bird(.14);

    Tree(Show o) { super(o, new int[] {50, 50, 36, 36, 26}, 26, 68, 4); }

    void phase(int i) {
      if (i == 0) crack = 0;
      if (i == 2) { crack = .01; o.knock(p[2].fx(), p[2].fy(), .18); }
      if (i == 3 && !p[3].gone() && !down) { fv = .5; down = true; }
      if (i == 4) fear *= .5;
    }

    String sub() { return "送走 " + n + " 棵"; }

    private double[] foot(int i, double h) {
      double x = p[i].fx(), y = p[i].fy() + 34;
      p[i].at(x, y - h / 2, h + 6);
      return a(x, y);
    }

    void list(double dt) {
      double X = o.W / 2, Y = youY(), T = o.T;
      fear = go(fear, clamp(Math.max(Math.max(p[0].lv * .5, p[1].lv * .75), Math.max(down && gone == 0 ? 1 : 0, p[2].lv * .6))), .08, dt);
      if (crack > 0) crack = Math.min(1, crack + dt * .5);
      // 没开播：油锯清清嗓子，两棵树一起咽口水，眼睛往锯子那边瞟
      cough = Math.max(0, cough - dt * 2.6);
      gulp = Math.max(0, gulp - dt * .8);
      if (!o.live && !o.calm && (wait -= dt) < 0) {
        wait = rnd(2, 3.4);
        who = 1 - who;
        cough = 1;
        o.later(.38, () -> { if (!o.live) gulp = 1; });
        Show.Spot a = p[who];
        if (!a.gone()) for (int i = 0; i < 3; i++) o.bit("smoke", a.fx() + (who == 1 ? -34 : 34), a.fy() + 6, rnd(-16, 16), rnd(-34, -18)).life(1.3);
      }
      if (!o.live) fear = Math.max(fear, cough * .55);
      double look = o.live ? 0 : (who == 1 ? 1 : -1) * smooth(0, .3, gulp + cough) * 1.8;
      o.add(Y, -1, c -> { c.push(X, Y, 0, 1.05); Props.plant(c, o.calm ? 0 : fear, T); c.pop(); });
      for (int k = 0; k < 2; k++) {
        int i = k;
        if (p[i].gone()) continue;
        double[] q = foot(i, 46);
        double x = q[0], y = q[1], l = p[i].lv, l2 = Math.max(l, who == i ? cough * .5 : 0);
        if (l > .25 && chance(dt * 40)) o.bit("dust", x + (i == 1 ? 46 : -46), y - 14, rnd(-60, 60), rnd(-150, -30)).floor(y + rnd(0, 26)).life(1.6);
        if (i == 1 && l > .2 && chance(dt * 9)) o.bit("smoke", x - 34, y - 26, rnd(-30, -8), rnd(-34, -18)).life(1.5);
        o.add(y, i, c -> {
          c.save();
          c.translate(x, y);
          if (i == 1) c.scale(-1, 1);
          c.rotate(-.05 + l2 * .05);
          Props.saw(c, T, l2);
          c.restore();
        });
      }
      if (!p[2].gone()) {
        double[] q = foot(2, 80);
        double l = p[2].lv;
        o.add(q[1], 2, c -> {
          c.push(q[0], q[1], 0, .92);
          Props.tree(c, Math.sin(T * 1.1) * .02 + Math.sin(T * 40) * crack * l * .06, crack, true, clamp(fear * 1.4 + crack + gulp), l > .2 ? 1 : 0, look, gulp);
          c.pop();
        });
      }
      if (!p[3].gone()) last(dt, look);
      if (!p[4].gone()) {
        double[] q = foot(4, 40);
        double l = p[4].lv;
        o.add(q[1], 4, c -> {
          c.push(q[0], q[1], 0, 1);
          Props.stump(c, true);
          c.pop();
          for (int i = 0; i < 3 && l > .05; i++) {
            double w = (T * .5 + i / 3.0) % 1;
            c.pen(rgb(216, 174, 125, (1 - w) * l));
            c.width(1.6);
            c.beginPath();
            c.ellipse(q[0], q[1] - 26, 20 + w * 34, 8 + w * 13, 0, 0, TAU);
            c.stroke();
          }
        });
      }
    }

    /** 今天最后一班的那棵：倒下，震一下，再从左边蹦进来一棵新的 */
    private void last(double dt, double look) {
      double[] q = foot(3, 80);
      double x = q[0], y = q[1], T = o.T;
      inn.step(dt);
      if (down && gone == 0) {
        fv += dt * (1.2 + fall * 5.2);
        fall += fv * dt;
        if (fall > 1.42) {
          fall = 1.42;
          gone = 2.3;
          n++;
          o.caption();
          o.knock(x + 70, y, 1.25);
          for (int k = 0; k < 22; k++) o.bit("leaf", x + 30 + rnd(0, 90), y - rnd(0, 40), rnd(-120, 160), rnd(-330, -90)).spin(rnd(-6, 6)).floor(y + rnd(-6, 60)).life(3.4);
          o.shake = 1;
        }
      } else if (gone > 0) {
        fall = 1.42 + Math.sin(gone * 20) * .02 * Math.max(0, gone - 1.8);
        if ((gone -= dt) <= 0) { gone = 0; down = false; fall = fv = 0; inn.v = -210; inn.d = 0; }
      }
      double hop = inn.v < -6 ? Math.abs(Math.sin(inn.v * .06)) * 12 : 0, e = fall;
      boolean falling = down && gone == 0;
      rider.step(dt);
      if (falling) rider.aimAt(7, 0, Bird.SPREAD, 1, Bird.RAISE, -60, Bird.AMP, 60, Bird.TUCK, .6, Bird.JAW, 1, Bird.SHOUT, 1, Bird.HR, 24);
      else rider.aim(Bird.SPREAD, 0, Bird.RAISE, 0, Bird.AMP, 0, Bird.TUCK, 0, Bird.JAW, 0, Bird.SHOUT, 0, Bird.HR, -6);
      rider.hz = 9;
      if (e > .3) o.wall(x - 12, y - 34, x + 128, y + 36);
      o.add(y + (e > .5 ? 6 : 0), 3, c -> {
        c.push(x + inn.v, y - hop, 0, .95);
        c.push(0, 0, e, 1);
        Props.tree(c, e > 0 ? 0 : Math.sin(T * 1.3 + 1) * .03, 0, true, down ? 1 : gulp, down ? 1 : 0, look, e > 0 ? 0 : clamp(gulp * 1.2 - .1));
        c.pop();
        if (e < .1) { c.push(-34, 6, 0, .86); Props.carton(c); c.pop(); }
        c.pop();
        if (o.tidy <= 0) rider.draw(c, x + inn.v + Math.sin(e) * 104, y - hop - Math.cos(e) * 106 - (falling ? 14 : 0) - (gone > 0 ? 8 : 0), rider.k, -1);
      });
    }
  }

  // ---------- 纽约 ----------
  static final class Jam extends Act {
    double m, green, walk = -.2, bub, creep, rest;
    final Bird bird = new Bird(.24);
    Spring lx;
    private static final double[] COL = a(0xff5b83b4, 0xff8b8f9c, 0xffe0554a, 0xff5c9d86), TURN = a(-.34 + Math.PI, 1.28, 1.28 - Math.PI, -.34), PH = a(112, 66, 64, 82);
    private static final String[] KIND = {"bus", "truck", "car", "car"};

    Jam(Show o) { super(o, new int[] {36, 56, 46, 30, 17}, 22, 44, 44); }

    void phase(int i) {
      if (p[i].gone()) return;
      if (i == 1 || i == 2) o.knock(p[i].fx(), p[i].fy(), .4);
      if (i == 3) bub = 2.2;
      if (i == 4) {
        green = 2.6;
        creep = 1;
        if (walk > 1.2 || walk < -.1) walk = -.12;
        o.later(.9, () -> { m += .3; o.caption(); });
      }
    }

    String sub() { return "前进了 " + Math.round(m * 10) / 10.0 + " 米"; }

    void list(double dt) {
      double X = o.W / 2, Y = o.fy(.6), T = o.T;
      green = Math.max(0, green - dt);
      bub = Math.max(0, bub - dt);
      creep = Math.max(0, creep - dt * .7);
      double cr = Math.sin(creep * Math.PI) * 7;
      for (int k = 0; k < 4; k++) {
        int i = k;
        Show.Spot a = p[i];
        if (a.gone()) continue;
        double l = a.lv, h = i == 2 || i == 1 ? l : l * .4, r = TURN[i], x = a.fx() + Math.sin(T * 60 + i) * h * 1.8, y = a.fy() + (i == 3 ? 26 : 0) + Math.cos(T * 53 + i) * h * 1.8;
        a.at(x, y, PH[i]);
        o.add(y + 6, i, c -> {
          c.push(x + Math.sin(r) * cr, y - Math.cos(r) * cr, r + Math.sin(T * 2 + i) * .012, i > 1 ? 1.08 : 1);
          Props.car(c, COL[i], KIND[i], h, creep == 0 && Math.sin(T * 1.3 + i * 2) > -.2);
          if (i > 1 && !o.calm) Props.arm(c, T + i * 1.7, o.live, i > 2 ? 1 : -1);
          c.pop();
        });
        if (l > .28 && i < 3) {
          int side = x > X ? -1 : 1;
          double u = x + side * 34, e = i == 1 ? 46 : 28;
          o.wall(u - e, y - 64, u + e, y - 30);
          o.add(900 + i, -1, c -> {
            c.alpha = clamp(l * 1.3);
            c.push(u, y - 46, side * .16, .9 + l * .4);
            c.font(800, 20);
            c.width(5);
            c.pen(0xff17181c);
            c.ink(0xfff7cb4d);
            String s = i == 1 ? "叭——" : "嘀嘀";
            c.strokeText(s, 0, 0);
            c.fillText(s, 0, 0);
            c.pop();
            c.alpha = 1;
          });
        }
      }
      if (bub > 0 && !p[3].gone()) {
        double k = smooth(2.2, 2, bub) * smooth(0, .15, bub), bx = clamp(p[3].fx(), 74, o.W - 74), by = p[3].fy() - 42;
        o.add(950, -1, c -> {
          c.push(bx, by, s.language ? Math.sin(T * 30) * .02 : 0, 1);
          if (k > .01) Props.bubble(c, s.language ? "#@$%!!" : "您先请", k);
          c.pop();
        });
      }
      o.add(Y + 6, -1, c -> {
        c.push(X, Y - cr * .6, -.34, 1.16);
        Props.car(c, 0xfff7cb4d, "taxi", 0, true);
        if (!o.calm) Props.arm(c, T, o.live, -1);
        c.pop();
      });
      if (!p[4].gone()) light(dt, X, Y);
      gull(dt, Y);
    }

    /** 红绿灯不压出租车，也不压绿车：只挪画面，声音的位置不动 */
    private void light(double dt, double X, double Y) {
      Show.Spot a = p[4];
      double y = a.fy() + 44, x1 = a.fx(), T = o.T;
      boolean hold = o.held == 4, green3 = !p[3].gone();
      if (lx == null) lx = new Spring(x1, 1.6, 1);
      lx.to = hold || Math.abs(y - 60 - Y) > 90 ? x1 : clamp(x1 < X ? Math.min(Math.min(x1, X - 66), green3 ? p[3].px - 58 : 999) : Math.max(Math.max(x1, X + 66), green3 ? p[3].px + 58 : 0), 34, o.W - 34);
      if (hold || o.calm) lx.set(lx.to);
      lx.step(dt);
      double x = lx.v;
      a.at(x, y - 46, 104);
      o.add(y, 4, c -> { c.push(x, y, Math.sin(T * 1.1) * .01, 1); Props.light(c, green > .7 ? 2 : green > 0 ? 1 : 0); c.pop(); });
    }

    /** 斑马线上只有它过得去 */
    private void gull(double dt, double Y) {
      Bird b = bird;
      boolean stare = !o.live && walk > .44 && rest < 2.6;
      if (stare) rest += dt;
      else if (!o.calm) walk += dt * (o.live ? .058 : .07);
      b.walk = go(b.walk, !stare && !o.calm && walk > -.1 && walk < 1.15 ? 1 : 0, .1, dt);
      if (stare) b.aim(Bird.YAW, 1, Bird.HR, -10, Bird.HY, 6);
      else if (chance(dt * .4)) b.aim(Bird.YAW, pick(0, 0, 1), Bird.HR, rnd(-6, 12));
      b.step(dt);
      if (walk > 1.3) { walk = -.4; rest = 0; }
      double x = -30 + walk * (o.W + 60), y = Y - 74 - walk * 26 + 40;
      o.wall(x - 30, y - 72, x + 34, y + 4);
      if (o.tidy <= 0 && walk > -.12 && walk < 1.15) o.add(y + 40, -1, c -> {
        c.push(x, y, 0, 1);
        c.shadowOf(20);
        c.pop();
        b.draw(c, x, y, b.k, -1);
      });
    }
  }

  // ---------- 菜场 ----------
  static final class Leek extends Act {
    int n = 2, wiggle = 2;
    double thief = -1, wait = 1.2, peek;
    final List<double[]> fly = new ArrayList<>(); // 起点 x、y、时刻、转、多高、落点偏多少
    final Spring k = new Spring(0, 3, .3);
    final Bird bird = new Bird(.22);
    private static final double[] TALL = a(92, 92, 60, 66, 76);

    Leek(Show o) { super(o, new int[] {44, 44, 42, 44, 38}, 40, 92, 6); }

    void phase(int i) {
      Show.Spot a = p[i];
      if (a.gone()) return;
      int m = 1 + (chance(s.density) ? 1 : 0) + (i == 3 ? 1 : 0);
      for (int j = 0; j < m; j++) fly.add(a(a.fx(), a.fy() - 8, -j * .16, rnd(-9, 9), rnd(90, 170), rnd(-20, 20)));
      o.knock(a.fx(), a.fy(), .2);
      if (n > 9 && thief < 0 && chance(.5)) thief = 0;
    }

    String sub() { return "白得 " + n + " 根葱"; }

    void tidy() { n = 2; }

    double youY() { return super.youY() + 8; }

    private double push(int i) { return o.live ? p[i].lv : wiggle == i ? Math.sin(peek * Math.PI) * .5 : 0; }

    void list(double dt) {
      double X = o.W / 2, Y = youY(), T = o.T;
      k.step(dt);
      // 没开播：葱在袋子里自己扭一下，摊子和人轮流动一动
      peek = Math.max(0, peek - dt * 1.3);
      if (!o.live && !o.calm && (wait -= dt) < 0) {
        wait = rnd(1.3, 2.4);
        k.d += rnd(12, 20) * pick(-1, 1);
        wiggle = (int) pick(0, 1, 2, 2, 4);
        peek = 1;
      }
      o.add(Y, -1, c -> { c.push(X, Y, k.v * .03, 1); Props.bag(c, n, k.v); c.pop(); });
      o.apart(TALL, 38, dt);
      for (int j = 0; j < 5; j++) {
        int i = j;
        Show.Spot a = p[i];
        if (a.gone()) continue;
        double x = a.fx() + a.ox, y = a.fy() + 38 + a.oy, hot = push(i);
        a.at(x, y - TALL[i] / 2, TALL[i]);
        o.add(y, i, c -> {
          c.push(x, y, 0, i == 2 ? 1 : .94);
          if (i == 3 && Math.cos(s.tick * .0028 + 3) > 0) c.scale(-1, 1);
          if (i < 2) Props.stall(c, i, hot);
          else if (i == 2) Props.crowd(c, T, hot);
          else if (i == 3) Props.trike(c, T, o.live ? .5 + a.lv * .5 : o.calm ? 0 : .16);
          else Props.crates(c, T, hot);
          c.pop();
        });
      }
      for (Iterator<double[]> it = fly.iterator(); it.hasNext(); ) {
        double[] q = it.next();
        if ((q[2] += dt / .75) < 1) continue;
        it.remove();
        n++;
        k.d += rnd(-1, 1) * 26;
        o.caption();
        if (n > 26 && chance(.7)) o.bit("leek", X + q[5], Y - 70, rnd(-130, 130), rnd(-240, -120)).spin(rnd(-5, 5)).floor(o.line.y() - 2).life(7).front();
      }
      o.add(960, -1, c -> {
        for (double[] q : fly) {
          double t = q[2];
          if (t <= 0) continue;
          c.push(lerp(q[0], X + q[5], t), lerp(q[1], Y - 50, t) - Math.sin(t * Math.PI) * q[4], q[3] * (1 - t) + .1, .95);
          Props.scallion(c, 54, 0);
          c.pop();
        }
      });
      if (thief >= 0) steal(dt, X, Y);
    }

    /** 葱多了就有人惦记 */
    private void steal(double dt, double X, double Y) {
      thief += dt / 6;
      Bird b = bird;
      double t = thief, x = t < .4 ? lerp(o.W + 50, X + 52, smooth(0, .4, t)) : t < .55 ? X + 52 : lerp(X + 52, o.W + 60, smooth(.55, 1, t)), y = Y + 26;
      b.walk = go(b.walk, t < .38 || t > .57 ? 1 : 0, .2, dt);
      if (t > .4 && t < .5) b.reach(130, 170, -10, 7, 0);
      else b.aim(Bird.HX, 0, Bird.HY, 0, Bird.HR, t > .5 ? 6 : -4);
      if (t > .49 && b.hold == null) {
        b.hold = c -> { c.push(0, 26, .3, 2.6); Props.scallion(c, 50, 0); c.pop(); };
        if (n > 0) n--;
        o.caption();
      }
      if (t > 1) { thief = -1; b.hold = null; }
      b.step(dt);
      if (o.tidy <= 0) o.add(y, -1, c -> {
        c.push(x, y, 0, 1);
        c.shadowOf(20);
        c.pop();
        b.draw(c, x, y, b.k, t > .55 ? -1 : 1);
      });
    }
  }

  // ---------- 片场：引擎和录音里还叫「前线」 ----------
  static final class Film extends Act {
    int n = 1, at;
    double snap = 1, gust, doze, drip;
    boolean up;
    final Spring flip = new Spring(0, 2.6, .35);
    final Bird bird = new Bird(.23);
    Spring dx;
    private static final double[] TALL = a(84, 88, 60, 74, 92);

    Film(Show o) {
      super(o, new int[] {30, 34, 26, 42, 36}, 54, 126, 6);
      bird.wear = c -> { // 耳机
        c.pen(0xff2b2b31);
        c.width(9);
        c.cap(false);
        c.beginPath();
        c.arc(262, 84, 50, Math.PI * 1.02, Math.PI * 1.9);
        c.stroke();
        c.poly(a(252, 66, 276, 64, 280, 104, 254, 106), 0xffe4574a);
        c.poly(a(266, 65, 276, 64, 280, 104, 268, 105), 0xffb8382f);
      };
    }

    void phase(int i) {
      if (i == 0) {
        n++;
        snap = 0;
        o.caption();
        o.later(.42, () -> { snap = 1; o.knock(o.W / 2, youY() + 60, .22); });
      }
      if (p[i].gone()) return;
      if (i == 3) {
        gust = 1;
        flip.to = 1;
        o.later(1.7, () -> flip.to = 0);
        o.blow();
      }
      if (i == 1) o.knock(p[i].fx(), p[i].fy(), .32);
    }

    String sub() { return "第 " + n + " 条"; }

    void list(double dt) {
      double X = o.W / 2, Y = youY(), T = o.T;
      flip.step(dt);
      gust = Math.max(0, gust - dt * .5);
      o.add(Y, -1, c -> { c.push(X, Y, 0, 1); Props.chair(c, clamp(flip.v, -.2, 1.2), T); c.pop(); });
      o.apart(TALL, 42, dt);
      for (int j = 0; j < 5; j++) {
        int i = j;
        Show.Spot a = p[i];
        if (a.gone()) continue;
        double x = a.fx() + a.ox, y = a.fy() + 42 + a.oy, hot = o.live ? a.lv : i == 4 ? drip * .12 : i == 3 ? drip * .1 : 0;
        a.at(x, y - TALL[i] / 2, TALL[i]);
        o.add(y, i, c -> {
          c.push(x, y, 0, .96);
          if (i >= 3 && x < X) c.scale(-1, 1);
          switch (i) {
            case 0: Props.fan(c, T, hot); break;
            case 1: Props.tin(c, T, hot); break;
            case 2: Props.drum(c, T, hot); break;
            case 3: Props.dryer(c, T, hot); break;
            default: Props.can(c, T, hot);
          }
          c.pop();
        });
      }
      boss(dt, X, Y + 92);
    }

    private double free(double x) {
      double d = 999;
      for (int i = 3; i < 5; i++) if (!p[i].gone()) d = Math.min(d, Math.abs(p[i].px - x - 23));
      return d;
    }

    /** 导演。吹风机和喷壶晃过来，它就抱着场记板走开 */
    private void boss(double dt, double X, double y) {
      Bird b = bird;
      double[] spot = a(X - 26, 46, o.W - 98);
      if (dx == null) dx = new Spring(spot[0], 1.1, 1);
      if (free(spot[at]) < 78) {
        int best = at;
        for (int i = 0; i < 3; i++) if (free(spot[i]) > free(spot[best])) best = i;
        if (free(spot[best]) > free(spot[at]) + 24) at = best;
      }
      dx.to = spot[at];
      if (o.calm) dx.set(dx.to);
      dx.step(dt);
      double x = dx.v;
      o.wall(x - 32, y - 74, x + 86, y + 4);
      b.walk = go(b.walk, Math.abs(dx.d) > 14 ? 1 : 0, .2, dt);
      b.step(dt);
      // 没开播：打瞌睡，头越来越低，猛地惊醒打一板，假装一直醒着
      if (o.live || o.calm) {
        b.sleep = go(b.sleep, 0, .2, dt);
        doze = drip = 0;
        if (o.live && chance(dt * .5)) b.aim(Bird.HR, rnd(-10, 8), Bird.YAW, pick(0, .7));
      } else {
        double d = doze += dt;
        drip = Math.max(0, Math.sin(o.T * 1.9));
        if (d < 3.2) {
          b.sleep = smooth(.5, 2.2, d);
          b.aimAt(1.6, 0, Bird.HR, -22 * smooth(.4, 3, d), Bird.HY, 22 * smooth(.4, 3, d), Bird.JAW, 0, Bird.SHOUT, 0, Bird.YAW, 0);
          up = false;
        } else {
          b.sleep = 0;
          if (!up) {
            up = true;
            b.kick(Bird.SQ, 3);
            snap = 0;
            o.later(.17, () -> snap = 1);
            o.knock(x + 60, y, .12);
          }
          if (d < 3.7) b.aimAt(8, 0, Bird.HR, 26, Bird.HY, -12, Bird.JAW, .7, Bird.SHOUT, 1);
          else b.aimAt(8, 0, Bird.HR, 8, Bird.HY, -4, Bird.JAW, 0, Bird.SHOUT, 0, Bird.YAW, d < 4.6 ? 1 : 0);
          if (d > 5.4) doze = 0;
        }
      }
      if (o.tidy <= 0) o.add(y, -1, c -> {
        c.push(x, y, 0, 1);
        c.shadowOf(20);
        c.pop();
        b.draw(c, x, y, b.k, -1);
        c.push(x + 52, y, -.04, 1);
        Props.clap(c, String.valueOf(n), snap);
        c.pop();
      });
    }
  }
}
