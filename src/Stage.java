package app.soundatlas.ruckus;

import static java.lang.Math.*;

import java.io.*;
import java.util.Random;

final class Stage {
  static final int RATE = 24000, BLOCK = 240; // one control tick per 10 ms
  static final String[][] BANK = {
    {
      "waves1", "waves2", "lead1", "drift3", "drift4", "lead4", "drift1", "drift2", "reply3",
      "reply4", "reply5", "pack1", "pack2"
    },
    {"leaves1", "leaves2", "saw", "felling", "fall"},
    {"square", "nycenter", "traffic", "horn", "horn2", "yell"},
    {"market"},
    {"rain1", "rain2", "wind1", "wind2", "thunder1", "thunder2"}
  };
  static final String[][] ACT = {
    {"领叫", "接话", "合唱", "掠窗", "追尾"},
    {"开锯", "加速", "木裂", "倒树", "余响"},
    {"驶入", "堵车", "催促", "回嘴", "放行"},
    {"开摊", "搭话", "围观", "穿行", "散场"},
    {"风起", "远雷", "回声", "阵风", "雨幕"}
  };
  static final int[][] GAP = {
    {48, 44, 80, 58, 310},
    {310, 220, 116, 246, 460},
    {190, 65, 112, 265, 420},
    {245, 150, 230, 305, 360},
    {290, 235, 350, 200, 510}
  };

  interface Source {
    InputStream open(String path) throws IOException;
  }

  static class Point {
    volatile float x, y, anchorX, anchorY;
    final float initialX, initialY;

    void reset() {
      x = anchorX = initialX;
      y = anchorY = initialY;
    }
    volatile boolean pinned, deleted, sounding;

    Point(float a, float b) {
      x = anchorX = initialX = a;
      y = anchorY = initialY = b;
    }

    void place(float a, float b) {
      anchorX = a;
      anchorY = b;
      pinned = true;
    }
  }

  static class Voice {
    short[] data;
    int age, end, fade, who, bus, key, offset;
    float pos, speed, filter, other, left, right, level;
    final float[] past = new float[16];
  }

  final int scene;
  final Point[] points = {
    new Point(.21f, .26f),
    new Point(.78f, .28f),
    new Point(.5f, .12f),
    new Point(.22f, .73f),
    new Point(.82f, .71f)
  };
  final Voice[] voices = new Voice[16];
  final float[] echo = new float[8192];
  final short[][] bank;
  final Random rng;
  /** 总共放大多少倍，最响不超过多少 */
  static final float LOUD = 2.6f, TOP = 22000;

  volatile float master = .29f, density = .54f, bed = .84f, main = .88f, extra = .72f;
  volatile boolean language = false;
  volatile int tick, phase = -1;
  int next = 55,
      nextBed,
      cycle,
      cursor,
      events,
      dropped,
      steps,
      lastLead = -1,
      lastReply = -1,
      repeat,
      previous = -1;
  float gain, focus;

  Stage(int s, long seed) {
    scene = s;
    rng = new Random(seed);
    bank = new short[BANK[s].length][];
    for (int i = 0; i < voices.length; i++) voices[i] = new Voice();
  }

