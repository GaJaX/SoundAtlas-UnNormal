package app.soundatlas.ruckus;

import static app.soundatlas.kit.U.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Picture;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import app.soundatlas.kit.Bird;
import app.soundatlas.kit.Head;
import app.soundatlas.kit.Look;
import app.soundatlas.kit.Pen;
import app.soundatlas.kit.Shell;
import app.soundatlas.kit.Spring;
import app.soundatlas.kit.Ui;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 不正常声境的整个画面：骨架跟声境一模一样，但是里面的东西不听话。 */
@android.annotation.SuppressLint("ViewConstructor")
final class Show extends Shell {
  static final String[] NAMES = {"海港", "森林", "纽约", "菜场", "片场"};
  static final String[] TITLE = {"谁动了\n我的薯条", "树的最后\n一个工作日", "绿灯\n也走不了", "老板，\n再送把葱", "导演说\n再来一条"};
  static final String[][] BUS = {{"潮水", "领叫与应答", "群鸥"}, {"林叶", "机械", "倒木与余响"}, {"广场", "车流与喇叭", "回应"}, {"主通道", "近摊", "邻摊"}, {"雨幕", "风", "远雷"}};
  static final String[][] WHO = {
    {"带头喊的那只", "别人喊一句，它回一句", "一张嘴就是一群", "专偷薯条", "永远慢半拍"},
    {"今天的第一声", "油门踩到底", "它有点紧张", "今天最后一班", "已离职"},
    {"还想往里挤", "动不了", "喇叭按住不放", "从不吃亏", "绿了也没用"},
    {"番茄三块五", "葱要不要", "不买，就看看", "让一让让一让", "收摊了"},
    {"一台电风扇", "抖一张铁皮", "对着空桶喊", "吹风机开最大", "一把洒水壶"}
  };

  /** 播放归 Main 管，画面只会叫它开和停 */
  interface Host {
    void run(boolean preview);

    void stop();

    void choose(int n);
  }

  /** 一个声源在画面上的样子 */
  final class Spot {
    final Stage.Point q;
    final int i;
    double px, py, ph, lv, ox, oy; // 画在哪、多高、多响；被别人挤开多少
    boolean drawn, eased;
    Spring sq, tl;
    double lastX;
    double la, rest = -1; // 名字
    int slot;
    double[] lr;

    Spot(Stage.Point q, int i) { this.q = q; this.i = i; }

    boolean gone() { return q.deleted; }

    private Spring gx, gy;

    /** 声音那边十毫秒挪一格，还是一阵一阵来的，照着画会一顿一顿；画面自己走顺，手里拿着的直接跟手 */
    void follow(double dt) {
      boolean hand = held == i;
      double x = hand ? q.anchorX : q.x, y = hand ? q.anchorY : q.y;
      if (gx == null) { gx = new Spring(x, 2.4, 1); gy = new Spring(y, 2.4, 1); }
      if (calm) { gx.set(x); gy.set(y); return; }
      gx.hz = gy.hz = hand ? 9 : 2.4;
      gx.to = x;
      gy.to = y;
      gx.step(dt);
      gy.step(dt);
    }

    double fx() { return Show.this.fx(gx == null ? q.x : gx.v); }

    double fy() { return Show.this.fy(gy == null ? q.y : gy.v); }

    void at(double x, double y, double h) { px = x; py = y; ph = h; drawn = true; }
  }

  final Host host;
  Stage stage;
  volatile Loud loud;
  Spot[] spots;
  Act act;
  int scene = -1, sel = -1, held = -1, seen;
  boolean live, preview, touched, perched;
  double tidy, shake, sum;
  long end;

  Show(Context x, Host host) {
    super(x, Look.UNNORMAL);
    this.host = host;
    line.x0 = 104;
    line.bind("闹度", .54, v -> stage.density = (float) v, .12, .54, .96);
    play.setOnClickListener(v -> { if (live) host.stop(); else host.run(false); });
    q1.set("听 15 秒", "taste", null, () -> host.run(!(live && preview)));
    q2.set("收拾", "broom", null, this::clean);
    q3.set("混音", "mix", "mix", () -> { if (sheet.kind.equals("mix")) sheet.close(); else mixing(); });
    corner.set("next", "下一个场景");
    corner.setOnClickListener(v -> { sheet.close(); host.choose((scene + 1) % 5); });
    head.setOnClickListener(v -> { if (sheet.kind.equals("place")) sheet.close(); else scenes(); });
    for (int i = 0; i < 4; i++) jig[i] = new Jig(new View[] {q1, q2, q3, corner}[i], a(-1, .7, -.8, 1)[i] * 3.2);
    for (int i = 0; i < 4; i++) perch[i] = new Percher(i);
    thief.wings(true);
  }

  double fx(double x) { return 44 + x * (W - 88); }

  double fy(double y) { return 196 + y * (H - 372); }

  /** 界面现在该有多歪 */
  private double mess() { return calm || tidy > 0 ? 0 : live ? .25 + stage.density * .75 : stage.density * .3; }

