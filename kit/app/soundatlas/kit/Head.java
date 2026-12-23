package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.graphics.Canvas;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;

/** 标题，一个字一个弹簧；下面一行小字。整块点一下换地方。 */
public final class Head extends View {
  public static final class Glyph {
    public String s;
    public Spring x, y, r;
    /** 平时该垂多少、歪多少 */
    public double sag, turn;
    /** 在屏幕上的位置：横向正中、上沿 */
    public double bx, by;
    double a, w;
  }

  final Shell sh;
  public Glyph[] g = {};
  public String text = "", sub = "";
  double w = 100, h = 100, t, subW;
  private String cut = "";
  private final Pen pen = new Pen();
  private boolean moving = true;

  Head(Shell sh) {
    super(sh.getContext());
    this.sh = sh;
    setClickable(true);
    setFocusable(true);
  }

  public void set(String s) {
    text = s;
    String one = s.replace("\n", "");
    g = new Glyph[one.length()];
    for (int i = 0; i < g.length; i++) {
      Glyph o = g[i] = new Glyph();
      o.s = one.substring(i, i + 1);
      o.x = new Spring(0, sh.look.hz, sh.look.z);
      o.y = new Spring(0, sh.look.hz, sh.look.z);
      o.r = new Spring(0, sh.look.hz, sh.look.z);
      o.y.v = sh.look.wild ? -46 - rnd(0, 40) : 10;
      o.r.v = sh.look.tilt * rnd(-24, 24);
    }
    t = 0;
    moving = true;
    fit();
    say();
    sh.requestLayout();
  }

  public void sub(String s) {
    if (s.equals(sub)) return;
    sub = s;
    fit();
    say();
    sh.requestLayout();
    invalidate();
  }

  private void say() { setContentDescription(text.replace("\n", "") + "。" + sub + "。换地方"); }

  void fit() {
    pen.font(640, sh.look.titleSize);
    pen.spacing(-.01);
    double wide = 0;
    int i = 0, row = 0;
    for (String ln : text.split("\n")) {
      double x = 0;
      for (int k = 0; k < ln.length(); k++, i++) {
        Glyph o = g[i];
        o.w = pen.measure(o.s);
        o.bx = 20 + x + o.w / 2;
        o.by = 40 + row * sh.look.titleLine;
        x += o.w;
      }
      wide = Math.max(wide, x);
      row++;
    }
    pen.spacing(0);
    pen.font(400, 16);
    cut = sub;
    while (cut.length() > 2 && pen.measure(cut) > sh.W - 96 - 30) cut = cut.substring(0, cut.length() - 2) + "…";
    subW = pen.measure(cut);
    w = clamp(Math.max(wide, subW + 21) + 8, 48, Math.max(48, sh.W - 96));
    h = Math.max(48, row * sh.look.titleLine + 4 + 24 + 6);
  }

  void step(double dt) {
    t += dt;
    boolean busy = false;
    for (int i = 0; i < g.length; i++) {
      Glyph o = g[i];
      if (sh.calm) {
        o.x.set(0); o.y.set(0); o.r.set(0);
        o.a = 1;
        continue;
      }
      if (t <= i * .035) { busy = true; continue; }
      o.y.to = o.sag;
      o.r.to = o.turn;
      o.x.step(dt); o.y.step(dt); o.r.step(dt);
      o.a = Math.min(1, o.a + dt * (sh.look.wild ? 9 : 2.6));
      if (o.a < 1 || Math.abs(o.x.d) + Math.abs(o.y.d) + Math.abs(o.r.d) > .05 || Math.abs(o.y.v - o.sag) + Math.abs(o.r.v - o.turn) > .02) busy = true;
    }
    if (busy || moving) invalidate();
    moving = busy;
  }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    double L = sh.look.titleLine;
    c.font(640, sh.look.titleSize);
    c.ink(sh.look.accent);
    for (Glyph o : g) {
      if (o.a <= 0) continue;
      c.save();
      c.alpha = o.a;
      c.translate(o.bx - 20 + o.x.v, o.by - 40 + L * .9 + o.y.v);
      c.rotate(o.r.v * RAD);
      c.fillText(o.s, 0, -L * .4);
      c.restore();
    }
    double y = h - 6 - 12;
    c.font(400, 16);
    c.align(-1);
    c.ink(isPressed() ? Look.INK : Look.INK2);
    c.fillText(cut, 0, y);
    c.align(0);
    c.alpha = .75;
    Ico.draw(c, "down", subW + 5, y - 8, 16, Look.INK2);
    q.restore();
  }

  @Override
  protected void drawableStateChanged() {
    super.drawableStateChanged();
    invalidate();
  }

  @Override
  public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n) {
    super.onInitializeAccessibilityNodeInfo(n);
    n.setClassName(Button.class.getName());
    n.setHeading(true);
  }
}
