package app.soundatlas.kit;

import android.graphics.Canvas;
import android.view.View;

/** 手边的一个键：图标在上，字在下 */
public final class Quick extends View {
  final Shell sh;
  private String ico = "", name = "";
  /** 它开的是哪个抽屉；那个抽屉开着的时候它是亮的 */
  public String kind;
  boolean lit;
  private final Pen pen = new Pen();

  Quick(Shell sh) {
    super(sh.getContext());
    this.sh = sh;
    setClickable(true);
    setFocusable(true);
  }

  public Quick set(String name, String ico, String kind, Runnable fn) {
    this.ico = ico;
    this.kind = kind;
    name(name);
    setOnClickListener(v -> fn.run());
    return this;
  }

  public void name(String s) {
    if (s.equals(name)) return;
    name = s;
    setContentDescription(s);
    invalidate();
  }

  void mark(String open) {
    boolean b = kind != null && kind.equals(open);
    if (b == lit) return;
    lit = b;
    invalidate();
  }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    double w = getWidth() / sh.dp;
    if (isPressed()) { c.ink(0x14ffffff); c.fillRound(0, 0, w, 60, 18); }
    double k = isPressed() ? .93 : 1;
    c.push(w / 2, 19.5, 0, k);
    Ico.draw(c, ico, -12, -12, 24, lit ? sh.look.accent : Look.INK);
    c.pop();
    c.font(400, 13);
    c.ink(lit ? sh.look.accent : Look.INK2);
    c.fillText(name, w / 2, 43.5);
    q.restore();
  }

  @Override
  protected void drawableStateChanged() {
    super.drawableStateChanged();
    invalidate();
  }

  @Override
  public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }
}
