package com.encorelich;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * A row that is swiped left to delete, as in mail apps: the row follows the finger over a red "Xóa"; let go past a
 * third of the width (or flick) and it slides out and onSwiped runs, otherwise it springs back. A tap still reaches
 * the row (to open it), and a vertical drag still scrolls the list.
 */
final class SwipeRow extends FrameLayout {
    interface Swiped {
        void gone();
    }

    private final View front, behind;
    private final int slop, minFling;
    private Swiped swiped;
    private VelocityTracker velocity;
    private float downX, downY;
    private boolean dragging, done;

    SwipeRow(Context c, View front, float radiusDp) {
        super(c);
        this.front = front;
        GradientDrawable red = new GradientDrawable();
        red.setColor(0xFFD93A2E);
        red.setCornerRadius(Ui.dp(c, radiusDp));
        TextView label = Ui.text(c, "Xóa", 15, 0xFFFFFFFF);
        label.setTypeface(Ui.BOLD);
        label.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        label.setPadding(0, 0, Ui.dp(c, 22), 0);
        label.setBackground(red);
        // Shown only while swiping, so its colour never shows at the row's rounded corners.
        label.setVisibility(INVISIBLE);
        behind = label;
        addView(label, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(front, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        ViewConfiguration vc = ViewConfiguration.get(c);
        slop = vc.getScaledTouchSlop();
        minFling = Math.max(vc.getScaledMinimumFlingVelocity(), Ui.dp(c, 400));
    }

    void setOnSwiped(Swiped s) {
        swiped = s;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        track(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                dragging = false;
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && leftward(e)) startDrag();
                return dragging;
            default:
                return dragging;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        track(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!dragging && leftward(e)) startDrag();
                if (dragging) front.setTranslationX(Math.min(0, e.getX() - downX));
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) release(e.getX() - downX);
                endTouch();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) back();
                endTouch();
                return true;
            default:
                return true;
        }
    }

    private boolean leftward(MotionEvent e) {
        float dx = e.getX() - downX, dy = Math.abs(e.getY() - downY);
        return !done && dx < -slop && -dx > dy * 1.3f;
    }

    private void startDrag() {
        dragging = true;
        behind.setVisibility(VISIBLE);
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        // The row under the finger must not show as pressed or take the tap.
        front.setPressed(false);
        front.cancelLongPress();
    }

    private void release(float dx) {
        float vx = 0;
        if (velocity != null) {
            velocity.computeCurrentVelocity(1000);
            vx = velocity.getXVelocity();
        }
        if (dx < 0 && (-dx > getWidth() / 3f || vx < -minFling)) {
            done = true;
            front.animate().translationX(-getWidth()).setDuration(180).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (swiped != null) swiped.gone();
                        }
                    }).start();
        } else {
            back();
        }
    }

    private void back() {
        front.animate().translationX(0).setDuration(160).setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        behind.setVisibility(INVISIBLE);
                    }
                }).start();
    }

    private void track(MotionEvent e) {
        if (velocity == null) velocity = VelocityTracker.obtain();
        velocity.addMovement(e);
    }

    private void endTouch() {
        dragging = false;
        if (velocity != null) {
            velocity.recycle();
            velocity = null;
        }
    }
}
