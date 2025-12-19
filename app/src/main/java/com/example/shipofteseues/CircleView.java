package com.example.shipofteseues;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import java.util.ArrayList;

public class CircleView extends View {
    private ArrayList<Circle> circles;
    private Bitmap[] ballBitmaps;
    private Bitmap previewBitmap;
    private int previewBallIndex;
    private Handler handler;
    private Runnable runnable;
    private Paint textPaint;
    private int totalScore = 0;
    private long lastClickTime = 0;
    private static final long CLICK_DELAY = 500; // 0.5초
    private static final float FRICTION = 0.99f; // 미끄러짐 계수
    private static final int MAX_LEVEL = 12; // 최대 레벨
    private static final float GRAVITY = 0.5f; // 중력 가속도
    private static final float REBOUND = 0.7f; // 반발 계수

    private SoundPool soundPool;
    private int fallSoundId, endSoundId;

    private boolean isGameCleared = false;

    public CircleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        circles = new ArrayList<>();
        loadBallBitmaps(context);

        textPaint = new Paint();
        textPaint.setColor(getResources().getColor(android.R.color.white));
        textPaint.setTextSize(60);

        handler = new Handler();
        runnable = new Runnable() {
            @Override
            public void run() {
                if (!isGameCleared) {
                    updateCircles();
                    invalidate();
                    handler.postDelayed(this, 16); // 60 FPS로 애니메이션
                }
            }
        };
        handler.post(runnable);

