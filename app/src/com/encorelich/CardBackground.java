package com.encorelich;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * The day page's paper: a rounded sheet over the screen colour, so the page is opaque while it moves as a layer
 * (BB10 showed clear pixels of a moving layer, the rounded corners, as white). Turn fill off to take a picture of
 * the sheet alone, with clear corners.
 */
final class CardBackground extends Drawable {
    private final int paper, screen;
    private final float radius;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF sheet = new RectF();
    /** Paint the corners in the screen colour. */
    boolean fill = true;

    CardBackground(Context c, int paper, float radiusDp) {
        this.paper = paper;
        screen = Ui.BG;
        radius = Ui.dp(c, radiusDp);
    }

    @Override
    protected void onBoundsChange(Rect b) {
        sheet.set(b);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        if (fill) {
            paint.setColor(screen);
            canvas.drawRect(b, paint);
        }
        paint.setColor(paper);
        canvas.drawRoundRect(sheet, radius, radius, paint);
    }

    @Override
    public void setAlpha(int alpha) { }

    @Override
    public void setColorFilter(ColorFilter cf) { }

    @Override
    public int getOpacity() {
        return fill ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
    }
}
