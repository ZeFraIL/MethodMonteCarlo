package zeev.fraiman.methodmontecarlo;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class StartActivity extends AppCompatActivity {

    private static final int ANIMATION_DURATION_MS = 5000;
    private static final int TOTAL_POINTS = 1000;
    private SplashView splashView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        splashView = new SplashView(this);
        setContentView(splashView);

        new CountDownTimer(ANIMATION_DURATION_MS, 20) {
            @Override
            public void onTick(long millisUntilFinished) {
                int pointsToShow = (int) (((ANIMATION_DURATION_MS - millisUntilFinished) / (float) ANIMATION_DURATION_MS) * TOTAL_POINTS);
                splashView.setPointsToShow(pointsToShow);
            }

            @Override
            public void onFinish() {
                splashView.setPointsToShow(TOTAL_POINTS);
                startActivity(new Intent(StartActivity.this, MainActivity.class));
                finish(); // Prevent returning to the splash screen
            }
        }.start();
    }

    public static class SplashView extends View {

        private final Paint textPaint;
        private final Paint pointPaint;
        private final Path textPath = new Path();
        private final List<Point> points = new ArrayList<>();
        private final Random random = new Random();
        private int pointsToShow = 0;

        public SplashView(Context context) {
            this(context, null);
        }

        public SplashView(Context context, @Nullable AttributeSet attrs) {
            super(context, attrs);

            textPaint = new Paint();
            textPaint.setColor(Color.BLACK);
            textPaint.setStyle(Paint.Style.STROKE);
            textPaint.setStrokeWidth(3);
            textPaint.setTextSize(100);
            textPaint.setAntiAlias(true);
            textPaint.setTextAlign(Paint.Align.CENTER);

            pointPaint = new Paint();
            pointPaint.setColor(Color.parseColor("#4CAF50")); // A nice green
            pointPaint.setStyle(Paint.Style.FILL);
            pointPaint.setAntiAlias(true);
        }

        public void setPointsToShow(int pointsToShow) {
            this.pointsToShow = pointsToShow;
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);

            // Initialize text path
            String text = "Method Monte-Carlo";
            textPaint.getTextPath(text, 0, text.length(), w / 2f, h / 2f, textPath);

            // Initialize points
            points.clear();
            for (int i = 0; i < TOTAL_POINTS; i++) {
                points.add(new Point(random.nextInt(w), random.nextInt(h)));
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            canvas.drawColor(Color.LTGRAY);
            canvas.drawPath(textPath, textPaint);

            for (int i = 0; i < pointsToShow; i++) {
                Point p = points.get(i);
                canvas.drawCircle(p.x, p.y, 5, pointPaint);
            }
        }
    }
}