  // ---------- 换场景 ----------
  void enter(int n, Stage s) {
    hurry();
    if (scene >= 0 && !calm && getWidth() > 0 && backdrop()) {
      Picture p = new Picture();
      Canvas c = p.beginRecording(getWidth(), getHeight());
      c.scale(dp, dp);
      c.translate(0, (float) top);
      scenery(new Pen().on(c), 0);
      p.endRecording();
      leaf = p;
      leafT = 0;
    }
    scene = n;
    stage = s;
    loud = null;
    spots = new Spot[5];
    for (int i = 0; i < 5; i++) spots[i] = new Spot(s.points[i], i);
    seen = s.steps;
    sel = held = -1;
    touched = false;
    bits.clear();
    todo.clear();
    act = Act.of(n, this);
    head.set(TITLE[n]);
    into.v = 0;
    into.d = 0;
    clock();
    caption();
    knock(W / 2, 100, .3);
  }

  void caption() {
    if (live) touched = true;
    head.sub(NAMES[scene] + (touched ? " · " + act.sub() : ""));
  }

  void playing(boolean on, boolean preview, long until) {
    live = on;
    this.preview = preview;
    end = until;
    if (on) msg.hush();
    seen = stage.steps;
    if (!on) for (Spot a : spots) a.lv = 0;
    clock();
    caption();
  }

  private void clock() {
    int s = (int) Math.max(0, (end - SystemClock.elapsedRealtime() + 999) / 1000);
    String t = s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    play.set(live, live ? "停 " + t : "开播", live ? "立即停止" : "开播");
    q1.name(live && preview ? "接着播" : "听 15 秒");
  }

  // ---------- 小东西 ----------
  private static final class Todo {
    double t;
    Runnable fn;
  }

  private final List<Todo> todo = new ArrayList<>();

  /** 过一会儿再做；换了场景就算了 */
  void later(double sec, Runnable fn) {
    Todo q = new Todo();
    q.t = sec;
    q.fn = fn;
    todo.add(q);
  }

  static final class Bit {
    String k;
    double x, y, vx, vy, r, vr, t, life = 2.4, floor = 1e9;
    boolean ui;

    Bit spin(double v) { vr = v; return this; }

    Bit floor(double v) { floor = v; return this; }

    Bit life(double v) { life = v; return this; }

    /** 飞到界面前面来 */
    Bit front() { ui = true; return this; }
  }

  private final List<Bit> bits = new ArrayList<>();

  Bit bit(String k, double x, double y, double vx, double vy) {
    Bit b = new Bit();
    b.k = k;
    b.x = x;
    b.y = y;
    b.vx = vx;
    b.vy = vy;
    bits.add(b);
    return b;
  }

  private void bits(Pen c, double dt, boolean ui) {
    for (int i = bits.size() - 1; i >= 0; i--) {
      Bit q = bits.get(i);
      if (q.ui != ui) continue;
      q.t += dt;
      if (q.t > q.life) { bits.remove(i); continue; }
      if (q.k.equals("smoke")) {
        q.x += q.vx * dt;
        q.y += q.vy * dt;
        double p = q.t / q.life;
        c.disc(q.x, q.y, 4 + p * 11, rgb(150, 150, 160, .3 * (1 - p)));
        continue;
      }
      boolean leaf = q.k.equals("leaf");
      if (q.y < q.floor) {
        q.vy += (leaf ? 420 : 900) * dt;
        if (leaf) { q.vx *= 1 - ease(.03, dt); q.vy = Math.min(q.vy, 130); q.x += Math.sin(q.t * 6 + i) * 50 * dt; }
        q.x += q.vx * dt;
        q.y += q.vy * dt;
        q.r += q.vr * dt;
        if (q.y >= q.floor) {
          q.y = q.floor;
          if (q.k.equals("leek")) { q.r = 1.45 + rnd(-.2, .2); knock(q.x, q.y, .16); }
        }
      }
      c.alpha = clamp((q.life - q.t) * 2.4);
      c.push(q.x, q.y, q.r, 1);
      if (q.k.equals("fry")) Props.fry(c, 30, 0);
      else if (leaf) c.poly(a(-6, 0, 0, -3, 7, 0, 0, 3), a(0xff66a673, 0xff4c8a5c, 0xff83bd8c)[i % 3]);
      else if (q.k.equals("dust")) { c.ink(a(0xffd8ae7d, 0xffc69a68, 0xffe8c79a)[i % 3]); c.fillRect(-1.6, -1.6, 3.2, 3.2); }
      else Props.scallion(c, 56, 0);
      c.pop();
      c.alpha = 1;
    }
  }

  // ---------- 谁都能推界面一把；停止键除外 ----------
  private final class Jig {
    final View n;
    final double rest;
    final Spring x = new Spring(0, look.hz, look.z), y = new Spring(0, look.hz, look.z), r = new Spring(0, look.hz, look.z);

    Jig(View n, double rest) { this.n = n; this.rest = rest; }

    double cx() { return (n.getLeft() + n.getRight()) / 2 / dp; }

    double cy() { return (n.getTop() + n.getBottom()) / 2 / dp - top; }

    void step(double dt, double m) {
      if (calm) { x.set(0); y.set(0); r.set(0); }
      r.to = rest * m;
      x.step(dt);
      y.step(dt);
      r.step(dt);
      n.setTranslationX((float) (x.v * dp));
      n.setTranslationY((float) (y.v * dp));
      n.setRotation((float) r.v);
    }
  }

  private final Jig[] jig = new Jig[4];

