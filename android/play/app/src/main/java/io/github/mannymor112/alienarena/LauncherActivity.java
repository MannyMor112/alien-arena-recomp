package io.github.mannymor112.alienarena;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Main process. First run (or new payload): copies the Debian alien-arena-data files stored in the APK (assets/data/...)
 * into files/data, because the game opens its data by real path relative to its working directory. Play starts
 * AAActivity in the ":game" process; Log shows files/aa.log (stdout/stderr of the game + runtime + Android exit records).
 */
public class LauncherActivity extends Activity {
    final Handler ui = new Handler(Looper.getMainLooper());
    TextView status;
    ProgressBar bar;
    Button play, resBtn, uiBtn, lookBtn, aboutBtn;

    SharedPreferences prefs() { return getSharedPreferences("aa", MODE_PRIVATE); }
    int scale() { return prefs().getInt("scale", 1); }
    void updateRes() { ui.post(() -> resBtn.setText(scale() == 1 ? "Resolution: full" : "Resolution: 1/" + scale())); }
    static final String[] UI_NAMES = {"UI size: game default", "UI size: large", "UI size: huge"};
    static final float[] LOOK = {1f, 1.5f, 2f, 3f, 4f};
    int uiSize() { return prefs().getInt("ui", 1); }
    int lookIdx() { return prefs().getInt("look", 2); }
    void updateOpts() { ui.post(() -> { uiBtn.setText(UI_NAMES[uiSize()]); lookBtn.setText("Look speed: " + LOOK[lookIdx()] + "x"); }); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0xff0c1014);
        final int padL = 48, padT = 24, padR = 48, padB = 24;
        root.setPadding(padL, padT, padR, padB);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int l = padL, t = padT, r = padR, bt = padB;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets in = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                l += in.left; t += in.top; r += in.right; bt += in.bottom;
            } else {
                l += insets.getSystemWindowInsetLeft(); t += insets.getSystemWindowInsetTop();
                r += insets.getSystemWindowInsetRight(); bt += insets.getSystemWindowInsetBottom();
            }
            v.setPadding(l, t, r, bt);
            return insets;
        });
        TextView title = new TextView(this);
        title.setText("Alien Arena 7.71.3 — fan ARM64 recompilation");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20f);
        root.addView(title);
        status = new TextView(this);
        status.setTextColor(0xffc0c8d0);
        status.setText("Checking game data...");
        root.addView(status);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        play = new Button(this);
        play.setText("Play");
        play.setEnabled(false);
        play.setOnClickListener(v -> startActivity(new Intent(this, AAActivity.class).putExtra("scale", scale())
            .putExtra("ui", uiSize()).putExtra("look", LOOK[lookIdx()])));
        Button log = new Button(this);
        log.setText("Log");
        log.setOnClickListener(v -> startActivity(new Intent(this, LogActivity.class)));
        Button prev = new Button(this);
        prev.setText("Previous log");
        prev.setOnClickListener(v -> startActivity(new Intent(this, LogActivity.class).putExtra("file", "aa.prev.log")));
        resBtn = new Button(this);
        resBtn.setOnClickListener(v -> { int s = scale(); prefs().edit().putInt("scale", s == 1 ? 2 : (s == 2 ? 3 : 1)).apply(); updateRes(); });
        for (Button x : new Button[]{play, log, prev, resBtn}) row.addView(x, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2 = new LinearLayout(this);
        uiBtn = new Button(this);
        uiBtn.setOnClickListener(v -> { prefs().edit().putInt("ui", (uiSize() + 1) % 3).apply(); updateOpts(); });
        lookBtn = new Button(this);
        lookBtn.setOnClickListener(v -> { prefs().edit().putInt("look", (lookIdx() + 1) % LOOK.length).apply(); updateOpts(); });
        aboutBtn = new Button(this);
        aboutBtn.setText("About & licences");
        aboutBtn.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));
        for (Button x : new Button[]{uiBtn, lookBtn, aboutBtn}) row2.addView(x, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row2, new LinearLayout.LayoutParams(-1, -2));
        updateOpts();
        TextView help = new TextView(this);
        help.setTextColor(0xff8a96a0);
        help.setTextSize(12f);
        help.setText("Menus: tap = click, drag = move the pointer.\n"
            + "In game: left half = move stick, right half = look. Buttons: FIRE, ALT (alt-fire), JUMP, DUCK, WPN (next weapon),\n"
            + "ESC (menu), SCORE, KBD (keyboard, e.g. for the console or player name). Android Back = Esc.\n"
            + "In menus ESC / KBD / CON sit on the right edge. UI size = menu and HUD text size; Look speed = touch look sensitivity\n"
            + "(the game's own Options > Input > mouse speed multiplies it). Lower Resolution also makes the UI larger.\n"
            + "Hit effects: Options > Video > pain distortion fx. Off (default) = light tint, on = the original full-screen effect.\n"
            + "Practice offline = local game against bots. Online play is not supported in this build.\n"
            + "About & licences = credits, GPL source offer, data licence and privacy information.");
        root.addView(help);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(sv);
        root.requestApplyInsets();
        updateRes();
        new Thread(this::prepare, "aa-unpack").start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        new Thread(this::reportGameExit, "aa-exitinfo").start();
    }

    /** Android's own record of how the ":game" process ended (signal, exit status, native tombstone text). */
    void reportGameExit() {
        if (android.os.Build.VERSION.SDK_INT < 30) return;
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
            SharedPreferences sp = getSharedPreferences("exitinfo", MODE_PRIVATE);
            long seen = sp.getLong("seen", 0), newest = seen;
            File logf = new File(getFilesDir(), "aa.log");
            for (android.app.ApplicationExitInfo e : am.getHistoricalProcessExitReasons(getPackageName(), 0, 8)) {
                if (e.getTimestamp() <= seen || e.getProcessName() == null || !e.getProcessName().endsWith(":game")) continue;
                newest = Math.max(newest, e.getTimestamp());
                StringBuilder sb = new StringBuilder("--- GAME PROCESS EXIT (Android record): reason=" + e.getReason()
                    + " status=" + e.getStatus() + " desc=" + e.getDescription() + " pss=" + e.getPss() + "kB ---\n");
                try (InputStream in = e.getTraceInputStream()) {
                    if (in != null) {   // native crash: tombstone protobuf; keep its readable strings (frames, abort msg)
                        ByteArrayOutputStream o = new ByteArrayOutputStream();
                        byte[] buf = new byte[65536]; int n;
                        while ((n = in.read(buf)) > 0 && o.size() < (4 << 20)) o.write(buf, 0, n);
                        StringBuilder cur = new StringBuilder();
                        int lines = 0;
                        for (byte c : o.toByteArray()) {
                            if (c >= 32 && c < 127) cur.append((char) c);
                            else { if (cur.length() >= 6 && lines < 400) { sb.append("  ").append(cur).append('\n'); lines++; } cur.setLength(0); }
                        }
                    }
                } catch (Throwable ignored) { }
                LogActivity.jlog(logf, sb.toString());
                final String d = "Last game exit: reason=" + e.getReason() + " status=" + e.getStatus() + " " + e.getDescription() + " (details in Log)";
                ui.post(() -> status.setText(d));
            }
            sp.edit().putLong("seen", newest).apply();
        } catch (Throwable t) {
            LogActivity.jlog(new File(getFilesDir(), "aa.log"), "exit-info error: " + t);
        }
    }

    void say(String s, int permille) {
        ui.post(() -> { status.setText(s); if (permille >= 0) bar.setProgress(permille); });
    }

    static String readAsset(AssetManager am, String name) throws Exception {
        try (InputStream in = am.open(name)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return o.toString("UTF-8");
        }
    }

    static String readFile(File f) {
        try (InputStream in = new java.io.FileInputStream(f)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return o.toString("UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    void prepare() {
        try {
            AssetManager am = getAssets();
            String manifest = readAsset(am, "payload.txt");   // "<path>\t<size>" lines, first line = payload id
            File data = new File(getFilesDir(), "data");
            File marker = new File(data, ".payload");
            if (!manifest.equals(readFile(marker))) {
                String[] lines = manifest.split("\n");
                long total = 0, done = 0;
                for (int i = 1; i < lines.length; i++) if (lines[i].contains("\t")) total += Long.parseLong(lines[i].split("\t")[1]);
                marker.delete();
                byte[] buf = new byte[1 << 20];
                long lastUi = 0;
                for (int i = 1; i < lines.length; i++) {
                    if (!lines[i].contains("\t")) continue;
                    String[] f = lines[i].split("\t");
                    String rel = f[0];
                    File out = new File(data, rel);
                    if (out.exists() && out.length() == Long.parseLong(f[1])) { done += out.length(); continue; }   // resume
                    out.getParentFile().mkdirs();
                    try (InputStream in = am.open("data/" + rel); OutputStream o = new FileOutputStream(out)) {
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            o.write(buf, 0, n);
                            done += n;
                            long now = System.currentTimeMillis();
                            if (now - lastUi > 200) {
                                lastUi = now;
                                say("Unpacking game data (first run only): " + (done >> 20) + " / " + (total >> 20) + " MB", (int) (done * 1000 / Math.max(1, total)));
                            }
                        }
                    }
                }
                try (OutputStream o = new FileOutputStream(marker)) { o.write(manifest.getBytes("UTF-8")); }
            }
            say("Ready. Tap Play.", 1000);
            ui.post(() -> play.setEnabled(true));
        } catch (Throwable t) {
            say("Preparing data FAILED: " + t, -1);
            LogActivity.jlog(new File(getFilesDir(), "aa.log"), "Launcher prepare failed: " + android.util.Log.getStackTraceString(t));
        }
    }
}
