package com.encorelich;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * The moon as it looks on a lunar day: new on the 1st, a waxing crescent lit on the right, full on the 15th, then
 * waning with the light on the left. The lit part is the half disc on the lit side with the terminator, an ellipse
 * whose width follows the cosine of the moon's age, added (gibbous) or cut away (crescent).
 */
final class MoonView extends View {
    /** Days from one new moon to the next. */
    private static final float MONTH = 29.53f;

    private final Paint lit = new Paint(Paint.ANTI_ALIAS_FLAG), dark = new Paint(Paint.ANTI_ALIAS_FLAG),
            rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF disc = new RectF(), ellipse = new RectF();
    private float age;

    MoonView(Context c, int day, int litColor, int darkColor, int rimColor) {
        super(c);
        // The 1st is the new moon, the 15th close to full.
        age = ((day - 1) + 0.5f) / MONTH;
        lit.setColor(litColor);
        dark.setColor(darkColor);
        rim.setColor(rimColor);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1, c.getResources().getDisplayMetrics().density));
        setContentDescription(day == 15 ? "Trăng tròn" : day <= 2 ? "Trăng non" : day < 15 ? "Trăng đầu tháng"
                : "Trăng cuối tháng");
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = Math.min(getWidth(), getHeight()) / 2f - rim.getStrokeWidth(), cx = getWidth() / 2f,
                cy = getHeight() / 2f;
        disc.set(cx - r, cy - r, cx + r, cy + r);
        canvas.drawOval(disc, dark);
        float p = age % 1f;
        boolean waning = p > 0.5f;
        if (waning) p = 1f - p;
        // k > 0: crescent (the terminator bulges toward the lit side); k < 0: gibbous.
        float k = (float) Math.cos(2 * Math.PI * p);
        float rx = r * Math.abs(k);
        canvas.save();
        if (waning) canvas.scale(-1, 1, cx, cy);
        path.rewind();
        path.moveTo(cx, cy - r);
        path.arcTo(disc, -90, 180);
        ellipse.set(cx - rx, cy - r, cx + rx, cy + r);
        path.arcTo(ellipse, 90, k > 0 ? -180 : 180);
        path.close();
        canvas.drawPath(path, lit);
        canvas.restore();
        canvas.drawOval(disc, rim);
    }
}