  void knock(double x, double y, double p) {
    if (calm) return;
    for (Head.Glyph o : head.g) {
      double dx = o.bx - x, dy = o.by + 20 - y, d = Math.hypot(dx, dy), k = p * Math.exp(-d / 190);
      o.x.d += dx / (d + 20) * k * 120;
      o.y.d -= k * rnd(60, 220);
      o.r.d += k * rnd(-1, 1) * 420;
    }
    for (Jig o : jig) {
      if (o == null) continue;
      double dx = o.cx() - x, dy = o.cy() - y, d = Math.hypot(dx, dy), k = p * Math.exp(-d / 230);
      o.x.d += dx / (d + 20) * k * 90;
      o.y.d -= k * rnd(40, 140);
      o.r.d += k * rnd(-1, 1) * 260;
    }
    if (sheet.open) sheet.r.d += p * rnd(-1, 1) * 40;
  }

  /** 一阵大风从左边刮过去 */
  void blow() {
    if (calm) return;
    for (int i = 0; i < head.g.length; i++) { head.g[i].x.d += 160 + i * 26; head.g[i].r.d += rnd(120, 340); }
    for (Jig o : jig) { o.r.d += 190; o.x.d += 90; }
  }

  // ---------- 落脚的海鸥：闹度越高来得越多 ----------
  private static final double[] COMES = a(.3, .62, .84), SIZE = a(.165, .13, .13, .16);

  private final class Percher {
    final int i, dir;
    final Bird b;
    int st; // 0 不在，1 飞来，2 站着，3 飞走
    double t, x, y, fx, fy, act = rnd(1, 3), yell, delay = -1;
    Head.Glyph g; // 踩着的那个字

    Percher(int i) { this.i = i; b = new Bird(SIZE[i]); dir = i == 2 ? -1 : 1; }

    boolean want() { return tidy <= 0 && (!calm || i == 0) && (i == 3 ? sheet.open && stage.density > .3 : stage.density > COMES[i]); }

    /** 现在能站在哪；没地方站就是 null */
    double[] spot() {
      g = null;
      switch (i) {
        case 0:
          String[] n = TITLE[scene].split("\n");
          Head.Glyph o = head.g[head.g.length - 1];
          if (n[1].length() <= n[0].length() && !n[0].endsWith("，")) return a(o.bx + 44, o.by + 42); // 上一行更长，站在字尾后面
          g = o;
          return a(o.bx + o.x.v, o.by + 5 + o.y.v);
        case 1: return a(jig[3].cx(), jig[3].cy() - 23 + jig[3].y.v * .3);
        case 2: return sheet.open ? null : a(46, H - 132);
        default: return sheet.open ? a(W - 60, sheetTop() + 2) : null;
      }
    }

    void step(double dt) {
      double[] s = spot();
      if (st == 0) {
        if (!want() || s == null) return;
        if (delay < 0) delay = rnd(.1, .9);
        if ((delay -= dt) > 0) return;
        delay = -1;
        st = 1;
        t = 0;
        fx = W + 60;
        fy = rnd(-40, 160);
        b.wings(true);
        b.hz = 5.6;
      } else if (st == 1) {
        if (s == null) { st = 0; return; }
        t += dt / .85;
        double q = clamp(t), e = 1 - Math.pow(1 - q, 2.2);
        x = lerp(fx, s[0], e);
        y = lerp(fy, s[1], e) - Math.sin(q * Math.PI) * 46;
        if (q > .7) { b.aimAt(3, 0, Bird.RAISE, -84, Bird.AMP, 34, Bird.TUCK, 0, Bird.TAIL, 0); b.hz = 8; }
        if (q >= 1) {
          st = 2;
          b.wings(false);
          b.kick(Bird.SQ, -5);
          knock(s[0], s[1], .5);
          if (i == 1) jig[3].r.d += 160;
        }
      } else if (st == 2) {
        if (!want() || s == null) {
          st = 3;
          t = 0;
          fx = x;
          fy = y;
          b.wings(true);
          b.hz = 6.4;
          if (y < 200) knock(x, y, .25);
        } else {
          x = s[0];
          y = s[1];
          if ((act -= dt) < 0) {
            act = rnd(.6, 2.4);
            double w = rnd(0, 1);
            if (live && w < .3) { yell = .7; b.aimAt(7, 0, Bird.HR, 30, Bird.HY, -10, Bird.JAW, 1, Bird.SHOUT, 1); knock(x, y, .22); }
            else if (w < .55) { b.reach(214, 292, -58, 8, .9); yell = .16; if (g != null) g.r.d += rnd(-1, 1) * 260; }
            else b.aim(Bird.HR, rnd(-16, 10), Bird.YAW, pick(0, 0, .8), Bird.HY, 0, Bird.HX, 0, Bird.PX, rnd(-3, 3), Bird.PY, rnd(-1, 2));
          }
          if (yell > 0 && (yell -= dt) <= 0) { yell = 0; b.aim(Bird.HR, -4, Bird.HY, 0, Bird.HX, 0, Bird.JAW, 0, Bird.SHOUT, 0); }
        }
      } else {
        t += dt / .8;
        x = fx + t * t * 260 + t * 40;
        y = fy - t * 210;
        if (t > 1.2) st = 0;
      }
      b.step(dt);
    }

    void draw(Pen c) { if (st != 0) b.draw(c, x, y, b.k, dir); }
  }

  private final Percher[] perch = new Percher[4];

  // ---------- 一帧 ----------
  private static final class Item {
    double y;
    int who;
    Pen.Draw f;
  }

