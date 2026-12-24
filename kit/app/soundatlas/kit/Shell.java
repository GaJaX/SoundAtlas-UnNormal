package app.soundatlas.kit;

import static app.soundatlas.kit.U.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 两个 app 共用的骨架：地图铺满，上面标题，下面一条线和一排手边的东西，中间一个抽屉。
 * 坐标一律用 dp，原点在标题上方 36 的地方；状态栏和手势条的高低在这里抹平。 */
public abstract class Shell extends FrameLayout {
  public final float dp;
  public double W = 360, H = 800, T;
  public double top, shift; // 原点离屏幕顶多远；底下让出多少
  public boolean calm;
  public final Look look;
  public final Pen pen = new Pen(), ink = new Pen();
  public final Layer map, over;
  public final Head head;
  public final Msg msg;
  public final Line line;
  public final Sheet sheet;
  public final Play play;
  public final Quick q1, q2, q3;
  public final Round corner;
  final FrameLayout well;
  public boolean manual; // 测试里一帧一帧推
  /** 费时间的画都排到这儿来，别占着主线程 */
  public static final ExecutorService desk = Executors.newSingleThreadExecutor(r -> {
    Thread t = new Thread(r, "desk");
    t.setDaemon(true);
    t.setPriority(Thread.NORM_PRIORITY - 1);
    return t;
  });

  /** 搬进显存，在后台线程里调。留到要画的那一帧才搬，一张十来兆，手指正拖着就会顿一下。搬不进去返回空 */
  public static Bitmap gpu(Bitmap b) {
    try {
      return b.copy(Bitmap.Config.HARDWARE, false);
    } catch (RuntimeException | OutOfMemoryError e) {
      return null;
    }
  }
  private double due;
  private long last;
  private boolean awake;

