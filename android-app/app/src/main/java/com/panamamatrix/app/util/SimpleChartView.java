package com.panamamatrix.app.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight financial line/bar chart view for Monte Carlo convergence and Greeks sensitivity.
 */
public class SimpleChartView extends View {

    public enum Mode { LINE, BAR }

    private Mode mode = Mode.LINE;
    private final List<Double> values = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private Double referenceLine = null;

    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint refPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPositivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barNegativePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SimpleChartView(Context context) {
        super(context);
        init();
    }

    public SimpleChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SimpleChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        axisPaint.setColor(Color.parseColor("#64748B"));
        axisPaint.setStrokeWidth(2f);

        gridPaint.setColor(Color.parseColor("#3364748B"));
        gridPaint.setStrokeWidth(1.5f);

        linePaint.setColor(Color.parseColor("#2979FF"));
        linePaint.setStrokeWidth(5f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        refPaint.setColor(Color.parseColor("#00E676"));
        refPaint.setStrokeWidth(3f);
        refPaint.setStyle(Paint.Style.STROKE);

        barPositivePaint.setColor(Color.parseColor("#2979FF"));
        barNegativePaint.setColor(Color.parseColor("#FF5252"));

        textPaint.setColor(Color.parseColor("#94A3B8"));
        textPaint.setTextSize(26f);
    }

    public void setLineData(List<Double> yValues, @Nullable Double referenceValue) {
        this.mode = Mode.LINE;
        this.values.clear();
        if (yValues != null) {
            this.values.addAll(yValues);
        }
        this.labels.clear();
        this.referenceLine = referenceValue;
        invalidate();
    }

    public void setBarData(List<String> barLabels, List<Double> barValues) {
        this.mode = Mode.BAR;
        this.labels.clear();
        this.values.clear();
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
        float padLeft = 100f;
        float padRight = 32f;
        float padTop = 32f;
        float padBottom = 56f;

        if (values.isEmpty()) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Run calculation to view chart", w / 2f, h / 2f, textPaint);
            return;
        }

        float plotW = w - padLeft - padRight;
        float plotH = h - padTop - padBottom;

        double minVal = Double.MAX_VALUE;
        double maxVal = -Double.MAX_VALUE;
        for (double v : values) {
            minVal = Math.min(minVal, v);
            maxVal = Math.max(maxVal, v);
        }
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
            maxVal += 0.5;
        } else {
            minVal -= range * 0.1;
            maxVal += range * 0.1;
            range = maxVal - minVal;
        }

        // Grid & Y labels
        textPaint.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i <= 4; i++) {
            float frac = i / 4f;
            float y = padTop + plotH * (1f - frac);
            canvas.drawLine(padLeft, y, w - padRight, y, gridPaint);
            double labelVal = minVal + range * frac;
            canvas.drawText(String.format(Locale.US, "%.2f", labelVal), padLeft - 12f, y + 8f, textPaint);
        }

        canvas.drawLine(padLeft, padTop, padLeft, h - padBottom, axisPaint);
        canvas.drawLine(padLeft, h - padBottom, w - padRight, h - padBottom, axisPaint);

        if (mode == Mode.LINE) {
            if (referenceLine != null) {
                float refY = (float) (padTop + plotH * (1.0 - (referenceLine - minVal) / range));
                canvas.drawLine(padLeft, refY, w - padRight, refY, refPaint);
            }
            Path path = new Path();
            int n = values.size();
            for (int i = 0; i < n; i++) {
                float x = padLeft + (n == 1 ? plotW / 2f : (plotW * i / (n - 1f)));
                float y = (float) (padTop + plotH * (1.0 - (values.get(i) - minVal) / range));
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            canvas.drawPath(path, linePaint);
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
                float top = Math.min(y, zeroY);
                float bottom = Math.max(y, zeroY);
                canvas.drawRect(cx - barW / 2f, top, cx + barW / 2f, bottom,
                        v >= 0 ? barPositivePaint : barNegativePaint);
                if (i < labels.size()) {
                    canvas.drawText(labels.get(i), cx, h - 14f, textPaint);
                }
            }
        }
    }
}
