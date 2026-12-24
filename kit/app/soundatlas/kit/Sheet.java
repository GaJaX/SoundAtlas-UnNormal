package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** 抽屉：从那条线后面升起来，永远停在它上面，停止键盖不住。 */
public final class Sheet extends LinearLayout {
  public interface Off {
    /** next 是接着要开的抽屉，空串是真关了 */
    void off(String next);
  }

  final Shell sh;
  public boolean open;
  public String kind = "";
  public final Spring y, r;
  public double drag, h;
  private Off off;
  private double up;
  private final Pen pen = new Pen();
  private final FrameLayout grab;
  private final LinearLayout top, col;
  private final TextView title;
  private final TextView sub;
  private final Scroll body;
  private final List<Integer> stops = new ArrayList<>();

  Sheet(Shell sh) {
    super(sh.getContext());
    this.sh = sh;
    y = new Spring(1, sh.look.sheetHz, sh.look.sheetZ);
    r = new Spring(0, 2.4, .3);
    setOrientation(VERTICAL);
    setWillNotDraw(false);
    setVisibility(GONE);
    setClickable(true); // 点在空白处不漏给地图
    grab = new FrameLayout(getContext());
    addView(grab, new LayoutParams(-1, sh.px(14)));
    top = new LinearLayout(getContext());
    top.setGravity(Gravity.CENTER_VERTICAL);
    top.setPadding(sh.px(12), sh.px(4), sh.px(12), 0);
    top.setMinimumHeight(sh.px(52));
    top.setClipToPadding(false);
    top.setClipChildren(false);
    LinearLayout words = Ui.column(sh);
    words.addView(title = Ui.text(sh, "", 22, 620, 28, Look.INK));
    words.addView(sub = Ui.text(sh, "", 14, 400, 20, Look.MUTE));
    title.setAccessibilityHeading(true);
    top.addView(words, new LayoutParams(0, -2, 1));
    View x = new View(getContext()) {
      final Pen p = new Pen();

      @Override
      protected void onDraw(Canvas q) {
        q.save();
        q.scale(sh.dp, sh.dp);
        // 叉的墨迹右边缘正好压在 20 那条线上
        Ico.draw(p.on(q), "close", 54 - 18 - 20 + 4.2, 14, 20, Look.INK2);
        q.restore();
      }

      @Override
      public CharSequence getAccessibilityClassName() { return "android.widget.Button"; }
    };
    x.setContentDescription("关上");
    x.setOnClickListener(v -> close());
    LayoutParams xp = new LayoutParams(sh.px(54), sh.px(48));
    xp.rightMargin = -sh.px(18);
    top.addView(x, xp);
    addView(top, new LayoutParams(-1, -2));
    body = new Scroll();
    col = Ui.column(sh);
    col.setPadding(sh.px(12), sh.px(6), sh.px(12), sh.px(12));
    body.addView(col, new FrameLayout.LayoutParams(-1, -2));
    addView(body, new LayoutParams(-1, -2));
    OnTouchListener pull = this::pull;
    grab.setOnTouchListener(pull);
    top.setOnTouchListener(pull);
    setOutlineProvider(new ViewOutlineProvider() {
      @Override
      public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight() + (int) Math.ceil(up * sh.dp), 26 * sh.dp); }
    });
    setClipToOutline(true);
    setElevation(sh.px(18));
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
    p.setMargins(sh.px(8), 0, sh.px(8), sh.px(4));
    setLayoutParams(p);
  }

  /** 换内容时上沿接着原来的高度走，不重新进场 */
  public void show(String kind, String name, String small, Off off, View... rows) {
    boolean again = getVisibility() == VISIBLE;
    double from = again ? h * (1 - y.v) - 8 * y.v : 0;
    if (open && this.off != null) {
      Off f = this.off;
      this.off = null;
      f.off(kind);
    }
    this.kind = kind;
    this.off = off;
    open = true;
    title.setText(name);
    sub(small);
    col.removeAllViews();
    for (View v : rows) if (v != null) col.addView(v);
    setVisibility(VISIBLE);
    body.scrollTo(0, 0);
    fit();
    if (again) {
      y.v = 1 - (from + 8) / (h + 8);
      if (sh.look.tilt > 0) r.d += rnd(-30, 30);
    } else {
      y.v = 1;
      y.d = 0;
      r.v = sh.look.tilt * 3;
    }
    y.to = 0;
    step(0);
    marks();
    sh.onSheet(true);
    if (sh.onSheetChange != null) sh.onSheetChange.run();
    title.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
  }

  public void sub(String s) {
    boolean has = s != null && !s.isEmpty();
    sub.setText(has ? s : "");
    sub.setVisibility(has ? VISIBLE : GONE);
  }

  /** 放得下就全放；放不下就停在两行中间，露一点渐隐。大块的东西放不下，就露半张，看得出下面还有 */
  public void fit() {
    if (!open) return;
    double max = sh.H - 152 - Math.max(126, 40 + sh.head.h + 4);
    int w = MeasureSpec.makeMeasureSpec(sh.px(sh.W) - 2 * sh.px(8), MeasureSpec.EXACTLY), free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
    top.measure(w, free);
    col.measure(w, free);
    col.layout(0, 0, col.getMeasuredWidth(), col.getMeasuredHeight());
    double head = sh.px(14) + top.getMeasuredHeight(), full = col.getMeasuredHeight();
    stops.clear();
    int bh = LayoutParams.WRAP_CONTENT;
    if (head + full > max * sh.dp) {
      double end = 0, room = Math.max(sh.px(96), max * sh.dp - head - sh.px(14)); // 再矮也留一截能看能滑
      for (int i = 0; i < col.getChildCount(); i++) {
        View v = col.getChildAt(i);
        if (v instanceof Ui.Group || v instanceof Ui.Grid) for (int j = 0; j < ((ViewGroup) v).getChildCount(); j++) end = stop(v.getTop(), ((ViewGroup) v).getChildAt(j), room, end);
        else end = stop(0, v, room, end);
      }
      if (room - end > sh.px(64)) end = room;
      bh = (int) Math.round(end + sh.px(14));
    }
    body.fixed = bh;
    LayoutParams p = (LayoutParams) body.getLayoutParams();
    p.height = bh;
    body.setLayoutParams(p);
    h = (head + (bh < 0 ? full : bh)) / sh.dp;
    // 自己先量好摆好：第一帧就要用高度，等不到系统下一轮布局
    measure(w, free);
    ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) getLayoutParams();
    int b = sh.well.getHeight() - m.bottomMargin;
    layout(m.leftMargin, b - getMeasuredHeight(), m.leftMargin + getMeasuredWidth(), b);
  }

  private double stop(int base, View v, double room, double end) {
    stops.add(base + v.getTop() - sh.px(6));
    double z = base + v.getBottom();
    return z <= room ? Math.max(end, z) : end;
  }

  public void close() {
    if (!open) return;
    open = false;
    y.to = 1;
    Off f = off;
    off = null;
    kind = "";
    marks();
    if (f != null) f.off("");
    sh.onSheet(false);
    if (sh.onSheetChange != null) sh.onSheetChange.run();
  }

  private void marks() { for (Quick q : new Quick[] {sh.q1, sh.q2, sh.q3}) q.mark(kind); }

  void step(double dt) {
    if (getVisibility() != VISIBLE) return;
    if (sh.calm) { y.set(y.to); r.set(0); }
    y.step(dt);
    r.step(dt);
    if (!open && y.v > .985) {
      setVisibility(GONE);
      y.set(1);
      return;
    }
    double o = y.v * (h + 8) + drag, was = up;
    up = Math.max(0, -o); // 高出去的部分用自己的身子补上，底边不离线
    setTranslationY((float) (o * sh.dp));
    setRotation((float) r.v);
    setPivotY((float) ((h + up) * sh.dp / 2));
    if (up != was) { invalidateOutline(); invalidate(); }
  }

  double topAt() { return getVisibility() != VISIBLE ? sh.H - 152 : sh.H - 152 - h + y.v * (h + 8) + drag; }

  @Override
  protected void onDraw(Canvas q) {
    Pen c = pen.on(q);
    q.save();
    q.scale(sh.dp, sh.dp);
    double w = getWidth() / sh.dp, H = getHeight() / sh.dp + up;
    c.ink(Look.S1);
    c.fillRound(0, 0, w, H, 26);
    c.pen(Look.EDGE);
    c.width(1);
    c.strokeRound(.5, .5, w - 1, H - 1, 25.5);
    c.ink(0x33ffffff);
    c.fillRound(w / 2 - 18, 11, 36, 4, 2);
    q.restore();
  }

  // ---------- 手拉 ----------
  private double y0;
  private VelocityTracker vt;

  private boolean pull(View v, MotionEvent e) {
    MotionEvent q = MotionEvent.obtain(e);
    q.setLocation(e.getRawX(), e.getRawY()); // 自己在动，用屏幕坐标量
    double at = e.getRawY() / sh.dp;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        y0 = at - drag;
        vt = VelocityTracker.obtain();
        vt.addMovement(q);
        break;
      case MotionEvent.ACTION_MOVE:
        double d = at - y0;
        drag = d < 0 ? -Math.sqrt(-d) * 1.6 : d;
        if (vt != null) vt.addMovement(q);
        break;
      default:
        double sp = 0, L = h + 8, was = drag;
        if (vt != null) {
          vt.addMovement(q);
          vt.computeCurrentVelocity(1000);
          sp = vt.getYVelocity() / sh.dp;
          vt.recycle();
          vt = null;
        }
        drag = 0;
        y.v += was / L;
        y.d = sp / L;
        if (was + sp * .12 > Math.min(110, L * .34)) close();
    }
    q.recycle();
    return true;
  }

  /** 列表：松手以后停在整行上，上下边缘渐隐 */
  private final class Scroll extends ScrollView {
    int fixed = -2;
    private ValueAnimator glide;

    Scroll() {
      super(sh.getContext());
      setVerticalScrollBarEnabled(false);
      setVerticalFadingEdgeEnabled(true);
      setFadingEdgeLength(sh.px(16));
      setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
      setClipToPadding(false);
    }

    @Override
    public int getSolidColor() { return Look.S1; }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
      if (glide != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) glide.cancel();
      return super.onInterceptTouchEvent(e);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
      boolean b = super.onTouchEvent(e);
      if (e.getActionMasked() == MotionEvent.ACTION_UP && fixed > 0 && (glide == null || !glide.isRunning())) settle(0);
      return b;
    }

    @Override
    public void fling(int v) { settle(v); }

    private void settle(int v) {
      int max = Math.max(0, col.getHeight() - getHeight()), to = (int) clamp(getScrollY() + v * .22, 0, max), best = to, gap = Integer.MAX_VALUE;
      for (int s : stops) if (Math.abs(s - to) < gap) { gap = Math.abs(s - to); best = s; }
      if (Math.abs(max - to) < gap) best = max;
      best = (int) clamp(best, 0, max);
      if (best == getScrollY()) return;
      glide = ValueAnimator.ofInt(getScrollY(), best);
      glide.setDuration((long) clamp(220 + Math.abs(best - getScrollY()) / sh.dp * .7, 220, 620));
      glide.setInterpolator(Ui.OUT);
      glide.addUpdateListener(a -> scrollTo(0, (int) a.getAnimatedValue()));
      glide.start();
    }
  }
}