  public Shell(Context x, Look look) {
    super(x);
    this.look = look;
    dp = getResources().getDisplayMetrics().density;
    Type.init(x.getAssets());
    calm = Settings.Global.getFloat(x.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0;
    setBackgroundColor(0xff111114);
    setClipChildren(false);
    setClipToPadding(false);
    addView(map = new Layer(x, true));
    addView(line = new Line(this));
    addView(head = new Head(this));
    addView(corner = new Round(this, ""));
    addView(msg = new Msg(this));
    well = new FrameLayout(x);
    well.setClipChildren(false);
    addView(well);
    well.addView(sheet = new Sheet(this));
    addView(play = new Play(this));
    addView(q1 = new Quick(this));
    addView(q2 = new Quick(this));
    addView(q3 = new Quick(this));
    addView(over = new Layer(x, false));
    setOnApplyWindowInsetsListener((v, i) -> {
      int t = i.getSystemWindowInsetTop(), b = i.getSystemWindowInsetBottom();
      top = t / dp + 4 - 36;
      shift = Math.max(28, b / dp + 4) - 28;
      requestLayout();
      return i;
    });
  }

  // ---------- 各自实现 ----------
  /** 一帧：先动，再画地图 */
  protected abstract void paint(Pen c, double dt);

  /** 盖在最上面的一层 */
  protected abstract void cover(Pen c, double dt);

  protected boolean touch(int action, double x, double y, long time) { return false; }

  /** 要两根手指的自己接这个 */
  protected boolean touches(MotionEvent e) { return touch(e.getActionMasked(), e.getX() / dp, e.getY() / dp - top, e.getEventTime()); }

  protected void sized() {}

  /** 抽屉开了或关了 */
  protected void onSheet(boolean open) {}

  public Runnable onSheetChange;

  // ---------- 摆放 ----------
  @Override
  protected void onLayout(boolean changed, int l, int t, int r, int b) {
    double w = (r - l) / dp, h = (b - t) / dp - top - shift;
    boolean fresh = w != W || h != H;
    W = w;
    H = h;
    map.layout(0, 0, r - l, b - t);
    over.layout(0, 0, r - l, b - t);
    head.fit();
    put(head, 20, 40, head.w, head.h);
    put(corner, W - 68, 36, 48, 48);
    put(line, 0, H - 148, W, 52);
    double q = clamp((W - 203) / 2.5, 48, 60); // 屏幕窄就把三个键收一收，别压着停止键
    play.limit = W - 34 - 2.5 * q - 24;
    put(play, 20, H - 90, play.wide(), 60);
    put(q3, W - 34 - q / 2, H - 90, q, 60);
    put(q2, W - 34 - q * 1.5, H - 90, q, 60);
    put(q1, W - 34 - q * 2.5, H - 90, q, 60);
    msg.measure(MeasureSpec.makeMeasureSpec(px(W - 40), MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
    double mw = msg.getMeasuredWidth() / dp, mh = msg.getMeasuredHeight() / dp;
    put(msg, (W - mw) / 2, H - 148 - mh, mw, mh);
    well.measure(MeasureSpec.makeMeasureSpec(r - l, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(px(H - 148 + top), MeasureSpec.EXACTLY));
    well.layout(0, 0, r - l, px(H - 148 + top));
    well.setClipBounds(new Rect(0, 0, r - l, px(H - 148 + top)));
    if (fresh) {
      sized();
      if (sheet.open) post(sheet::fit);
    }
    more();
  }

  /** 别的浮在地图上的东西，也用同一套坐标 */
  protected void more() {}

  public int px(double v) { return (int) Math.round(v * dp); }

  public void put(View v, double x, double y, double w, double h) {
    int a = px(x), b = px(y + top), c = px(x + w), d = px(y + top + h);
    v.measure(MeasureSpec.makeMeasureSpec(c - a, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(d - b, MeasureSpec.EXACTLY));
    v.layout(a, b, c, d);
  }

  @Override
  protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); }

  /** 这里没有会滚的东西，按下去立刻有反应 */
  @Override
  public boolean shouldDelayChildPressedState() { return false; }

  // ---------- 每一帧 ----------
  private final Choreographer.FrameCallback beat = this::beat;

  /** 画面几乎不动的时候歇着点，隔这么多毫秒才画一次 */
  public long nap;

  /** 到 quick 这一刻之前跟着屏幕的刷新率画；到 heavy 之前不硬跟；late 是最近有几成没赶上，tick 是屏幕多久刷一次 */
  private long quick, heavy;
  private double late, tick = 16.6e6;

  /** 手碰过、有东西要动，就叫一声 */
  public void hurry() { quick = System.nanoTime() + 2_500_000_000L; }

  @Override
  public boolean dispatchTouchEvent(MotionEvent e) {
    hurry();
    return super.dispatchTouchEvent(e);
  }

  private void beat(long now) {
    if (!awake) return;
    boolean full = now < quick && now > heavy;
    if (!full && now - last < 8_900_000L) { Choreographer.getInstance().postFrameCallback(beat); return; } // 没人碰的时候一秒六十来次就够，省电
    if (full && last != 0) {
      late = late * .97 + (now - last > tick * 1.6 ? .03 : 0);
      if (late > .3) { heavy = now + 10_000_000_000L; late = 0; } // 手机跟不上就稳稳地画六十，忽快忽慢更难受
    }
    double dt = last == 0 ? .016 : Math.min(.05, (now - last) / 1e9);
    last = now;
    frame(dt);
    Choreographer.getInstance().postFrameCallbackDelayed(beat, nap);
  }

  public void frame(double dt) {
    T += dt;
    due += dt;
    step(dt);
    head.step(dt);
    sheet.step(dt);
    map.invalidate();
    over.invalidate();
  }

  protected void step(double dt) {}

  public void wake(boolean on) {
    if (awake == on) return;
    awake = on;
    last = 0;
    late = 0;
    if (on && getDisplay() != null) tick = 1e9 / Math.max(30, getDisplay().getRefreshRate());
    if (on && !manual) Choreographer.getInstance().postFrameCallback(beat);
  }

  /** 系统退回键。抽屉开着就关抽屉 */
  public boolean back() {
    if (!sheet.open) return false;
    sheet.close();
    return true;
  }

  public void say(String s) { msg.say(s, null, null); }

  /** 抽屉上沿现在在哪 */
  public double sheetTop() { return sheet.topAt(); }

  public final class Layer extends View {
    final boolean base;

    Layer(Context x, boolean base) {
      super(x);
      this.base = base;
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas g) {
      double dt = due;
      Pen c = (base ? pen : ink).on(g);
      g.save();
      g.scale(dp, dp);
      g.translate(0, (float) top);
      if (base) { last2 = dt; due = 0; paint(c, dt); } else { cover(c, last2); last2 = 0; }
      g.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) { return base && touches(e); }
  }

  private double last2;
}
