package com.doomsday.countdown;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DoomsdayWallpaperService extends WallpaperService {

    private static final String CONFIG_URL =
            "https://raw.githubusercontent.com/carrozzaalessandro24-ctrl/doomsday-countdown-/main/remote/config.json";
    private static final long REMOTE_REFRESH_MS = 30L * 60L * 1000L;

    @Override
    public Engine onCreateEngine() {
        return new DoomsdayEngine();
    }

    private class DoomsdayEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private volatile Bitmap background;
        private boolean visible = false;
        private int width = 1;
        private int height = 1;
        private long lastRemoteCheck = 0L;

        private volatile long targetMillis = 1797548400000L; // 18 Dec 2026 00:00 Europe/Rome
        private volatile String titleText = "DOOMSDAY";
        private volatile String dateText = "18 • 12 • 2026";
        private volatile float boxTopFactor = 0.72f;
        private volatile float boxBottomFactor = 0.92f;
        private volatile String backgroundUrl =
                "https://raw.githubusercontent.com/carrozzaalessandro24-ctrl/doomsday-countdown-/main/remote/background.png";

        // V4: orologio e data live configurabili da GitHub
        private volatile boolean showClock = false;
        private volatile boolean showClockDate = true;
        private volatile float clockTopFactor = 0.17f;
        private volatile float clockTextSizeFactor = 0.145f;
        private volatile float clockDateTextSizeFactor = 0.035f;
        private volatile String clockDatePattern = "EEEE d MMMM";

        private final Runnable ticker = new Runnable() {
            @Override
            public void run() {
                drawFrame();
                maybeRefreshRemote();
                if (visible) {
                    long delay = 1000L - (System.currentTimeMillis() % 1000L);
                    handler.postDelayed(this, delay);
                }
            }
        };

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            overlayPaint.setColor(Color.argb(92, 0, 0, 0));
            loadCachedBackgroundOrBundled();
            loadCachedConfig();
            refreshRemoteAsync();
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            handler.removeCallbacks(ticker);
            Bitmap old = background;
            background = null;
            if (old != null && !old.isRecycled()) old.recycle();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            handler.removeCallbacks(ticker);
            if (visible) {
                ticker.run();
                maybeRefreshRemote();
            }
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            this.width = width;
            this.height = height;
            drawFrame();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            visible = false;
            handler.removeCallbacks(ticker);
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas == null) return;
                drawBackgroundCenterCrop(canvas);
                drawClock(canvas);
                drawCountdown(canvas);
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas);
            }
        }

        private void drawBackgroundCenterCrop(Canvas canvas) {
            canvas.drawColor(Color.BLACK);
            Bitmap bg = background;
            if (bg == null || bg.isRecycled()) return;

            float scale = Math.max((float) width / bg.getWidth(), (float) height / bg.getHeight());
            int scaledW = Math.round(bg.getWidth() * scale);
            int scaledH = Math.round(bg.getHeight() * scale);
            int left = (width - scaledW) / 2;
            int top = (height - scaledH) / 2;
            Rect dst = new Rect(left, top, left + scaledW, top + scaledH);
            canvas.drawBitmap(bg, null, dst, paint);
            canvas.drawRect(0, 0, width, height, overlayPaint);
        }

        private void drawClock(Canvas canvas) {
            if (!showClock) return;

            float cx = width / 2f;
            float y = height * clockTopFactor;

            Paint clock = new Paint(Paint.ANTI_ALIAS_FLAG);
            clock.setColor(Color.WHITE);
            clock.setTextAlign(Paint.Align.CENTER);
            clock.setFakeBoldText(true);
            clock.setShadowLayer(width * 0.012f, 0f, width * 0.004f, Color.argb(190, 0, 0, 0));
            clock.setTextSize(width * clockTextSizeFactor);

            String timeText = new SimpleDateFormat("HH:mm", Locale.ITALIAN).format(new Date());
            canvas.drawText(timeText, cx, y, clock);

            if (showClockDate) {
                Paint date = new Paint(Paint.ANTI_ALIAS_FLAG);
                date.setColor(Color.rgb(225, 232, 222));
                date.setTextAlign(Paint.Align.CENTER);
                date.setShadowLayer(width * 0.008f, 0f, width * 0.003f, Color.argb(180, 0, 0, 0));
                date.setTextSize(width * clockDateTextSizeFactor);

                String pattern = (clockDatePattern == null || clockDatePattern.trim().isEmpty())
                        ? "EEEE d MMMM" : clockDatePattern;
                String liveDate = new SimpleDateFormat(pattern, Locale.ITALIAN).format(new Date());
                if (!liveDate.isEmpty()) {
                    liveDate = Character.toUpperCase(liveDate.charAt(0)) + liveDate.substring(1);
                }
                canvas.drawText(liveDate, cx, y + height * 0.045f, date);
            }
        }

        private void drawCountdown(Canvas canvas) {
            long remaining = Math.max(0, targetMillis - System.currentTimeMillis());
            long totalSeconds = remaining / 1000L;
            long days = totalSeconds / 86400L;
            long hours = (totalSeconds % 86400L) / 3600L;
            long minutes = (totalSeconds % 3600L) / 60L;
            long seconds = totalSeconds % 60L;

            float cx = width / 2f;
            float boxTop = height * boxTopFactor;
            float boxBottom = height * boxBottomFactor;

            Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
            box.setColor(Color.argb(165, 6, 10, 7));
            canvas.drawRoundRect(width * 0.08f, boxTop, width * 0.92f, boxBottom,
                    width * 0.035f, width * 0.035f, box);

            Paint title = new Paint(Paint.ANTI_ALIAS_FLAG);
            title.setColor(Color.rgb(215, 226, 207));
            title.setTextAlign(Paint.Align.CENTER);
            title.setFakeBoldText(true);
            title.setTextSize(width * 0.056f);
            canvas.drawText(titleText, cx, boxTop + height * 0.042f, title);

            Paint time = new Paint(Paint.ANTI_ALIAS_FLAG);
            time.setColor(Color.WHITE);
            time.setTextAlign(Paint.Align.CENTER);
            time.setFakeBoldText(true);
            time.setTextSize(width * 0.066f);
            String main = String.format(Locale.ITALIAN, "%03d : %02d : %02d : %02d",
                    days, hours, minutes, seconds);
            canvas.drawText(main, cx, boxTop + height * 0.098f, time);

            Paint labels = new Paint(Paint.ANTI_ALIAS_FLAG);
            labels.setColor(Color.rgb(171, 187, 163));
            labels.setTextAlign(Paint.Align.CENTER);
            labels.setTextSize(width * 0.025f);
            canvas.drawText("GIORNI      ORE      MINUTI      SECONDI",
                    cx, boxTop + height * 0.135f, labels);

            Paint date = new Paint(Paint.ANTI_ALIAS_FLAG);
            date.setColor(Color.rgb(205, 214, 200));
            date.setTextAlign(Paint.Align.CENTER);
            date.setTextSize(width * 0.028f);
            canvas.drawText(dateText, cx, boxBottom - height * 0.022f, date);
        }

        private void maybeRefreshRemote() {
            long now = System.currentTimeMillis();
            if (now - lastRemoteCheck >= REMOTE_REFRESH_MS) refreshRemoteAsync();
        }

        private void refreshRemoteAsync() {
            lastRemoteCheck = System.currentTimeMillis();
            new Thread(() -> {
                try {
                    String json = downloadText(CONFIG_URL);
                    if (json == null || json.trim().isEmpty()) return;
                    JSONObject obj = new JSONObject(json);
                    applyConfig(obj);
                    getSharedPreferences("remote", MODE_PRIVATE)
                            .edit().putString("config", json).apply();

                    String url = obj.optString("backgroundUrl", backgroundUrl);
                    if (url != null && !url.isEmpty()) {
                        Bitmap downloaded = downloadBitmap(url);
                        if (downloaded != null) {
                            File f = new File(getFilesDir(), "remote_background.png");
                            try (FileOutputStream fos = new FileOutputStream(f)) {
                                downloaded.compress(Bitmap.CompressFormat.PNG, 100, fos);
                            }
                            handler.post(() -> swapBackground(downloaded));
                        }
                    }
                    handler.post(this::drawFrame);
                } catch (Exception ignored) {
                    // Offline/private repo: keep the last cached/local version.
                }
            }, "DoomsdayRemote").start();
        }

        private void loadCachedConfig() {
            try {
                String json = getSharedPreferences("remote", MODE_PRIVATE)
                        .getString("config", null);
                if (json != null) applyConfig(new JSONObject(json));
            } catch (Exception ignored) { }
        }

        private void applyConfig(JSONObject obj) {
            titleText = obj.optString("title", titleText);
            dateText = obj.optString("dateText", dateText);
            boxTopFactor = (float) obj.optDouble("boxTop", boxTopFactor);
            boxBottomFactor = (float) obj.optDouble("boxBottom", boxBottomFactor);
            backgroundUrl = obj.optString("backgroundUrl", backgroundUrl);

            showClock = obj.optBoolean("showClock", showClock);
            showClockDate = obj.optBoolean("showClockDate", showClockDate);
            clockTopFactor = (float) obj.optDouble("clockTop", clockTopFactor);
            clockTextSizeFactor = (float) obj.optDouble("clockTextSize", clockTextSizeFactor);
            clockDateTextSizeFactor = (float) obj.optDouble("clockDateTextSize", clockDateTextSizeFactor);
            clockDatePattern = obj.optString("clockDatePattern", clockDatePattern);

            String iso = obj.optString("targetDate", "");
            if (!iso.isEmpty()) {
                try {
                    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
                    Date d = fmt.parse(iso);
                    if (d != null) targetMillis = d.getTime();
                } catch (Exception ignored) { }
            }
        }

        private void loadCachedBackgroundOrBundled() {
            File f = new File(getFilesDir(), "remote_background.png");
            Bitmap loaded = null;
            if (f.exists()) loaded = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (loaded == null) loaded = BitmapFactory.decodeResource(getResources(), R.drawable.doomsday_bg);
            background = loaded;
        }

        private void swapBackground(Bitmap next) {
            if (next == null) return;
            Bitmap old = background;
            background = next;
            if (old != null && old != next && !old.isRecycled()) old.recycle();
            drawFrame();
        }

        private String downloadText(String address) throws Exception {
            HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", "DoomsdayCountdown/4");
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                StringBuilder b = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) b.append(line).append('\n');
                return b.toString();
            } finally {
                c.disconnect();
            }
        }

        private Bitmap downloadBitmap(String address) throws Exception {
            HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", "DoomsdayCountdown/4");
            try (InputStream in = new BufferedInputStream(c.getInputStream())) {
                return BitmapFactory.decodeStream(in);
            } finally {
                c.disconnect();
            }
        }
    }
}
