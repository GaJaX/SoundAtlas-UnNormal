package app.soundatlas.ruckus;

import java.io.FileInputStream;

class Behavior {
  static Stage run(int scene, float density) throws Exception {
    Stage s = new Stage(scene, 777);
    s.load(path -> new FileInputStream("assets/" + path));
    s.density = density;
    short[] block = new short[480];
    int last = -1;
    for (int t = 0; t < 6000; t++) {
      s.render(block);
      if (s.phase != last) {
        if (s.phase != (last + 1) % 5) throw new AssertionError("phase");
        last = s.phase;
      }
      for (Stage.Voice v : s.voices)
        if (scene == 2 && v.data != null && v.key == 5) throw new AssertionError("language");
      for (Stage.Point p : s.points)
        if (!(p.x >= 0 && p.y >= 0 && p.x <= 1 && p.y <= 1)) throw new AssertionError("map");
    }
    return s;
  }

  public static void main(String[] args) throws Exception {
    for (int i = 0; i < 5; i++) {
      Stage low = run(i, .12f);
      Stage high = run(i, .96f);
      if (high.events <= low.events || high.dropped != 0) throw new AssertionError("density");
      System.out.println(i + " low/high events " + low.events + "/" + high.events);
    }
  }
}
