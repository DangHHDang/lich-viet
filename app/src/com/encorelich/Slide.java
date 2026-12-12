package com.encorelich;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * Holds one view and turns it like a card. A sideways drag moves the card under the finger; let go far enough
 * (or flick) and it flies off while the next one slides in, otherwise it springs back. The old card leaves as a
 * picture and the new one moves as a cached layer, so each frame only moves bitmaps.
 */
final class Slide extends FrameLayout {
    /** Asked to turn: direction 1 is forward (the card leaves to the left). The owner then calls slide(). */
    interface Turner {
        void turn(int direction);
    }

    private static final int DURATION = 240;
    private final View content;
    private final ImageView ghost;
    private final int slop, minFling;
    private Bitmap shot;
    private Turner turner;
    private VelocityTracker velocity;
    private float downX, downY;
    private boolean dragging;

    Slide(Context c, View content) {
        super(c);
        this.content = content;
        setClipChildren(false);
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        ghost = new ImageView(c);
        ghost.setScaleType(ImageView.ScaleType.MATRIX);
        ghost.setVisibility(GONE);
        addView(ghost, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        ViewConfiguration vc = ViewConfiguration.get(c);
        slop = vc.getScaledTouchSlop();
        minFling = Math.max(vc.getScaledMinimumFlingVelocity(), Ui.dp(c, 400));
    }

    void setTurner(Turner t) {
        turner = t;
    }

    // ---- dragging ----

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
                if (!dragging && sideways(e)) startDrag();
                return dragging;
            default:
                return dragging;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        track(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && sideways(e)) startDrag();
                if (dragging) {
                    float dx = e.getX() - downX;
                    content.setTranslationX(dx);
                    content.setRotation(dx / Math.max(1, content.getWidth()) * 4f);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) release(e.getX() - downX);
                endTouch();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) springBack();
                endTouch();
                return true;
            default:
                return true;
        }
    }

    private boolean sideways(MotionEvent e) {
        float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
        return turner != null && dx > slop && dx > dy * 1.3f;
    }

    private void startDrag() {
        dragging = true;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        finishTurn();
        content.setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    private void release(float dx) {
        float vx = 0;
        if (velocity != null) {
            velocity.computeCurrentVelocity(1000);
            vx = velocity.getXVelocity();
        }
        boolean far = Math.abs(dx) > content.getWidth() * 0.22f;
        boolean flick = Math.abs(vx) > minFling && Math.signum(vx) == Math.signum(dx);
        if (dx != 0 && (far || flick)) turner.turn(dx < 0 ? 1 : -1);
        else springBack();
    }

    private void springBack() {
        content.animate().translationX(0).rotation(0).setDuration(160).setStartDelay(0)
                .setInterpolator(new DecelerateInterpolator()).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        content.setLayerType(LAYER_TYPE_NONE, null);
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

    // ---- turning ----

    /** Ends a turn still running, at once. */
    private void finishTurn() {
        ghost.animate().cancel();
        content.animate().cancel();
        ghost.setVisibility(GONE);
        content.setAlpha(1f);
    }

    /**
     * Runs change, which rebuilds the content, as a turn: direction 1 moves forward. If the card is being dragged,
     * it flies on from where the finger left it.
     */
    void slide(int direction, Runnable change) {
        int w = content.getWidth(), h = content.getHeight();
        if (getVisibility() != VISIBLE || w == 0 || h == 0) {
            content.setTranslationX(0);
            content.setRotation(0);
            change.run();
            return;
        }
        float fromX = content.getTranslationX(), fromRotation = content.getRotation();
        ghost.animate().cancel();
        content.animate().cancel();
        if (shot == null || shot.getWidth() != w || shot.getHeight() != h) {
            try {
                Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                ghost.setImageBitmap(b);
                if (shot != null) shot.recycle();
                shot = b;
            } catch (OutOfMemoryError e) {
                content.setTranslationX(0);
                content.setRotation(0);
                change.run();
                return;
            }
        } else {
            shot.eraseColor(0);
        }
        // The picture of the leaving page leaves out the screen-coloured corners, so only the paper flies over the
        // new page.
        CardBackground card = content.getBackground() instanceof CardBackground
                ? (CardBackground) content.getBackground() : null;
        if (card != null) card.fill = false;
        content.draw(new Canvas(shot));
        if (card != null) card.fill = true;
        ghost.setImageBitmap(shot);
        ghost.invalidate();
        ghost.setTranslationX(fromX);
        ghost.setRotation(fromRotation);
        ghost.setAlpha(1f);
        ghost.setVisibility(VISIBLE);

        change.run();

        // A card already dragged half way has less to travel, so it leaves sooner.
        float rest = (w - Math.abs(fromX)) / w;
        long out = Math.max(140, (long) (DURATION * Math.min(1f, rest + 0.2f)));
        content.setTranslationX(direction * w * 0.6f);
        content.setRotation(direction * 3f);
        content.setAlpha(1f);
        content.setLayerType(LAYER_TYPE_HARDWARE, null);
        content.animate().translationX(0).rotation(0).setDuration(DURATION).setStartDelay(0)
                .setInterpolator(new DecelerateInterpolator(1.5f)).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        content.setLayerType(LAYER_TYPE_NONE, null);
                    }
                }).start();
        ghost.animate().translationX(-direction * w * 1.1f).rotation(-direction * 8f).alpha(0f).setDuration(out)
                .setStartDelay(0).setInterpolator(new DecelerateInterpolator(1.2f)).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        ghost.setVisibility(GONE);
                    }
                }).start();
    }
}