  private final List<Item> list = new ArrayList<>();
  private final List<double[]> wall = new ArrayList<>();
  private Bitmap[] bgs = new Bitmap[5];
  private int bgW, bgH;
  private boolean baking;
  private final Spring into = new Spring(1, 1.8, .8);

  /** 要画的一件；y 越大越靠前，who 是第几个声源，-1 是布景 */
  void add(double y, int who, Pen.Draw f) {
    Item q = new Item();
    q.y = y;
    q.who = who;
    q.f = f;
    list.add(q);
  }

  /** 名字别压到这块 */
  void wall(double l, double t, double r, double b) { wall.add(a(l, t, r, b, -1)); }

  @Override
  protected void step(double dt) {
    for (Spot a : spots) a.follow(dt);
    tidy = Math.max(0, tidy - dt);
    for (int i = todo.size() - 1; i >= 0; i--) if ((todo.get(i).t -= dt) <= 0) todo.remove(i).fn.run();
    if (live) {
      int n = stage.steps;
      if (n != seen) { seen = n; act.phase(Math.max(0, stage.phase)); }
      hear(dt);
      clock();
    }
    double m = mess();
    double[] turn = {-3, 2, -1.6, 3.4, -2.4, 4, -3}, sag = {0, 2.4, -1.6, 1, 3, 0, 2};
    for (int i = 0; i < head.g.length; i++) { head.g[i].turn = m * turn[i % 7]; head.g[i].sag = m * sag[i % 7]; }
    if (perch[0].st == 2 && perch[0].g != null) { perch[0].g.sag += 5; perch[0].g.turn += 7; }
    for (Jig o : jig) o.step(dt, m);
    boolean on = sheet.open && perch[3].st == 2; // 海鸥落上来压歪一下，马上回正：停下来的抽屉永远是正的
    if (on != perched) { perched = on; if (!calm && sheet.open) sheet.r.d += on ? 34 : -16; }
  }

  private void hear(double dt) {
    double[] top = new double[5];
    double all = 0;
    Loud q = loud;
    if (q != null) for (Stage.Voice v : stage.voices) {
      if (v.data == null) continue;
      Stage.Point a = v.who < 0 ? null : stage.points[v.who];
      if (a != null && (a.deleted || scene == 2 && v.key == 5 && !stage.language)) continue;
      double k = q.at(v), d = a == null ? .1 : Math.hypot(a.x - .5, a.y - .6);
      all += k * v.level * (v.bus == 0 ? stage.bed : v.bus == 1 ? stage.main : stage.extra) / (1 + 2 * d);
      if (v.who >= 0) top[v.who] = Math.max(top[v.who], k);
    }
    sum = all;
    for (int i = 0; i < 5; i++) spots[i].lv = lerp(spots[i].lv, top[i], ease(top[i] > spots[i].lv ? .5 : .18, dt));
  }

  /** 眼前这张布景好了没有。都在后台画好、搬进显存再换上来，在这儿现画会卡住半秒；眼前的先画，闲着再备别处的 */
  private boolean backdrop() {
    int w = Math.max(1, px(W)), h = Math.max(1, px(H));
    if (w != bgW || h != bgH) { bgs = new Bitmap[5]; bgW = w; bgH = h; }
    int k = scene;
    if (bgs[k] != null && !manual && T > 1.5) for (int i = 0; i < 5 && bgs[k] != null; i++) k = i;
    if (bgs[k] == null && !baking) {
      int n = k;
      double W = this.W, H = this.H;
      Bitmap[] to = bgs;
      if (manual) to[n] = bake(n, w, h, W, H);
      else {
        baking = true;
        desk.execute(() -> {
          Bitmap b = bake(n, w, h, W, H), q = gpu(b);
          post(() -> { to[n] = q == null ? b : q; baking = false; });
        });
      }
    }
    return bgs[scene] != null;
  }

  private Bitmap bake(int n, int w, int h, double W, double H) {
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    c.scale(dp, dp);
    Ground.draw(n, new Pen().on(c), W, H);
    return b;
  }

  @Override
  protected void paint(Pen c, double dt) {
    boolean ok = backdrop();
    if (ok) scenery(c, dt);
    else { c.ink(0xff111114); c.fillRect(0, -top, W, H + top + shift); }
    page(c, ok ? dt : 0); // 新地方没画好，这一页先不掀
    scrim(c);
  }

