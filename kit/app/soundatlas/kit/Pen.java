package app.soundatlas.kit;

import android.graphics.Bitmap;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.DashPathEffect;
import android.graphics.Shader;
import android.util.SparseArray;

/** 一支笔：把 Canvas 包成“先摆路径，再填或描”的样子。单位是 dp，颜色和坐标都收 double。 */
public final class Pen {
  public interface Draw {
    void draw(Pen c);
  }

  public Canvas c;
  public double alpha = 1;
  public final Path path = new Path();

  private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG), tint = new Paint(Paint.ANTI_ALIAS_FLAG), pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
  private final RectF box = new RectF();
  private final Matrix m = new Matrix();
  private final float[] nine = new float[9];
  private final SparseArray<Shader> glows = new SparseArray<>();
  private final double[] kept = new double[64];
  private int depth, ink = 0xff000000, edge = 0xff000000;
  private double mid;

  public Pen() {
    stroke.setStyle(Paint.Style.STROKE);
    stroke.setStrokeCap(Paint.Cap.ROUND);
    stroke.setStrokeJoin(Paint.Join.ROUND);
    text.setTextAlign(Paint.Align.CENTER);
    text.setStrokeJoin(Paint.Join.ROUND);
    text.setFontFeatureSettings("tnum");
  }

  public Pen on(Canvas canvas) {
    c = canvas;
    alpha = 1;
    depth = 0;
    return this;
  }

  // ---------- 坐标 ----------
  public void save() {
    c.save();
    kept[depth++ & 63] = alpha;
  }

  public void restore() {
    c.restore();
    alpha = kept[--depth & 63];
  }

  public void push(double x, double y, double r, double k) {
    save();
    c.translate((float) x, (float) y);
    if (r != 0) rotate(r);
    if (k != 1) c.scale((float) k, (float) k);
  }

  public void pop() { restore(); }

  public void translate(double x, double y) { c.translate((float) x, (float) y); }

  public void rotate(double r) { c.rotate((float) (r / U.RAD)); }

  public void scale(double x, double y) { c.scale((float) x, (float) y); }

  /** 六个数的矩阵，次序同 SVG 的 matrix(a b c d e f) */
  public void transform(double[] q) {
    nine[0] = (float) q[0]; nine[1] = (float) q[2]; nine[2] = (float) q[4];
    nine[3] = (float) q[1]; nine[4] = (float) q[3]; nine[5] = (float) q[5];
    nine[6] = nine[7] = 0; nine[8] = 1;
    m.setValues(nine);
    c.concat(m);
  }

  // ---------- 路径 ----------
  public void beginPath() { path.rewind(); }

  public void moveTo(double x, double y) { path.moveTo((float) x, (float) y); }

  public void lineTo(double x, double y) { path.lineTo((float) x, (float) y); }

  public void quadraticCurveTo(double a, double b, double x, double y) { path.quadTo((float) a, (float) b, (float) x, (float) y); }

  public void bezierCurveTo(double a, double b, double e, double f, double x, double y) { path.cubicTo((float) a, (float) b, (float) e, (float) f, (float) x, (float) y); }

  public void closePath() { path.close(); }

  public void rect(double x, double y, double w, double h) { path.addRect((float) x, (float) y, (float) (x + w), (float) (y + h), Path.Direction.CW); }

  public void arc(double x, double y, double r, double a0, double a1) { ellipse(x, y, r, r, 0, a0, a1); }

  public void ellipse(double x, double y, double rx, double ry, double rot, double a0, double a1) {
    box.set((float) (x - rx), (float) (y - ry), (float) (x + rx), (float) (y + ry));
    if (rot != 0) {
      Path q = new Path();
      q.arcTo(box, (float) (a0 / U.RAD), (float) Math.min(359.99, (a1 - a0) / U.RAD), true);
      m.setRotate((float) (rot / U.RAD), (float) x, (float) y);
      q.transform(m);
      path.addPath(q);
    } else if (a1 - a0 >= U.TAU - 1e-6) path.addOval(box, Path.Direction.CW);
    else path.arcTo(box, (float) (a0 / U.RAD), (float) ((a1 - a0) / U.RAD), false);
  }

  /** 顶点取中点做二次曲线，纸片边缘就圆了 */
  public void blob(double[] p) {
    int n = p.length;
    moveTo((p[n - 2] + p[0]) / 2, (p[n - 1] + p[1]) / 2);
    for (int i = 0; i < n; i += 2) {
      int j = (i + 2) % n;
      quadraticCurveTo(p[i], p[i + 1], (p[i] + p[j]) / 2, (p[i + 1] + p[j + 1]) / 2);
    }
    closePath();
  }

  public void clip() { c.clipPath(path); }

  public void clip(Path p) { c.clipPath(p); }

  // ---------- 颜色和下笔 ----------
  public void ink(double col) { ink = (int) col; }

  public void pen(double col) { edge = (int) col; }

  public void width(double w) { stroke.setStrokeWidth((float) w); }

  public void cap(boolean round) { stroke.setStrokeCap(round ? Paint.Cap.ROUND : Paint.Cap.BUTT); }

  public void dash(double... on) {
    if (on.length == 0) { stroke.setPathEffect(null); return; }
    float[] f = new float[on.length];
    for (int i = 0; i < f.length; i++) f[i] = (float) on[i];
    stroke.setPathEffect(new DashPathEffect(f, 0));
  }

  private int fade(int col) { return alpha >= 1 ? col : (int) Math.round((col >>> 24) * U.clamp(alpha)) << 24 | col & 0xffffff; }

  public void fill() {
    fill.setColor(fade(ink));
    c.drawPath(path, fill);
  }

  public void fill(double col) {
    ink = (int) col;
    fill();
  }

  /** 现成的一整条路径 */
  public void fill(Path p, double col) {
    ink = (int) col;
    fill.setColor(fade(ink));
    c.drawPath(p, fill);
  }

  public void stroke(Path p, double col, double w) {
    edge = (int) col;
    stroke.setStrokeWidth((float) w);
    stroke.setColor(fade(edge));
    c.drawPath(p, stroke);
  }

  /** 一批边长 w 的小方点，xy 里放了 n 个数 */
  public void dots(float[] xy, int n, double w, double col) {
    stroke.setStrokeWidth((float) w);
    stroke.setColor(fade((int) col));
    stroke.setStrokeCap(Paint.Cap.SQUARE);
    c.drawPoints(xy, 0, n, stroke);
    stroke.setStrokeCap(Paint.Cap.ROUND);
  }

  public void stroke() {
    stroke.setColor(fade(edge));
    c.drawPath(path, stroke);
  }

  public void fillRect(double x, double y, double w, double h) {
    fill.setColor(fade(ink));
    c.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), fill);
  }

  public void fillRound(double x, double y, double w, double h, double r) {
    fill.setColor(fade(ink));
    c.drawRoundRect((float) x, (float) y, (float) (x + w), (float) (y + h), (float) r, (float) r, fill);
  }

  public void strokeRound(double x, double y, double w, double h, double r) {
    stroke.setColor(fade(edge));
    c.drawRoundRect((float) x, (float) y, (float) (x + w), (float) (y + h), (float) r, (float) r, stroke);
  }

  public void poly(double[] p, double col) {
    trace(p);
    path.close();
    fill(col);
  }

  private void trace(double[] p) {
    path.rewind();
    path.moveTo((float) p[0], (float) p[1]);
    for (int i = 2; i < p.length; i += 2) path.lineTo((float) p[i], (float) p[i + 1]);
  }

  public void line(double[] p, double col, double w) { line(p, col, w, false); }

  public void line(double[] p, double col, double w, boolean butt) {
    trace(p);
    edge = (int) col;
    stroke.setStrokeWidth((float) w);
    cap(!butt);
    stroke();
  }

  public void disc(double x, double y, double r, double col) {
    ink = (int) col;
    fill.setColor(fade(ink));
    c.drawCircle((float) x, (float) y, (float) r, fill);
  }

  public void ring(double x, double y, double r, double col, double w) {
    stroke.setColor(fade((int) col));
    stroke.setStrokeWidth((float) w);
    c.drawCircle((float) x, (float) y, (float) r, stroke);
  }

  // ---------- 带影子的纸片 ----------
  private void shade(double blur, double dy, double a) { fill.setShadowLayer((float) Math.max(.1, (blur / 2 - .5) / .57735), 0, (float) dy, (int) Math.round(255 * a) << 24); }

  /** 往后下笔都带影子，直到 noShadow */
  public void shadow(double blur, double dy, double a) {
    shade(blur, dy, a);
    stroke.setShadowLayer((float) Math.max(.1, (blur / 2 - .5) / .57735), 0, (float) dy, (int) Math.round(255 * a) << 24);
  }

  public void noShadow() {
    fill.clearShadowLayer();
    stroke.clearShadowLayer();
  }

  public void slab(double[] p, double col, double blur, double dy) { slab(p, col, blur, dy, .6); }

  public void slab(double[] p, double col, double blur, double dy, double a) {
    shade(blur, dy, a);
    poly(p, col);
    fill.clearShadowLayer();
  }

  public void paper(double[] p, double col) { paper(p, col, 16, 4, .6); }

  public void paper(double[] p, double col, double blur, double dy, double a) {
    shade(blur, dy, a);
    path.rewind();
    blob(p);
    fill(col);
    fill.clearShadowLayer();
  }

  public void shadowOf(double w) { shadowOf(w, .34); }

  public void shadowOf(double w, double a) {
    box.set((float) -w, (float) (1 - w * .2), (float) w, (float) (1 + w * .2));
    fill.setColor(fade((int) U.rgb(0, 0, 0, a)));
    c.drawOval(box, fill);
  }

  // ---------- 光 ----------
  public void glow(double x, double y, double r, double col, double a) {
    if (a <= .004 || r <= 0) return;
    light(x, y, r, col, a);
    c.drawCircle((float) x, (float) y, (float) r, tint);
  }

  private void light(double x, double y, double r, double col, double a) {
    int k = (int) col | 0xff000000;
    Shader s = glows.get(k);
    if (s == null) glows.put(k, s = new RadialGradient(0, 0, 100, k, k & 0xffffff, Shader.TileMode.CLAMP));
    m.setScale((float) (r / 100), (float) (r / 100));
    m.postTranslate((float) x, (float) y);
    s.setLocalMatrix(m);
    tint.setShader(s);
    tint.setAlpha((int) Math.round(U.clamp(a * alpha) * 255));
  }

  /** 从 (x, y) 射出去的一束光，r0 到 r1 是张开的角度 */
  public void beam(double x, double y, double r, double r0, double r1, double col, double a) {
    if (a <= .004) return;
    light(x, y, r, col, a);
    box.set((float) (x - r), (float) (y - r), (float) (x + r), (float) (y + r));
    c.drawArc(box, (float) (r0 / U.RAD), (float) ((r1 - r0) / U.RAD), true, tint);
  }

  private final SparseArray<Shader> falls = new SparseArray<>();

  /** 一条往下淡掉的光，比如灯在水里的倒影 */
  public void fall(double x, double y, double w, double h, double col, double a) {
    int k = (int) col | 0xff000000;
    Shader s = falls.get(k);
    if (s == null) falls.put(k, s = new LinearGradient(0, 0, 0, 100, k, k & 0xffffff, Shader.TileMode.CLAMP));
    m.setScale(1, (float) (h / 100));
    m.postTranslate(0, (float) y);
    s.setLocalMatrix(m);
    tint.setShader(s);
    tint.setAlpha((int) Math.round(U.clamp(a * alpha) * 255));
    c.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), tint);
  }

  /** 竖着的渐变，col 和 at 成对 */
  public void wash(double x, double y, double w, double h, double[] at, double[] col) {
    int[] q = new int[col.length];
    float[] p = new float[at.length];
    for (int i = 0; i < q.length; i++) { q[i] = (int) col[i]; p[i] = (float) at[i]; }
    wash(x, y, w, h, new LinearGradient(0, (float) y, 0, (float) (y + h), q, p, Shader.TileMode.CLAMP));
  }

  public void wash(double x, double y, double w, double h, Shader s) {
    tint.setShader(s);
    tint.setAlpha((int) Math.round(U.clamp(alpha) * 255));
    c.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), tint);
  }

  public void image(Bitmap b, double x, double y, double w, double h) {
    box.set((float) x, (float) y, (float) (x + w), (float) (y + h));
    pic.setAlpha((int) Math.round(U.clamp(alpha) * 255));
    c.drawBitmap(b, null, box, pic);
  }

  public void blend(BlendMode b) { fill.setBlendMode(b); tint.setBlendMode(b); pic.setBlendMode(b); }

  // ---------- 字 ----------
  public void font(int weight, double size) {
    text.setTypeface(Type.of(weight));
    text.setTextSize((float) size);
    Paint.FontMetrics f = text.getFontMetrics();
    mid = (f.ascent + f.descent) / 2;
  }

  public void align(int side) { text.setTextAlign(side < 0 ? Paint.Align.LEFT : side > 0 ? Paint.Align.RIGHT : Paint.Align.CENTER); }

  public void spacing(double em) { text.setLetterSpacing((float) em); }

  public double measure(String s) { return text.measureText(s); }

  /** (x, y) 是这行字的正中 */
  public void fillText(String s, double x, double y) {
    text.setStyle(Paint.Style.FILL);
    text.setColor(fade(ink));
    c.drawText(s, (float) x, (float) (y - mid), text);
  }

  public void strokeText(String s, double x, double y) {
    text.setStyle(Paint.Style.STROKE);
    text.setStrokeWidth(stroke.getStrokeWidth());
    text.setColor(fade(edge));
    c.drawText(s, (float) x, (float) (y - mid), text);
  }

  private static final double[][] RIM = {{11, .3}, {7.5, .46}, {4, .74}};

  /** 地图上的字：贴着字形描三圈暗边，由虚到实，压在灯上、车上都读得清 */
  public void label(String s, double x, double y, double size, int weight, double col, double a) {
    double was = alpha;
    alpha = a * was;
    font(weight, size);
    for (double[] q : RIM) {
      width(q[0]);
      pen(U.rgb(13, 13, 16, q[1]));
      strokeText(s, x, y);
    }
    ink(col);
    fillText(s, x, y);
    alpha = was;
  }
}
