package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.graphics.Canvas;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;

/** 那条线。这里管名字、数和手；线和线上的东西由各自的 app 画在最上面那层。 */
public final class Line extends View {
  public interface Set {
    void set(double v);
  }

  final Shell sh;
  public String name = "";
  public double v = .34, x0 = 112, press;
  public final Spring k;
  public double[] snaps = {};
  public Set on;
  /** 手松开了 */
  public Runnable end;
  private final Pen pen = new Pen();
  private double downX, base;
  private boolean moved;

  Line(Shell sh) {
    super(sh.getContext());
    this.sh = sh;
    k = new Spring(.34, sh.look.wild ? 6.5 : 5.5, sh.look.wild ? .55 : .95);
    setFocusable(true);
  }

  public double x(double q) { return lerp(x0, sh.W - 34, q); }

  public double y() { return sh.H - 122; }

  public void bind(String name, double v, Set on, double... snaps) {
    this.name = name;
    this.on = on;
    this.snaps = snaps;
    set(v, false);
    k.set(v);
  }

  public void set(double x, boolean tell) {
    v = clamp(x);
    setContentDescription(name + " " + Math.round(v * 100));
    invalidate();
    if (tell && on != null) on.set(v);
  }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    c.align(-1);
    c.font(400, 15);
    c.ink(Look.INK2);
    c.fillText(name, 20, 26);
    double w = c.measure(name);
    c.font(600, 15);
    c.ink(Look.INK);
    c.fillText(String.valueOf(Math.round(v * 100)), 25 + w, 26);
    c.align(0);
    q.restore();
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    double a = e.getX() / sh.dp, w = x(1) - x(0);
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        sh.msg.hush();
        boolean near = Math.abs(a - x(v)) < 40;
        if (!near && a > x0 - 12) set((a - x0) / w, true);
        base = v;
        downX = a;
        moved = false;
        press = 1;
        return true;
      case MotionEvent.ACTION_MOVE:
        double dx = a - downX;
        if (!moved && Math.abs(dx) < 4) return true;
        moved = true;
        double to = base + dx / w;
        for (double s : snaps) if (Math.abs(to - s) < .02) to = s;
        set(to, true);
        return true;
      default:
        press = 0;
        if (end != null) end.run();
        return true;
    }
  }

  @Override
  public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n) {
    super.onInitializeAccessibilityNodeInfo(n);
    Ui.range(n, 0, 100, v * 100);
  }

  @Override
  public boolean performAccessibilityAction(int act, Bundle b) {
    Double to = Ui.ranged(act, b, v * 100, 0, 100, 5);
    if (to == null) return super.performAccessibilityAction(act, b);
    set(to / 100, true);
    if (end != null) end.run();
    return true;
  }

  @Override
  public CharSequence getAccessibilityClassName() { return SeekBar.class.getName(); }
}