        initSoundPool(context);
        updatePreviewBitmap();
    }

    private void loadBallBitmaps(Context context) {
        ballBitmaps = new Bitmap[MAX_LEVEL];
        for (int i = 0; i < MAX_LEVEL; i++) {
            int resId = getResources().getIdentifier("ball" + (i + 1), "drawable", context.getPackageName());
            ballBitmaps[i] = BitmapFactory.decodeResource(getResources(), resId);
        }
        circles.add(new Circle(getWidth() / 2, getHeight() / 2, ballBitmaps[10], 11));
    }

    private void initSoundPool(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(1)
                    .setAudioAttributes(audioAttributes)
                    .build();
        } else {
            soundPool = new SoundPool(1, AudioManager.STREAM_MUSIC, 0);
        }

        fallSoundId = soundPool.load(context, R.raw.fallsound, 1);
        endSoundId = soundPool.load(context, R.raw.endsound, 1);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawCircles(canvas);
        drawScore(canvas);
        drawPreviewBitmap(canvas);

        if (isGameCleared) {
            drawGameClearScreen(canvas);
        }
    }

    private void drawCircles(Canvas canvas) {
        for (Circle circle : circles) {
            canvas.drawBitmap(circle.bitmap, circle.x - circle.bitmap.getWidth() / 2, circle.y - circle.bitmap.getHeight() / 2, null);

            Paint strokePaint = new Paint();
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(5);
            strokePaint.setColor(getResources().getColor(android.R.color.white));
            canvas.drawCircle(circle.x, circle.y, circle.radius, strokePaint);
        }
    }

    private void drawScore(Canvas canvas) {
        String scoreText = "Score: " + totalScore;
        float textWidth = textPaint.measureText(scoreText);
        float textX = (getWidth() - textWidth) / 2;
        float textY = 100;
        canvas.drawText(scoreText, textX, textY, textPaint);
    }

    private void drawPreviewBitmap(Canvas canvas) {
        if (previewBitmap != null) {
            float previewX = getWidth() - previewBitmap.getWidth() - 50;
            float previewY = 50;
            canvas.drawBitmap(previewBitmap, previewX, previewY, null);
        }
    }

    private void drawGameClearScreen(Canvas canvas) {
        Paint paint = new Paint();
        paint.setColor(getResources().getColor(android.R.color.white));
        paint.setTextSize(80);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Game Clear!", getWidth() / 2, getHeight() / 2, paint);

        paint.setTextSize(60);
        canvas.drawText("Tap to Restart", getWidth() / 2, getHeight() / 2 + 100, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (isGameCleared && event.getAction() == MotionEvent.ACTION_DOWN) {
            restartGame();
            return true;
        }

        long currentTime = System.currentTimeMillis();
        if ((event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) &&
                (currentTime - lastClickTime >= CLICK_DELAY)) {
            circles.add(new Circle(event.getX(), 100, previewBitmap, previewBallIndex));
            lastClickTime = currentTime;
            playFallSound();
            updatePreviewBitmap();
            return true;
        }
        return false;
    }

    private void updateCircles() {
        for (int i = 0; i < circles.size(); i++) {
            Circle circle = circles.get(i);
            circle.x += circle.speedX;
            circle.y += circle.speedY;
            circle.speedY += GRAVITY;

            handleBoundaryCollision(circle);

            applyFriction(circle);

            for (int j = i + 1; j < circles.size(); j++) {
                Circle otherCircle = circles.get(j);
                if (checkCollision(circle, otherCircle)) {
                    handleCollision(circle, otherCircle);
                }
            }
        }
    }

    private void handleBoundaryCollision(Circle circle) {
        if (circle.y + circle.radius > getHeight()) {
            circle.y = getHeight() - circle.radius;
            circle.speedY *= -REBOUND;
        }

        if (circle.x + circle.radius > getWidth()) {
            circle.x = getWidth() - circle.radius;
            circle.speedX *= -REBOUND;
        }

        if (circle.x - circle.radius < 0) {
            circle.x = circle.radius;
            circle.speedX *= -REBOUND;
        }
    }

    private void applyFriction(Circle circle) {
        circle.speedX *= FRICTION;
        circle.speedY *= FRICTION;
    }

    private boolean checkCollision(Circle circle1, Circle circle2) {
        float dx = circle1.x - circle2.x;
        float dy = circle1.y - circle2.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        return distance < (circle1.radius + circle2.radius);
    }

    private void handleCollision(Circle circle1, Circle circle2) {
        if (circle1.level == 10 && circle2.level == 10) {
            mergeCircles(circle1, circle2, true);
            return;
        }

        if (circle1.level == circle2.level && circle1.level < 10) {
            mergeCircles(circle1, circle2, false);
        } else {
            bounceCircles(circle1, circle2);
        }
    }

    private void mergeCircles(Circle circle1, Circle circle2, boolean isGameClear) {
        circles.remove(circle2);
        circle1.level++;
        circle1.bitmap = ballBitmaps[circle1.level - 1];
        circle1.radius = circle1.bitmap.getWidth() / 2;
        applyFriction(circle1);
        totalScore += circle1.level;

        if (isGameClear) {
            gameClear();
        }
    }

    private void bounceCircles(Circle circle1, Circle circle2) {
        float dx = circle1.x - circle2.x;
        float dy = circle1.y - circle2.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        float overlap = 0.5f * (distance - circle1.radius - circle2.radius);

        circle1.x -= overlap * (circle1.x - circle2.x) / distance;
        circle1.y -= overlap * (circle1.y - circle2.y) / distance;
        circle2.x += overlap * (circle1.x - circle2.x) / distance;
        circle2.y += overlap * (circle1.y - circle2.y) / distance;

        float nx = dx / distance;
        float ny = dy / distance;
        float kx = (circle1.speedX - circle2.speedX);
        float ky = (circle1.speedY - circle2.speedY);
        float p = 2.0f * (nx * kx + ny * ky) / 2;

        circle1.speedX -= p * nx;
        circle1.speedY -= p * ny;
        circle2.speedX += p * nx;
        circle2.speedY += p * ny;
    }

    private void playFallSound() {
        if (soundPool != null) {
            soundPool.play(fallSoundId, 1, 1, 0, 0, 1);
        }
    }

    private void gameClear() {
        isGameCleared = true;
        Toast.makeText(getContext(), "Game Clear!", Toast.LENGTH_SHORT).show();
        playEndSound();
    }

    private void playEndSound() {
        if (soundPool != null) {
            soundPool.play(endSoundId, 1, 1, 0, 0, 1);
        }
    }

    private void updatePreviewBitmap() {
        previewBallIndex = (int) (Math.random() * 5) + 1;
        previewBitmap = ballBitmaps[previewBallIndex - 1];
    }

    private void restartGame() {
        isGameCleared = false;
        circles.clear();
        totalScore = 0;
        updatePreviewBitmap();
        handler.post(runnable);
    }

    private static class Circle {
        float x, y;
        float speedX, speedY;
        Bitmap bitmap;
        int level;
        float radius;

        Circle(float x, float y, Bitmap bitmap, int level) {
            this.x = x;
            this.y = y;
            this.speedX = 0;
            this.speedY = 0;
            this.bitmap = bitmap;
            this.level = level;
            this.radius = bitmap.getWidth() / 2;
        }
    }
}

