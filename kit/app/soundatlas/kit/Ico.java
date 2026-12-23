package app.soundatlas.kit;

import android.graphics.Path;
import android.graphics.RectF;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 图标：24 格，圆头描边。一段一条，前缀 f 是填实，数字是线宽，c 是圆，r 是圆角方块。 */
public final class Ico {
  private static final Map<String, String[]> SRC = new HashMap<>();
  private static final Map<String, List<Object[]>> made = new HashMap<>();

  static {
    put("play", "f1.6 M8 5.2v13.6L19 12z");
    put("stop", "f0 r6 6 12 12 2");
    put("timer", "c12 13 8", "M12 8.5V13l3 2M9.5 2.5h5");
    put("put", "M12 3v11M7.5 10 12 14.5 16.5 10", "M4 16.5c0 2.2 3.6 4 8 4s8-1.8 8-4");
    put("mix", "M5 4v5M5 15v5M12 4v9M12 19v1M19 4v2M19 12v8", "c5 12 2.6", "c12 16 2.6", "c19 9 2.6");
    put("moon", "M20 14.4A8.4 8.4 0 0 1 9.6 4 8.4 8.4 0 1 0 20 14.4z");
    put("down", "M6 9.5l6 6 6-6");
    put("right", "M9.5 6l6 6-6 6");
    put("close", "M6 6l12 12M18 6 6 18");
    put("taste", "M4 10v4M8 6.5v11M12 9v6M16 4v16M20 10v4");
    put("broom", "M19.5 3.5 13 11", "M9.2 9.2 15 15l-4 5.5L3.5 13z", "M7.6 16.6l2.6-2.4");
    put("far", "c10.5 10.5 6.5", "M15.4 15.4l5 5M7.7 10.5h5.6");
    put("near", "c10.5 10.5 6.5", "M15.4 15.4l5 5M7.7 10.5h5.6M10.5 7.7v5.6");
    put("next", "f1.6 M6 5.6v12.8L16 12z", "s2.4 M19 5.4v13.2");
    put("out", "M12 15V4M7.5 8 12 3.5 16.5 8M5 14v5.5h14V14");
    put("in", "M12 3.5V15M7.5 10.5 12 15l4.5-4.5M5 14v5.5h14V14");
    put("undo", "M8 5 3.8 9.2 8 13.4", "M4.4 9.2H14a5.4 5.4 0 0 1 0 10.8H9");
    put("flow", "M3 8.5c3-3 6-3 9 0s6 3 9 0M3 15.5c3-3 6-3 9 0s6 3 9 0");
    put("info", "c12 12 8.6", "M12 11v5.4M12 7.4v.2");
  }

  private Ico() {}

  private static void put(String k, String... v) { SRC.put(k, v); }

  /** 左上角在 (x, y)，边长 size */
  public static void draw(Pen c, String name, double x, double y, double size, double col) {
    List<Object[]> l = made.get(name);
    if (l == null) made.put(name, l = make(SRC.get(name)));
    c.save();
    c.translate(x, y);
    c.scale(size / 24, size / 24);
    c.cap(true);
    for (Object[] o : l) {
      c.path.set((Path) o[0]);
      double w = (double) o[1];
      if ((boolean) o[2]) c.fill(col);
      if (w > 0) {
        c.pen(col);
        c.width(w);
        c.stroke();
      }
    }
    c.restore();
  }

  private static List<Object[]> make(String[] src) {
    List<Object[]> out = new ArrayList<>();
    for (String s : src) {
      double w = 1.9;
      boolean full = false;
      if (s.charAt(0) == 'f' || s.charAt(0) == 's') {
        int i = s.indexOf(' ');
        full = s.charAt(0) == 'f';
        w = Double.parseDouble(s.substring(1, i));
        s = s.substring(i + 1);
      }
      Path p = new Path();
      if (s.charAt(0) == 'c' || s.charAt(0) == 'r') {
        String[] q = s.substring(1).split(" ");
        float[] f = new float[q.length];
        for (int i = 0; i < f.length; i++) f[i] = Float.parseFloat(q[i]);
        if (s.charAt(0) == 'c') p.addCircle(f[0], f[1], f[2], Path.Direction.CW);
        else p.addRoundRect(new RectF(f[0], f[1], f[0] + f[2], f[1] + f[3]), f[4], f[4], Path.Direction.CW);
      } else new Read(s).into(p);
      out.add(new Object[] {p, w, full});
    }
    return out;
  }

  /** 够用的 SVG 路径：M L H V C S A Z，大小写都认 */
  static final class Read {
    final String s;
    int i;

    Read(String s) { this.s = s; }

    boolean more() {
      while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == ',')) i++;
      return i < s.length() && !Character.isLetter(s.charAt(i));
    }

    double num() {
      more();
      int j = i;
      boolean dot = false;
      for (; i < s.length(); i++) {
        char c = s.charAt(i);
        if (c == '-' && i == j) continue;
        if (c == '.' && !dot) { dot = true; continue; }
        if (!Character.isDigit(c)) break;
      }
      return Double.parseDouble(s.substring(j, i));
    }

    void into(Path p) {
      double x = 0, y = 0, sx = 0, sy = 0, kx = 0, ky = 0;
      while (i < s.length()) {
        char k = s.charAt(i++);
        if (k == ' ') continue;
        boolean rel = Character.isLowerCase(k);
        char K = Character.toUpperCase(k);
        if (K == 'Z') { p.close(); x = sx; y = sy; continue; }
        boolean first = true;
        while (more()) {
          double ox = rel ? x : 0, oy = rel ? y : 0;
          if (K == 'M' || K == 'L') {
            x = ox + num(); y = oy + num();
            if (K == 'M' && first) { p.moveTo((float) x, (float) y); sx = x; sy = y; } else p.lineTo((float) x, (float) y);
          } else if (K == 'H') p.lineTo((float) (x = ox + num()), (float) y);
          else if (K == 'V') p.lineTo((float) x, (float) (y = oy + num()));
          else if (K == 'C' || K == 'S') {
            double a = 2 * x - kx, b = 2 * y - ky;
            if (K == 'C') { a = ox + num(); b = oy + num(); }
            kx = ox + num(); ky = oy + num();
            x = ox + num(); y = oy + num();
            p.cubicTo((float) a, (float) b, (float) kx, (float) ky, (float) x, (float) y);
          } else if (K == 'A') {
            double r = num(); num(); num();
            boolean big = num() != 0, cw = num() != 0;
            double nx = ox + num(), ny = oy + num();
            arc(p, x, y, r, big, cw, nx, ny);
            x = nx; y = ny;
          }
          first = false;
        }
      }
    }

    static void arc(Path p, double x, double y, double r, boolean big, boolean cw, double nx, double ny) {
      double dx = (x - nx) / 2, dy = (y - ny) / 2, q = Math.sqrt(Math.max(0, r * r / (dx * dx + dy * dy) - 1)) * (big == cw ? -1 : 1);
      double cx = q * dy + (x + nx) / 2, cy = -q * dx + (y + ny) / 2;
      double a = Math.atan2(y - cy, x - cx), b = Math.atan2(ny - cy, nx - cx) - a;
      if (cw && b < 0) b += U.TAU;
      if (!cw && b > 0) b -= U.TAU;
      p.arcTo(new RectF((float) (cx - r), (float) (cy - r), (float) (cx + r), (float) (cy + r)), (float) (a / U.RAD), (float) (b / U.RAD), false);
    }
  }
}
