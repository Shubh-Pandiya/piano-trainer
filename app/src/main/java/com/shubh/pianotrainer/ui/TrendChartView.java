package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;
import androidx.annotation.NonNull;
import com.google.android.material.color.MaterialColors;
import java.util.ArrayList;
import java.util.List;

/** Minimal line chart of app-checked session accuracy (0–100%). */
public final class TrendChartView extends View {
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float d;
    private List<Double> values = new ArrayList<>();

    public TrendChartView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(3 * d);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setValues(List<Double> v) {
        values = v;
        if (v.isEmpty()) {
            setContentDescription(null);
        } else if (v.size() == 1) {
            setContentDescription("First session accuracy: " + Math.round(v.get(0) * 100) + "%");
        } else {
            setContentDescription("Accuracy over the last " + v.size() + " sessions, from "
                    + Math.round(v.get(0) * 100) + "% to " + Math.round(v.get(v.size() - 1) * 100) + "%");
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(resolveSize((int) (300 * d), w), (int) (140 * d));
    }

    @Override
    protected void onDraw(@NonNull Canvas c) {
        int primary = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        grid.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant));
        grid.setStrokeWidth(d);
        float top = 8 * d, bottom = getHeight() - 8 * d, left = 6 * d, right = getWidth() - 6 * d;
        for (int i = 0; i <= 2; i++) {
            float y = top + (bottom - top) * i / 2f;
            c.drawLine(left, y, right, y, grid);
        }
        if (values.isEmpty()) return;
        if (values.size() == 1) {
            fill.setColor(primary);
            float y = bottom - (float) (values.get(0) * (bottom - top));
            c.drawCircle((left + right) / 2f, y, 5 * d, fill);
            return;
        }
        path.reset();
        float step = (right - left) / (values.size() - 1);
        for (int i = 0; i < values.size(); i++) {
            float x = left + i * step;
            float y = bottom - (float) (values.get(i) * (bottom - top));
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        Path area = new Path(path);
        area.lineTo(right, bottom);
        area.lineTo(left, bottom);
        area.close();
        fill.setShader(new LinearGradient(0, top, 0, bottom, (primary & 0x00FFFFFF) | 0x55000000, primary & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(area, fill);
        line.setColor(primary);
        c.drawPath(path, line);
        fill.setShader(null);
        fill.setColor(primary);
        float lx = right, ly = bottom - (float) (values.get(values.size() - 1) * (bottom - top));
        c.drawCircle(lx, ly, 5 * d, fill);
    }
}
