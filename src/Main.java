package app.soundatlas.ruckus;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

public class Main extends Activity {
  static final int BG = 0xff111818,
      INK = 0xff101919,
      TILE = 0xff253130,
      WHITE = 0xfff3f6e9,
      DIM = 0xffb7c8c4;
  static final int[] COLOR = {0xffceff72, 0xffffb86b, 0xffff98c5, 0xffffdb70, 0xff9adffe};
  static final String[] NAMES = {"海港", "森林", "纽约", "菜场", "前线"};
  static final String[] TITLE = {"谁动了我的薯条", "树的最后一个工作日", "绿灯也走不了", "老板，再送把葱", "雨线以外"};
  static final String[] SUB = {
    "港口群鸥  /  今天全员靠窗",
    "工业伐木  /  电锯与倒木",
    "时代广场实录  /  另叠车流与鸣笛",
    "昆明普吉市场实录  /  摊位声重排",
    "电影虚构  /  只有风雨与远雷"
  };
  static final String[][] BUS = {
    {"潮水", "领叫与应答", "群鸥"},
    {"林叶", "机械", "倒木与余响"},
    {"广场", "车流与喇叭", "回应"},
    {"主通道", "近摊", "邻摊"},
    {"雨幕", "风", "远雷"}
  };
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  final Handler ui = new Handler(Looper.getMainLooper());
  final Object lock = new Object();
  AudioTrack active;
  AudioManager audio;
  AudioFocusRequest request;
  volatile int token;
  volatile boolean live;
  Stage stage;
  int scene, selected = -1;
  long end;
  TextView title, subtitle, clock, play, detail, remove, amount;
  TextView[] tabs = new TextView[5];
  SeekBar density;
  Field field;
  boolean preview;

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  LinearLayout row(LinearLayout parent, int h) {
    LinearLayout l = new LinearLayout(this);
    l.setGravity(Gravity.CENTER_VERTICAL);
    parent.addView(l, -1, dp(h));
    return l;
  }

