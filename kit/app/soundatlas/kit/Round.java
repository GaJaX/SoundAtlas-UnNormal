package app.soundatlas.kit;

import android.graphics.Canvas;
import android.view.View;

/** 圆按钮 */
public final class Round extends View {
  final Shell sh;
  private String ico;
  private final Pen pen = new Pen();

  public Round(Shell sh, String ico) {
    super(sh.getContext());
    this.sh = sh;
    this.ico = ico;
    setClickable(true);
    setFocusable(true);
    Ui.squish(this, .93f);
  }

  public void set(String ico, String spoken) {
    this.ico = ico;
    setContentDescription(spoken);
    invalidate();
  }

  @Override
  protected void onDraw(Canvas q) {
    if (ico.isEmpty()) return;
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    c.disc(24, 24, 24, isPressed() ? 0xd8303036 : 0xb81b1b20);
    Ico.draw(c, ico, 13, 13, 22, Look.INK);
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
