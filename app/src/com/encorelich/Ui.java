package com.encorelich;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Field;

/** Lịch Việt's look: the Encore family's dark theme with a vermilion accent, and its few building blocks. */
final class Ui {
    // The colours in use: set by load() from the settings (dark or light, and the accent), before a screen is built.
    static int BG, SURFACE, SURFACE2, PRESSED, TEXT, SOFT, MUTED, FAINT;
    /** The accent (named RED as it started vermilion): buttons, chips, the selected day, the plain day page's band. */
    static int RED, RED_PRESSED;
    static final int ON_RED = 0xFFFFFFFF;
    /** Sundays and holidays in the grid, and the lunar 1st and 15th. */
    static int HOLIDAY, LUNAR_MARK;

    /** Background, surface, raised surface, pressed, text, soft, muted, faint, holiday red, lunar gold. */
    private static final int[] DARK = {0xFF0E1014, 0xFF171A20, 0xFF22262E, 0xFF2B303A, 0xFFF2F3F5, 0xFFC9CED6,
            0xFF98A0AC, 0xFF5E6672, 0xFFFF7A6B, 0xFFF0B24A};
    /** Light: dark text on warm paper; muted text and the red and gold marks darkened to stay readable on white. */
    private static final int[] LIGHT_SET = {0xFFF2F0EC, 0xFFFFFFFF, 0xFFEBE7E1, 0xFFDCD7CF, 0xFF1B1A18, 0xFF3A3733,
            0xFF5F5A54, 0xFF7A746D, 0xFFC8372D, 0xFF9A6410};
    /** Accent choices: name, colour, pressed colour. White text stays readable on each. */
    static final String[] ACCENT_NAMES = {"Đỏ son", "Cam", "Xanh lá", "Xanh dương", "Tím", "Hồng"};
    static final int[][] ACCENTS = {{0xFFE5483B, 0xFFC23628}, {0xFFD9651F, 0xFFB85216}, {0xFF2E9A64, 0xFF237C50},
            {0xFF2F7BDB, 0xFF2463B5}, {0xFF8A5AD6, 0xFF7045B5}, {0xFFD6457E, 0xFFB33566}};

    static {
        apply(false, 0);
    }

    /** Reads the look from the settings. Call at the start of each screen's onCreate. */
    static void load(Context c) {
        apply(Store.light(c), Store.accent(c));
    }

    /** A number that changes whenever the look does, so an open screen can tell it must be rebuilt. */
    static int stamp(Context c) {
        return (Store.light(c) ? 100 : 0) + Store.accent(c);
    }

