package com.encorelich;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/**
 * A month as a 7 x 6 grid, drawn in one view: the solar day large, the lunar day small underneath (the 1st and
 * 15th marked, with the month on the 1st), dots for holidays and events, today ringed, the selected day filled.
 * Tap selects a day; a sideways swipe changes month.
 */
final class MonthView extends View {
    interface Listener {
        void onPick(int jd);

        void onSwipe(int direction);
    }

    static final String[] HEAD_MON = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
    static final String[] HEAD_SUN = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;
    private Listener listener;
    private boolean mondayFirst = true;
    private int firstJd, month, today, selected;
    /** Per cell: 1 holiday, 2 event, 4 major holiday. */
    private final int[] marks = new int[42];
    private float downX, downY;

    MonthView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(false);
    }

    void setListener(Listener l) {
        listener = l;
    }

    /** Shows the month whose first cell is firstJd; month is the solar month being shown (1–12). */
    void show(int firstJd, int month, int today, int selected, boolean mondayFirst, int[] marks) {
        this.firstJd = firstJd;
        this.month = month;
        this.today = today;
        this.selected = selected;
        this.mondayFirst = mondayFirst;
        System.arraycopy(marks, 0, this.marks, 0, 42);
        invalidate();
    }

    void select(int jd) {
        selected = jd;
        invalidate();
    }

    /** Height of a week row, in dp. */
    private static final float ROW = 42;

    private float dp(float v) {
        return v * density;
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, (int) (dp(24) + 6 * dp(ROW)));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), cell = w / 7, head = dp(24), row = dp(ROW);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(11));
        paint.setFakeBoldText(true);
        String[] heads = mondayFirst ? HEAD_MON : HEAD_SUN;
        for (int i = 0; i < 7; i++) {
            paint.setColor(heads[i].equals("CN") ? Ui.HOLIDAY : Ui.FAINT);
            c.drawText(heads[i], cell * i + cell / 2, dp(16), paint);
        }
        for (int i = 0; i < 42; i++) {
            int jd = firstJd + i;
            int[] s = Lunar.date(jd);
            Lunar.Date l = Days.lunar(jd);
            float x = cell * (i % 7), y = head + row * (i / 7);
            boolean inMonth = s[1] == month;
            rect.set(x + dp(2), y + dp(2), x + cell - dp(2), y + row - dp(2));
            if (jd == selected) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.RED);
                c.drawRoundRect(rect, dp(12), dp(12), paint);
            } else if (jd == today) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1.5f));
                paint.setColor(Ui.RED);
                c.drawRoundRect(rect, dp(12), dp(12), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            boolean sunday = Days.weekday(jd) == 6;
            boolean red = sunday || (marks[i] & 4) != 0;
            int dayColor = jd == selected ? Ui.ON_RED : red ? Ui.HOLIDAY : Ui.TEXT;
            if (!inMonth && jd != selected) dayColor = (dayColor & 0x00FFFFFF) | 0x55000000;
            paint.setColor(dayColor);
            paint.setTextSize(dp(17));
            paint.setFakeBoldText(jd == today || jd == selected);
            c.drawText(String.valueOf(s[0]), x + cell / 2, y + dp(19.5f), paint);

            boolean mark = l.day == 1 || l.day == 15;
            String lunar = l.day == 1 ? "1/" + l.month + (l.leap ? "n" : "") : String.valueOf(l.day);
            int lunarColor = jd == selected ? 0xDDFFFFFF : mark ? Ui.LUNAR_MARK : Ui.MUTED;
            if (!inMonth && jd != selected) lunarColor = (lunarColor & 0x00FFFFFF) | 0x44000000;
            paint.setColor(lunarColor);
            paint.setTextSize(dp(10));
            paint.setFakeBoldText(mark);
            c.drawText(lunar, x + cell / 2, y + dp(31.5f), paint);

            int dots = 0;
            if ((marks[i] & 1) != 0) dots++;
            if ((marks[i] & 2) != 0) dots++;
            float dotY = y + dp(37.5f), gap = dp(6), startX = x + cell / 2 - (dots - 1) * gap / 2;
            int k = 0;
            if ((marks[i] & 1) != 0) {
                paint.setColor(jd == selected ? Ui.ON_RED : Ui.HOLIDAY);
                c.drawCircle(startX + gap * k++, dotY, dp(2), paint);
            }
            if ((marks[i] & 2) != 0) {
                paint.setColor(jd == selected ? Ui.ON_RED : Ui.LUNAR_MARK);
                c.drawCircle(startX + gap * k, dotY, dp(2), paint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                float dx = e.getX() - downX, dy = e.getY() - downY;
                if (Math.abs(dx) > dp(60) && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                    if (listener != null) listener.onSwipe(dx < 0 ? 1 : -1);
                    return true;
                }
                if (Math.abs(dx) < dp(12) && Math.abs(dy) < dp(12) && e.getY() > dp(24)) {
                    int col = (int) (e.getX() / (getWidth() / 7f)), row = (int) ((e.getY() - dp(24)) / dp(ROW));
                    int i = Math.max(0, Math.min(41, row * 7 + col));
                    if (listener != null) listener.onPick(firstJd + i);
                }
                return true;
            default:
                return true;
        }
    }
}