  private void scenery(Pen c, double dt) {
    shake = Math.max(0, shake - dt * 2.6);
    double sx = calm ? 0 : Math.sin(T * 70) * shake * 5, sy = calm ? 0 : Math.cos(T * 61) * shake * 5;
    c.ink(0xff111114);
    c.fillRect(0, -top, W, H + top + shift);
    into.step(dt);
    double z = 1 + (1 - into.v) * .16;
    if (calm) z = 1;
    c.save();
    c.translate(W / 2 + sx, H / 2 + sy);
    c.scale(z, z);
    c.translate(-W / 2, -H / 2);
    c.image(bgs[scene], 0, 0, W, H);
    if (scene == 4 && live && spots[1].lv > .5) { c.ink(rgb(226, 230, 255, (spots[1].lv - .5) * .16)); c.fillRect(0, 0, W, H); }
    list.clear();
    wall.clear();
    act.list(dt);
    list.sort((p, q) -> Double.compare(p.y, q.y));
    for (Spot a : spots) {
      if (a.gone() || !a.drawn) continue;
      if (a.sq == null) { a.sq = new Spring(1, 4.4, .32); a.tl = new Spring(0, 3.4, .4); a.lastX = a.px; }
      boolean h = held == a.i;
      double v = (a.px - a.lastX) / Math.max(dt, .004);
      a.lastX = a.px;
      a.sq.to = h ? 1.09 : 1;
      a.tl.to = h ? clamp(v / 1500, -.32, .32) : 0;
      if (calm) { a.sq.set(1); a.tl.set(0); }
      a.sq.step(dt);
      a.tl.step(dt);
      if (sel == a.i) c.glow(a.px, a.py, 74, 0xfff7cb4d, .3);
    }
    for (Item q : list) {
      c.alpha = 1;
      Spot a = q.who < 0 ? null : spots[q.who];
      if (a == null || a.sq == null || Math.abs(a.sq.v - 1) + Math.abs(a.tl.v) < .004) { q.f.draw(c); continue; }
      double X = a.px, Y = a.py + a.ph / 2, k = clamp(a.sq.v, .6, 1.4);
      c.save();
      c.translate(X, Y);
      c.rotate(a.tl.v);
      c.scale(1 / Math.sqrt(k), k);
      c.translate(-X, -Y);
      q.f.draw(c);
      c.restore();
    }
    c.alpha = 1;
    bits(c, dt, false);
    names(c, dt);
    c.restore();
  }

  private void scrim(Pen c) {
    c.wash(0, -top, W, 180 + top, a(0, .7, 1), a(rgb(15, 15, 18, .92), rgb(15, 15, 18, .5), rgb(15, 15, 18, 0)));
    c.wash(0, H - 220, W, 220 + shift, a(0, .4, 1), a(rgb(15, 15, 18, 0), rgb(15, 15, 18, .86), rgb(15, 15, 18, .98)));
  }

  /** 声源会走到一块儿，画出来的东西得各站各的：只挪画面，不动声音的位置。手里拿着的那个不让，别人让它 */
  void apart(double[] tall, double foot, double dt) {
    int n = 0;
    int[] who = new int[5];
    double[] x = new double[5], y = new double[5];
    for (int i = 0; i < 5; i++) if (!spots[i].gone()) { who[n] = i; x[n] = spots[i].fx(); y[n++] = spots[i].fy() + foot - tall[i] / 2; }
    for (int k = 0; k < 10; k++) for (int i = 0; i < n; i++) for (int j = 0; j < i; j++) {
      int p = who[i], q = who[j];
      double dx = x[i] - x[j], dy = y[i] - y[j], ox = act.half[p] + act.half[q] + 6 - Math.abs(dx), oy = (tall[p] + tall[q]) / 2 * .86 - Math.abs(dy);
      if (ox <= 0 || oy <= 0) continue;
      double f = p == held ? 0 : q == held ? 1 : .5;
      if (ox < oy * 1.3) { double m = ox * (dx < 0 ? -1 : 1); x[i] += m * f; x[j] -= m * (1 - f); }
      else { double m = oy * (dy < 0 ? -1 : 1); y[i] += m * f; y[j] -= m * (1 - f); }
      for (int b : new int[] {i, j}) {
        if (who[b] == held) continue;
        double w = act.half[who[b]], h = tall[who[b]] / 2;
        x[b] = clamp(x[b], w + 8, W - w - 8);
        y[b] = clamp(y[b], 190 + h, H - 200 - h);
      }
    }
    for (int k = 0; k < n; k++) {
      Spot a = spots[who[k]];
      boolean fix = who[k] == held;
      double tx = fix ? 0 : x[k] - a.fx(), ty = fix ? 0 : y[k] - (a.fy() + foot - tall[who[k]] / 2), e = calm || !a.eased ? 1 : 1 - Math.exp(-dt * (fix ? 14 : 4));
      a.eased = true;
      a.ox = lerp(a.ox, tx, e);
      a.oy = lerp(a.oy, ty, e);
    }
  }

  // ---------- 名字 ----------
  private static boolean hit(double[] q, double[] r, double m, double n) { return q[0] < r[2] + m && q[2] > r[0] - m && q[1] < r[3] + n && q[3] > r[1] - n; }

  private double[] slot(Spot a, int k, double w) {
    double h = act.half[a.i], x = a.px, y = a.py;
    if (k == 0) y += a.ph / 2 + 12;
    else if (k == 1) y -= a.ph / 2 + 9;
    else { x += (k == 2 ? 1 : -1) * (h + w + 1); y += 4; }
    return a(x - w, y - 9, x + w, y + 9);
  }

  private boolean bad(double[] r, double m, Spot a, List<double[]> used, double bot) {
    if (r[0] < 8 || r[2] > W - 8 || r[1] < 150 || r[3] > bot) return true;
    for (double[] q : used) if (hit(q, r, 2, 1)) return true;
    for (double[] q : wall) if (q[4] != a.i && hit(q, r, m, m)) return true;
    return false;
  }

  /** 别人没让完就不抢，免得闪 */
  private boolean busy(double[] r, Spot a) {
    for (Spot b : spots) if (b != a && b.lr != null && b.la > .06 && hit(b.lr, r, 2, 1)) return true;
    return false;
  }