    private static void apply(boolean light, int accent) {
        int[] p = light ? LIGHT_SET : DARK;
        BG = p[0];
        SURFACE = p[1];
        SURFACE2 = p[2];
        PRESSED = p[3];
        TEXT = p[4];
        SOFT = p[5];
        MUTED = p[6];
        FAINT = p[7];
        HOLIDAY = p[8];
        LUNAR_MARK = p[9];
        int[] a = ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, accent))];
        RED = a[0];
        RED_PRESSED = a[1];
    }

    static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    static final Typeface BOLD = Typeface.DEFAULT_BOLD;

    private Ui() { }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static Drawable press(Context c, int fill, int pressed, float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] {android.R.attr.state_pressed}, round(c, pressed, radiusDp));
        GradientDrawable focused = round(c, pressed, radiusDp);
        focused.setStroke(dp(c, 2), TEXT);
        s.addState(new int[] {android.R.attr.state_focused}, focused);
        s.addState(new int[0], round(c, fill, radiusDp));
        return s;
    }

    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.12f);
        return t;
    }

    static TextView section(Context c, String s) {
        TextView t = text(c, s.toUpperCase(new java.util.Locale("vi")), 11, FAINT);
        t.setTypeface(BOLD);
        t.setPadding(dp(c, 2), dp(c, 16), 0, dp(c, 6));
        return t;
    }

    static TextView button(Context c, String label, boolean primary, View.OnClickListener l) {
        TextView b = text(c, label, 15, primary ? ON_RED : TEXT);
        b.setTypeface(BOLD);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 44));
        b.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(l);
        b.setBackground(primary ? press(c, RED, RED_PRESSED, 14) : press(c, SURFACE2, PRESSED, 14));
        return b;
    }

    static final int ICON_PLUS = 0, ICON_PREV = 1, ICON_NEXT = 2, ICON_GEAR = 3, ICON_INFO = 4, ICON_SEARCH = 5;

    /**
     * A square button with a drawn symbol (plus, chevron or gear), centred exactly: font glyphs such as "+" and "‹"
     * sit off-centre in their line box. Primary is white on red; otherwise light on the dark surface.
     */
    static View icon(Context c, int kind, boolean primary, View.OnClickListener l) {
        return icon(c, kind, primary ? ON_RED : TEXT,
                primary ? press(c, RED, RED_PRESSED, 14) : press(c, SURFACE2, PRESSED, 14), l);
    }

    /** The same symbol in the given colour on no background (it darkens when pressed), for the day page's band. */
    static View icon(Context c, int kind, int color, View.OnClickListener l) {
        return icon(c, kind, color, press(c, 0x00000000, 0x33000000, 12), l);
    }

    private static View icon(Context c, final int kind, int color, Drawable background, View.OnClickListener l) {
        final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeWidth(dp(c, kind == ICON_PLUS ? 2.4f : 2.2f));
        pen.setColor(color);
        final float unit = dp(c, 1);
        final Path path = new Path();
        View v = new View(c) {
            @Override
            protected void onDraw(Canvas canvas) {
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                if (kind == ICON_PLUS) {
                    float arm = 8 * unit;
                    canvas.drawLine(cx - arm, cy, cx + arm, cy, pen);
                    canvas.drawLine(cx, cy - arm, cx, cy + arm, pen);
                } else if (kind == ICON_SEARCH) {
                    // A magnifying glass: a ring up and left of centre, its handle down to the right.
                    float r = 5.5f * unit, gx = cx - 1.8f * unit, gy = cy - 1.8f * unit, d = r * 0.7071f;
                    canvas.drawCircle(gx, gy, r, pen);
                    canvas.drawLine(gx + d, gy + d, cx + 7 * unit, cy + 7 * unit, pen);
                } else if (kind == ICON_INFO) {
                    // A ring with an "i": a dot over a short stem.
                    canvas.drawCircle(cx, cy, 8.5f * unit, pen);
                    canvas.drawLine(cx, cy - 0.5f * unit, cx, cy + 4.5f * unit, pen);
                    canvas.drawPoint(cx, cy - 4 * unit, pen);
                } else if (kind == ICON_GEAR) {
                    // A ring with eight short teeth and a hub.
                    canvas.drawCircle(cx, cy, 5 * unit, pen);
                    canvas.drawCircle(cx, cy, 1.6f * unit, pen);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI / 4 * i;
                        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
                        canvas.drawLine(cx + cos * 6.6f * unit, cy + sin * 6.6f * unit, cx + cos * 8.6f * unit,
                                cy + sin * 8.6f * unit, pen);
                    }
                } else {
                    // The chevron's point and its open ends are equally far from the centre.
                    float arm = 5 * unit, s = kind == ICON_PREV ? 1 : -1, x = cx - s * arm / 2;
                    path.rewind();
                    path.moveTo(x + s * arm, cy - arm);
                    path.lineTo(x, cy);
                    path.lineTo(x + s * arm, cy + arm);
                    canvas.drawPath(path, pen);
                }
            }
        };
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(l);
        v.setBackground(background);
        v.setContentDescription(kind == ICON_PLUS ? "Thêm" : kind == ICON_PREV ? "Trước" : kind == ICON_NEXT ? "Sau"
                : kind == ICON_INFO ? "Giới thiệu" : kind == ICON_SEARCH ? "Tìm sự kiện" : "Cài đặt");
        return v;
    }

    static TextView chip(Context c, String label, View.OnClickListener l) {
        TextView t = text(c, label, 13, MUTED);
        t.setTypeface(BOLD);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setMinHeight(dp(c, 34));
        t.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(l);
        chip(t, false);
        return t;
    }

    static void chip(TextView t, boolean on) {
        Context c = t.getContext();
        t.setBackground(on ? press(c, RED, RED_PRESSED, 17) : press(c, SURFACE2, PRESSED, 17));
        t.setTextColor(on ? ON_RED : MUTED);
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round(c, SURFACE, 18));
        l.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 14));
        return l;
    }

    static EditText field(Context c, String hint, String value) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(TEXT);
        e.setHintTextColor(FAINT);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setPadding(dp(c, 14), dp(c, 11), dp(c, 14), dp(c, 11));
        StateListDrawable s = new StateListDrawable();
        GradientDrawable focused = round(c, SURFACE2, 12);
        focused.setStroke(dp(c, 2), RED);
        s.addState(new int[] {android.R.attr.state_focused}, focused);
        s.addState(new int[0], round(c, SURFACE2, 12));
        e.setBackground(s);
        e.setHighlightColor((RED & 0x00FFFFFF) | 0x66000000);
        try {
            // A cursor drawable of 0 draws the cursor in the text colour instead of Holo blue.
            Field f = TextView.class.getDeclaredField("mCursorDrawableRes");
            f.setAccessible(true);
            f.set(e, 0);
        } catch (Exception ignored) {
            // keep the platform cursor
        }
        return e;
    }

    static LinearLayout.LayoutParams fill(Context c, int topDp, int bottomDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, topDp);
        p.bottomMargin = dp(c, bottomDp);
        return p;
    }

    static LinearLayout.LayoutParams weight(Context c, int sideDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.leftMargin = dp(c, sideDp);
        p.rightMargin = dp(c, sideDp);
        return p;
    }

    /** A card dialog with a title, a message and one or two buttons; no may be null. */
    /**
     * Shows content (a card) as a dialog, without Android's frame, about 332dp wide, and height pixels high
     * (or WRAP_CONTENT).
     */
    static Dialog dialog(Activity a, View content, int height) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(content);
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(Math.min(dp(a, 332), a.getResources().getDisplayMetrics().widthPixels - dp(a, 16)), height);
        }
        return d;
    }

    /** True in the dev build, installed as com.encorelich.dev beside the users' app (see build.ps1). */
    static boolean dev(Context c) {
        return c.getPackageName().endsWith(".dev");
    }

    /** The app's version name, for the about card and the settings' footer. */
    static String version(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    static void ask(Activity a, String title, String message, String yes, final Runnable onYes, String no) {
        final Dialog[] d = new Dialog[1];
        LinearLayout box = card(a);
        box.setPadding(dp(a, 18), dp(a, 18), dp(a, 18), dp(a, 14));
        box.addView(text(a, title, 18, TEXT));
        TextView m = text(a, message, 14, MUTED);
        m.setPadding(0, dp(a, 8), 0, dp(a, 14));
        box.addView(m);
        LinearLayout r = new LinearLayout(a);
        if (no != null) r.addView(button(a, no, false, v -> d[0].dismiss()), weight(a, 3));
        r.addView(button(a, yes, true, v -> {
            d[0].dismiss();
            if (onYes != null) onYes.run();
        }), weight(a, 3));
        box.addView(r);
        d[0] = dialog(a, box, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** Short message at the bottom of the screen, in the app's own style. */
    static void toast(Activity a, String s) {
        TextView t = text(a, s, 14, TEXT);
        t.setBackground(round(a, 0xFF2C313B, 14));
        t.setPadding(dp(a, 16), dp(a, 12), dp(a, 16), dp(a, 12));
        android.widget.Toast toast = new android.widget.Toast(a);
        toast.setView(t);
        toast.setDuration(android.widget.Toast.LENGTH_LONG);
        toast.setGravity(Gravity.BOTTOM | Gravity.FILL_HORIZONTAL, 0, dp(a, 16));
        toast.show();
    }
}