  TextView label(LinearLayout l, String t, int size, int color, int w) {
    TextView b = new TextView(this);
    b.setText(t);
    b.setTextSize(size);
    b.setTextColor(color);
    b.setGravity(w == 0 ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
    b.setSingleLine();
    b.setTypeface(Typeface.DEFAULT_BOLD);
    LinearLayout.LayoutParams p =
        new LinearLayout.LayoutParams(w == 0 ? 0 : w < 0 ? -1 : dp(w), -1, w == 0 ? 1 : 0);
    if (w == 0) p.setMargins(dp(2), dp(3), dp(2), dp(3));
    l.addView(b, p);
    return b;
  }

  void tint(TextView b, int color) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(15));
    b.setBackground(d);
    b.setTextColor(color == TILE ? WHITE : INK);
  }

  TextView button(LinearLayout l, String t, int color, View.OnClickListener click) {
    TextView v = label(l, t, 14, WHITE, 0);
    tint(v, color);
    v.setOnClickListener(click);
    return v;
  }

  interface Adjust {
    void set(float f);
  }

  SeekBar slider(LinearLayout row, float value, Adjust listener) {
    SeekBar b = new SeekBar(this);
    b.setProgress(Math.round(value * 100));
    b.setThumbTintList(ColorStateList.valueOf(WHITE));
    b.setProgressTintList(ColorStateList.valueOf(COLOR[scene]));
    b.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onProgressChanged(SeekBar bar, int n, boolean user) {
            listener.set(n * .01f);
          }

          public void onStartTrackingTouch(SeekBar bar) {}

          public void onStopTrackingTouch(SeekBar bar) {}
        });
    row.addView(b, new LinearLayout.LayoutParams(0, -1, 1));
    return b;
  }

  final BroadcastReceiver unplug =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          stop();
        }
      };
  final AudioAttributes attr =
      new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build();

  public void onCreate(Bundle b) {
    super.onCreate(b);
    audio = getSystemService(AudioManager.class);
    request =
        new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attr)
            .setOnAudioFocusChangeListener(
                change -> {
                  if (change < 0) stop();
                })
            .build();
    registerReceiver(unplug, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(1);
    root.setBackgroundColor(BG);
    root.setPadding(dp(16), 0, dp(16), dp(8));
    root.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(
              dp(16) + i.getSystemWindowInsetLeft(),
              i.getSystemWindowInsetTop(),
              dp(16) + i.getSystemWindowInsetRight(),
              i.getSystemWindowInsetBottom() + dp(8));
          return i;
        });
    LinearLayout top = row(root, 48);
    label(top, "UNNORMAL   /   FM", 16, WHITE, 165);
    clock = label(top, "静音", 13, DIM, 0);
    button(top, "混音", TILE, v -> mixer());
    LinearLayout nav = row(root, 46);
    for (int i = 0; i < 5; i++) {
      final int n = i;
      tabs[i] =
          button(
              nav,
              NAMES[i],
              TILE,
              v -> {
                if (n != scene) choose(n);
              });
    }
    ScrollView scroll = new ScrollView(this);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(1);
    scroll.addView(page);
    title = label(row(page, 55), "", 26, WHITE, -1);
    subtitle = label(row(page, 28), "", 13, DIM, -1);
    field = new Field();
    page.addView(
        field,
        -1,
        dp(Math.max(202, Math.min(355, getResources().getConfiguration().screenHeightDp - 411))));
    LinearLayout tools = row(page, 48);
    detail = label(tools, "", 13, DIM, 180);
    remove =
        button(
            tools,
            "移除",
            TILE,
            v -> {
              if (selected >= 0) {
                stage.points[selected].deleted = true;
                select(-1);
              }
            });
    button(
        tools,
        "复位",
        TILE,
        v -> {
          for (Stage.Point a : stage.points) {
            a.pinned = a.deleted = false;
            a.reset();
          }
          select(-1);
        });
    LinearLayout d = row(page, 44);
    amount = label(d, "闹度 54", 14, WHITE, 74);
    density =
        slider(
            d,
            .54f,
            f -> {
              stage.density = f;
              amount.setText("闹度 " + Math.round(100 * f));
            });
    density.setContentDescription("闹度");
    LinearLayout pre = row(page, 44);
    String[] modes = {"有点挤", "正热闹", "全员到齐"};
    for (int i = 0; i < 3; i++) {
      final int val = 12 + 42 * i;
      button(pre, modes[i], TILE, v -> density.setProgress(val));
    }
    LinearLayout bar = row(root, 59);
    button(bar, "试听 15s", TILE, v -> start(true));
    play = button(bar, "开播", COLOR[0], v -> start(false));
    button(bar, "■ 立即停止", 0xffff796a, v -> stop());
    TextView safety = label(row(root, 24), "低音量起听   ·   峰值受限   ·   20 分钟自动停", 12, DIM, -1);
    safety.setGravity(Gravity.CENTER);
    choose(0);
    setContentView(root);
    ui.post(pulse);
  }

  void select(int n) {
    selected = n;
    detail.setText(
        n < 0 ? "点选声源  ·  拖动定位" : "0" + (n + 1) + "   " + Stage.ACT[scene][n] + "   /   已选");
    remove.setEnabled(n >= 0);
    remove.setAlpha(n < 0 ? .4f : 1);
    field.invalidate();
  }

  void choose(int n) {
    boolean resume = live;
    long until = end;
    stop();
    scene = n;
    Stage old = stage;
    stage = new Stage(n, System.nanoTime());
    if (old != null) {
      stage.master = old.master;
      stage.density = old.density;
    }
    for (int i = 0; i < 5; i++) tint(tabs[i], i == n ? COLOR[n] : TILE);
    tint(play, COLOR[n]);
    title.setText(TITLE[n]);
    subtitle.setText(SUB[n]);
    select(-1);
    density.setProgressTintList(ColorStateList.valueOf(COLOR[n]));
    if (resume && until > SystemClock.elapsedRealtime()) launch(until);
  }

  void mixer() {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(1);
    box.setPadding(dp(18), 0, dp(18), 0);
    box.setBackgroundColor(BG);
    Stage s = stage;
    float[] levels = {s.master, s.bed, s.main, s.extra};
    for (int i = 0; i < 4; i++) {
      int j = i;
      LinearLayout l = row(box, 52);
      String name = i == 0 ? "总音量" : BUS[scene][i - 1];
      TextView text = label(l, name + " " + Math.round(levels[i] * 100), 13, WHITE, 108);
      slider(
              l,
              levels[i],
              f -> {
                text.setText(name + " " + Math.round(f * 100));
                switch (j) {
                  case 0:
                    s.master = f;
                    break;
                  case 1:
                    s.bed = f;
                    break;
                  case 2:
                    s.main = f;
                    break;
                  default:
                    s.extra = f;
                }
              })
          .setContentDescription(name);
    }
    if (scene == 2) {
      CheckBox sw = new CheckBox(this);
      sw.setText("加入演绎英语粗口（非现场）");
      sw.setChecked(s.language);
      sw.setOnCheckedChangeListener((v, on) -> s.language = on);
      box.addView(sw);
    }
    label(row(box, 42), "拔耳机、切后台或丢失音频焦点即停", 13, DIM, -1);
    AlertDialog dialog = new AlertDialog.Builder(this).setView(box).create();
    button(
        row(box, 50),
        "录音来源与许可",
        TILE,
        v -> {
          stop();
          dialog.dismiss();
          credits();
        });
    LinearLayout actions = row(box, 54);
    button(actions, "完成", COLOR[scene], v -> dialog.dismiss());
    button(
        actions,
        "■ 立即停止",
        0xffff796a,
        v -> {
          stop();
          dialog.dismiss();
        });
    dialog.show();
  }

  void credits() {
    StringBuilder t =
        new StringBuilder("纽约与昆明使用现场录音。纽约粗口为 Kodack 单独演绎。前线为自然声虚构。地图仅示意。数字峰值不代表耳边声压。\n\n");
    try (BufferedReader b =
        new BufferedReader(new InputStreamReader(getAssets().open("CREDITS.txt")))) {
      for (String line; (line = b.readLine()) != null; ) t.append(line).append("\n\n");
    } catch (IOException e) {
      t.append("读取失败");
    }
    new AlertDialog.Builder(this).setMessage(t).setPositiveButton("返回", null).show();
  }

  final Runnable pulse =
      new Runnable() {
        public void run() {
          if (live) {
            long left = end - SystemClock.elapsedRealtime();
            if (left <= 0) stop();
            else {
              int sec = (int) ((left + 999) / 1000);
              clock.setText(sec / 60 + ":" + (sec % 60 < 10 ? "0" : "") + sec % 60);
              field.invalidate();
            }
          }
          ui.postDelayed(this, live ? 40 : 250);
        }
      };

  void start(boolean shortRun) {
    if (live && !preview && !shortRun) return;
    long until = SystemClock.elapsedRealtime() + (shortRun ? 15000 : 1200000);
    if (live && shortRun) until = Math.min(until, end);
    stop();
    preview = shortRun;
    launch(until);
  }

  void launch(long until) {
    if (audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
      clock.setText("音频忙");
      return;
    }
    live = true;
    end = until;
    int id = ++token;
    Stage current = stage;
    play.setText(preview ? "转开播" : "播放中");
    worker.execute(() -> stream(current, id));
  }

  void stop() {
    live = false;
    token++;
    synchronized (lock) {
      if (active != null) {
        active.pause();
        active.flush();
        active = null;
      }
    }
    audio.abandonAudioFocusRequest(request);
    clock.setText("静音");
    play.setText("开播");
    field.invalidate();
  }

  void stream(Stage s, int id) {
    AudioTrack track = null;
    boolean fail = false;
    try {
      if (id != token) return;
      if (s.bank[s.bank.length - 1] == null) s.load(path -> getAssets().open(path));
      if (id != token) return;
      int stereo = AudioFormat.CHANNEL_OUT_STEREO, pcm = AudioFormat.ENCODING_PCM_16BIT;
      track =
          new AudioTrack.Builder()
              .setAudioAttributes(attr)
              .setAudioFormat(
                  new AudioFormat.Builder()
                      .setSampleRate(Stage.RATE)
                      .setChannelMask(stereo)
                      .setEncoding(pcm)
                      .build())
              .setBufferSizeInBytes(
                  Math.max(5760, AudioTrack.getMinBufferSize(Stage.RATE, stereo, pcm)))
              .build();
      synchronized (lock) {
        if (id != token) return;
        active = track;
        track.play();
      }
      android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
      short[] block = new short[480];
      s.gain = 0;
      while (id == token && SystemClock.elapsedRealtime() < end) {
        s.render(block);
        for (int j = 0; j < block.length && id == token; ) {
          int n = track.write(block, j, block.length - j);
          if (n <= 0) throw new IOException();
          j += n;
        }
      }
    } catch (Exception e) {
      fail = true;
      android.util.Log.e("SoundAtlas", "Audio stopped", e);
    } finally {
      synchronized (lock) {
        if (active == track) active = null;
      }
      if (track != null) track.release();
      final boolean error = fail;
      ui.post(
          () -> {
            if (token == id) {
              stop();
              if (error) clock.setText("播放失败");
            }
          });
    }
  }

  protected void onPause() {
    stop();
    super.onPause();
  }

  protected void onDestroy() {
    ui.removeCallbacks(pulse);
    worker.shutdownNow();
    unregisterReceiver(unplug);
    super.onDestroy();
  }

  final class Field extends View {
    final Paint p = new Paint(3);
    final Path path = new Path();
    final RectF rect = new RectF();
    int drag = -1;
    float w, h;

    Field() {
      super(Main.this);
      setContentDescription("声源地图，拖动固定，点选后可移除");
    }

    float px(Stage.Point a) {
      return dp(23) + a.x * w;
    }

    float py(Stage.Point a) {
      return dp(25) + a.y * h;
    }

    void line(Canvas c, float x, float y, float a, float b, int color, int width) {
      p.setColor(color);
      p.setStrokeWidth(dp(width));
      c.drawLine(x, y, a, b, p);
    }

    void triangle(Canvas c, float x, float y, float r) {
      path.reset();
      path.moveTo(x - r, y);
      path.lineTo(x, y - 2 * r);
      path.lineTo(x + r, y);
      path.close();
      c.drawPath(path, p);
    }

    protected void onDraw(Canvas c) {
      float W = getWidth(), H = getHeight(), d = dp(1);
      w = W - dp(46);
      h = H - dp(50);
      int accent = COLOR[scene];
      rect.set(0, dp(8), W, H - dp(2));
      path.reset();
      path.addRoundRect(rect, dp(24), dp(24), Path.Direction.CW);
      c.clipPath(path);
      c.drawColor(accent);
      p.setStyle(Paint.Style.FILL);
      float t = stage.tick * .01f;
      p.setColor(0x52ffffff);
      c.drawCircle(W * .76f, H * .27f, dp(50), p);
      for (int i = 0; i < 18; i++) {
        float x = i * W / 16, y = H * .55f;
        p.setColor(0x26101919);
        switch (scene) {
          case 0:
            if (i < 10)
              for (int j = 0; j < 7; j++)
                c.drawArc(
                    (j - 1) * W / 5 + 8 * (float) Math.sin(t + i),
                    y + i * dp(12),
                    (j) * W / 5 + 8 * (float) Math.sin(t + i),
                    y + i * dp(12) + dp(15),
                    0,
                    180,
                    true,
                    p);
            if (i == 3) {
              c.drawRect(x, y - dp(63), x + dp(18), y, p);
              triangle(c, x + dp(9), y - dp(62), dp(14));
            }
            break;
          case 1:
            triangle(c, x, H * .84f, dp(23 + i * 23 % 47));
            triangle(c, x, H * .99f, dp(31 + i * 5 % 40));
            break;
          case 2:
            float top = H * (.17f + (i * 7 % 11) * .043f);
            c.drawRect(x, top, x + W / 18, H, p);
            p.setColor(accent);
            for (float k = top + dp(6); k < H; k += dp(13))
              c.drawRect(x + dp(5), k, x + dp(10), k + dp(6), p);
            break;
          case 3:
            if (i % 2 == 0) c.drawRect(x, 0, x + W / 16, H * .29f, p);
            c.drawCircle(x + W / 32, H * .28f, W / 32, p);
            if (i % 4 == 0) c.drawRect(x, H * .73f, x + W / 5, H, p);
            break;
          case 4:
            triangle(c, x, H * 1.09f, dp(35 + i * 39 % 50));
            for (int j = 0; j < 6; j++) {
              float yy = ((j + .133f * i + t * .9f) % 6) * H / 6;
              line(c, x, yy, x - dp(6), yy + dp(18), 0x40101919, 1);
            }
            break;
        }
      }
      float cx = W / 2, cy = dp(25) + .6f * h;
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(d);
      p.setColor(0x50101919);
      for (int i = 1; i <= 4; i++) c.drawCircle(cx, cy, i * dp(37), p);
      p.setStyle(Paint.Style.FILL);
      p.setColor(INK);
      c.drawCircle(cx, cy, dp(7), p);
      p.setTextAlign(Paint.Align.CENTER);
      p.setTypeface(Typeface.DEFAULT_BOLD);
      p.setTextSize(dp(11));
      c.drawText("我", cx, cy + dp(21), p);
      for (int i = 0; i < 5; i++) {
        Stage.Point a = stage.points[i];
        if (a.deleted) continue;
        float x = px(a), y = py(a);
        boolean on = live && a.sounding;
        if (on) {
          line(c, x, y, cx, cy, 0x55101919, 1);
          p.setColor(0x55ffffff);
          c.drawCircle(x, y, dp(21) + dp(9) * (float) (.5 + .5 * Math.sin(t * 7 + i)), p);
        }
        if (selected == i) {
          p.setColor(0xffff6958);
          c.drawCircle(x, y, dp(21), p);
        }
        p.setColor(on ? INK : WHITE);
        c.drawCircle(x, y, dp(17), p);
        p.setColor(on ? accent : INK);
        p.setTextSize(dp(12));
        c.drawText(Stage.ACT[scene][i], x, y + dp(4), p);
        if (a.pinned) c.drawCircle(x, y - dp(11), dp(2), p);
      }
    }

    public boolean onTouchEvent(MotionEvent e) {
      float x = e.getX(), y = e.getY();
      switch (e.getActionMasked()) {
        case 0:
          double best = dp(28);
          drag = -1;
          for (int i = 0; i < 5; i++) {
            Stage.Point a = stage.points[i];
            double dist = Math.hypot(x - px(a), y - py(a));
            if (!a.deleted && dist < best) {
              best = dist;
              drag = i;
            }
          }
          select(drag);
          if (drag < 0) return false;
          getParent().requestDisallowInterceptTouchEvent(true);
          break;
        case 2:
          if (drag >= 0) {
            Stage.Point a = stage.points[drag];
            a.place(
                Math.max(0, Math.min(1, (x - dp(23)) / w)),
                Math.max(0, Math.min(1, (y - dp(25)) / h)));
            if (!live) {
              a.x = a.anchorX;
              a.y = a.anchorY;
            }
            invalidate();
          }
          break;
        default:
          drag = -1;
          getParent().requestDisallowInterceptTouchEvent(false);
      }
      return true;
    }
  }
}
