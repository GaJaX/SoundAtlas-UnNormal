package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.graphics.Canvas;
import android.view.View;

/** 开始和停。整个屏幕最要紧的一个键，抽屉永远盖不住它。 */
public final class Play extends View {
  final Shell sh;
  private String ico = "play", text = "";
  private boolean live;
  private double bg, w = 128;
  /** 右边那排键让出多少地方。时间再长也不伸过去，只收两头的空 */
  double limit = 1e9;
  private long flip;
  private final Pen pen = new Pen();

  Play(Shell sh) {
    super(sh.getContext());
    this.sh = sh;
    setClickable(true);
    setFocusable(true);
    if (!sh.look.wild) Ui.squish(this, .95f);
  }

  double wide() { return Math.min(w, limit); }

  public void set(boolean live, String text, String spoken) {
    if (text.equals(this.text) && live == this.live) return;
    if (live != this.live) flip = System.nanoTime();
    this.live = live;
    this.text = text;
    ico = live ? "stop" : "play";
    setContentDescription(spoken);
    pen.font(640, 18);
    double was = w;
    w = Math.max(sh.look.wild ? 136 : 128, Math.ceil(pen.measure(text) + 29 + 40));
    if (w != was) sh.requestLayout();
    invalidate();
  }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    int bright = sh.look.accent, dark = 0xff2c262b;
    double w = wide();
    double t = sh.calm || flip == 0 || sh.manual ? 1 : clamp((System.nanoTime() - flip) / 2e8), to = live ? 1 : 0;
    bg = live ? t : 1 - t;
    if (t < 1) postInvalidateOnAnimation();
    double back = sh.look.wild ? bright : mixc(bright, dark, bg), fore = sh.look.wild ? sh.look.on : (t > .4 ? live : !live) ? bright : sh.look.on;
    if (isPressed()) back = mixc(back, 0xff000000, .08);
    c.ink(back);
    c.fillRound(0, 0, w, 60, sh.look.wild ? 14 : 30);
    if (sh.look.wild) { // 只有它是用螺丝拧死的
      screw(c, 11.5, 48);
      screw(c, w - 11.5, 120);
    }
    c.font(640, 18);
    double tw = c.measure(text), x = (w - 4 - tw - 29) / 2 + 2 - (sh.look.wild ? 0 : 1);
    if (sh.look.wild) x = (w - tw - 29) / 2;
    Ico.draw(c, ico, x, 20, 20, fore);
    c.align(-1);
    c.ink(fore);
    c.fillText(text, x + 29, 30);
    c.align(0);
    q.restore();
  }

  private void screw(Pen c, double x, double deg) {
    c.push(x, 30, (deg - 90) * RAD, 1);
    c.disc(0, 0, 3.5, 0xff6b5410);
    c.line(a(-3.4, 0, 3.4, 0), 0xfff7cb4d, 1.4, true);
    c.pop();
  }

  @Override
  protected void drawableStateChanged() {
    super.drawableStateChanged();
    invalidate();
  }

  @Override
  public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }
}
