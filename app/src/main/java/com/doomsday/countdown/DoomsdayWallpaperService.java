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

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class DoomsdayWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new DoomsdayEngine();
    }

    private class DoomsdayEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TimeZone rome = TimeZone.getTimeZone("Europe/Rome");

        private Bitmap background;
        private boolean visible = false;
        private int width = 1;
        private int height = 1;

        private final Runnable ticker = new Runnable() {
            @Override
            public void run() {
                drawFrame();
                if (visible) {
                    // Align approximately to the next second.
                    long delay = 1000L - (System.currentTimeMillis() % 1000L);
                    handler.postDelayed(this, delay);
                }
            }
        };

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            background = BitmapFactory.decodeResource(getResources(), R.drawable.doomsday_bg);
            overlayPaint.setColor(Color.argb(118, 0, 0, 0));
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            handler.removeCallbacks(ticker);
            if (background != null) {
                background.recycle();
                background = null;
            }
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            handler.removeCallbacks(ticker);
            if (visible) {
                ticker.run();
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
                drawCountdown(canvas);
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        }

        private void drawBackgroundCenterCrop(Canvas canvas) {
            canvas.drawColor(Color.BLACK);
            if (background == null) return;

            float scale = Math.max(
                    (float) width / background.getWidth(),
                    (float) height / background.getHeight()
            );

            int scaledW = Math.round(background.getWidth() * scale);
            int scaledH = Math.round(background.getHeight() * scale);
            int left = (width - scaledW) / 2;
            int top = (height - scaledH) / 2;

            Rect dst = new Rect(left, top, left + scaledW, top + scaledH);
            canvas.drawBitmap(background, null, dst, paint);

            // Slight darkening for lock-screen readability.
            canvas.drawRect(0, 0, width, height, overlayPaint);
        }

        private long targetMillis() {
            Calendar target = Calendar.getInstance(rome);
            target.clear();
            target.set(2026, Calendar.DECEMBER, 18, 0, 0, 0);
            return target.getTimeInMillis();
        }

        private void drawCountdown(Canvas canvas) {
            long remaining = Math.max(0, targetMillis() - System.currentTimeMillis());

            long totalSeconds = remaining / 1000L;
            long days = totalSeconds / 86400L;
            long hours = (totalSeconds % 86400L) / 3600L;
            long minutes = (totalSeconds % 3600L) / 60L;
            long seconds = totalSeconds % 60L;

            float cx = width / 2f;
            float boxTop = height * 0.63f;
            float boxBottom = height * 0.84f;

            Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
            box.setColor(Color.argb(155, 6, 10, 7));
            canvas.drawRoundRect(
                    width * 0.08f, boxTop,
                    width * 0.92f, boxBottom,
                    width * 0.035f, width * 0.035f, box
            );

            Paint title = new Paint(Paint.ANTI_ALIAS_FLAG);
            title.setColor(Color.rgb(215, 226, 207));
            title.setTextAlign(Paint.Align.CENTER);
            title.setFakeBoldText(true);
                        title.setTextSize(width * 0.062f);
            canvas.drawText("DOOMSDAY", cx, boxTop + height * 0.048f, title);

            Paint time = new Paint(Paint.ANTI_ALIAS_FLAG);
            time.setColor(Color.WHITE);
            time.setTextAlign(Paint.Align.CENTER);
            time.setFakeBoldText(true);
            time.setTextSize(width * 0.073f);

            String main = String.format(
                    Locale.ITALIAN,
                    "%03d : %02d : %02d : %02d",
                    days, hours, minutes, seconds
            );
            canvas.drawText(main, cx, boxTop + height * 0.112f, time);

            Paint labels = new Paint(Paint.ANTI_ALIAS_FLAG);
            labels.setColor(Color.rgb(171, 187, 163));
            labels.setTextAlign(Paint.Align.CENTER);
            labels.setTextSize(width * 0.028f);
                        canvas.drawText(
                    "GIORNI      ORE      MINUTI      SECONDI",
                    cx, boxTop + height * 0.152f, labels
            );

            Paint date = new Paint(Paint.ANTI_ALIAS_FLAG);
            date.setColor(Color.rgb(205, 214, 200));
            date.setTextAlign(Paint.Align.CENTER);
            date.setTextSize(width * 0.031f);
                        canvas.drawText("18 • 12 • 2026", cx, boxBottom - height * 0.025f, date);
        }
    }
}