  /** 正在出声的先挑位置，下、上、右、左；压到薯条、压到别人就换，换不开就先不写 */
  private void names(Pen c, double dt) {
    double bot = Math.min(H - 160, sheet.open ? sheetTop() - 6 : 1e9), my = scene == 2 ? fy(.6) : act.youY();
    wall.add(a(W / 2 - act.you[0], my - act.you[1], W / 2 + act.you[0], my + act.you[2], -1));
    List<Spot> it = new ArrayList<>();
    for (Spot a : spots) {
      if (a.gone() || !a.drawn) continue;
      double w = act.half[a.i];
      wall.add(a(a.px - w * .8, a.py - a.ph / 2 + 4, a.px + w * .8, a.py + a.ph / 2 - 2, a.i));
      it.add(a);
    }
    it.sort((p, q) -> rank(q) - rank(p));
    List<double[]> used = new ArrayList<>();
    for (Spot a : it) {
      boolean hot = hot(a), fresh = a.la < .06;
      String s = Stage.ACT[scene][a.i];
      c.font(700, 14);
      double w = c.measure(s) / 2 + 2;
      double[] r = slot(a, a.slot, w);
      boolean ok = !bad(r, -3, a, used, bot) && !(fresh && busy(r, a));
      if (!ok && fresh) for (int k = 0; k < 4; k++) {
        double[] q = slot(a, k, w);
        if (bad(q, 2, a, used, bot) || busy(q, a)) continue;
        a.slot = k;
        r = q;
        ok = true;
        break;
      }
      if (fresh && T < a.rest) ok = false; // 刚退场的先歇半秒
      if (!ok && !fresh) a.rest = T + .5;
      a.lr = r;
      a.la = calm ? ok ? 1 : 0 : clamp(a.la + (ok ? dt * 6 : -dt * 12));
      if (ok) used.add(r);
      if (a.la >= .03) c.label(s, (r[0] + r[2]) / 2, (r[1] + r[3]) / 2, 14, hot ? 700 : 550, hot ? 0xfff7cb4d : 0xfff1ebe6, a.la);
    }
  }

  private boolean hot(Spot a) { return a.lv > .16 || sel == a.i || held == a.i; }

  private int rank(Spot a) { return (held == a.i || sel == a.i ? 9 : 0) + (hot(a) ? 3 : 0) + (a.la > .5 ? 1 : 0); }

  // ---------- 换场景：海鸥落在旧画面的右上角，画面吃不住，歪下去，掉了 ----------
  private Picture leaf;
  private double leafT, leafX, leafY, leafU, leafV;
  private final Bird thief = new Bird(.27);

  private void page(Pen c, double dt) {
    if (leaf == null) return;
    double t = leafT += dt, q = t / .24, r = t < .24 ? .3 * q * q : .3 + (t - .24) * 1.5, f = Math.max(0, t - .15), y = 3900 * f * f, x = -90 * f;
    if (y > H * 1.25 || calm) { leaf = null; return; }
    c.push(x, y - top, r, 1);
    for (int i = 0; i < 7; i++) { c.ink(rgb(0, 0, 0, .09)); c.fillRound(-26 + i * 4, -32 + i * 4, W + 52 - i * 8, 60, 26 - i * 3); }
    c.save();
    c.scale(1 / dp, 1 / dp);
    c.c.drawPicture(leaf);
    c.restore();
    c.ink(rgb(255, 255, 255, .05));
    c.fillRect(0, 0, W, H + top + shift);
    c.pop();
    if (t < .3) {
      leafX = x + Math.cos(r) * W * .8;
      leafY = y - top + Math.sin(r) * W * .8;
      leafU = 140;
      leafV = 260;
    } else {
      leafV -= dt * 4600;
      leafU += dt * 900;
      leafX += leafU * dt;
      leafY += leafV * dt;
    }
  }

  // ---------- 最上面一层：那条线、线上那只、落脚的几只、雨 ----------
  private double wire, lean, lastX;
  private final Bird rider = new Bird(.155);

  private double sag(double u, double x, double buzz) {
    double near = Math.exp(-Math.pow((u - x) / 46, 2)), close = Math.exp(-Math.pow((u - x) / 30, 2));
    return 6 * near + Math.sin(u * .19 + wire) * buzz * Math.sin((u - line.x0) / (W - 22 - line.x0) * Math.PI) * (1 - close);
  }

  private void rope(Pen c, double from, double to, double x, double y, double buzz, double col, double w) {
    c.beginPath();
    for (double u = from; u <= to; u += 3) if (u == from) c.moveTo(u, y + sag(u, x, buzz)); else c.lineTo(u, y + sag(u, x, buzz));
    c.pen(col);
    c.width(w);
    c.cap(true);
    c.stroke();
  }

