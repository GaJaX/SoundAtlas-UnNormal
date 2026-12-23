package app.soundatlas.kit;

import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 提示：就一行，压在线上面。带撤销的留 5 秒，不带的 2.6 秒。 */
public final class Msg extends LinearLayout {
  final Shell sh;
  final TextView text, act;
  public boolean on;
  private final Pen pen = new Pen();
  private final Runnable off = this::hush;

  Msg(Shell sh) {
    super(sh.getContext());
    this.sh = sh;
    setWillNotDraw(false);
    setGravity(Gravity.CENTER_VERTICAL);
    addView(text = Ui.text(sh, "", 15, 400, 22, Look.INK));
    addView(act = Ui.text(sh, "", 15, 600, 22, sh.look.accent), new LayoutParams(-2, sh.px(48)));
    act.setGravity(Gravity.CENTER);
    act.setPadding(sh.px(14), 0, sh.px(14), 0);
    setAlpha(0);
    setVisibility(INVISIBLE);
    setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
  }

  public void say(String s, String action, Runnable fn) {
    removeCallbacks(off);
    text.setText(s);
    boolean a = action != null;
    text.setPadding(sh.px(16), sh.px(a ? 0 : 9), sh.px(a ? 0 : 16), sh.px(a ? 0 : 9));
    act.setVisibility(a ? VISIBLE : GONE);
    act.setText(a ? action : "");
    act.setOnClickListener(a ? v -> { hush(); fn.run(); } : null);
    sh.requestLayout();
    setVisibility(VISIBLE);
    if (!on) setTranslationY(sh.px(8));
    on = true;
    animate().alpha(1).translationY(0).setDuration(240).setInterpolator(Ui.OUT).withEndAction(null);
    postDelayed(off, a ? 5000 : 2600);
  }

  /** 一直留着，等人选 */
  public void hold(String s, String action, Runnable fn) {
    say(s, action, fn);
    removeCallbacks(off);
  }

  public void hush() {
    if (!on) return;
    on = false;
    removeCallbacks(off);
    animate().alpha(0).translationY(sh.px(8)).setDuration(240).withEndAction(() -> setVisibility(INVISIBLE));
  }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    double w = getWidth() / sh.dp, h = getHeight() / sh.dp, r = act.getVisibility() == View.VISIBLE ? 24 : 18;
    c.ink(0xee1b1b20);
    c.fillRound(0, 0, w, h, r);
    c.pen(Look.EDGE);
    c.width(1);
    c.strokeRound(.5, .5, w - 1, h - 1, r - .5);
    q.restore();
  }
}
