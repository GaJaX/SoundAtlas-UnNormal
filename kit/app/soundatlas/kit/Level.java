package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.graphics.Canvas;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** 整条都能拖的滑块。填充只走到数字前面，数字永远站在干净的底上。 */
public final class Level extends View {
  public interface Show {
    String show(double v);
  }

  final Shell sh;
  final String name;
  final double min, max, step;
  final Show show;
  /** 左边让给图标多少，右边让给数字多少，数字离右边缘多远 */
  double lead, tail = 76, pad = 16;
  int color;
  boolean dim, bare;
  public double v;
  public Line.Set set, end;
  private double nameW, x0, y0, v0;
  private boolean moved;
  private final Pen pen = new Pen();

  public Level(Shell sh, String name, double v, double min, double max, double step, Show show, Line.Set set) {
    super(sh.getContext());
    this.sh = sh;
    this.name = name;
    this.min = min;
    this.max = max;
    this.step = step;
    this.show = show;
    this.set = set;
    color = sh.look.accent;
    setFocusable(true);
    put(v, false);
  }

  public Level color(int c) { color = c; return this; }

  public Level end(Line.Set s) { end = s; return this; }

  /** 混音里的一行：左边让出图标，底色由外面那一行画 */
  public Level row(boolean off) {
    lead = 48;
    tail = 56;
    pad = 4;
    bare = true;
    dim = off;
    invalidate();
    return this;
  }

  public void put(double x, boolean tell) {
    v = clamp(Math.round(x / step) * step, min, max);
    setContentDescription(name + " " + show.show(v));
    invalidate();
    if (tell && set != null) set.set(v);
  }

  private double track() { return getWidth() / sh.dp - tail; }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    double w = getWidth() / sh.dp, h = getHeight() / sh.dp, k = (v - min) / (max - min), at = k * track(), tx = lead > 0 ? lead : 16;
    if (!bare) { c.ink(Look.S2); c.fillRound(0, 0, w, h, 16); }
    c.font(400, 16 * Ui.fs(sh));
    nameW = c.measure(name);
    if (!dim && at > 0) {
      c.save();
      c.beginPath();
      c.path.addRoundRect(0, 0, (float) w, (float) h, 16, 16, android.graphics.Path.Direction.CW);
      c.clip();
      c.ink(rgba(color, .26));
      c.fillRect(0, 0, at, h);
      if (at >= 6 && !(at > tx - 4 && at < tx + nameW + 8)) { c.ink(rgba(color, .85)); c.fillRect(at - 2, 0, 2, h); }
      c.restore();
    }
    c.alpha = dim ? .6 : 1;
    c.align(-1);
    c.ink(Look.INK);
    c.fillText(name, tx, h / 2);
    c.align(1);
    c.font(600, 16 * Ui.fs(sh));
    c.fillText(show.show(v), w - pad, h / 2);
    c.align(0);
    q.restore();
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    double x = e.getX() / sh.dp, y = e.getY() / sh.dp;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        x0 = x;
        y0 = y;
        v0 = v;
        moved = false;
        return true;
      case MotionEvent.ACTION_MOVE:
        if (!moved && (Math.abs(x - x0) < 6 || Math.abs(x - x0) < Math.abs(y - y0))) return true;
        if (!moved) getParent().requestDisallowInterceptTouchEvent(true);
        moved = true;
        put(v0 + (x - x0) / track() * (max - min), true);
        return true;
      case MotionEvent.ACTION_UP:
        if (!moved) put(min + x / track() * (max - min), true);
      default:
        if (end != null && (moved || e.getActionMasked() == MotionEvent.ACTION_UP)) end.set(v);
        return true;
    }
  }

  @Override
  public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n) {
    super.onInitializeAccessibilityNodeInfo(n);
    Ui.range(n, min, max, v);
  }

  @Override
  public boolean performAccessibilityAction(int act, Bundle b) {
    Double to = Ui.ranged(act, b, v, min, max, Math.max(step, (max - min) / 20));
    if (to == null) return super.performAccessibilityAction(act, b);
    put(to, true);
    if (end != null) end.set(v);
    return true;
  }

  @Override
  public CharSequence getAccessibilityClassName() { return "android.widget.SeekBar"; }
}