  @Override
  protected void cover(Pen c, double dt) {
    line.k.to = line.v;
    if (calm) line.k.set(line.v);
    line.k.step(dt);
    double x = line.x(line.k.v), y = line.y() + 12, D = stage.density, buzz = calm ? 0 : live ? sum * 2.2 + D * 1.4 : D * .5;
    wire += dt * (20 + D * 30);
    rope(c, x, W - 20, x, y, buzz, 0x57ffffff, 2.4);
    rope(c, line.x0, x, x, y, buzz, 0xfff7cb4d, 3);
    for (double k : line.snaps) {
      double u = line.x(k);
      if (Math.abs(u - x) <= 16) continue;
      c.ink(k < line.v ? 0xfff7cb4d : 0x80ffffff);
      c.fillRect(u - 1, y + sag(u, x, buzz) - 5, 2, 10);
    }
    ride(c, dt, x, y + sag(x, x, buzz) - 1, D);
    for (Percher p : perch) { p.step(dt); p.draw(c); }
    bits(c, dt, true);
    if (leaf != null && leafT > 0) {
      boolean fly = leafT > .1;
      thief.aimAt(9, 0, Bird.SPREAD, fly ? 1 : 0, Bird.RAISE, fly ? -66 : 0, Bird.AMP, fly ? 64 : 0, Bird.TUCK, leafT > .3 ? 1 : 0, Bird.TAIL, -14, Bird.JAW, 1, Bird.SHOUT, 1, Bird.HR, 22, Bird.HY, -8);
      thief.hz = 11;
      thief.step(dt);
      thief.draw(c, leafX, leafY, thief.k, 1);
    }
    if (scene == 4 && live && !calm) rain(c);
    if (!live && !sheet.open && !msg.on) c.label("从小声开始，20 分钟自己停", W / 2, H - 176, 14, 450, 0xffbdb5b6, 1);
  }

  /** 蹲在滑块上的那只：闹度低它睡觉，拖它就扑腾，闹度高它嚷嚷 */
  private void ride(Pen c, double dt, double x, double y, double D) {
    double v = dt <= 0 ? 0 : (x - lastX) / dt, lv = 0;
    lastX = x;
    lean = lerp(lean, clamp(v / 900, -.4, .4), ease(.2, dt));
    if (live) for (Spot a : spots) lv = Math.max(lv, a.lv);
    Bird r = rider;
    boolean press = line.press > 0;
    r.sleep = lerp(r.sleep, D < .2 && !press ? 1 : 0, ease(.06, dt));
    if (press) {
      r.aimAt(7, 0, Bird.SPREAD, .8, Bird.RAISE, -52, Bird.AMP, 34, Bird.TUCK, 0, Bird.JAW, Math.abs(v) > 120 ? .8 : .1, Bird.HR, 10, Bird.SHOUT, 0);
      r.hz = 8;
    } else if (D > .8) {
      r.aimAt(7, 0, Bird.SPREAD, .55, Bird.RAISE, -56, Bird.AMP, 28, Bird.JAW, live ? .3 + lv : Math.sin(T * 3) > .6 ? .8 : 0, Bird.SHOUT, live && lv > .3 ? 1 : 0, Bird.HR, 18, Bird.HY, -6);
      r.hz = 7;
    } else {
      boolean low = D < .2;
      r.aimAt(low ? 1.4 : 4, 0, Bird.SPREAD, 0, Bird.RAISE, 0, Bird.AMP, 0, Bird.JAW, live && D > .4 ? lv * .5 : 0, Bird.SHOUT, 0, Bird.HR, low ? -18 : -4, Bird.HY, low ? 26 : 0, Bird.HX, low ? 10 : 0);
    }
    r.step(dt);
    r.draw(c, x, y, r.k, 1, lean);
    if (press) c.label(D < .33 ? "有点挤" : D < .75 ? "正热闹" : "全员到齐", clamp(x, 70, W - 60), y - 63, 16, 650, 0xfff7cb4d, 1);
  }

  private void rain(Pen c) {
    double l = clamp(spots[4].gone() ? stage.density * .15 : spots[4].lv * .8 + stage.density * .15), gust = act instanceof Act.Film ? ((Act.Film) act).gust : 0;
    c.beginPath();
    for (int i = 0; i < 70 * l; i++) {
      double q = T * (1.1 + hash1(i) * .5) + hash1(i + 40), p = q % 1, X = hash1(i + 80 + Math.floor(q)) * (W + 60) - 20 - gust * 60 * p, Y = p * (H + 40) - 20;
      c.moveTo(X, Y);
      c.lineTo(X - 2.4 - gust * 14, Y + 13);
    }
    c.pen(rgb(178, 208, 226, l * .42));
    c.width(1.3);
    c.cap(true);
    c.stroke();
  }

  // ---------- 抽屉 ----------
  private void scenes() {
    double tall = clamp(Math.floor((H - 418) / 2 - 36), 60, 92), z = tall / 92; // 屏幕矮就把卡片压矮，五张都露得出来
    Ui.Grid g = new Ui.Grid(this, tall + 36, 3, 2);
    double[] from = {330, 372, 390, 380, 250}, size = {.92, .78, .92, .78, .72};
    for (int k = 0; k < 5; k++) {
      int i = k;
      Ui.Card[] self = new Ui.Card[1];
      self[0] = new Ui.Card(this, NAMES[i], tall, i == scene, c -> {
        double w = self[0].wide() / z, m = 390 / w * .8;
        c.save();
        c.scale(z, z);
        c.save();
        c.translate(w / 2, 0);
        c.scale(1 / m, 1 / m);
        c.translate(-195, -from[i]);
        Ground.draw(i, c, 390, 844);
        c.restore();
        c.push(w / 2, i == 2 ? 48 : 82, i == 2 ? .3 : 0, size[i]);
        if (i == 0) Props.fries(c, 18, 0);
        else if (i == 1) Props.tree(c, 0, 0, true, 0, 0, 0, 0);
        else if (i == 2) Props.car(c, 0xfff7cb4d, "taxi", 0, true);
        else if (i == 3) Props.bag(c, 16, 0);
        else Props.chair(c, 0, 0);
        c.pop();
        c.restore();
      });
      self[0].setOnClickListener(v -> { if (i != scene) host.choose(i); sheet.close(); });
      g.addView(self[0]);
    }
    sheet.show("place", "去哪儿吵", "", null, g);
  }

