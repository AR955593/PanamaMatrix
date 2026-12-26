package com.panamamatrix.app.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.panamamatrix.app.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight FinTech chart view using centralized Graphite & Copper theme tokens.
 */
public class SimpleChartView extends View {

    public enum Mode { LINE, MULTI_LINE, BAR }

    private Mode mode = Mode.LINE;
    private final List<Double> values = new ArrayList<>();
    private final List<Double> secondValues = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private Double referenceLine = null;
    private String legend1 = "Series 1";
    private String legend2 = "Series 2";

    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line2Paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint refPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPositivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barNegativePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SimpleChartView(Context context) { super(context); init(context); }
    public SimpleChartView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(context); }
    public SimpleChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(context); }

    private void init(Context context) {
        int primary = ContextCompat.getColor(context, R.color.pm_primary);
        int secondary = ContextCompat.getColor(context, R.color.pm_secondary);
        int success = ContextCompat.getColor(context, R.color.pm_success);
        int error = ContextCompat.getColor(context, R.color.pm_error);
        int divider = ContextCompat.getColor(context, R.color.pm_divider);
        int muted = ContextCompat.getColor(context, R.color.pm_text_secondary);

        axisPaint.setColor(divider);
        axisPaint.setStrokeWidth(2f);

        gridPaint.setColor(divider);
        gridPaint.setAlpha(90);
        gridPaint.setStrokeWidth(1.5f);

        linePaint.setColor(primary);
        linePaint.setStrokeWidth(5f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        line2Paint.setColor(secondary);
        line2Paint.setStrokeWidth(5f);
        line2Paint.setStyle(Paint.Style.STROKE);
        line2Paint.setStrokeCap(Paint.Cap.ROUND);
        line2Paint.setStrokeJoin(Paint.Join.ROUND);

        refPaint.setColor(success);
        refPaint.setStrokeWidth(3f);
        refPaint.setStyle(Paint.Style.STROKE);

        barPositivePaint.setColor(primary);
        barNegativePaint.setColor(error);

        textPaint.setColor(muted);
        textPaint.setTextSize(26f);
    }

    public void setLineData(List<Double> yValues, @Nullable Double referenceValue) {
        this.mode = Mode.LINE;
        this.values.clear();
        this.secondValues.clear();
        if (yValues != null) this.values.addAll(yValues);
        this.labels.clear();
        this.referenceLine = referenceValue;
        invalidate();
    }

    public void setMultiLineData(List<Double> s1, List<Double> s2, String l1, String l2) {
        this.mode = Mode.MULTI_LINE;
        this.values.clear();
        this.secondValues.clear();
        if (s1 != null) this.values.addAll(s1);
        if (s2 != null) this.secondValues.addAll(s2);
        this.legend1 = l1;
        this.legend2 = l2;
        this.referenceLine = null;
        invalidate();
    }

    public void setBarData(List<String> barLabels, List<Double> barValues) {
        this.mode = Mode.BAR;
        this.labels.clear();
        this.values.clear();
        this.secondValues.clear();
        if (barLabels != null) this.labels.addAll(barLabels);
        if (barValues != null) this.values.addAll(barValues);
        this.referenceLine = null;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float padLeft = 104f;
        float padRight = 28f;
        float padTop = mode == Mode.MULTI_LINE ? 54f : 28f;
        float padBottom = 56f;

        if (values.isEmpty()) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Run calculation to render chart", w / 2f, h / 2f, textPaint);
            return;
        }

        float plotW = w - padLeft - padRight;
        float plotH = h - padTop - padBottom;

        double minVal = Double.MAX_VALUE;
        double maxVal = -Double.MAX_VALUE;
        for (double v : values) { minVal = Math.min(minVal, v); maxVal = Math.max(maxVal, v); }
        for (double v : secondValues) { minVal = Math.min(minVal, v); maxVal = Math.max(maxVal, v); }
        if (referenceLine != null) {
            minVal = Math.min(minVal, referenceLine);
            maxVal = Math.max(maxVal, referenceLine);
        }
        if (mode == Mode.BAR) {
            minVal = Math.min(minVal, 0.0);
            maxVal = Math.max(maxVal, 0.0);
        }
        double range = maxVal - minVal;
        if (range < 1e-9) {
            range = 1.0;
            minVal -= 0.5;
        } else {
            minVal -= range * 0.1;
            maxVal += range * 0.1;
            range = maxVal - minVal;
        }

        textPaint.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i <= 4; i++) {
            float frac = i / 4f;
            float y = padTop + plotH * (1f - frac);
            canvas.drawLine(padLeft, y, w - padRight, y, gridPaint);
            canvas.drawText(String.format(Locale.US, "%.2f", minVal + range * frac), padLeft - 12f, y + 8f, textPaint);
        }

        canvas.drawLine(padLeft, padTop, padLeft, h - padBottom, axisPaint);
        canvas.drawLine(padLeft, h - padBottom, w - padRight, h - padBottom, axisPaint);

        if (mode == Mode.LINE || mode == Mode.MULTI_LINE) {
            if (mode == Mode.MULTI_LINE) {
                textPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawLine(padLeft, 24f, padLeft + 34f, 24f, linePaint);
                canvas.drawText(legend1, padLeft + 44f, 32f, textPaint);
                canvas.drawLine(padLeft + 260f, 24f, padLeft + 294f, 24f, line2Paint);
                canvas.drawText(legend2, padLeft + 304f, 32f, textPaint);
            }
            if (referenceLine != null) {
                float refY = (float) (padTop + plotH * (1.0 - (referenceLine - minVal) / range));
                canvas.drawLine(padLeft, refY, w - padRight, refY, refPaint);
            }
            drawPathSeries(canvas, values, linePaint, padLeft, padTop, plotW, plotH, minVal, range);
            if (!secondValues.isEmpty()) {
                drawPathSeries(canvas, secondValues, line2Paint, padLeft, padTop, plotW, plotH, minVal, range);
            }
        } else {
            int n = values.size();
            float zeroY = (float) (padTop + plotH * (1.0 - (0.0 - minVal) / range));
            float slotW = plotW / n;
            float barW = slotW * 0.55f;
            textPaint.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < n; i++) {
                double v = values.get(i);
                float cx = padLeft + slotW * (i + 0.5f);
                float y = (float) (padTop + plotH * (1.0 - (v - minVal) / range));
                canvas.drawRect(cx - barW / 2f, Math.min(y, zeroY), cx + barW / 2f, Math.max(y, zeroY),
                        v >= 0 ? barPositivePaint : barNegativePaint);
                if (i < labels.size()) {
                    canvas.drawText(labels.get(i), cx, h - 14f, textPaint);
                }
            }
        }
    }

    private void drawPathSeries(
            Canvas canvas, List<Double> pts, Paint paint,
            float padLeft, float padTop, float plotW, float plotH,
            double minVal, double range) {
        Path path = new Path();
        int n = pts.size();
        for (int i = 0; i < n; i++) {
            float x = padLeft + (n == 1 ? plotW / 2f : (plotW * i / (n - 1f)));
            float y = (float) (padTop + plotH * (1.0 - (pts.get(i) - minVal) / range));
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        canvas.drawPath(path, paint);
    }
}
