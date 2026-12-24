package app.soundatlas.ruckus;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.Window;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 开和停。停止要快：旧的一场立刻作废，清掉已经写进去的声音。画面全在 Show 里。 */
public class Main extends Activity implements Show.Host {
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  final Handler ui = new Handler(Looper.getMainLooper());
  final Object lock = new Object();
  AudioTrack active;
  AudioManager audio;
  AudioFocusRequest request;
  volatile int token;
  volatile boolean live;
  volatile long end; // 开机以来的毫秒，锁屏也照走
  boolean preview;
  Stage stage;
  Show show;

  final BroadcastReceiver unplug =
      new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) { stop(); }
      };
  final AudioAttributes attr = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
  final Runnable due = () -> { if (live) finish(preview ? "15 秒到了" : "时间到，放过你了"); };

  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    audio = getSystemService(AudioManager.class);
    request = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attr).setOnAudioFocusChangeListener(change -> { if (change < 0) stop(); }).build();
    registerReceiver(unplug, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
    Window w = getWindow();
    w.setStatusBarColor(0);
    w.setNavigationBarColor(0);
    w.setNavigationBarContrastEnforced(false);
    w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    show = new Show(this, this);
    if (Build.VERSION.SDK_INT >= 33) show.onSheetChange = this::watchBack;
    choose(Math.max(0, Math.min(4, getPreferences(0).getInt("scene", 0))));
    setContentView(show);
  }

  // ---------- 退回键：抽屉开着就先关抽屉 ----------
  private Object back;

  private void watchBack() {
    OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
    if (show.sheet.open && back == null) {
      OnBackInvokedCallback c = show::back;
      d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, c);
      back = c;
    } else if (!show.sheet.open && back != null) {
      d.unregisterOnBackInvokedCallback((OnBackInvokedCallback) back);
      back = null;
    }
  }

  @Override
  public void onBackPressed() { if (!show.back()) super.onBackPressed(); }

  // ---------- 播放 ----------
  @Override
  public void choose(int n) {
    boolean resume = live, was = preview;
    long until = end;
    stop();
    Stage old = stage;
    stage = new Stage(n, System.nanoTime());
    if (old != null) { stage.master = old.master; stage.density = old.density; }
    show.enter(n, stage);
    getPreferences(0).edit().putInt("scene", n).apply();
    preview = was;
    if (resume && until > SystemClock.elapsedRealtime()) launch(until);
  }

  @Override
  public void run(boolean brief) {
    long until = SystemClock.elapsedRealtime() + (brief ? 15000 : 1200000);
    if (live && brief) until = Math.min(until, end);
    stop();
    preview = brief;
    launch(until);
  }

  void launch(long until) {
    if (audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
      show.say("别的应用正占着声音，等会儿再开");
      return;
    }
    live = true;
    end = until;
    int id = ++token;
    Stage current = stage;
    ui.postDelayed(due, until - SystemClock.elapsedRealtime());
    show.playing(true, preview, until);
    worker.execute(() -> stream(current, id));
  }

  private void finish(String why) {
    stop();
    show.say(why);
  }

  @Override
  public void stop() {
    boolean was = live;
    live = false;
    token++;
    ui.removeCallbacks(due);
    synchronized (lock) {
      if (active != null) {
        active.pause();
        active.flush();
        active = null;
      }
    }
    audio.abandonAudioFocusRequest(request);
    if (was) show.playing(false, false, 0);
  }

  void stream(Stage s, int id) {
    AudioTrack track = null;
    boolean fail = false;
    try {
      if (id != token) return;
      if (s.bank[s.bank.length - 1] == null) s.load(path -> getAssets().open(path));
      if (id != token) return;
      if (show.loud == null) {
        Loud l = new Loud(s);
        ui.post(() -> { if (stage == s) show.loud = l; });
      }
      int stereo = AudioFormat.CHANNEL_OUT_STEREO, pcm = AudioFormat.ENCODING_PCM_16BIT;
      track =
          new AudioTrack.Builder()
              .setAudioAttributes(attr)
              .setAudioFormat(new AudioFormat.Builder().setSampleRate(Stage.RATE).setChannelMask(stereo).setEncoding(pcm).build())
              .setBufferSizeInBytes(Math.max(5760, AudioTrack.getMinBufferSize(Stage.RATE, stereo, pcm)))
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
      boolean error = fail;
      ui.post(() -> { if (token == id) finish(error ? "没播起来，再点一次试试" : preview ? "15 秒到了" : "时间到，放过你了"); });
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    show.wake(true);
  }

  @Override
  protected void onPause() {
    stop();
    show.wake(false);
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    ui.removeCallbacksAndMessages(null);
    worker.shutdownNow();
    unregisterReceiver(unplug);
    super.onDestroy();
  }
}
