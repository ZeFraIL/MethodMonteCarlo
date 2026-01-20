package zeev.fraiman.methodmontecarlo;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private static final int SHAPE_COLOR = Color.BLUE;
    private static final int POINT_RADIUS = 3;

    private ImageView canvasView;
    private EditText throwsInput;
    private Button calculateButton;
    private TextView resultText;
    private ProgressBar progressBar;

    private Bitmap displayBitmap;
    private Canvas displayCanvas;
    private Bitmap shapeBitmap; // For collision detection

    private final Random random = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        canvasView = findViewById(R.id.canvasView);
        throwsInput = findViewById(R.id.throwsInput);
        calculateButton = findViewById(R.id.calculateButton);
        resultText = findViewById(R.id.resultText);
        progressBar = findViewById(R.id.progressBar);

        canvasView.post(() -> {
            setupCanvas();
            drawRandomShape();
        });

        calculateButton.setOnClickListener(v -> {
            String throwsStr = throwsInput.getText().toString();
            if (throwsStr.isEmpty()) {
                Toast.makeText(MainActivity.this, "Please enter the number of throws", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int numThrows = Integer.parseInt(throwsStr);
                if (numThrows > 0) {
                    new MonteCarloTask(this).execute(numThrows);
                } else {
                    Toast.makeText(MainActivity.this, "Number of throws must be positive", Toast.LENGTH_SHORT).show();
                }
            } catch (NumberFormatException e) {
                Toast.makeText(MainActivity.this, "Invalid number format", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupCanvas() {
        int width = canvasView.getWidth();
        int height = canvasView.getHeight();
        if (width <= 0 || height <= 0) return;

        displayBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        displayCanvas = new Canvas(displayBitmap);
        displayCanvas.drawColor(Color.LTGRAY);

        shapeBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas shapeCanvas = new Canvas(shapeBitmap);
        shapeCanvas.drawColor(Color.TRANSPARENT);

        canvasView.setImageBitmap(displayBitmap);
    }

    private void drawRandomShape() {
        if (displayCanvas == null) return;

        Paint paint = new Paint();
        paint.setColor(SHAPE_COLOR);
        paint.setStyle(Paint.Style.FILL);
        paint.setAntiAlias(true);

        int width = canvasView.getWidth();
        int height = canvasView.getHeight();

        Path path = new Path();
        path.moveTo(width / 4f, height / 4f);
        path.cubicTo(width * 3 / 4f, height / 8f, width * 5 / 8f, height * 7 / 8f, width / 2f, height * 3 / 4f);
        path.cubicTo(width / 8f, height * 5 / 8f, width / 4f, height / 8f, width / 4f, height / 4f);
        path.close();

        displayCanvas.drawPath(path, paint);

        Canvas shapeCanvas = new Canvas(shapeBitmap);
        shapeCanvas.drawPath(path, paint);

        canvasView.invalidate();
    }

    private static class MonteCarloResult {
        final double calculatedArea;
        final int pointsInside;

        MonteCarloResult(double calculatedArea, int pointsInside) {
            this.calculatedArea = calculatedArea;
            this.pointsInside = pointsInside;
        }
    }

    private static class MonteCarloTask extends AsyncTask<Integer, Integer, MonteCarloResult> {

        private final WeakReference<MainActivity> activityReference;
        private int numThrows = 0;

        MonteCarloTask(MainActivity context) {
            activityReference = new WeakReference<>(context);
        }

        @Override
        protected void onPreExecute() {
            MainActivity activity = activityReference.get();
            if (activity == null || activity.isFinishing()) return;

            activity.progressBar.setVisibility(View.VISIBLE);
            activity.calculateButton.setEnabled(false);
            activity.resultText.setText("Calculating...");
            activity.setupCanvas();
            activity.drawRandomShape();
        }

        @Override
        protected MonteCarloResult doInBackground(Integer... params) {
            MainActivity activity = activityReference.get();
            if (activity == null || activity.isFinishing() || activity.shapeBitmap == null) return null;

            numThrows = params[0];
            activity.progressBar.setMax(numThrows);

            int pointsInside = 0;
            int width = activity.canvasView.getWidth();
            int height = activity.canvasView.getHeight();

            Paint insidePaint = new Paint();
            insidePaint.setColor(Color.GREEN);

            Paint outsidePaint = new Paint();
            outsidePaint.setColor(Color.RED);

            for (int i = 0; i < numThrows; i++) {
                if (isCancelled()) break;

                int x = activity.random.nextInt(width);
                int y = activity.random.nextInt(height);

                if (activity.shapeBitmap.getPixel(x, y) == SHAPE_COLOR) {
                    pointsInside++;
                    activity.displayCanvas.drawCircle(x, y, POINT_RADIUS, insidePaint);
                } else {
                    activity.displayCanvas.drawCircle(x, y, POINT_RADIUS, outsidePaint);
                }

                if (i % 1000 == 0) {
                    publishProgress(i);
                }
            }
            if (numThrows == 0) return new MonteCarloResult(0, 0);
            double area = (double) pointsInside / numThrows * width * height;
            return new MonteCarloResult(area, pointsInside);
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            MainActivity activity = activityReference.get();
            if (activity == null || activity.isFinishing()) return;

            activity.progressBar.setProgress(values[0]);
            activity.canvasView.invalidate();
        }

        @Override
        protected void onPostExecute(MonteCarloResult result) {
            MainActivity activity = activityReference.get();
            if (activity == null || activity.isFinishing() || result == null) return;

            activity.progressBar.setVisibility(View.GONE);
            activity.calculateButton.setEnabled(true);
            activity.canvasView.invalidate();

            int width = activity.canvasView.getWidth();
            int height = activity.canvasView.getHeight();
            int boundingArea = width * height;

            String formulaGeneral = "Area ≈ (Points Inside / Total) * Box Area";
            String formulaValues = String.format(Locale.US, "      ≈ (%d / %d) * %d", result.pointsInside, numThrows, boundingArea);
            String resultTextStr = String.format(Locale.US, "Result: %.2f (approx.)", result.calculatedArea);

            String finalOutput = formulaGeneral + "\n" + formulaValues + "\n" + resultTextStr;
            activity.resultText.setText(finalOutput);
        }
    }
}