  private void who(int i) {
    Stage.Point a = stage.points[i];
    sheet.show("who", Stage.ACT[scene][i], WHO[scene][i], next -> sel = -1, Ui.acts(this, Ui.btn(this, a.pinned ? "松开它" : "钉住", 0, () -> {
      if (a.pinned) {
        a.pinned = false;
        if (live) { a.anchorX = a.initialX; a.anchorY = a.initialY; } else a.reset();
      } else a.place(a.x, a.y);
      sheet.close();
    }), Ui.btn(this, "请走", 2, () -> { sheet.close(); leave(i); })));
    sel = i;
  }

  private void leave(int i) {
    Spot a = spots[i];
    a.q.deleted = true;
    knock(a.px, a.py, .3);
    for (int k = 0; k < 9; k++) bit("dust", a.px, a.py, rnd(-140, 140), rnd(-240, -60)).floor(a.py + 40).life(1);
    msg.say(Stage.ACT[scene][i] + "走了", "叫回来", () -> a.q.deleted = false);
  }

  private void mixing() {
    String[] b = BUS[scene];
    Stage s = stage;
    sheet.show("mix", "混音", "拔耳机、切到后台，马上停", null,
        Ui.level(this, "总音量", s.master * 100, v -> s.master = (float) v / 100),
        Ui.level(this, b[0], s.bed * 100, v -> s.bed = (float) v / 100),
        Ui.level(this, b[1], s.main * 100, v -> s.main = (float) v / 100),
        Ui.level(this, b[2], s.extra * 100, v -> s.extra = (float) v / 100),
        scene == 2 ? Ui.toggle(this, "英语粗口", "录音棚里演的，不是现场", s.language, v -> s.language = v) : null,
        Ui.hr(this),
        Ui.item(this, "录音署名", "", "info", false, this::about));
  }

  private void about() {
    host.stop();
    Ui.Group g = new Ui.Group(this, 12);
    Pattern p = Pattern.compile("^(\\S+) (.+?) (CC0|CC BY 4\\.0) (https\\S+?)/?$");
    try (BufferedReader r = new BufferedReader(new InputStreamReader(getContext().getAssets().open("CREDITS.txt"), "UTF-8"))) {
      for (String l; (l = r.readLine()) != null; ) {
        Matcher m = p.matcher(l);
        if (m.find()) g.addView(Ui.credit(this, m.group(2), m.group(1) + " · freesound " + m.group(4).substring(m.group(4).lastIndexOf('/') + 1) + " · " + m.group(3)));
      }
    } catch (IOException e) {
      g.addView(Ui.para(this, "署名没读出来"));
    }
    g.addView(Ui.credit(this, "Geist 字体", "Vercel · SIL OFL 1.1"));
    sheet.show("mix", "录音署名", "", null, Ui.para(this, "纽约和昆明是现场实录，粗口是单独演的。片场是搭的，只有风、雨和远雷。录音都剪过、调过音色和响度，再叠起来放。"), g);
  }

  private void clean() {
    tidy = 4.5;
    for (Stage.Point a : stage.points) { a.pinned = a.deleted = false; a.reset(); }
    bits.clear();
    act.tidy();
    caption();
    sheet.close();
    say("收拾好了，撑不了多久");
  }

  // ---------- 手 ----------
  private double downX, downY;
  private int down = -1;
  private boolean moved;

  @Override
  protected boolean touch(int action, double x, double y, long time) {
    switch (action) {
      case MotionEvent.ACTION_DOWN:
        msg.hush();
        down = -1;
        double best = 1;
        for (Spot a : spots) {
          if (a.gone() || !a.drawn) continue;
          double d = Math.hypot((x - a.px) / 46, (y - a.py) / Math.max(36, a.ph / 2 + 8));
          if (d < best) { best = d; down = a.i; }
        }
        downX = x;
        downY = y;
        moved = false;
        return true;
      case MotionEvent.ACTION_MOVE:
        if (down < 0 || !moved && Math.hypot(x - downX, y - downY) < 8) return true;
        if (!moved) { moved = true; sheet.close(); held = down; }
        Stage.Point q = stage.points[down];
        q.place((float) clamp((x - 44) / (W - 88)), (float) clamp((y - 196) / (H - 372)));
        if (!live) { q.x = q.anchorX; q.y = q.anchorY; }
        return true;
      default:
        held = -1;
        if (moved) {
          Spot a = spots[down];
          if (a.sq != null) { a.sq.v = 1.12; a.sq.d = -7; }
          if (!calm) {
            for (int k = 0; k < 5; k++) bit("smoke", a.px + rnd(-26, 26), a.py + a.ph / 2, rnd(-40, 40), rnd(-16, -4)).life(.5);
            knock(a.px, a.py + a.ph / 2, a.py < 230 ? .34 : .14);
          }
        } else if (action == MotionEvent.ACTION_UP) {
          if (down < 0 || sel == down) sheet.close();
          else who(down);
        }
        moved = false;
        down = -1;
        return true;
    }
  }
}
