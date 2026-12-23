package app.soundatlas.kit;

/** 弹簧。hz 是快慢，z 是阻尼：1 不过冲，越小越晃。 */
public final class Spring {
  public double v, to, d, hz, z;

  public Spring(double v, double hz, double z) {
    this.v = this.to = v;
    this.hz = hz;
    this.z = z;
  }

  public double step(double dt) {
    double w = U.TAU * hz;
    int n = Math.max(1, (int) Math.ceil(dt * 120));
    double h = dt / n;
    for (int i = 0; i < n; i++) {
      d += (w * w * (to - v) - 2 * z * w * d) * h;
      v += d * h;
    }
    return v;
  }

  public Spring set(double x) {
    v = to = x;
    d = 0;
    return this;
  }
}
