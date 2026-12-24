package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.animation.TimeInterpolator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;

/** 抽屉里的控件。左边只有三条线：20（框、图标、散文字）、36（框里的字）、68（图标后面的字）。 */
public final class Ui {
  public static final TimeInterpolator OUT = new PathInterpolator(.2f, .7f, .2f, 1), BOUNCE = new PathInterpolator(.3f, 1.5f, .5f, 1);
  private static final int[] DOWN = {android.R.attr.state_pressed}, ANY = {};

  private Ui() {}

  /** 系统字号调大时跟着大一点，但不能把一行撑破 */
  public static double fs(Shell sh) { return clamp(sh.getResources().getConfiguration().fontScale, 1, 1.15); }

  public static TextView text(Shell sh, String s, double size, int weight, double line, int color) {
    TextView t = new TextView(sh.getContext());
    double k = fs(sh);
    t.setIncludeFontPadding(false);
    t.setTypeface(Type.of(weight));
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, (float) (size * k * sh.dp));
    t.setLineHeight(sh.px(line * k));
    t.setFontFeatureSettings("tnum");
    t.setTextColor(color);
    t.setText(s);
    return t;
  }

  /** 按下去缩一点，松开弹回来 */
  public static void squish(View v, float k) {
    StateListAnimator a = new StateListAnimator();
    a.addState(DOWN, zoom(v, k, 80, OUT));
    a.addState(ANY, zoom(v, 1, 360, BOUNCE));
    v.setStateListAnimator(a);
  }

  private static AnimatorSet zoom(View v, float k, long ms, TimeInterpolator i) {
    AnimatorSet s = new AnimatorSet();
    s.playTogether(ObjectAnimator.ofFloat(v, "scaleX", k), ObjectAnimator.ofFloat(v, "scaleY", k));
    s.setDuration(ms);
    s.setInterpolator(i);
    return s;
  }

  public static GradientDrawable round(Shell sh, int color, double r) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius((float) (r * sh.dp));
    return d;
  }

  public static StateListDrawable pressed(Shell sh, int color, int down, double r) {
    StateListDrawable d = new StateListDrawable();
    d.addState(DOWN, round(sh, down, r));
    d.addState(ANY, round(sh, color, r));
    return d;
  }

  public static LinearLayout column(Shell sh) {
    LinearLayout l = new LinearLayout(sh.getContext());
    l.setOrientation(LinearLayout.VERTICAL);
    l.setClipChildren(false);
    l.setClipToPadding(false);
    return l;
  }

  static LinearLayout.LayoutParams at(Shell sh, double h, double top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, h > 0 ? sh.px(h) : -2);
    p.topMargin = sh.px(top);
    return p;
  }

  /** 一组行；抽屉放不下时按里面的行来停 */
  public static final class Group extends LinearLayout {
    public Group(Shell sh, double top) {
      super(sh.getContext());
      setOrientation(VERTICAL);
      setClipChildren(false);
      setLayoutParams(at(sh, 0, top));
    }
  }

  // ---------- 滑块 ----------
  public static String percent(double v) { return Math.round(v) + "%"; }

  public static Level level(Shell sh, String name, double v, double min, double max, double step, Level.Show show, Line.Set set) {
    Level l = new Level(sh, name, v, min, max, step, show, set);
    l.setLayoutParams(at(sh, 52, 8));
    return l;
  }

  public static Level level(Shell sh, String name, double v, Line.Set set) { return level(sh, name, v, 0, 100, 1, Ui::percent, set); }

  static void range(AccessibilityNodeInfo n, double min, double max, double v) {
    n.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, (float) min, (float) max, (float) v));
    n.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
    if (v < max) n.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
    if (v > min) n.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
  }

  static Double ranged(int act, Bundle b, double v, double min, double max, double step) {
    if (act == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return Math.min(max, v + step);
    if (act == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return Math.max(min, v - step);
    if (act == android.R.id.accessibilityActionSetProgress && b != null) return clamp(b.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE), min, max);
    return null;
  }

  // ---------- 一行 ----------
  /** 图标 + 字 + 小字；图标可以没有，右边可以有个点或者开关 */
  public static final class Item extends LinearLayout {
    final Shell sh;
    final String ico;
    boolean on, sw;
    double knob;
    private final Pen pen = new Pen();
    public final TextView name, small;

    Item(Shell sh, String s, String sub, String ico, boolean on, boolean sw) {
      super(sh.getContext());
      this.sh = sh;
      this.ico = ico;
      this.on = on;
      this.sw = sw;
      knob = on ? 1 : 0;
      setWillNotDraw(false);
      setGravity(Gravity.CENTER_VERTICAL);
      setMinimumHeight(sh.px(56));
      setPadding(sh.px(ico == null ? 0 : 48), sh.px(6), sh.px(sw ? 62 : on ? 20 : 0), sh.px(6));
      LinearLayout w = column(sh);
      w.addView(name = text(sh, s, 17, 400, 24, on && !sw ? sh.look.accent : Look.INK));
      small = text(sh, sub == null ? "" : sub, 14, 400, 20, Look.MUTE);
      small.setVisibility(sub == null || sub.isEmpty() ? GONE : VISIBLE);
      w.addView(small);
      addView(w, new LayoutParams(0, -2, 1));
      setLayoutParams(at(sh, 0, 0));
      setClickable(true);
      setFocusable(true);
    }

    @Override
    protected void onDraw(Canvas q) {
      Pen c = pen.on(q);
      q.save();
      q.scale(sh.dp, sh.dp);
      double w = getWidth() / sh.dp, h = getHeight() / sh.dp;
      if (isPressed()) { c.ink(0x0dffffff); c.fillRound(-7, 0, w + 14, h, 14); }
      if (ico != null) Ico.draw(c, ico, ico.equals("out") ? -4.1 : ico.equals("flow") ? -2.1 : ico.equals("info") ? -2.4 : -3, h / 2 - 12, 24, on && !sw ? sh.look.accent : Look.INK2);
      if (sw) {
        double to = on ? 1 : 0;
        knob = sh.calm || sh.manual ? to : lerp(knob, to, .3);
        if (Math.abs(knob - to) > .01) postInvalidateOnAnimation();
        c.ink(mixc(0xff4a4a54, sh.look.accent, knob));
        c.fillRound(w - 50, h / 2 - 15, 50, 30, 15);
        c.disc(w - 35 + knob * 20, h / 2, 12, mixc(Look.INK, sh.look.on, knob));
      } else if (on) c.disc(w - 4, h / 2, 4, sh.look.accent);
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
      if (sw) { n.setCheckable(true); n.setChecked(on); } else n.setSelected(on);
    }

    @Override
    public CharSequence getAccessibilityClassName() { return sw ? "android.widget.Switch" : "android.widget.Button"; }
  }

  public static Item item(Shell sh, String name, String sub, String ico, boolean on, Runnable fn) {
    Item i = new Item(sh, name, sub, ico, on, false);
    i.setOnClickListener(v -> fn.run());
    return i;
  }

  public static Item toggle(Shell sh, String name, String sub, boolean on, Consumer<Boolean> set) {
    Item i = new Item(sh, name, sub, null, on, true);
    i.setOnClickListener(v -> {
      i.on = !i.on;
      i.invalidate();
      set.accept(i.on);
    });
    return i;
  }

  // ---------- 按钮 ----------
  public static TextView btn(Shell sh, String s, int kind, Runnable fn) { // 0 平常，1 主要，2 危险
    TextView b = text(sh, s, 16, 550, 22, kind == 1 ? sh.look.on : kind == 2 ? Look.WARN : Look.INK);
    b.setGravity(Gravity.CENTER);
    b.setSingleLine();
    b.setBackground(kind == 1 ? pressed(sh, sh.look.accent, (int) mixc(sh.look.accent, 0xff000000, .08), 16) : pressed(sh, Look.S2, Look.S3, 16));
    b.setOnClickListener(v -> fn.run());
    b.setAccessibilityDelegate(new View.AccessibilityDelegate() {
      @Override
      public void onInitializeAccessibilityNodeInfo(View v, AccessibilityNodeInfo n) {
        super.onInitializeAccessibilityNodeInfo(v, n);
        n.setClassName("android.widget.Button");
      }
    });
    squish(b, .97f);
    return b;
  }

  public static View acts(Shell sh, View... b) {
    LinearLayout l = new LinearLayout(sh.getContext());
    l.setClipChildren(false);
    for (View v : b) {
      if (v == null) continue;
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
      if (l.getChildCount() > 0) p.leftMargin = sh.px(8);
      l.addView(v, p);
    }
    l.setLayoutParams(at(sh, 52, 12));
    return l;
  }

  /** 几选一 */
  public static View seg(Shell sh, String name, String[] opts, int at, Consumer<Integer> set) {
    LinearLayout l = new LinearLayout(sh.getContext());
    l.setGravity(Gravity.CENTER_VERTICAL);
    l.setPadding(sh.px(16), 0, sh.px(4), 0);
    l.setBackground(round(sh, Look.S2, 16));
    l.addView(text(sh, name, 16, 400, 22, Look.INK), new LinearLayout.LayoutParams(0, -2, 1));
    TextView[] b = new TextView[opts.length];
    int[] now = {at};
    Runnable paint = () -> {
      for (int i = 0; i < b.length; i++) {
        boolean on = i == now[0];
        b[i].setBackground(on ? round(sh, sh.look.accent, 13) : null);
        b[i].setTextColor(on ? sh.look.on : Look.INK2);
        b[i].setTypeface(Type.of(on ? 600 : 400));
        b[i].setSelected(on);
      }
    };
    for (int i = 0; i < b.length; i++) {
      int n = i;
      b[i] = text(sh, opts[i], 16, 400, 22, Look.INK2);
      b[i].setGravity(Gravity.CENTER);
      b[i].setMinWidth(sh.px(52));
      b[i].setPadding(sh.px(13), 0, sh.px(13), 0);
      b[i].setContentDescription(name + " " + opts[i]);
      b[i].setOnClickListener(v -> {
        now[0] = n;
        paint.run();
        set.accept(n);
      });
      l.addView(b[i], new LinearLayout.LayoutParams(-2, sh.px(44)));
    }
    paint.run();
    l.setLayoutParams(at(sh, 52, 8));
    return l;
  }

  public static View hr(Shell sh) {
    View v = new View(sh.getContext());
    v.setBackgroundColor(0x14ffffff);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, sh.px(1)));
    p.setMargins(0, sh.px(12), 0, sh.px(4));
    v.setLayoutParams(p);
    return v;
  }

  public static TextView para(Shell sh, String s) {
    TextView t = text(sh, s, 15, 400, 24, Look.INK2);
    t.setLayoutParams(at(sh, 0, 10));
    return t;
  }

  /** 一条署名 */
  public static View credit(Shell sh, String a, String b) {
    LinearLayout l = column(sh);
    View h = new View(sh.getContext());
    h.setBackgroundColor(0x12ffffff);
    l.addView(h, new LinearLayout.LayoutParams(-1, Math.max(1, sh.px(1))));
    TextView t = text(sh, a, 15, 400, 22, Look.INK), s = text(sh, b, 13, 400, 19, Look.MUTE);
    LinearLayout.LayoutParams p = at(sh, 0, 9), q = at(sh, 0, 0);
    q.bottomMargin = sh.px(9);
    l.addView(t, p);
    l.addView(s, q);
    l.setLayoutParams(at(sh, 0, 0));
    return l;
  }

  // ---------- 图卡 ----------
  /** 每排几个，等宽，间隔 8 */
  public static final class Grid extends ViewGroup {
    final Shell sh;
    final int[] rows;
    final double each;

    public Grid(Shell sh, double each, int... rows) {
      super(sh.getContext());
      this.sh = sh;
      this.rows = rows;
      this.each = each;
      setClipChildren(false);
      setLayoutParams(at(sh, 0, 0));
    }

    @Override
    protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), rows.length * sh.px(each) + (rows.length - 1) * sh.px(8)); }

    @Override
    protected void onLayout(boolean c, int l, int t, int r, int b) {
      int i = 0, g = sh.px(8), hh = sh.px(each);
      for (int y = 0; y < rows.length; y++) {
        int n = rows[y];
        for (int k = 0; k < n && i < getChildCount(); k++, i++) {
          View v = getChildAt(i);
          int a = Math.round((r - l + g) * k / (float) n), z = Math.round((r - l + g) * (k + 1) / (float) n) - g, top = y * (hh + g);
          v.measure(MeasureSpec.makeMeasureSpec(z - a, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(hh, MeasureSpec.EXACTLY));
          v.layout(a, top, z, top + hh);
        }
      }
    }
  }

  /** 上面一张图，下面一行字 */
  public static final class Card extends View {
    final Shell sh;
    final String name;
    boolean on;
    final double tall;
    final Pen.Draw art;
    private Bitmap pic;
    private final Pen pen = new Pen();

    /** art 在宽 = 卡片宽、高 = tall 的格子里画 */
    public Card(Shell sh, String name, double tall, boolean on, Pen.Draw art) {
      super(sh.getContext());
      this.sh = sh;
      this.name = name;
      this.on = on;
      this.tall = tall;
      this.art = art;
      setContentDescription(name);
      setSelected(on);
      setClickable(true);
      setFocusable(true);
      setClipToOutline(true);
      setBackground(round(sh, Look.S2, 18));
    }

    private boolean busy;

    private Bitmap bake(int w, int h) {
      Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
      Canvas k = new Canvas(b);
      k.scale(sh.dp, sh.dp);
      art.draw(new Pen().on(k));
      return b;
    }

    public double wide() { return getWidth() / sh.dp; }

    public void on(boolean b) {
      on = b;
      setSelected(b);
      invalidate();
    }

    @Override
    protected void onDraw(Canvas q) {
      if (pic == null && !busy) { // 纸片影子只有软件画布画得准，也只用画一次
        int a = getWidth(), z = sh.px(tall);
        if (sh.manual) pic = bake(a, z);
        else {
          busy = true;
          Shell.desk.execute(() -> {
            Bitmap b = bake(a, z);
            sh.post(() -> { pic = b; busy = false; invalidate(); });
          });
        }
      }
      if (pic != null) q.drawBitmap(pic, 0, 0, null);
      Pen c = pen.on(q);
      q.save();
      q.scale(sh.dp, sh.dp);
      double w = wide(), h = getHeight() / sh.dp;
      c.font(on ? 600 : 400, 15);
      c.ink(on ? sh.look.accent : Look.INK2);
      c.fillText(name, w / 2, tall + 8 + 10);
      if (on) { c.pen(sh.look.accent); c.width(2); c.strokeRound(1, 1, w - 2, h - 2, 17); }
      if (isPressed()) { c.ink(0x14ffffff); c.fillRound(0, 0, w, h, 18); }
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
}