  void load(Source source) throws IOException {
    byte[] bytes = new byte[16384];
    for (int i = 0; i < bank.length; i++) {
      try (InputStream in = source.open(BANK[scene][i] + ".pcm")) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (int n; (n = in.read(bytes)) > 0; ) b.write(bytes, 0, n);
        byte[] raw = b.toByteArray();
        short[] a = bank[i] = new short[raw.length / 2];
        for (int j = 0; j < a.length; j++)
          a[j] = (short) ((raw[2 * j] & 255) | (raw[2 * j + 1] << 8));
      }
    }
  }

  int pick(int first, int count, int avoid) {
    int n = first + rng.nextInt(count);
    return n == avoid ? first + (n - first + 1) % count : n;
  }

  int start(int key, int who, int bus, float seconds, float level, float speed) {
    if (who >= 0 && points[who].deleted) return 0;
    for (Voice v : voices)
      if (v.data == null) {
        short[] a = v.data = bank[key];
        v.key = key;
        v.who = who;
        v.bus = bus;
        v.speed = speed;
        v.level = level;
        v.age = 0;
        v.left = v.right = v.filter = v.other = 0;
        java.util.Arrays.fill(v.past, 0);
        int len = min(a.length - 3, (int) (seconds * RATE * speed));
        int off = rng.nextInt(a.length - 2 - len);
        if (scene == 3) { // opposite ends of the same market walk, avoid comb filtering
          off = (bus == 0 ? 0 : RATE * 92) + rng.nextInt((bus == 0 ? 90 : 87) * RATE - len);
        }
        v.offset = off;
        v.pos = 0;
        v.end = (int) (len / speed);
        v.fade = min(v.end / 3, bus == 0 ? RATE : scene == 4 ? 16000 : scene == 0 ? 820 : 4200);
        if (bus != 0) {
          events++;
          int id = key * 1000 + off / RATE;
          if (previous == id) repeat++;
          previous = id;
        }
        return v.end / BLOCK;
      }
    dropped++;
    return 0;
  }

  void event() {
    int p = phase = (phase + 1) % 5;
    steps++;
    float rate = .95f + .1f * rng.nextFloat();
    switch (scene) {
      case 0:
        if (p == 0) start(lastLead = pick(2, 4, lastLead), 0, 1, 4, .96f, rate);
        else if (p == 2) start(11 + rng.nextInt(2), 2, 2, 7, .87f, rate);
        else {
          start(lastReply = pick(6, 5, lastReply), p, 1, 2, 1, rate);
          if (rng.nextFloat() < density)
            start(lastReply = pick(6, 5, lastReply), (p + 1) % 5, 2, 2, .68f, rate * .89f);
        }
        break;
      case 1:
        if (p < 2) start(2, p, 1, 5.1f, 1, p == 0 ? .91f : 1.05f);
        if (p == 2) start(3, 2, 1, 4, 1.2f, rate);
        if (p == 3) start(4, 3, 2, 5, 1, rate);
        if (p == 4) start(1, 4, 2, 4, .6f, .78f);
        break;
      case 2:
        if (p == 0 || p == 4) start(2, p, 1, 6, .88f, rate);
        if (p == 1 || p == 2) start(p + 2, p, 1, 2 + rng.nextFloat() * 2, .88f, rate);
        if (p == 3 && language && steps % 10 == 4) start(5, 3, 2, 8, .72f, 1);
        else if (p == 3) start(4, 3, 2, 2, .58f, .85f);
        break;
      case 3:
        start(0, p, p % 2 + 1, 3 + rng.nextFloat() * 4, p == 2 ? .64f : .96f, 1);
        break;
      case 4:
        if (p == 1 || p == 2) start(p + 3, p, 2, 8, p == 1 ? 1 : .63f, p == 1 ? .83f : .68f);
        else start(2 + rng.nextInt(2), p, 1, 5, .88f, rate);
    }
    next =
        tick
            + max(
                24,
                (int) (GAP[scene][p] * (.78f + .44f * rng.nextFloat()) / (.57f + .91f * density)));
  }

  void move() {
    focus += ((phase >= 1 && phase <= 3 ? 1 : 0) - focus) * .018f;
    for (int i = 0; i < 5; i++) {
      Point a = points[i];
      float x = a.anchorX, y = a.anchorY;
      double t = tick * .01;
      if (!a.pinned) {
        if (scene == 0) {
          x = (float) (.5 + .42 * cos(t * (.57 + i * .053) + i * 2.4) * (1 - .55 * focus));
          y = (float) (.43 + .32 * sin(t * .87 + i * 1.83) + .12 * focus);
          if (i == 3) y += (.6 - y) * focus;
        } else if (scene == 2) x = (float) (.5 + .42 * sin(t * .42 + i * 1.4) * (1 - .48 * focus));
        else if (scene == 3 && i == 3 || scene == 4) x = (float) (.5 + .39 * sin(t * .28 + i));
      }
      a.x += (x - a.x) * (a.pinned ? .23f : .052f);
      a.y += (y - a.y) * (a.pinned ? .23f : .052f);
    }
  }

  final float[] mix = new float[BLOCK * 2];

  void render(short[] out) {
    if (tick >= nextBed)
      nextBed = tick + start(scene == 3 ? 0 : cycle++ % 2, -1, 0, scene == 3 ? 44 : 26, 1, 1) - 100;
    if (tick >= next) event();
    move();
    java.util.Arrays.fill(mix, 0);
    for (Point a : points) a.sounding = false;
    for (Voice v : voices)
      if (v.data != null) {
        Point a = v.who < 0 ? null : points[v.who];
        boolean mute = a != null && (a.deleted || scene == 2 && v.key == 5 && !language);
        if (a != null && !mute) a.sounding = true;
        float dx = a == null ? 0 : a.x - .5f, dy = a == null ? 0 : a.y - .6f;
        float dist = (float) sqrt(dx * dx + dy * dy);
        float level =
            mute ? 0 : v.level * (v.bus == 0 ? bed : v.bus == 1 ? main : extra) / (1 + 2 * dist);
        float side = dx * .8f; // 靠边也给另一只耳朵留一点
        float l = level * (float) sqrt(.5f - side), r = level * (float) sqrt(.5f + side);
        float lag = Math.abs(dx) * 15; // 远的那只耳朵晚听到，最多 0.3 毫秒
        int wide = v.data == null ? 0 : Math.min(33000, v.data.length / 3); // 底声左右各取一段，不挤在中间
        float pole = .88f / (1 + 5 * dist * dist);
        for (int i = 0; i < BLOCK; i++) {
          if (v.age >= v.end) {
            v.data = null;
            break;
          }
          int k = (int) v.pos;
          float f = v.pos - k;
          k += v.offset;
          if (k + 1 >= v.data.length) {
            v.data = null;
            break;
          }
          float sample = v.data[k] + f * (v.data[k + 1] - v.data[k]);
          v.filter += pole * (sample - v.filter);
          v.left += .0008f * (l - v.left);
          v.right += .0008f * (r - v.right);
          float edge = min(1f, (float) min(v.age, v.end - v.age) / v.fade);
          float s = v.filter * edge * (2 - edge);
          if (a == null) {
            int j = k + wide;
            if (j > v.data.length - 2) j = 2 * (v.data.length - 2) - j;
            v.other += pole * (v.data[j] - v.other);
            float t = v.other * edge * (2 - edge);
            mix[2 * i] += (s * .92f + t * .3f) * v.left;
            mix[2 * i + 1] += (t * .92f + s * .3f) * v.right;
          } else {
            v.past[v.age & 15] = s;
            int late = (int) lag;
            float near = v.past[(v.age - late) & 15];
            float far = near + (lag - late) * (v.past[(v.age - late - 1) & 15] - near);
            mix[2 * i] += (dx > 0 ? far : s) * v.left;
            mix[2 * i + 1] += (dx > 0 ? s : far) * v.right;
          }
          v.pos += v.speed;
          v.age++;
        }
      }
    float want = (float) Math.pow(master, .61); // 小音量也听得见，拉满也不至于糊
    for (int i = 0; i < out.length; i += 2) {
      float refl = scene == 2 ? .24f : scene == 4 ? .29f : .14f;
      float l = mix[i] + refl * echo[(cursor - 2731) & 8191],
          r = mix[i + 1] + refl * echo[(cursor - 3914) & 8191];
      echo[cursor] = l;
      echo[cursor + 1] = r;
      cursor = (cursor + 2) & 8191;
      gain += (want - gain) * .00024f;
      out[i] = limit(l * gain * LOUD);
      out[i + 1] = limit(r * gain * LOUD);
    }
    tick++;
  }

  static short limit(float s) {
    return (short) (s / sqrt(1 + s * s / (TOP * TOP)));
  }
}
