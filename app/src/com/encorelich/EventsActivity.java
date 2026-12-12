package com.encorelich;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Every event, with a search box: when each comes next and how far off it is, soonest first, past ones last.
 * The search ignores Vietnamese marks, so "gio ba" finds "Giỗ bà". Tap an event to edit it; swipe it left to delete
 * it, with a few seconds to undo.
 */
public final class EventsActivity extends Activity {
    private LinearLayout list;
    private EditText search;
    private TextView heading;
    private final Handler handler = new Handler();
    private FrameLayout root;
    private View undoBar;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Ui.load(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
        ScrollView scroll = new ScrollView(this);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(14), dp(12), dp(14), dp(24));
        scroll.addView(column);
        root = new FrameLayout(this);
        root.addView(scroll);
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.icon(this, Ui.ICON_PREV, false, v -> finish()), new LinearLayout.LayoutParams(dp(44), dp(44)));
        heading = Ui.text(this, "Tất cả sự kiện", 21, Ui.TEXT);
        heading.setTypeface(Ui.LIGHT);
        heading.setPadding(dp(10), 0, 0, 0);
        top.addView(heading);
        column.addView(top);

        search = Ui.field(this, "Tìm: giỗ, họp, sinh nhật…", "");
        search.setSingleLine(true);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                show();
            }
        });
        column.addView(search, Ui.fill(this, 10, 4));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        column.addView(list);
        // On the Q20 the letters typed go straight into the search.
        search.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Back from editing one: it may have changed or gone.
        show();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    /** Lower case without marks, đ as d: what the search compares. */
    static String plain(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }

    /** An event with its next day (-1 when it is over). */
    private static final class Row {
        final Event e;
        final int next;

        Row(Event e, int next) {
            this.e = e;
            this.next = next;
        }
    }

    private void show() {
        list.removeAllViews();
        int today = Reminders.todayJd();
        List<Event> all = Store.all(this);
        String q = plain(search.getText().toString().trim());
        List<Row> rows = new ArrayList<>();
        for (Event e : all) {
            if (!q.isEmpty() && !plain(e.title + " " + e.note + " " + e.describe()).contains(q)) continue;
            rows.add(new Row(e, QuickAdd.nextOccurrence(e, today)));
        }
        // Coming ones soonest first, then the ones that are over, latest first.
        Collections.sort(rows, (a, b) -> {
            if ((a.next < 0) != (b.next < 0)) return a.next < 0 ? 1 : -1;
            if (a.next >= 0) return a.next - b.next;
            return b.e.startJd() - a.e.startJd();
        });
        heading.setText(all.isEmpty() ? "Tất cả sự kiện" : "Tất cả sự kiện (" + all.size() + ")");
        if (rows.isEmpty()) {
            TextView none = Ui.text(this, all.isEmpty() ? "Chưa có sự kiện nào. Bấm + ở màn hình chính để thêm."
                    : "Không thấy sự kiện nào có «" + search.getText().toString().trim() + "».", 14, Ui.MUTED);
            none.setPadding(dp(4), dp(10), dp(4), 0);
            list.addView(none);
            return;
        }
        for (Row r : rows) {
            final Event e = r.e;
            SwipeRow swipe = new SwipeRow(this, row(r, today), 14);
            swipe.setOnSwiped(() -> delete(e));
            list.addView(swipe, Ui.fill(this, 8, 0));
        }
    }

    /** Deletes the event at once and offers to undo it for a few seconds. */
    private void delete(final Event e) {
        final Event copy = e.copy();
        Store.remove(this, e.id);
        Reminders.schedule(this);
        show();
        showUndo("Đã xóa «" + e.title + "»", () -> {
            Store.put(this, copy);
            Reminders.schedule(this);
            show();
        });
    }

    private final Runnable hideUndo = () -> {
        if (undoBar != null) root.removeView(undoBar);
        undoBar = null;
    };

    /** A bar at the foot of the screen: what happened, and Hoàn tác. Gone after five seconds or a new one. */
    private void showUndo(String message, final Runnable undo) {
        handler.removeCallbacks(hideUndo);
        hideUndo.run();
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.round(this, 0xFF2C313B, 14));
        bar.setPadding(dp(16), dp(4), dp(6), dp(4));
        TextView text = Ui.text(this, message, 14, 0xFFF2F3F5);
        text.setSingleLine(true);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(text, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView action = Ui.text(this, "Hoàn tác", 14, 0xFFFFC857);
        action.setTypeface(Ui.BOLD);
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(12), dp(10), dp(12), dp(10));
        action.setClickable(true);
        action.setOnClickListener(v -> {
            handler.removeCallbacks(hideUndo);
            hideUndo.run();
            undo.run();
        });
        bar.addView(action);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        lp.setMargins(dp(12), 0, dp(12), dp(12));
        root.addView(bar, lp);
        undoBar = bar;
        handler.postDelayed(hideUndo, 5000);
    }

    private View row(final Row r, int today) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.press(this, Ui.SURFACE, Ui.PRESSED, 14));
        box.setPadding(dp(14), dp(10), dp(14), dp(10));
        box.setClickable(true);
        box.setFocusable(true);
        box.setOnClickListener(v -> startActivity(EditActivity.forId(this, r.e.id)));
        box.addView(Ui.text(this, r.e.title, 15, Ui.TEXT));
        box.addView(Ui.text(this, r.e.describe(), 12, Ui.MUTED));
        String when;
        int color = Ui.LUNAR_MARK;
        if (r.next < 0) {
            when = "Đã qua";
            color = Ui.FAINT;
        } else {
            int days = r.next - today;
            Lunar.Date l = Days.lunar(r.next);
            when = "Lần tới: " + QuickAdd.dayLabel(r.next) + " (" + l.day + "/" + l.month + " âm) · "
                    + (days == 0 ? "hôm nay" : days == 1 ? "ngày mai" : "còn " + days + " ngày");
        }
        TextView t = Ui.text(this, when, 12, color);
        t.setPadding(0, dp(2), 0, 0);
        box.addView(t);
        return box;
    }
}
