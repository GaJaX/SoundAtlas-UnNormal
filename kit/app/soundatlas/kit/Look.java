package app.soundatlas.kit;

/** 两种性格：同一套动效，换几个数和两种颜色 */
public final class Look {
  public static final int INK = 0xfff1ebe6, INK2 = 0xffcfc7c4, MUTE = 0xffa79fa5, WARN = 0xffff9a86, S1 = 0xff1b1b20, S2 = 0xff27272e, S3 = 0xff383841, EDGE = 0x14ffffff;
  public final boolean wild;
  public final int accent, on, titleSize, titleLine;
  public final double hz, z, sheetHz, sheetZ, tilt;

  private Look(boolean wild, int accent, int on, int size, int line, double hz, double z, double sheetHz, double sheetZ, double tilt) {
    this.wild = wild;
    this.accent = accent;
    this.on = on;
    titleSize = size;
    titleLine = line;
    this.hz = hz;
    this.z = z;
    this.sheetHz = sheetHz;
    this.sheetZ = sheetZ;
    this.tilt = tilt;
  }

  public static final Look NORMAL = new Look(false, 0xffefbfcf, 0xff23171c, 34, 42, 2.1, 1, 2.6, 1, 0), UNNORMAL = new Look(true, 0xfff7cb4d, 0xff211a05, 42, 46, 3.4, .42, 3, .55, 1);
}
