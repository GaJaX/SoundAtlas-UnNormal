package app.soundatlas.kit;

import android.content.res.AssetManager;
import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.graphics.fonts.FontStyle;
import android.util.SparseArray;

/** 字：西文和数字用 Geist，中文用系统自己的黑体。 */
public final class Type {
  private static final SparseArray<Typeface> made = new SparseArray<>();
  private static AssetManager assets;

  /** 测试用：电脑上没有系统中文字体，从外面塞一个 */
  public static FontFamily extra;

  private Type() {}

  public static void init(AssetManager a) { assets = a; }

  public static synchronized Typeface of(int weight) {
    Typeface t = made.get(weight);
    if (t != null) return t;
    try {
      Font f = new Font.Builder(assets, "geist.ttf").setFontVariationSettings("'wght' " + weight).setWeight(weight).build();
      Typeface.CustomFallbackBuilder b = new Typeface.CustomFallbackBuilder(new FontFamily.Builder(f).build());
      if (extra != null) b.addCustomFallback(extra);
      t = b.setSystemFallback("sans-serif").setStyle(new FontStyle(weight, FontStyle.FONT_SLANT_UPRIGHT)).build();
    } catch (Exception e) {
      t = Typeface.create(Typeface.SANS_SERIF, weight, false);
    }
    made.put(weight, t);
    return t;
  }
}
